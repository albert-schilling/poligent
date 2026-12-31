package de.poligent.legislation.effect

import de.poligent.legislation.EffectApi
import de.poligent.legislation.EffectExtractionResult
import io.micrometer.core.instrument.MeterRegistry
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import java.util.UUID

/**
 * Extracts the Effects of Key documents with an LLM (ADR 0007), part by part (ADR 0014).
 */
@Service
class EffectExtractionService(
    private val repository: EffectRepository,
    private val model: EffectModel,
    private val properties: EffectExtractionProperties,
    private val transaction: TransactionTemplate,
    private val meters: MeterRegistry,
) : EffectApi {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun extractMissingEffects(): EffectExtractionResult {
        var extracted = 0
        var failed = 0
        syncEffects()
        for (id in repository.keyDocumentsToExtract()) {
            try {
                val document = repository.keyDocument(id)
                val effects = extract(document)
                check(replaceEffects(id, document.text, effects)) {
                    "The text of ${document.documentNumber} changed while it was read"
                }
                countStored(effects)
                extracted++
                log.info("Found {} Effects in {}", effects.size, document.documentNumber)
            } catch (error: RuntimeException) {
                // One document the LLM can't handle must not keep the others from being extracted.
                failed++
                log.warn("Extracting Effects from Printed paper {} failed", id, error)
            }
        }
        return EffectExtractionResult(extracted, failed)
    }

    /** The share that isn't fully mapped shows whether the attribute list needs more (ADR 0008). */
    private fun countStored(effects: List<Effect>) {
        for ((isFullyMapped, group) in effects.groupBy { it.isFullyMapped }) {
            meters
                .counter("legislation.effects.stored", "fully_mapped", "$isFullyMapped")
                .increment(group.size.toDouble())
        }
    }

    /**
     * Slow, so it runs outside a transaction. Fails if any part does: half a document's Effects
     * would look complete.
     */
    private fun extract(document: KeyDocument): List<Effect> {
        val parts = documentParts(document.text, properties.maxPartWords)
        val effects = parts.mapIndexed { index, part ->
            val answer = model.effects(document, part, index + 1, parts.size)
            val grounded = groundEffects(answer, part)
            val dropped = answer.effects.size - grounded.size
            if (dropped > 0) {
                log.info(
                    "Dropped {} invalid Effects in part {} of {}",
                    dropped,
                    index + 1,
                    document.documentNumber,
                )
            }
            grounded
        }
        return mergeDuplicates(effects)
    }

    /**
     * Procedures can start or stop citing a document after it was extracted. This keeps their
     * Effects in step, without asking the LLM again.
     */
    private fun syncEffects() {
        transaction.executeWithoutResult {
            repository.lockEffects()
            // Copies first: a step may have moved from the only Procedure that has the Effects.
            repository.copyEffectsToNewProcedures()
            repository.deleteOutdatedEffects()
            repository.deleteUnusedGroups()
        }
    }

    /** Stores nothing and returns false if [text], which the LLM read, isn't current anymore. */
    private fun replaceEffects(printedPaperId: UUID, text: String, effects: List<Effect>): Boolean {
        val origin = ExtractionOrigin(properties.model, model.promptVersion, attributesVersion)
        return transaction.execute {
            repository.lockEffects()
            if (!repository.startExtraction(printedPaperId, text)) return@execute false

            for (effect in effects) {
                val groupId = repository.findOrCreateGroup(effect.criteria)
                repository.insertEffect(printedPaperId, groupId, effect, origin)
            }
            repository.deleteUnusedGroups()
            true
        }
    }
}

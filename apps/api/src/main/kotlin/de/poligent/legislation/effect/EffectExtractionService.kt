package de.poligent.legislation.effect

import de.poligent.legislation.EffectApi
import de.poligent.legislation.EffectExtractionResult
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
) : EffectApi {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun extractMissingEffects(): EffectExtractionResult {
        var extracted = 0
        var failed = 0
        for (id in repository.keyDocumentsToExtract()) {
            val document = repository.keyDocument(id)
            try {
                val effects = extract(document)
                replaceEffects(id, effects)
                extracted++
                log.info("Found {} Effects in {}", effects.size, document.documentNumber)
            } catch (error: RuntimeException) {
                // One document the LLM can't handle must not keep the others from being extracted.
                failed++
                log.warn("Extracting Effects from {} failed", document.documentNumber, error)
            }
        }
        return EffectExtractionResult(extracted, failed)
    }

    /**
     * Slow, so it runs outside a transaction. Fails if any part does: half a document's Effects
     * would look complete.
     */
    private fun extract(document: KeyDocument): List<Effect> {
        val parts = documentParts(document.text, properties.maxPartWords)
        val effects = parts.flatMapIndexed { index, part ->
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

    private fun replaceEffects(printedPaperId: UUID, effects: List<Effect>) {
        val origin = ExtractionOrigin(properties.model, promptVersion, attributesVersion)
        transaction.executeWithoutResult {
            repository.startExtraction(printedPaperId)
            for (effect in effects) {
                val groupId = repository.findOrCreateGroup(effect.criteria)
                repository.insertEffect(printedPaperId, groupId, effect, origin)
            }
            repository.deleteUnusedGroups()
        }
    }
}

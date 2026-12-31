package de.poligent.ingestion.dip

import de.poligent.legislation.EffectApi
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.stereotype.Component

/**
 * Runs the backfill when the app starts with `--backfill=<Electoral term>`, for example
 * `--backfill=21`, and then extracts the Effects of all Key documents still without them. The evals
 * call [DipBackfillService] alone, because the extraction takes long and costs LLM calls.
 */
@Component
class DipBackfillRunner(private val backfill: DipBackfillService, private val effects: EffectApi) :
    ApplicationRunner {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun run(args: ApplicationArguments) {
        val electoralTerms = args.getOptionValues("backfill").orEmpty()
        if (electoralTerms.isEmpty()) return

        for (electoralTerm in electoralTerms) {
            val result = backfill.backfill(electoralTerm.toInt())
            log.info(
                "Backfill saved {} Procedures of Electoral term {} and {} Key document texts",
                result.procedures,
                electoralTerm,
                result.keyDocumentTexts,
            )
        }

        val result = effects.extractMissingEffects()
        log.info(
            "Extracted the Effects of {} Key documents, {} failed",
            result.extracted,
            result.failed,
        )
    }
}

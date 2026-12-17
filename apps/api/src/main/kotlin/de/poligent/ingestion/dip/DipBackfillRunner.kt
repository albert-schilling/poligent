package de.poligent.ingestion.dip

import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.stereotype.Component

/**
 * Runs the backfill when the app starts with `--backfill=<Electoral term>`, for example
 * `--backfill=21`.
 */
@Component
class DipBackfillRunner(private val backfill: DipBackfillService) : ApplicationRunner {
    private val log = LoggerFactory.getLogger(javaClass)

    override fun run(args: ApplicationArguments) {
        for (electoralTerm in args.getOptionValues("backfill").orEmpty()) {
            val result = backfill.backfill(electoralTerm.toInt())
            log.info(
                "Backfill saved {} Procedures of Electoral term {} and {} Key document texts",
                result.procedures,
                electoralTerm,
                result.keyDocumentTexts,
            )
        }
    }
}

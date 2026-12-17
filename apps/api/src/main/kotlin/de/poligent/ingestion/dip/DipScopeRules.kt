package de.poligent.ingestion.dip

import de.poligent.legislation.IncludedBy
import org.springframework.boot.context.properties.ConfigurationProperties

/** The Scope rule's lists and the manual fixes, from the scope rules file `scope-rules.yaml`. */
@ConfigurationProperties("dip.scope")
data class DipScopeRules(
    /** A Procedure with one of these Subject areas is in scope. */
    val subjectAreas: List<String>,
    /** A Procedure with one of these Central descriptors is in scope. */
    val centralDescriptors: List<String>,
    /** DIP IDs of Procedures to include by hand. */
    val include: List<String>,
    /** DIP IDs of Procedures to exclude by hand, also when the rule matches. */
    val exclude: List<String>,
) {
    /** Why we track the Procedure, or null if it is out of scope. */
    fun includedBy(procedure: DipProcedure): IncludedBy? = when {
        procedure.id in exclude -> null
        matchesRule(procedure) -> IncludedBy.RULE
        procedure.id in include -> IncludedBy.MANUAL
        else -> null
    }

    private fun matchesRule(procedure: DipProcedure) =
        procedure.subjectAreas.any { it in subjectAreas } ||
            procedure.descriptors.any { it.isCentral && it.name in centralDescriptors }
}

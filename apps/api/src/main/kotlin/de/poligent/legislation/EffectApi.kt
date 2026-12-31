package de.poligent.legislation

/** The Effects of Procedures: what other modules can ask for. */
interface EffectApi {
    /**
     * Extracts the Effects of every Key document that has a text but wasn't extracted yet. Asks the
     * LLM several times per document, so it can take hours. A document that fails is logged and
     * skipped, and the next call tries it again. Procedures that changed which documents they cite
     * get or lose Effects without an LLM call.
     */
    fun extractMissingEffects(): EffectExtractionResult
}

/** How many Key documents an extraction finished, and how many failed. */
data class EffectExtractionResult(val extracted: Int, val failed: Int)

package de.poligent.legislation

/** What other modules can ask of `legislation`. */
interface LegislationApi {
    /**
     * Saves a Procedure with its steps, Printed papers and entries into force, and maps its
     * Legislative state.
     * Saving it again updates it: a step keeps the time it was first stored, and entries into force
     * are replaced.
     * Steps and Printed papers missing from a later save stay.
     */
    fun save(procedure: SourceProcedure)
}

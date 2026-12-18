package de.poligent.legislation.document

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class SentencesTest {
    @Test
    fun `cuts at sentence ends and collapses line breaks`() {
        val text = "Damit soll ein befristetes Arbeitsverhältnis\nmöglich sein. \n" +
            "Die Maßnahmen sind Teil einer Rentenreform! Gilt das auch für Beamte? Nein."

        assertEquals(
            listOf(
                "Damit soll ein befristetes Arbeitsverhältnis möglich sein.",
                "Die Maßnahmen sind Teil einer Rentenreform!",
                "Gilt das auch für Beamte?",
                "Nein.",
            ),
            splitSentences(text),
        )
    }

    @Test
    fun `keeps abbreviations, single letters and dates inside the sentence`() {
        val sentences = listOf(
            "Danach sind z. B. Beamte ausgeschlossen.",
            "Begünstigt sind z.B. Rentner nach § 8 Abs. 1 Nr. 1 SGB IV.",
            "Zahlungen vor dem Erreichen der o. g. Regelaltersgrenze werden nicht begünstigt.",
            "Der Koalitionsausschuss hat am 28. Mai 2025 ein Sofortprogramm beschlossen.",
            "Es gilt die Übergangsregelung (sog. Aktivrente).",
        )

        assertEquals(sentences, splitSentences(sentences.joinToString(" ")))
    }

    @Test
    fun `ends a sentence after a number or a bracket`() {
        assertEquals(
            listOf(
                "Das Rentenniveau bleibt bis 2031.",
                "Es gilt § 35 SGB VI (Regelaltersgrenze).",
                "Danach nicht.",
            ),
            splitSentences(
                "Das Rentenniveau bleibt bis 2031. " +
                    "Es gilt § 35 SGB VI (Regelaltersgrenze). Danach nicht.",
            ),
        )
    }

    @Test
    fun `drops soft hyphens and keeps a cut start`() {
        assertEquals(
            listOf("Absatz 2 des Teilzeit- und Befristungsgesetzes.", "Er gilt."),
            splitSentences("Absatz 2 des Teil\u00ADzeit- und Befristungsgesetzes. Er gilt."),
        )
    }

    @Test
    fun `splits a real chunk of Printed paper 21-2673`() {
        val text =
            "Danach sind z.B. über die Regelaltersgrenze hinaus aktive Beamte ausgeschlossen. " +
                "Außerdem sind geringfügige \nBeschäftigungsverhältnisse nach " +
                "§ 8 Absatz 1 SGB IV " +
                "ausgeschlossen, da diese bereits über verschiedene steuer- \nund " +
                "sozialversicherungsrechtliche Regelungen gefördert werden (z. B. einheitliche " +
                "Pauschsteuer von lediglich \n2 % über § 40a Absatz 2 EStG). " +
                "\nZudem werden hierdurch"

        assertEquals(
            listOf(
                "Danach sind z.B. über die Regelaltersgrenze hinaus aktive Beamte " +
                    "ausgeschlossen.",
                "Außerdem sind geringfügige Beschäftigungsverhältnisse nach § 8 Absatz 1 SGB IV " +
                    "ausgeschlossen, da diese bereits über verschiedene steuer- und " +
                    "sozialversicherungsrechtliche Regelungen gefördert werden " +
                    "(z. B. einheitliche Pauschsteuer von lediglich 2 % " +
                    "über § 40a Absatz 2 EStG).",
                "Zudem werden hierdurch",
            ),
            splitSentences(text),
        )
    }

    @Test
    fun `joins words hyphenated at line ends`() {
        assertEquals(
            listOf("Der Mindestlohn steigt."),
            splitSentences("Der Mindest-\nlohn steigt."),
        )
    }

    @Test
    fun `keeps the hyphen of compounds broken before a capital`() {
        assertEquals(
            listOf("Das Arbeitnehmer- Entsendegesetz gilt."),
            splitSentences("Das Arbeitnehmer-\nEntsendegesetz gilt."),
        )
    }

    @Test
    fun `keeps ordinals, amounts and sources inside the sentence`() {
        val sentences = listOf(
            "Der Entwurf stammt aus der 21. Wahlperiode und gilt ab dem 18. Lebensjahr.",
            "Er kostet 2,5 Mrd. Euro (BGBl. I S. 1).",
        )

        assertEquals(sentences, splitSentences(sentences.joinToString(" ")))
    }

    @Test
    fun `starts a sentence at a numbered paragraph and after a non-breaking space`() {
        assertEquals(
            listOf("Er kann es verlangen.", "(2) Der Arbeitgeber muss zahlen.", "Das gilt."),
            splitSentences("Er kann es verlangen. (2) Der Arbeitgeber muss zahlen.\u00A0Das gilt."),
        )
    }

    @Test
    fun `cuts lists into their items`() {
        val text = """
            Die Beschäftigung ist zu erlauben, wenn
            1. das Verfahren läuft,
            2. Die Behörde zugestimmt hat und
            a) die Frist abgelaufen ist.
            (2) Es gilt ab dem
            1. Januar 2027.
        """.trimIndent()

        assertEquals(
            listOf(
                "Die Beschäftigung ist zu erlauben, wenn",
                "1. das Verfahren läuft,",
                "2. Die Behörde zugestimmt hat und",
                "a) die Frist abgelaufen ist.",
                "(2) Es gilt ab dem 1. Januar 2027.",
            ),
            splitSentences(text),
        )
    }

    @Test
    fun `ends a sentence after a year at a line start`() {
        assertEquals(
            listOf("Es tritt am 1. Januar 2027.", "Danach gilt es."),
            splitSentences("Es tritt am 1. Januar\n2027. Danach gilt es."),
        )
    }

    @Test
    fun `ends a sentence after a reference number at a line start`() {
        assertEquals(
            listOf("Es gilt § 5 Absatz 2.", "Die Regelung endet."),
            splitSentences("Es gilt § 5 Absatz\n2. Die Regelung endet."),
        )
    }
}

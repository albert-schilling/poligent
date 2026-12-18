package de.poligent.legislation.document

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class SectionTest {
    @Test
    fun `follows the parts and headings of a Bill`() {
        val text = """
            [Deutscher Bundestag Drucksache 21/1
            A. Problem und Ziel
            Text.
            B. Lösung
            Text.
            Artikel 1
            Änderung des Asylgesetzes
            1. § 61 wird wie folgt gefasst:
            „§ 61
            Erwerbstätigkeit
            (1) Text.
            Artikel 2
            Inkrafttreten
            Text.
            Begründung
            A. Allgemeiner Teil
            Text.
            B. Besonderer Teil
            Zu Artikel 1 (Änderung des Asylgesetzes)
            Zu Nummer 1 (§ 61
            AsylG-E)
            Text.
            Zu Satz 1
            Text.
            Zu Nummer 2
            Text.
            Zu Artikel 2 (Inkrafttreten)
            Text.
            Anlage 2
            Stellungnahme des Bundesrates
            Text.
        """.trimIndent()

        val explained = "Begründung › B. Besonderer Teil › Zu Artikel 1 (Änderung des Asylgesetzes)"
        assertEquals(
            listOf(
                "Vorblatt",
                "Vorblatt › A. Problem und Ziel",
                "Vorblatt › B. Lösung",
                "Gesetzestext › Artikel 1 (Änderung des Asylgesetzes)",
                "Gesetzestext › Artikel 1 (Änderung des Asylgesetzes) › § 61 (Erwerbstätigkeit)",
                "Gesetzestext › Artikel 2 (Inkrafttreten)",
                "Begründung › A. Allgemeiner Teil",
                "$explained › Zu Nummer 1 (§ 61 AsylG-E)",
                "$explained › Zu Nummer 1 (§ 61 AsylG-E) › Zu Satz 1",
                "$explained › Zu Nummer 2",
                "Begründung › B. Besonderer Teil › Zu Artikel 2 (Inkrafttreten)",
                "Anlage 2 (Stellungnahme des Bundesrates)",
            ),
            sections(text).map { it.headingPath.joinToString(" › ") },
        )
    }

    @Test
    fun `a section starts with its headings, and the sections hold the whole text`() {
        val text = "Begründung\nA. Allgemeiner Teil\nText eins.\nB. Besonderer Teil\nText zwei."

        val sections = sections(text)

        assertEquals(
            listOf("Begründung\nA. Allgemeiner Teil\nText eins.", "B. Besonderer Teil\nText zwei."),
            sections.map { it.text },
        )
        assertEquals(text, sections.joinToString("\n") { it.text })
    }

    @Test
    fun `ignores lines that only look like headings`() {
        val text = """
            A. Problem
            Text, bei einem
            B. auffallenden Missverhältnis.
            Anlage 1
            3. die Buchung von Transportmitteln,
            Artikel 12
            Der französische und der englische
            Wortlaut sind gleichermaßen verbindlich.
        """.trimIndent()

        assertEquals(
            listOf(listOf("Vorblatt", "A. Problem"), listOf("Gesetzestext", "Artikel 12")),
            sections(text).map { it.headingPath },
        )
    }

    @Test
    fun `ends a quoted paragraph with its quote`() {
        val text = """
            Artikel 1
            Änderung des Asylgesetzes
            1. § 61 wird wie folgt gefasst:
            „§ 61
            Erwerbstätigkeit
            Text.“
            2. § 62 wird aufgehoben.
        """.trimIndent()

        assertEquals(
            listOf(
                "Gesetzestext › Artikel 1 (Änderung des Asylgesetzes)",
                "Gesetzestext › Artikel 1 (Änderung des Asylgesetzes) › § 61 (Erwerbstätigkeit)",
                "Gesetzestext › Artikel 1 (Änderung des Asylgesetzes)",
            ),
            sections(text).map { it.headingPath.joinToString(" › ") },
        )
    }

    @Test
    fun `takes only whole unit names as explanations`() {
        val text = """
            Begründung
            Zu Artikel 1
            Zu Nummer 1
            Text.
            Zu Teilen wird die Regelung übernommen.
            Zu den Nummern 1 und 2 wird auf die Begründung
            verwiesen.
            Zu den Buchstaben b und c
            Text.
        """.trimIndent()

        assertEquals(
            listOf(
                "Begründung › Zu Artikel 1 › Zu Nummer 1",
                "Begründung › Zu Artikel 1 › Zu Nummer 1 › Zu den Buchstaben b und c",
            ),
            sections(text).map { it.headingPath.joinToString(" › ") },
        )
    }
}

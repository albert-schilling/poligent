package de.poligent.legislation.effect

import de.poligent.legislation.effect.ImpactLevel.HIGH
import de.poligent.legislation.effect.ImpactLevel.LOW
import de.poligent.legislation.effect.Operator.CONTAINS
import de.poligent.legislation.effect.Operator.EQ
import de.poligent.legislation.effect.Operator.GT
import de.poligent.legislation.effect.Operator.GTE
import de.poligent.legislation.effect.Operator.LT
import de.poligent.legislation.effect.Operator.LTE
import de.poligent.legislation.effect.Operator.NEQ
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class EffectTest {
    private val part = DocumentPart(
        "Begründung",
        "Arbeitnehmer erhalten mehr Lohn. Er steigt auf 15 Euro. Das gilt ab Mai. " +
            "Arbeitgeber zahlen ihn. Der Rest bleibt.",
    )

    @Test
    fun `copies the passage and the addressee from the document`() {
        val effect = ground(effect(sentences = listOf(2, 1), addressee = "Arbeitnehmer")).single()

        assertEquals(
            "Arbeitnehmer erhalten mehr Lohn. Er steigt auf 15 Euro.",
            effect.citedPassage,
        )
        assertEquals("Arbeitnehmer", effect.addresseeQuote)
    }

    @Test
    fun `quotes the whole sentence if the addressee isn't verbatim in it`() {
        val effect = ground(effect(addressee = "Alle Beschäftigten")).single()

        assertEquals("Arbeitnehmer erhalten mehr Lohn.", effect.addresseeQuote)
    }

    @Test
    fun `cites at most three sentences, without gaps`() {
        assertEquals(
            listOf(
                "Arbeitnehmer erhalten mehr Lohn. Er steigt auf 15 Euro. Das gilt ab Mai.",
                "Arbeitnehmer erhalten mehr Lohn.",
            ),
            ground(
                effect(sentences = listOf(1, 2, 3, 4)),
                effect(sentences = listOf(1, 3)),
            ).map { it.citedPassage },
        )
    }

    @Test
    fun `drops Effects that cite sentences the document doesn't have`() {
        val effects = ground(
            effect(sentences = listOf(6)),
            effect(sentences = emptyList()),
            effect(addresseeSentence = 0),
        )

        assertEquals(emptyList(), effects)
    }

    @Test
    fun `drops invalid Criteria and marks the Effect as not fully mapped`() {
        val valid = ModelCriterion("employment", CONTAINS, "EMPLOYEE")
        val invalid = listOf(
            ModelCriterion("sector", EQ, "PUBLIC"),
            ModelCriterion("employment", EQ, "EMPLOYEE"),
            ModelCriterion("employment", CONTAINS, "MANAGER"),
            ModelCriterion("retired", EQ, "yes"),
            ModelCriterion("company_size", GT, "about 10"),
        )

        for (criterion in invalid) {
            val effect = ground(effect(criteria = listOf(valid, criterion))).single()
            assertEquals(setOf(Criterion("employment", CONTAINS, "EMPLOYEE")), effect.criteria)
            assertEquals(false, effect.isFullyMapped)
        }
        assertEquals(emptyList(), ground(effect(criteria = invalid)))
    }

    @Test
    fun `keeps valid Criteria in canonical form`() {
        val effect = ground(
            effect(
                criteria = listOf(
                    ModelCriterion("education", EQ, "pupil"),
                    ModelCriterion("parent", EQ, "True"),
                    ModelCriterion("age", LTE, " 017"),
                ),
            ),
        ).single()

        assertEquals(
            setOf(
                Criterion("education", EQ, "PUPIL"),
                Criterion("parent", EQ, "true"),
                Criterion("age", LTE, "17"),
            ),
            effect.criteria,
        )
        assertEquals(true, effect.isFullyMapped)
    }

    @Test
    fun `writes equivalent Criteria the same way`() {
        val equivalent = mapOf(
            ModelCriterion("retired", NEQ, "true") to Criterion("retired", EQ, "false"),
            ModelCriterion("birth_year", LT, "1964") to Criterion("birth_year", LTE, "1963"),
            ModelCriterion("age", LT, "18") to Criterion("age", LTE, "17"),
            ModelCriterion("age", GT, "17") to Criterion("age", GTE, "18"),
            ModelCriterion("age", NEQ, "18") to Criterion("age", NEQ, "18"),
            ModelCriterion("education", NEQ, "PUPIL") to Criterion("education", NEQ, "PUPIL"),
        )

        for ((given, expected) in equivalent) {
            val effect = ground(effect(criteria = listOf(given))).single()
            assertEquals(setOf(expected), effect.criteria)
            assertEquals(true, effect.isFullyMapped)
        }
    }

    @Test
    fun `drops a limit no number can meet`() {
        val impossible = listOf(
            ModelCriterion("age", LT, "0"),
            ModelCriterion("age", GT, Int.MAX_VALUE.toString()),
        )

        assertEquals(emptyList(), ground(effect(criteria = impossible)))
    }

    @Test
    fun `marks a Criterion without the one it depends on as not fully mapped`() {
        val size = ModelCriterion("company_size", GTE, "50")
        val employer = ModelCriterion("employment", CONTAINS, "EMPLOYER")

        val effects = ground(
            effect(criteria = listOf(size)),
            effect(criteria = listOf(size, employer)),
        )

        assertEquals(listOf(false, true), effects.map { it.isFullyMapped })
    }

    @Test
    fun `merges Effects of several parts on the same group and section, and keeps the strongest`() {
        val merged = merge(
            effect(text = "Der Lohn steigt.", provision = "§ 1 MiLoG", impactLevel = LOW),
            effect(text = "Es gibt mehr Lohn.", provision = "§1 MiLoG", impactLevel = HIGH),
            effect(text = "Der Lohn steigt auf 15 Euro.", provision = "§ 1 MiLoG"),
        )

        assertEquals(listOf("Es gibt mehr Lohn."), merged.map { it.effect })
    }

    @Test
    fun `merges Effects without a section only if they read the same`() {
        val merged = merge(
            effect(text = "Der Lohn steigt."),
            effect(text = "Der Lohn steigt"),
            effect(text = "Der Urlaub wird länger."),
        )

        assertEquals(
            listOf("Der Lohn steigt.", "Der Urlaub wird länger."),
            merged.map { it.effect },
        )
    }

    @Test
    fun `keeps Effects apart that differ in group, section or mapping`() {
        val employer = listOf(ModelCriterion("employment", CONTAINS, "EMPLOYER"))

        val merged = merge(
            effect(provision = "§ 1 MiLoG"),
            effect(provision = "§ 2 MiLoG"),
            effect(provision = "§ 1 MiLoG", criteria = employer),
            effect(provision = "§ 1 MiLoG", fullyMapped = false),
        )

        assertEquals(4, merged.size)
    }

    @Test
    fun `keeps the numbers of a section apart`() {
        val merged = merge(
            effect(provision = "§§ 1, 4 TzBfG"),
            effect(provision = "§ 14 TzBfG"),
            effect(provision = "§ 14a GG"),
            effect(provision = "§ 14 AGG"),
        )

        assertEquals(4, merged.size)
    }

    @Test
    fun `treats a section without a letter or digit as none`() {
        val merged = merge(
            effect(text = "Der Lohn steigt.", provision = "-"),
            effect(text = "Der Urlaub wird länger.", provision = "§"),
        )

        assertEquals(listOf(null, null), merged.map { it.provision })
    }

    @Test
    fun `never merges Effects of one part`() {
        val summary = ground(effect(text = "Es ändert sich viel.", provision = "§ 1 MiLoG"))
        val lawText = ground(
            effect(text = "Der Bericht entfällt.", provision = "§ 1 MiLoG", impactLevel = LOW),
            effect(text = "Der Lohn steigt.", provision = "§ 1 MiLoG", impactLevel = HIGH),
        )

        assertEquals(
            listOf("Der Lohn steigt.", "Der Bericht entfällt."),
            mergeDuplicates(listOf(lawText)).map { it.effect },
        )
        assertEquals(
            listOf("Es ändert sich viel.", "Der Bericht entfällt."),
            mergeDuplicates(listOf(summary, lawText)).map { it.effect },
        )
    }

    /** Merges Effects that each come from a part of their own. */
    private fun merge(vararg effects: ModelEffect) = mergeDuplicates(effects.map { ground(it) })

    private fun ground(vararg effects: ModelEffect) =
        groundEffects(ModelEffects(effects.toList()), part)

    private fun effect(
        sentences: List<Int> = listOf(1),
        addresseeSentence: Int = 1,
        addressee: String = "Arbeitnehmer",
        criteria: List<ModelCriterion> =
            listOf(ModelCriterion("employment", CONTAINS, "EMPLOYEE")),
        fullyMapped: Boolean = true,
        provision: String? = null,
        text: String = "Der Lohn steigt.",
        impactLevel: ImpactLevel = HIGH,
    ) = ModelEffect(
        addresseeSentence = addresseeSentence,
        addressee = addressee,
        criteria = criteria,
        fullyMapped = fullyMapped,
        sentences = sentences,
        provision = provision,
        effect = text,
        impactLevel = impactLevel,
    )
}

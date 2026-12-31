package de.poligent.legislation.effect

import de.poligent.legislation.effect.ImpactLevel.HIGH
import de.poligent.legislation.effect.ImpactLevel.LOW
import de.poligent.legislation.effect.Operator.CONTAINS
import de.poligent.legislation.effect.Operator.EQ
import de.poligent.legislation.effect.Operator.GT
import de.poligent.legislation.effect.Operator.LT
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
                    ModelCriterion("age", LT, " 018"),
                ),
            ),
        ).single()

        assertEquals(
            setOf(
                Criterion("education", EQ, "PUPIL"),
                Criterion("parent", EQ, "true"),
                Criterion("age", LT, "18"),
            ),
            effect.criteria,
        )
        assertEquals(true, effect.isFullyMapped)
    }

    @Test
    fun `merges Effects on the same group and section, and keeps the strongest`() {
        val merged = mergeDuplicates(
            ground(
                effect(text = "Der Lohn steigt.", provision = "§ 1 MiLoG", impactLevel = LOW),
                effect(text = "Es gibt mehr Lohn.", provision = "§1 MiLoG", impactLevel = HIGH),
                effect(text = "Der Lohn steigt auf 15 Euro.", provision = "§ 1 MiLoG"),
            ),
        )

        assertEquals(listOf("Es gibt mehr Lohn."), merged.map { it.effect })
    }

    @Test
    fun `merges Effects without a section only if they read the same`() {
        val merged = mergeDuplicates(
            ground(
                effect(text = "Der Lohn steigt."),
                effect(text = "Der Lohn steigt"),
                effect(text = "Der Urlaub wird länger."),
            ),
        )

        assertEquals(
            listOf("Der Lohn steigt.", "Der Urlaub wird länger."),
            merged.map { it.effect },
        )
    }

    @Test
    fun `keeps Effects apart that differ in group, section or mapping`() {
        val employer = listOf(ModelCriterion("employment", CONTAINS, "EMPLOYER"))

        val merged = mergeDuplicates(
            ground(
                effect(provision = "§ 1 MiLoG"),
                effect(provision = "§ 2 MiLoG"),
                effect(provision = "§ 1 MiLoG", criteria = employer),
                effect(provision = "§ 1 MiLoG", fullyMapped = false),
            ),
        )

        assertEquals(4, merged.size)
    }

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

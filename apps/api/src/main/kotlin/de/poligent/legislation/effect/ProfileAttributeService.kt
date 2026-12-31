package de.poligent.legislation.effect

import org.springframework.stereotype.Service

/** Stops the app from starting if the table and the code list different Profile attributes. */
@Service
class ProfileAttributeService(repository: ProfileAttributeRepository) {
    init {
        checkAttributes(profileAttributes, repository.attributes())
    }
}

/** Fails if attribute names repeat, or if [stored] differs from [expected]. */
internal fun checkAttributes(expected: List<ProfileAttribute>, stored: List<ProfileAttribute>) {
    val repeated = expected.groupBy { it.name }.filterValues { it.size > 1 }.keys
    check(repeated.isEmpty()) { "Profile has more than one attribute named $repeated" }

    val inCode = expected.map { it.copy(values = emptyList()) }.toSet()
    val inTable = stored.toSet()
    check(inCode == inTable) {
        "Profile and the table profile_attributes differ. " +
            "Only in Profile: ${inCode - inTable}. Only in the table: ${inTable - inCode}"
    }
}

import groovy.json.JsonSlurper

/** The part of tools/allowed-licenses.json that applies to the backend's dependencies. */
data class AllowedLicenses(
    /** SPDX IDs. */
    val ids: Set<String>,
    /** SPDX IDs by license URL, for URLs that Licensee can't match to an ID itself. */
    val urls: Map<String, String>,
    val exceptions: List<LicenseException>,
)

data class LicenseException(
    val group: String,
    val artifact: String,
    val version: String,
    val reason: String,
)

fun parseAllowedLicenses(json: String): AllowedLicenses {
    @Suppress("UNCHECKED_CAST")
    val parts = JsonSlurper().parseText(json) as Map<String, Map<String, String>>
    val ids = parts.getValue("licenses").keys
    // A URL only counts while its license is allowed.
    val urls = parts.getValue("urls").filterValues { it in ids }
    // Gradle coordinates have colons, npm packages don't.
    val gradleExceptions = parts.getValue("exceptions").filterKeys { ":" in it }
    return AllowedLicenses(
        ids,
        urls,
        gradleExceptions.map { (coordinates, reason) ->
            val (group, artifact, version) = coordinates.split(":")
            LicenseException(group, artifact, version, reason)
        },
    )
}

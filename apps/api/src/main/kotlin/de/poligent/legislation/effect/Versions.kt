package de.poligent.legislation.effect

import java.security.MessageDigest
import java.util.HexFormat

private const val VERSION_LENGTH = 12

/** A short hash that changes with the [content]. */
internal fun versionOf(content: String): String {
    val hash = MessageDigest.getInstance("SHA-256").digest(content.toByteArray())
    return HexFormat.of().formatHex(hash).take(VERSION_LENGTH)
}

package io.github.dovahkiinyuzuko.wbms.core.storage

import io.github.dovahkiinyuzuko.wbms.core.model.CardinalDirection
import io.github.dovahkiinyuzuko.wbms.core.model.MiningOrigin
import io.github.dovahkiinyuzuko.wbms.core.model.RotationDirection

object OriginJsonCodec {

    fun encode(origins: List<MiningOrigin>): String = buildString {
        appendLine("[")
        origins.forEachIndexed { index, o ->
            appendLine("  {")
            appendLine("    \"id\": \"${escape(o.id)}\",")
            appendLine("    \"x\": ${o.x},")
            appendLine("    \"y\": ${o.y},")
            appendLine("    \"z\": ${o.z},")
            appendLine("    \"dimension\": \"${escape(o.dimension)}\",")
            appendLine("    \"spacing\": ${o.spacing},")
            appendLine("    \"initialDirection\": \"${o.initialDirection.name}\",")
            appendLine("    \"rotation\": \"${o.rotation.name}\",")
            appendLine("    \"visible\": ${o.visible}")
            append("  }")
            if (index < origins.lastIndex) append(",")
            appendLine()
        }
        append("]")
    }

    fun decode(json: String): List<MiningOrigin> {
        val results = mutableListOf<MiningOrigin>()
        val objectRegex = Regex("\\{([^{}]*)\\}", RegexOption.DOT_MATCHES_ALL)
        for (match in objectRegex.findAll(json)) {
            val body = match.groupValues[1]
            val id = extractString(body, "id") ?: continue
            val x = extractInt(body, "x") ?: continue
            val y = extractInt(body, "y") ?: continue
            val z = extractInt(body, "z") ?: continue
            val dimension = extractString(body, "dimension") ?: "minecraft:overworld"
            val spacing = (extractInt(body, "spacing") ?: 3).coerceAtLeast(1)
            val direction = extractString(body, "initialDirection")
                ?.let { runCatching { CardinalDirection.valueOf(it) }.getOrNull() }
                ?: CardinalDirection.NORTH
            val rotation = extractString(body, "rotation")
                ?.let { runCatching { RotationDirection.valueOf(it) }.getOrNull() }
                ?: RotationDirection.CLOCKWISE
            val visible = extractBoolean(body, "visible") ?: true

            results += MiningOrigin(
                id = id,
                x = x,
                y = y,
                z = z,
                dimension = dimension,
                spacing = spacing,
                initialDirection = direction,
                rotation = rotation,
                visible = visible
            )
        }
        return results
    }

    private fun escape(raw: String): String = raw
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")

    private fun unescape(raw: String): String = raw
        .replace("\\\"", "\"")
        .replace("\\\\", "\\")

    private fun extractString(body: String, key: String): String? {
        val regex = Regex("\"$key\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
        return regex.find(body)?.groupValues?.get(1)?.let(::unescape)
    }

    private fun extractInt(body: String, key: String): Int? {
        val regex = Regex("\"$key\"\\s*:\\s*(-?\\d+)")
        return regex.find(body)?.groupValues?.get(1)?.toIntOrNull()
    }

    private fun extractBoolean(body: String, key: String): Boolean? {
        val regex = Regex("\"$key\"\\s*:\\s*(true|false)")
        return regex.find(body)?.groupValues?.get(1)?.toBooleanStrictOrNull()
    }
}
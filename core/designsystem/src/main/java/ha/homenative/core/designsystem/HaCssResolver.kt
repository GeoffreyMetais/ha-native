package ha.homenative.core.designsystem

import ha.homenative.core.model.HaColor
import ha.homenative.core.model.ResolvedHaTheme
import kotlin.math.abs

class HaCssResolver {
    fun resolve(
        variables: Map<String, String>,
        fallback: Map<String, HaColor> = emptyMap(),
    ): ResolvedHaTheme {
        val colors =
            variables.mapNotNull { (key, _) ->
                val normalizedKey = key.removePrefix("--")
                val color = resolveColor("var(--$normalizedKey)", variables)
                if (color == null) null else normalizedKey to color
            }.toMap()
        val radius =
            variables["ha-card-border-radius"]
                ?: variables["--ha-card-border-radius"]
        return ResolvedHaTheme(
            colors = fallback + colors,
            cardBorderRadiusDp = radius?.let { resolveRadius(it, variables) },
        )
    }

    fun resolveColor(
        value: String,
        variables: Map<String, String> = emptyMap(),
    ): HaColor? {
        val resolved = resolveValue(value, variables, mutableSetOf()) ?: return null
        return parseColor(resolved)
    }

    fun resolveRadius(
        value: String,
        variables: Map<String, String> = emptyMap(),
    ): Float? {
        val resolved = resolveValue(value, variables, mutableSetOf()) ?: return null
        val match = RADIUS_REGEX.matchEntire(resolved.trim()) ?: return null
        return match.groupValues[1].toFloatOrNull()?.takeIf { it >= 0f }
    }

    private fun resolveValue(
        value: String,
        variables: Map<String, String>,
        visiting: MutableSet<String>,
    ): String? {
        val trimmed = value.trim()
        val match = VAR_REGEX.matchEntire(trimmed) ?: return trimmed
        val name = match.groupValues[1]
        if (!visiting.add(name)) return null
        try {
            val variable = variables[name] ?: variables[name.removePrefix("--")]
            val fallback = match.groupValues.getOrNull(2)?.trim()?.takeIf { it.isNotEmpty() }
            return when {
                variable != null -> resolveValue(variable, variables, visiting)
                fallback != null -> resolveValue(fallback, variables, visiting)
                else -> null
            }
        } finally {
            visiting.remove(name)
        }
    }

    private fun parseColor(value: String): HaColor? {
        val trimmed = value.trim()
        if (trimmed.startsWith("#")) return parseHex(trimmed)
        val rgb = RGB_REGEX.matchEntire(trimmed)
        if (rgb != null) return parseRgb(rgb.groupValues[1])
        val hsl = HSL_REGEX.matchEntire(trimmed)
        if (hsl != null) return parseHsl(hsl.groupValues[1])
        return null
    }

    private fun parseHex(value: String): HaColor? {
        val hex = value.removePrefix("#")
        if (!HEX_REGEX.matches(hex)) return null
        return try {
            when (hex.length) {
                3 -> {
                    val red = hex[0].digitToInt(16) * 17
                    val green = hex[1].digitToInt(16) * 17
                    val blue = hex[2].digitToInt(16) * 17
                    HaColor(1f, red / 255f, green / 255f, blue / 255f)
                }
                6 -> {
                    val color = hex.toLong(16)
                    HaColor(
                        1f,
                        ((color shr 16) and 0xff) / 255f,
                        ((color shr 8) and 0xff) / 255f,
                        (color and 0xff) / 255f,
                    )
                }
                8 -> {
                    val color = hex.toLong(16)
                    HaColor(
                        ((color shr 24) and 0xff) / 255f,
                        ((color shr 16) and 0xff) / 255f,
                        ((color shr 8) and 0xff) / 255f,
                        (color and 0xff) / 255f,
                    )
                }
                else -> null
            }
        } catch (error: NumberFormatException) {
            null
        }
    }

    private fun parseRgb(contents: String): HaColor? {
        val components = contents.split(',').map { it.trim() }
        if (components.size !in 3..4) return null
        val red = parseRgbChannel(components[0]) ?: return null
        val green = parseRgbChannel(components[1]) ?: return null
        val blue = parseRgbChannel(components[2]) ?: return null
        val alpha = if (components.size == 4) parseAlpha(components[3]) ?: return null else 1f
        return HaColor(alpha, red, green, blue)
    }

    private fun parseHsl(contents: String): HaColor? {
        val components = contents.split(',').map { it.trim() }
        if (components.size !in 3..4) return null
        val hue = components[0].toFloatOrNull() ?: return null
        val saturation = parsePercentage(components[1]) ?: return null
        val lightness = parsePercentage(components[2]) ?: return null
        val alpha = if (components.size == 4) parseAlpha(components[3]) ?: return null else 1f
        val normalizedHue = ((hue % 360f) + 360f) % 360f
        val chroma = (1f - abs(2f * lightness - 1f)) * saturation
        val segment = normalizedHue / 60f
        val x = chroma * (1f - abs(segment % 2f - 1f))
        val (red, green, blue) =
            when (segment.toInt()) {
                0 -> Triple(chroma, x, 0f)
                1 -> Triple(x, chroma, 0f)
                2 -> Triple(0f, chroma, x)
                3 -> Triple(0f, x, chroma)
                4 -> Triple(x, 0f, chroma)
                else -> Triple(chroma, 0f, x)
            }
        val offset = lightness - chroma / 2f
        return HaColor(
            alpha,
            (red + offset).coerceIn(0f, 1f),
            (green + offset).coerceIn(0f, 1f),
            (blue + offset).coerceIn(0f, 1f),
        )
    }

    private fun parseRgbChannel(value: String): Float? {
        val percentage = value.endsWith("%")
        val number = value.removeSuffix("%").toFloatOrNull() ?: return null
        return (if (percentage) number / 100f else number / 255f).coerceIn(0f, 1f)
    }

    private fun parsePercentage(value: String): Float? {
        val number = value.removeSuffix("%").toFloatOrNull() ?: return null
        return (if (value.endsWith("%") || number > 1f) number / 100f else number)
            .coerceIn(0f, 1f)
    }

    private fun parseAlpha(value: String): Float? {
        val number = value.removeSuffix("%").toFloatOrNull() ?: return null
        return (if (value.endsWith("%")) number / 100f else number).coerceIn(0f, 1f)
    }

    private companion object {
        val VAR_REGEX = Regex("^var\\(\\s*(--[a-zA-Z0-9_-]+)\\s*(?:,\\s*(.+))?\\)$")
        val RGB_REGEX = Regex("^rgba?\\(\\s*(.*?)\\s*\\)$", RegexOption.IGNORE_CASE)
        val HSL_REGEX = Regex("^hsla?\\(\\s*(.*?)\\s*\\)$", RegexOption.IGNORE_CASE)
        val RADIUS_REGEX = Regex("^(\\d+(?:\\.\\d+)?)(?:px|dp)?$", RegexOption.IGNORE_CASE)
        val HEX_REGEX = Regex("^(?:[0-9a-fA-F]{3}|[0-9a-fA-F]{6}|[0-9a-fA-F]{8})$")
    }
}

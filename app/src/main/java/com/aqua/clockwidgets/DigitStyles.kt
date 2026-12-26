package com.aqua.clockwidgets

import kotlin.math.min

enum class DigitStyle(val initialHeight: Int, val opacity: Int = 100) {
    ORIGINAL(100),
    LINK(102),
    TOWER(230, 89),
    ECHO(105),
    MIST(165, 68),
    PRINT(96),
}

val Config.hasLettering get() = digitStyle != DigitStyle.ORIGINAL && !Catalog[face].analog

/** A switch changes only numeral attributes. Keep surface, photo, palette and time options. */
fun Config.withDigits(style: DigitStyle) = copy(
    digitStyle = style,
    digitHeight = style.initialHeight,
    digitOpacity = style.opacity,
)

data class DigitFit(val size: Float, val compression: Float, val spacing: Float)

/** Width is reserved for the entire native pattern, including optional seconds.
 * Cap the horizontal compression on very tall hosts to keep numerals legible. */
fun Config.fitDigits(width: Int, height: Int, units: Float): DigitFit {
    val x = (100f / digitHeight).coerceIn(.28f, 1.25f)
    val trackingEm = tracking / 100f + if (digitStyle == DigitStyle.LINK) -.06f else 0f
    val safeWidth = if (digitStyle == DigitStyle.PRINT) .69f else .635f
    val factor = if (scale <= 100) .87f * scale / 100f else .87f + .13f * (scale - 100) / 40f
    val size = min(height * .81f, width / (units * x * (safeWidth + trackingEm.coerceAtLeast(-.04f))))
    return DigitFit((size * factor).coerceAtLeast(1f), x, trackingEm)
}

object NumeralFaces {
    val all = listOf(
        Face("splice", R.string.face_splice, Collection.NUMERALS, false, 0xff080a10, 0xff2086ff, 0xff2bcaff),
        Face("summit", R.string.face_summit, Collection.NUMERALS, false, 0xff19394a, 0xffedffff, 0xffe4f9ff),
        Face("trace", R.string.face_trace, Collection.NUMERALS, false, 0xff1f1939, 0xffffa5eb, 0xffffccf6),
        Face("vapour", R.string.face_vapour, Collection.NUMERALS, false, 0xff192449, 0xfffaf6ff, 0xffefe9ff),
    )
    fun defaults(base: Config): Config {
        val style = when (base.face) {
            "splice" -> DigitStyle.LINK
            "summit" -> DigitStyle.TOWER
            "trace" -> DigitStyle.ECHO
            "vapour" -> DigitStyle.MIST
            else -> return base
        }
        return base.withDigits(style).copy(
            surface = if (style == DigitStyle.LINK) SurfaceMode.SOLID else SurfaceMode.CLEAR,
            scale = 139, padding = 3, period = false, date = style != DigitStyle.LINK,
            weekday = style != DigitStyle.LINK, leadingZero = style != DigitStyle.TOWER && style != DigitStyle.MIST,
        )
    }
}

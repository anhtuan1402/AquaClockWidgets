package com.aqua.clockwidgets

/**
 * Shared editor/launcher rules. These are effective capabilities, not a migration:
 * a saved preference can become available again on a larger widget or newer OS.
 */
data class ClockCapabilities(
    val dynamicActive: Boolean,
    val zoneAvailable: Boolean,
    val alignmentAvailable: Boolean,
    val dateAvailable: Boolean,
    val batteryAvailable: Boolean,
    val periodAvailable: Boolean,
    val secondsAvailable: Boolean,
    val wordLabelsAvailable: Boolean,
) {
    companion object {
        fun forConfig(c: Config, box: Box, api: Int): ClockCapabilities {
            val face = Catalog[c.face]
            val m = measure(box, c)
            val date = m.details
            val battery = m.details && m.height >= 72
            val period = !face.analog && c.format != Format.H24 && m.width >= 100
            val line = minOf(26, m.height / 6)
            val bodyWithSeconds = m.height -
                (if (date && (c.date || c.weekday)) line else 0) -
                (if (battery && c.battery) line else 0)
            return ClockCapabilities(
                dynamicActive = api >= 31 && c.dynamic,
                zoneAvailable = face.supportsZone(api),
                alignmentAvailable = api >= 31 && !face.analog && !face.split,
                dateAvailable = date,
                batteryAvailable = battery,
                periodAvailable = period,
                secondsAvailable = face.seconds && m.width >= 146 && bodyWithSeconds >= 36,
                wordLabelsAvailable = c.face == "words" && m.width >= 120 && m.height >= 52,
            )
        }
    }
}

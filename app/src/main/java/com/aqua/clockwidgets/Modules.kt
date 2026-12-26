package com.aqua.clockwidgets

import kotlinx.serialization.Serializable

enum class Module { TIME, DATE, LUNAR, WEATHER, HOURLY, DAILY, BATTERY, AIR, SUN, MOON, NOTE, CITY, MONTH, WEEK, HOLIDAY, DETAILS, WIND, UV, RAIN, HUMIDITY, RANGE, EVENTS }

@Serializable
data class Panel(
    val parts: List<Module> = emptyList(),
    val city: String = "",
    val hours: Int = 6,
    val days: Int = 5,
    val icon: Int = 0,
    val note: String = "",
    val monday: Boolean = true,
    val showLunar: Boolean = true,
    val imperial: Boolean = false,
    val rain: Boolean = true,
    val range: Boolean = true,
    val labels: Boolean = true,
    val spacing: Int = 4,
    val weights: Map<Module,Int> = emptyMap(),
    val colors: Map<Module,Int> = emptyMap(),
    val monthOffset: Int = 0,
) {
    fun validate() {
        require(parts.size <= 8 && parts.distinct() == parts)
        require(city.matches(Regex("[a-zA-Z0-9_-]{0,48}")))
        require(hours in 2..12 && days in 2..14 && icon in 0..3)
        require(weights.values.all { it in 60..140 } && colors.values.all { (it ushr 24)==255 })
        require(note.length <= 80 && note.none(Char::isISOControl))
        require(spacing in 0..16 && monthOffset in -120..120)
    }
    val usesWeather get() = parts.any { it in weatherParts }
    companion object {
        val weatherParts = setOf(Module.WEATHER, Module.HOURLY, Module.DAILY, Module.AIR, Module.SUN,
            Module.CITY, Module.WIND, Module.UV, Module.RAIN, Module.HUMIDITY, Module.RANGE, Module.DETAILS)
    }
}

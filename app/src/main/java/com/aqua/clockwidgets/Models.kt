package com.aqua.clockwidgets

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    BLACK,
}

enum class Format {
    SYSTEM,
    H12,
    H24,
}

enum class SurfaceMode {
    SOLID,
    CLEAR,
    GRADIENT,
    PHOTO,
}

enum class Font {
    SANS,
    SERIF,
    MONO,
}

enum class Hand {
    NEEDLE,
    SWORD,
    BATON,
}

enum class Alignment {
    START,
    CENTER,
    END,
}

enum class Tap {
    EDIT,
    APP,
    ALARMS,
    CALENDAR,
    REFRESH,
    NONE,
}

enum class Collection {
    MODERN,
    INSTRUMENT,
    CLASSIC,
    ELECTRONIC,
    GRAPHIC,
    PRISM,
    SOFT,
    KINETIC,
    CIRCUIT,
    ATMOSPHERE,
    PETAL,
    JOURNAL,
    LIQUID,
    ROUND,
    NUMERALS,
    SKY,
    DATES,
    SMART,
}

@OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
@Serializable
data class Config(
    val face: String,
    val bg: Int = 0xff132e36.toInt(),
    val end: Int = 0xff12635e.toInt(),
    val ink: Int = 0xfff7fff9.toInt(),
    val accent: Int = 0xff77efd1.toInt(),
    val surface: SurfaceMode = SurfaceMode.SOLID,
    val photo: String? = null,
    val dynamic: Boolean = false,
    val radius: Int = 24,
    val border: Int = 0,
    val padding: Int = 6,
    val shadow: Boolean = false,
    val align: Alignment = Alignment.CENTER,
    val font: Font = Font.SANS,
    val bold: Boolean = false,
    val scale: Int = 100,
    val tracking: Int = 0,
    val hand: Hand = Hand.BATON,
    val thickness: Int = 100,
    val hours: Boolean = true,
    val minutes: Boolean = true,
    val date: Boolean = true,
    val weekday: Boolean = true,
    val period: Boolean = true,
    val battery: Boolean = false,
    val seconds: Boolean = false,
    val format: Format = Format.SYSTEM,
    val zone: String = "",
    val tap: Tap = Tap.EDIT,
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val glassDepth: Int = 72,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val leadingZero: Boolean = true,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val digitOpacity: Int = 100,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val digitHeight: Int = 100,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val digitStyle: DigitStyle = DigitStyle.ORIGINAL,
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val panel: Panel = Panel(),
)

@Serializable
data class Settings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val dynamic: Boolean = false,
    val language: String = "",
    val format: Format = Format.SYSTEM,
    val zone: String = "",
)

@Serializable
data class Preset(
    val name: String,
    val config: Config,
    val id: String = UUID.randomUUID().toString(),
)

@Serializable data class Pending(val config: Config, val created: Long)

@Serializable
data class Library(
    val version: Int = 2,
    val settings: Settings = Settings(),
    val favorites: Set<String> = emptySet(),
    val presets: List<Preset> = emptyList(),
    val installed: Map<Int, Config> = emptyMap(),
    val pending: Map<String, Pending> = emptyMap(),
    val recovered: Boolean = false,
    val publishedBuild: Long = 0L,
) {
    fun put(id: Int, config: Config): Library {
        require(id > 0)
        return copy(installed = mapOf(id to config) + (installed - id))
    }

    fun delete(ids: Set<Int>) = copy(installed = installed - ids)

    fun remap(old: IntArray, new: IntArray): Library {
        require(old.size == new.size && old.all { it > 0 } && new.all { it > 0 })
        require(old.toSet().size == old.size && new.toSet().size == new.size)
        return copy(
            installed =
                (installed - old.toSet()) +
                    old.indices
                        .mapNotNull { i ->
                            installed[old[i]]?.let { new[i] to it }
                        }
                        .toMap()
        )
    }
}

data class Face(
    val id: String,
    val name: Int,
    val group: Collection,
    val analog: Boolean,
    val background: Long,
    val foreground: Long,
    val highlight: Long,
    val font: Font = Font.SANS,
    val bold: Boolean = false,
    val hand: Hand = Hand.BATON,
    val split: Boolean = false,
    val special: Boolean = false,
) {
    val seconds
        get() = panelSpec == null && !analog && !split && !special && id != "folio"

    fun defaults(s: Settings = Settings()) =
        Config(
            face = id,
            bg = background.toInt(),
            ink = foreground.toInt(),
            accent = highlight.toInt(),
            font = font,
            bold = bold,
            hand = hand,
            radius = if (group in StudioFaces.groups) 32 else 24,
            padding = if (group in StudioFaces.groups) 8 else 6,
            surface = if (id in StudioFaces.gradients) SurfaceMode.GRADIENT else SurfaceMode.SOLID,
            end = StudioFaces.gradients[id]?.toInt() ?: 0xff12635e.toInt(),
            format = s.format,
            zone = s.zone,
        ).let { when { isDrop -> DigitalDrop.defaults(it); group == Collection.NUMERALS -> NumeralFaces.defaults(it); else -> PanelCatalog.defaults(it) } }

    fun supportsZone(api: Int) = !analog || api >= 31

    fun supports(w: Int, h: Int) =
        when {
            panelSpec != null -> {
                val sections = panelSpec!!.parts
                when {
                    Module.MONTH in sections -> w>=144 && h>=if(sections.size>1) 212 else 144
                    sections.size>3 -> w>=200 && h>=144
                    sections.any { it in listOf(Module.DAILY,Module.HOURLY,Module.RANGE,Module.WEEK,Module.RAIN) } -> w>=140 && h>=68
                    sections.size>1 -> w>=112 && h>=68
                    else -> w>=60 && h>=48
                }
            }
            id == "words" -> w >= 144 && h >= 68
            id in setOf("bits", "pulse", "flap", "column") -> minOf(w, h) >= 80
            analog -> minOf(w, h) >= 60
            else -> w >= 60 && h >= 40
        }
}

object Catalog {
    val all =
        listOf(
            Face(
                "tidal",
                R.string.tidal,
                Collection.MODERN,
                false,
                0xff103938,
                0xffe8fff4,
                0xff83f9d3,
            ),
            Face(
                "capsule",
                R.string.capsule,
                Collection.MODERN,
                false,
                0xff201d34,
                0xfffff1d9,
                0xffffa988,
                bold = true,
                split = true,
            ),
            Face(
                "poster",
                R.string.poster,
                Collection.MODERN,
                false,
                0xfff4ceb9,
                0xff392720,
                0xff973d27,
                bold = true,
                split = true,
            ),
            Face(
                "drift",
                R.string.drift,
                Collection.MODERN,
                false,
                0xff191c20,
                0xfff5f6f6,
                0xffff7656,
                split = true,
                special = true,
            ),
            Face(
                "column",
                R.string.column,
                Collection.MODERN,
                false,
                0xffe2ecff,
                0xff182545,
                0xff345bb8,
                Font.SERIF,
                split = true,
            ),
            Face(
                "lagoon",
                R.string.lagoon,
                Collection.MODERN,
                false,
                0xff003859,
                0xffcffaf0,
                0xff89dfff,
                bold = true,
                split = true,
            ),
            Face(
                "mosaic",
                R.string.mosaic,
                Collection.MODERN,
                false,
                0xfff6e6bb,
                0xff172a22,
                0xff35704e,
                bold = true,
                split = true,
            ),
            Face(
                "folio",
                R.string.folio,
                Collection.MODERN,
                false,
                0xfff9f3e5,
                0xff3b3025,
                0xffa74923,
                Font.SERIF,
            ),
            Face(
                "meridian",
                R.string.meridian,
                Collection.INSTRUMENT,
                true,
                0xff17212e,
                0xffe9f3ff,
                0xffffaf68,
                hand = Hand.SWORD,
            ),
            Face(
                "rail",
                R.string.rail,
                Collection.INSTRUMENT,
                true,
                0xffede8d9,
                0xff272422,
                0xffb73c26,
                hand = Hand.BATON,
            ),
            Face(
                "bridge",
                R.string.bridge,
                Collection.INSTRUMENT,
                true,
                0xff141d20,
                0xffe5c595,
                0xfff9f7dc,
                hand = Hand.NEEDLE,
            ),
            Face(
                "register",
                R.string.register,
                Collection.INSTRUMENT,
                true,
                0xff23212c,
                0xffeedcec,
                0xfff6c063,
                hand = Hand.BATON,
            ),
            Face(
                "compass",
                R.string.compass,
                Collection.INSTRUMENT,
                true,
                0xff212932,
                0xfff8f0d3,
                0xffffa353,
                hand = Hand.SWORD,
            ),
            Face(
                "reef",
                R.string.reef,
                Collection.INSTRUMENT,
                true,
                0xff08283a,
                0xffc7faff,
                0xff78f3cd,
                hand = Hand.SWORD,
            ),
            Face(
                "rally",
                R.string.rally,
                Collection.INSTRUMENT,
                true,
                0xff2d171b,
                0xfffff0da,
                0xffff7158,
                hand = Hand.NEEDLE,
            ),
            Face(
                "sector",
                R.string.sector,
                Collection.INSTRUMENT,
                true,
                0xffddd9cb,
                0xff242f38,
                0xffbb491e,
                hand = Hand.BATON,
            ),
            Face(
                "studio",
                R.string.studio,
                Collection.CLASSIC,
                true,
                0xfffff1db,
                0xff202b38,
                0xffd54028,
                hand = Hand.BATON,
            ),
            Face(
                "heirloom",
                R.string.heirloom,
                Collection.CLASSIC,
                true,
                0xff442d27,
                0xfffde2b7,
                0xfffcd276,
                hand = Hand.NEEDLE,
            ),
            Face(
                "quiet",
                R.string.quiet,
                Collection.CLASSIC,
                true,
                0xffebe7ea,
                0xff322a3d,
                0xff994567,
                hand = Hand.NEEDLE,
            ),
            Face(
                "isles",
                R.string.isles,
                Collection.CLASSIC,
                true,
                0xff241b3f,
                0xfff5eafa,
                0xffc9acff,
                hand = Hand.BATON,
            ),
            Face(
                "orbit",
                R.string.orbit,
                Collection.CLASSIC,
                true,
                0xff12182c,
                0xffeaefff,
                0xff77cdf7,
                hand = Hand.NEEDLE,
            ),
            Face(
                "fan",
                R.string.fan,
                Collection.CLASSIC,
                true,
                0xffffe3d3,
                0xff512735,
                0xffac3f2f,
                hand = Hand.SWORD,
            ),
            Face(
                "square",
                R.string.square,
                Collection.CLASSIC,
                true,
                0xff133a38,
                0xffe5fed5,
                0xffa0e07f,
                hand = Hand.BATON,
            ),
            Face(
                "aperture",
                R.string.aperture,
                Collection.CLASSIC,
                true,
                0xff182328,
                0xffece5ce,
                0xfff2bc82,
                hand = Hand.SWORD,
            ),
            Face(
                "lcd",
                R.string.lcd,
                Collection.ELECTRONIC,
                false,
                0xffc8d3a3,
                0xff21321e,
                0xff365635,
                split = true,
                special = true,
            ),
            Face(
                "console",
                R.string.console,
                Collection.ELECTRONIC,
                false,
                0xff282a22,
                0xffedefce,
                0xfff6cf5f,
                Font.MONO,
                bold = true,
                split = true,
            ),
            Face(
                "flap",
                R.string.flap,
                Collection.ELECTRONIC,
                false,
                0xff1a1920,
                0xfff5f4ed,
                0xfffcb083,
                bold = true,
                split = true,
            ),
            Face(
                "filament",
                R.string.filament,
                Collection.ELECTRONIC,
                false,
                0xff281712,
                0xffffab58,
                0xffffc280,
                split = true,
                special = true,
            ),
            Face(
                "halo",
                R.string.halo,
                Collection.ELECTRONIC,
                false,
                0xff200d31,
                0xfffba7ff,
                0xff81f7ff,
                split = true,
                special = true,
            ),
            Face(
                "segments",
                R.string.segments,
                Collection.ELECTRONIC,
                false,
                0xff111419,
                0xffff6555,
                0xffffd789,
                special = true,
            ),
            Face(
                "arcade",
                R.string.arcade,
                Collection.ELECTRONIC,
                false,
                0xff142c38,
                0xffa3f698,
                0xfffff5af,
                split = true,
                special = true,
            ),
            Face(
                "bits",
                R.string.bits,
                Collection.ELECTRONIC,
                false,
                0xff101c24,
                0xff89f4bf,
                0xffa0eaff,
                split = true,
                special = true,
            ),
            Face(
                "glass",
                R.string.glass,
                Collection.GRAPHIC,
                false,
                0xff254358,
                0xfff4feff,
                0xff9ee4ff,
                Font.SERIF,
            ),
            Face(
                "ribbon",
                R.string.ribbon,
                Collection.GRAPHIC,
                false,
                0xff321947,
                0xfffce5ff,
                0xffffabce,
                bold = true,
                split = true,
            ),
            Face(
                "spine",
                R.string.spine,
                Collection.GRAPHIC,
                false,
                0xfff2eedf,
                0xff172c42,
                0xff9c4427,
                Font.SERIF,
                bold = true,
                split = true,
            ),
            Face(
                "inverse",
                R.string.inverse,
                Collection.GRAPHIC,
                false,
                0xff181818,
                0xffffffff,
                0xffe1ddd3,
                bold = true,
                split = true,
            ),
            Face(
                "words",
                R.string.words,
                Collection.GRAPHIC,
                false,
                0xfff7d779,
                0xff2f2714,
                0xff765210,
                split = true,
                special = true,
            ),
            Face(
                "facet",
                R.string.facet,
                Collection.GRAPHIC,
                false,
                0xff142b3c,
                0xfff5eee6,
                0xfff59d6a,
                bold = true,
                split = true,
            ),
            Face(
                "steps",
                R.string.steps,
                Collection.GRAPHIC,
                false,
                0xffe0f4e5,
                0xff173733,
                0xff006957,
                Font.MONO,
                split = true,
            ),
            Face(
                "pulse",
                R.string.pulse,
                Collection.GRAPHIC,
                false,
                0xff131930,
                0xffe7eeff,
                0xff96baff,
                split = true,
                special = true,
            ),
        ) + StudioFaces.all + DigitalDrop.all + NumeralFaces.all + PanelCatalog.faces
    val byId = all.associateBy { it.id }

    operator fun get(id: String) = byId.getValue(id)
}

object ClockTime {
    val zones: Set<String> = ZoneId.getAvailableZoneIds() + "UTC"

    fun valid(zone: String) = zone.isEmpty() || zone in zones

    fun at(now: Instant, zone: String) =
        now.atZone(if (zone.isEmpty()) ZoneId.systemDefault() else ZoneId.of(zone))

    fun pattern(format: Format, system24: Boolean, seconds: Boolean, period: Boolean): String {
        val full = format == Format.H24 || (format == Format.SYSTEM && system24)
        return (if (full) "HH:mm" else "hh:mm") +
            (if (seconds) ":ss" else "") +
            (if (!full && period) " a" else "")
    }

    fun label(now: Instant, c: Config, system24: Boolean, locale: Locale): String =
        at(now, c.zone)
            .format(
                DateTimeFormatter.ofPattern(
                    pattern(c.format, system24, c.seconds, c.period),
                    locale,
                )
            )
}

data class Box(val w: Int, val h: Int)

val commonSizes = listOf(1 to 1, 2 to 1, 2 to 2, 3 to 2, 4 to 1, 4 to 2, 4 to 4, 3 to 1, 4 to 3, 5 to 2, 5 to 3)

fun sizeFor(cells: Pair<Int, Int>) = Box(cells.first * 76 - 8, cells.second * 76 - 8)

data class Measure(
    val box: Box,
    val pad: Int,
    val width: Int,
    val height: Int,
    val details: Boolean,
    val side: Boolean,
)

fun measure(size: Box, c: Config): Measure {
    val w = size.w.coerceIn(24, 1200)
    val h = size.h.coerceIn(24, 1200)
    val pad = c.padding.coerceIn(0, minOf(w, h) / 5)
    val innerW = w - 2 * pad
    val innerH = h - 2 * pad
    return Measure(
        Box(w, h),
        pad,
        innerW,
        innerH,
        innerW >= 104 && innerH >= 52,
        innerW >= innerH * 1.62,
    )
}

object Codec {
    const val MAX_BYTES = 1_048_576
    val json = Json { encodeDefaults = true }
    private val token = Regex("[a-zA-Z0-9_-]{1,64}")

    fun validate(c: Config): Config {
        c.panel.validate()
        require(c.face in Catalog.byId && ClockTime.valid(c.zone))
        require(c.digitHeight in 80..350 && c.digitOpacity in 20..100)
        require(c.glassDepth in 0..100)
        require(c.padding in 0..32 && c.radius in 0..80 && c.border in 0..8)
        require(c.tracking in -4..20 && c.scale in 60..140 && c.thickness in 50..200)
        require(c.photo == null || token.matches(c.photo))
        require(c.surface != SurfaceMode.PHOTO || c.photo != null)
        require(listOf(c.ink, c.bg, c.accent, c.end).all { (it ushr 24) == 255 })
        return c
    }

    fun validate(data: Library): Library {
        require(
            data.version == 2 &&
                data.presets.size <= 512 &&
                data.installed.size <= 256 &&
                data.pending.size <= 32
        )
        require(
            data.settings.language in listOf("", "en", "vi") && ClockTime.valid(data.settings.zone)
        )
        require(data.favorites.all { it in Catalog.byId })
        require(data.presets.map { it.id }.distinct().size == data.presets.size)
        data.presets.forEach {
            require(
                token.matches(it.id) &&
                    it.name.isNotBlank() &&
                    it.name.length <= 80 &&
                    it.name.none(Char::isISOControl)
            )
            validate(it.config)
        }
        data.installed.forEach { (id, c) ->
            require(id > 0)
            validate(c)
        }
        data.pending.forEach { (key, p) ->
            require(token.matches(key))
            validate(p.config)
        }
        return data
    }

    // Reject pathological nesting before handing imported content to the JSON parser.
    private fun checkDepth(raw: String) {
        var depth = 0
        var quoted = false
        var escape = false
        for (ch in raw) {
            when {
                escape -> escape = false
                quoted && ch == '\\' -> escape = true
                ch == '"' -> quoted = !quoted
                !quoted && (ch == '{' || ch == '[') -> require(++depth <= 12)
                !quoted && (ch == '}' || ch == ']') -> require(--depth >= 0)
            }
        }
        require(!quoted && depth == 0)
    }

    fun decode(raw: String): Library {
        require(raw.toByteArray().size <= MAX_BYTES)
        checkDepth(raw)
        val obj = json.parseToJsonElement(raw).jsonObject
        require(!obj.getValue("version").jsonPrimitive.isString)
        val migrated =
            when (obj.getValue("version").jsonPrimitive.int) {
                1 ->
                    JsonObject(
                        (obj - "saved") +
                            mapOf(
                                "version" to JsonPrimitive(2),
                                "presets" to obj.getValue("saved"),
                            )
                    )
                2 -> obj
                else -> error("Unsupported schema")
            }
        return validate(json.decodeFromJsonElement<Library>(migrated))
    }

    fun encode(data: Library) =
        json.encodeToString(validate(data)).also { require(it.toByteArray().size <= MAX_BYTES) }
}

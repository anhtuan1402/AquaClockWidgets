package com.aqua.clockwidgets

import android.app.PendingIntent
import androidx.core.net.toUri
import android.content.Context
import android.graphics.*
import android.graphics.drawable.Icon
import android.os.BatteryManager
import android.os.Build
import android.text.format.DateFormat
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.ScaleXSpan
import android.util.TypedValue
import android.view.Gravity
import android.widget.RemoteViews
import java.util.Date
import kotlin.math.*

private fun Config.layout() =
    when (font) {
        Font.SANS -> if (bold) R.layout.time_sans_bold else R.layout.time_sans
        Font.MONO -> if (bold) R.layout.time_mono_bold else R.layout.time_mono
        Font.SERIF -> if (bold) R.layout.time_serif_bold else R.layout.time_serif
    }

fun Context.resolve(c: Config): Config {
    val zoned = if (Catalog[c.face].supportsZone(Build.VERSION.SDK_INT)) c else c.copy(zone = "")
    return if (Build.VERSION.SDK_INT >= 31 && zoned.dynamic)
        zoned.copy(
            bg = getColor(android.R.color.system_neutral1_900),
            ink = getColor(android.R.color.system_neutral1_50),
            accent = getColor(android.R.color.system_accent1_200),
            end = getColor(android.R.color.system_accent2_700),
        )
    else zoned.copy(dynamic = false)
}

class Renderer(
    private val context: Context,
    config: Config,
    box: Box,
    private val variants: Int = 1,
    private val desk: Boolean = false,
    private val widgetId:Int=0,
) {
    private val c = context.resolve(config)
    private val face = Catalog[c.face]
    private val m = measure(box, c)
    private val caps = ClockCapabilities.forConfig(c, box, Build.VERSION.SDK_INT)
    private val dp = context.resources.displayMetrics.density
    private val pkg = context.packageName
    private val root = RemoteViews(pkg, R.layout.widget)
    private val w = m.width
    private val h = m.height

    private fun px(n: Int) = (dp * n).roundToInt()

    private val locale =
        androidx.core.content.ContextCompat.getContextForLanguage(context)
            .resources
            .configuration
            .locales[0]
    // A different process inflates widgets in a restricted context. Resource fonts
    // are confined to the optional foreground desk clock.
    private val displayLayout =
        if (!desk)
            when (c.face) {
                "filament" -> R.layout.time_thin
                "halo" -> R.layout.time_glow
                "drift",
                "arcade",
                "segments",
                "bits" -> R.layout.time_mono_bold
                "lcd" -> R.layout.time_mono
                "words" -> R.layout.time_serif_bold
                else -> c.layout()
            }
        else
            when (c.face) {
                "drift" -> R.layout.time_drift
                "lcd" -> R.layout.time_lcd
                "arcade" -> R.layout.time_arcade
                "filament" -> R.layout.time_filament
                "segments" -> R.layout.time_segments
                "halo" -> R.layout.time_halo
                "bits" -> R.layout.time_bits
                "pulse" -> R.layout.time_pulse
                "words" ->
                    if (locale.language == "vi") R.layout.time_words_vi else R.layout.time_words
                else -> c.layout()
            }
    private val datePattern =
        DateFormat.getBestDateTimePattern(
            locale,
            when {
                c.date && c.weekday -> "EEEMMMd"
                c.date -> "MMMd"
                else -> "EEE"
            },
        )
    private val date = (c.date || c.weekday) && caps.dateAvailable
    private val battery = c.battery && caps.batteryAvailable
    private val metrics = context.resources.displayMetrics
    // Reserve half the display budget for density changes and other host overhead.
    private val pixels =
        min(480000, (metrics.widthPixels * metrics.heightPixels * .50 / variants).toInt())

    fun render(tap: PendingIntent? = null): RemoteViews {
        val scale = min(dp, sqrt(pixels * (if (face.analog) .32f else 1f) / (m.box.w * m.box.h)))
        val base = Artwork.background(
                context,
                c,
                max(1, (m.box.w * scale).roundToInt()),
                max(1, (m.box.h * scale).roundToInt()),
                scale,
            )
        val cells = if (face.analog) emptyList() else arrange(c,w,h)
        if (cells.isEmpty()) root.setImageViewBitmap(R.id.art,base)
        else {
            val artwork=PanelArt(context,c,locale)
            root.setImageViewBitmap(R.id.art,artwork.layer(base,scale,m,cells))
            root.setContentDescription(R.id.layers,artwork.description)
        }
        root.removeAllViews(R.id.layers)
        root.setViewPadding(R.id.layers, px(m.pad), px(m.pad), px(m.pad), px(m.pad))
        if (cells.isNotEmpty()) {
            cells.firstOrNull { it.part == Module.TIME }?.let {
                label(ClockTime.pattern(c.format,false,false,false),it.x,it.y,it.w,it.h,if(c.dynamic)c.ink else c.panel.colors[Module.TIME] ?: c.ink,
                    4.72f,true,ClockTime.pattern(c.format,true,false,false),align=c.align)
            }
        } else if (face.analog) analog() else digital()
        cells.firstOrNull { it.part==Module.MONTH && it.w>=156 && it.h>=174 }?.let { cell ->
            if(widgetId>0) {
                val row=RemoteViews(pkg,R.layout.month_actions)
                row.setViewPadding(R.id.month_actions,px(cell.x),px(cell.y),px(w-cell.x-cell.w),0)
                listOf(R.id.month_prev,R.id.month_reset,R.id.month_next).forEachIndexed { i,id ->
                    val intent=android.content.Intent(context,ClockProvider::class.java).widgetId(widgetId)
                        .setAction(MONTH_ACTION).setData("aqua://month/$widgetId/$i".toUri())
                    row.setOnClickPendingIntent(id,PendingIntent.getBroadcast(context,widgetId,intent,
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
                }
                root.addView(R.id.layers,row)
            }
        }
        root.setOnClickPendingIntent(R.id.widget, tap)
        return root
    }

    private fun label(
        pattern: String,
        x: Int,
        y: Int,
        width: Int,
        height: Int,
        color: Int = c.ink,
        digits: Float = 6f,
        main: Boolean = false,
        alternate: String = pattern,
        literal: Boolean = false,
        align: Alignment = Alignment.CENTER,
    ) {
        if (x !in 0 until w || y !in 0 until h || width <= 0 || height <= 0) return
        val styled = main && c.hasLettering && pattern != "d"
        val doubleLine = styled && c.digitStyle == DigitStyle.ECHO
        val offset = if (doubleLine) (min(width, height) * .038f).roundToInt().coerceIn(1, 10) else 0
        val fitWidth = (min(width, w - x) - offset).coerceAtLeast(1)
        val fitHeight = (min(height, h - y) - offset).coerceAtLeast(1)
        val id = R.id.clock
        val fit = if (styled) c.fitDigits(fitWidth, fitHeight, digits) else null
        val layout = when {
            literal -> R.layout.reading
            styled -> when (c.digitStyle) {
                DigitStyle.LINK -> R.layout.digits_link
                DigitStyle.TOWER -> R.layout.time_sans
                DigitStyle.ECHO -> R.layout.digits_echo
                DigitStyle.MIST -> R.layout.digits_mist
                DigitStyle.PRINT -> R.layout.time_serif_bold
                else -> displayLayout
            }
            desk && main && c.face == "pulse" && pattern != "mm" -> R.layout.time_arcade
            main && face.isGlass && c.font == Font.SANS ->
                if (c.bold) R.layout.time_pearl_heavy else R.layout.time_pearl
            main -> displayLayout
            else -> R.layout.time_sans
        }
        val spacing = fit?.spacing ?: if (main && !face.special) c.tracking / 100f else 0f
        fun tint(base: Int) = if (styled) (base and 0xffffff) or ((255 * c.digitOpacity / 100) shl 24) else base
        fun clockPattern(raw: String): CharSequence {
            if (fit == null) return raw
            val spec = if (c.leadingZero) raw else raw.replace("HH", "H").replace("hh", "h")
            return SpannableString(spec).apply {
                setSpan(ScaleXSpan(fit.compression), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                val minute = spec.indexOf("mm")
                if (c.digitStyle == DigitStyle.LINK && minute > 0) {
                    setSpan(ForegroundColorSpan(tint(c.accent)), minute, minute + 2, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    val colon = if (android.graphics.Color.luminance(c.ink) < .175f) c.ink else 0xffebf3ff.toInt()
                    setSpan(ForegroundColorSpan(tint(colon)), minute - 1, minute, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
            }
        }
        val ceiling = min(fitHeight * .82f, fitWidth / (digits * (.635f + spacing)))
        // Preserve the current default (87% of the safe extent) while giving
        // imported scale values up to 140 a visible, bounded effect.
        val mainScale = if (c.scale <= 100) .87f * c.scale / 100f
            else .87f + .13f * (c.scale - 100) / 40f
        val size = fit?.size ?: if (main) ceiling * mainScale else min(ceiling, 16f)
        fun publish(shift: Int, echo: Boolean) {
            val rv = RemoteViews(pkg, if (echo) R.layout.digits_echo_back else layout)
            if (literal) rv.setTextViewText(id, pattern)
            else {
                rv.setCharSequence(id, "setFormat12Hour", clockPattern(pattern))
                rv.setCharSequence(id, "setFormat24Hour", clockPattern(alternate))
                rv.setString(id, "setTimeZone", c.zone.ifEmpty { null })
            }
            rv.setFloat(id, "setLetterSpacing", spacing)
            if (Build.VERSION.SDK_INT >= 31) {
                val gravity = when (align) {
                    Alignment.START -> Gravity.START
                    Alignment.END -> Gravity.END
                    else -> Gravity.CENTER_HORIZONTAL
                }
                rv.setInt(id, "setGravity", Gravity.CENTER_VERTICAL or gravity)
            }
            rv.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_PX, max(1f, dp * size))
            rv.setTextColor(id, tint(color))
            rv.setViewPadding(id, px(x + shift), px(y + shift), px(max(0, w - x - shift - fitWidth)), px(max(0, h - y - shift - fitHeight)))
            root.addView(R.id.layers, rv)
        }
        if (doubleLine) publish(offset, true)
        publish(0, false)
    }

    private fun reading(x: Int, y: Int, width: Int, height: Int) {
        val level =
            context
                .getSystemService(BatteryManager::class.java)
                .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        if (level !in 0..100) return
        val stamp =
            java.text.DateFormat.getDateTimeInstance(
                    java.text.DateFormat.SHORT,
                    java.text.DateFormat.SHORT,
                    locale,
                )
                .format(Date())
        val text = context.getString(R.string.battery_asof, level, stamp)
        label(text, x, y, width, height, c.accent, text.length.toFloat(), literal = true)
    }

    private fun analog() {
        val panel = m.side && m.details && (date || battery)
        val caption = if (panel) 0 else min(22, h / 7)
        val rows = (if (date) 1 else 0) + (if (battery) 1 else 0)
        val usable = h - caption * rows
        val diameter = min(if (panel) (w * .55).toInt() else w, usable)
        val x = if (panel) (w * .03).toInt() else (w - diameter) / 2
        val y = (usable - diameter) / 2
        val layout =
            when (c.hand) {
                Hand.BATON -> R.layout.analog_baton
                Hand.NEEDLE -> R.layout.analog_needle
                Hand.SWORD -> R.layout.analog_sword
            }
        val rv = RemoteViews(pkg, layout)
        rv.setViewPadding(R.id.case_frame, px(x), px(y), px(w - diameter - x), px(h - diameter - y))
        val size = min(px(diameter), sqrt(pixels * .215).toInt()).coerceAtLeast(8)
        rv.setImageViewBitmap(R.id.face, Artwork.dial(c, size))
        if (Build.VERSION.SDK_INT >= 31) {
            // The transparent vector dial is 512dp square. Keep hand intrinsic sizes in sync.
            for (minute in listOf(false, true)) {
                val image = Artwork.hand(c, size, minute)
                image.density = (size * 160f / 512f).roundToInt().coerceAtLeast(1)
                rv.setIcon(
                    R.id.hands,
                    if (minute) "setMinuteHand" else "setHourHand",
                    Icon.createWithBitmap(image),
                )
            }
            rv.setString(R.id.hands, "setTimeZone", c.zone.ifEmpty { null })
        }
        root.addView(R.id.layers, rv)
        if (panel) {
            val left = x + diameter + 4
            if (date)
                label(
                    datePattern,
                    left,
                    if (battery) h / 4 else 0,
                    w - left,
                    if (battery) h / 4 else h,
                    c.ink,
                    12f,
                )
            if (battery) reading(left, h / 2, w - left, h / 4)
        } else {
            if (date) label(datePattern, 0, usable, w, caption, c.ink, 13f)
            if (battery) reading(0, h - caption, w, caption)
        }
    }

    private fun digital() {
        val seconds = c.seconds && caps.secondsAvailable
        val am = c.period && caps.periodAvailable
        val separate = face.split || face.special || (w < h * 1.4 && !seconds)
        val fmt12 = ClockTime.pattern(c.format, false, seconds, am && !separate)
        val fmt24 = ClockTime.pattern(c.format, true, seconds, am && !separate)
        val line = min(26, h / 6)
        val calendar = c.face == "almond" && m.box.w > m.box.h * 1.8f && date
        val sideDate = (c.face == "folio" && m.side && date) || calendar
        val top = if (date && !sideDate) line else 0
        val bottom = if (battery || (separate && am)) line else 0
        val body = h - top - bottom
        // Captions must stay inside their reserved row, including tall layouts.
        if (calendar) {
            val x = w * 68 / 100
            val width = w - x
            val half = h / 2
            if (c.date) label("d", x, h / 10, width, half, c.accent, 2.45f, true)
            val detail = when {
                c.weekday && c.date -> "EEE"
                c.date -> "MMM"
                else -> "EEE"
            }
            label(detail, x, if (c.date) half else 0, width, if (c.date) h*3/10 else h, c.accent, 5f)
        } else if (sideDate) label(datePattern, 0, (h - bottom) / 4, w * 2 / 5, (h - bottom) / 2, c.accent, 12f)
        else if (date)
            label(
                datePattern,
                w / 16,
                0,
                w - w / 8,
                top,
                c.accent,
                12.8f,
                align = if (face.split) Alignment.CENTER else c.align,
            )
        val periodWidth = if (am && separate) w / 4 else 0
        if (battery) reading(0, h - bottom, (if (calendar) w*65/100 else w) - periodWidth, bottom)
        if (am && separate)
            label(
                "a",
                if (battery) w - periodWidth else (w - periodWidth) / 2,
                h - bottom,
                periodWidth,
                bottom,
                c.ink,
                3f,
                alternate = if (c.format == Format.H12) "a" else "",
            )
        if (face.special && c.hasLettering) {
            label(fmt12, 0, top, w, body, c.ink, 4.85f, true, fmt24)
            return
        }
        if (!desk && c.face == "words") {
            if (!caps.wordLabelsAvailable) {
                // Retain accurate live time instead of squeezing four labels into
                // a small cell. The full lettering stays in the desk clock.
                label(fmt12, 0, top, w, body, c.ink, 5.1f, true, fmt24)
                return
            }
            val local = androidx.core.content.ContextCompat.getContextForLanguage(context)
            val hour = local.getString(R.string.hour_word)
            val minute = local.getString(R.string.minute_word)
            val mid = body / 2
            val col = w * 45 / 100
            val h12 = if (c.format == Format.H24) "HH" else "hh"
            val h24 = if (c.format == Format.H12) "hh" else "HH"
            label(h12, 0, top, col, mid, c.ink, 2.25f, true, h24)
            label(hour, col, top, w - col, mid, c.accent, max(3f, hour.length.toFloat()), literal = true)
            label(minute, 0, top + mid, w - col, mid, c.accent, max(3f, minute.length.toFloat()), literal = true)
            label("mm", w - col, top + mid, col, mid, c.ink, 2.25f, true)
            return
        }
        if (!face.split) {
            val inset = if (sideDate && !calendar) w * 2 / 5 else 0
            val need =
                if (face.special) (if (desk) 4.5f else 5.1f)
                else (if (seconds) 7.6f else 4.72f) + (if (fmt12.endsWith("a")) 3.1f else 0f)
            label(
                fmt12,
                inset,
                if (sideDate) 0 else top,
                if (calendar) w * 65 / 100 else w - inset,
                if (sideDate) h - bottom else body,
                c.ink,
                need,
                true,
                fmt24,
                align = c.align,
            )
            if (!desk && c.face == "segments") texture(top, body)
            return
        }

        fun field(
            hour: Boolean,
            x: Int,
            y: Int,
            width: Int,
            height: Int,
            color: Int,
            digits: Float = 2.14f,
        ) {
            val hour12 = if (c.format == Format.H24) "HH" else "hh"
            val hour24 = if (c.format == Format.H12) "hh" else "HH"
            label(
                if (hour) hour12 else "mm",
                x,
                y + top,
                width,
                height,
                color,
                digits,
                true,
                if (hour) hour24 else "mm",
            )
        }
        val left = w * 47 / 100
        val right = w - left
        val accent =
            if (c.face in listOf("lcd", "flap", "filament", "bits", "mosaic", "console")) c.ink
            else c.accent
        when (c.face) {
            "words",
            "column" -> {
                val letters =
                    if (c.face == "words") (if (locale.language == "vi") 11.6f else 10.2f)
                    else 2.15f
                field(true, 0, 0, w, body / 2, c.ink, letters)
                field(false, 0, body / 2, w, body / 2, accent, letters)
            }
            "duet", "cascade" -> {
                val stack = if (c.face == "duet") m.box.w <= m.box.h * 1.38f else w < h * 1.65f
                if (stack) {
                    val offset = if (c.face == "cascade") w / 5 else 0
                    field(true, 0, 0, w - offset, body/2, c.ink)
                    field(false, offset, body/2, w - offset, body - body/2, c.accent)
                } else {
                    val fall = if (c.face == "cascade") body/4 else 0
                    field(true, 0, 0, left, body - fall, c.ink)
                    field(false, right, fall, left, body - fall, c.accent)
                }
            }
            "twinpool" -> {
                field(true, 0, 0, w/2, body, c.ink, 2.36f)
                field(false, w/2, 0, w - w/2, body, c.accent, 2.36f)
            }
            "daybreak" -> {
                val pivot = w * 57 / 100
                field(true, 0, 0, pivot, body, c.ink)
                field(false, pivot, 0, w-pivot, body*3/4, c.accent)
            }
            "icefold" -> {
                field(true, 0, 0, left, body * 4 / 5, c.ink)
                field(false, right, body / 5, left, body * 4 / 5, c.accent)
            }
            "pillowy" -> {
                field(true, 0, 0, left, body, c.ink)
                field(false, right, 0, left, body, c.ink)
            }
            "confetti" -> {
                field(true, 0, body / 6, left, body * 5 / 6, c.ink)
                field(false, right, 0, left, body * 5 / 6, c.accent)
            }
            "terminal" -> {
                field(true, 0, 0, left, body, c.ink)
                field(false, right, 0, left, body, c.accent)
            }
            "horizon" -> {
                field(true, 0, 0, w * 55 / 100, body * 3 / 4, c.ink)
                field(false, w * 55 / 100, body / 3, w * 45 / 100, body * 2 / 3, c.accent)
            }
            "bloom" -> {
                field(true, 0, body / 5, left, body * 4 / 5, c.ink)
                field(false, right, 0, left, body * 4 / 5, c.accent)
            }
            "folio2" -> {
                field(true, 0, 0, w * 37 / 100, body, c.accent)
                field(false, w * 40 / 100, 0, w * 60 / 100, body, c.ink)
            }
            "baseline" -> {
                field(true, 0, 0, left, body * 3 / 4, c.ink)
                field(false, right, body / 5, left, body * 3 / 4, c.ink)
            }
            "marquee" -> {
                field(true, 0, 0, left, body, c.accent)
                field(false, right, 0, left, body, c.ink)
            }
            "poster" -> {
                field(true, 0, 0, w * 59 / 100, body, c.ink)
                field(false, w * 59 / 100, body / 3, w * 40 / 100, body * 2 / 3, accent)
            }
            "spine" -> {
                field(true, 0, 0, w * 2 / 5, body * 3 / 4, c.ink)
                field(false, w * 2 / 5, body / 4, w * 3 / 5, body * 3 / 4, accent)
            }
            "mosaic",
            "steps",
            "ribbon" -> {
                val drop = if (c.face == "steps") body / 3 else body / 5
                field(true, 0, 0, left, body - drop, c.ink)
                field(false, right, drop, left, body - drop, accent)
            }
            "inverse" -> {
                field(true, 0, 0, left, body, c.bg)
                field(false, right, 0, left, body, c.ink)
            }
            "pulse" -> {
                field(true, 0, 0, left, body, c.ink, 2.14f)
                if (desk) field(false, right, 0, left, body, accent, 1.65f)
                else {
                    val d = min(left, body)
                    val x = right + (left - d) / 2
                    val y = (body - d) / 2
                    // On Android 11 an analog hand can only track the device time zone.
                    if (Build.VERSION.SDK_INT >= 31 || c.zone.isEmpty()) {
                        val ring = RemoteViews(pkg, R.layout.pulse)
                        ring.setViewPadding(
                            R.id.case_frame,
                            px(x),
                            px(top + y),
                            px(w - x - d),
                            px(h - top - y - d),
                        )
                        if (Build.VERSION.SDK_INT >= 31)
                            ring.setString(R.id.hands, "setTimeZone", c.zone.ifEmpty { null })
                        root.addView(R.id.layers, ring)
                    }
                    field(false, x + d / 6, y + d / 6, d * 2 / 3, d * 2 / 3, accent)
                }
            }
            "bits" -> {
                val len = if (desk) 1.25f else 2.2f
                field(true, 0, 0, left, body, c.ink, len)
                field(false, right, 0, left, body, c.accent, len)
                if (!desk) texture(top, body)
            }
            "facet",
            "lagoon" -> {
                field(true, 0, body / 6, left, body * 5 / 6, c.ink)
                field(false, right, 0, left, body * 5 / 6, accent)
            }
            else -> {
                field(true, 0, 0, left, body, c.ink)
                field(false, right, 0, left, body, accent)
                if (c.face in listOf("drift", "halo", "arcade", "lcd")) {
                    label(":", w * 44 / 100, top, w * 12 / 100, body, c.accent, .60f, true)
                }
            }
        }
        if (!desk && c.face in listOf("drift", "arcade")) texture(top, body)
    }

    private fun texture(top: Int, body: Int) {
        if (c.surface != SurfaceMode.SOLID || body < 40 || w < 88) return
        val scale = min(dp, sqrt(pixels * .22f / (w * body)))
        val image =
            Artwork.screen(c, max(1, (scale * w).roundToInt()), max(1, (scale * body).roundToInt()))
        val overlay = RemoteViews(pkg, R.layout.texture)
        overlay.setImageViewBitmap(R.id.texture, image)
        overlay.setViewPadding(R.id.texture, 0, px(top), 0, px(h - top - body))
        root.addView(R.id.layers, overlay)
    }
}

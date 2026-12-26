package com.aqua.clockwidgets

import android.content.Context
import android.graphics.*
import android.widget.TextClock
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.sqrt
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.PathParser
import androidx.core.graphics.withSave
import kotlin.math.min

/** Original centerlines on a 60 by 100 grid. Only the foreground desk uses custom paths. */
private val duct = listOf(
    "M30 0 C11 0 2 13 2 33 L2 67 C2 87 11 100 30 100 C49 100 58 87 58 67 L58 33 C58 13 49 0 30 0 Z",
    "M6 18 L31 1 Q35 -1 35 4 L35 100",
    "M2 25 C3 -11 58 -8 58 24 Q58 38 42 54 L3 96 Q0 100 6 100 H59",
    "M3 19 C10 -9 55 -6 55 22 Q55 48 25 48 C68 46 68 100 29 100 Q7 100 1 80",
    "M46 100 V1 L0 67 H61",
    "M55 0 H7 L4 46 C29 27 58 39 58 69 C58 107 14 109 1 85",
    "M53 9 C25 -14 2 9 2 47 V71 C2 109 58 109 58 71 C58 34 8 31 2 66",
    "M0 0 H55 Q60 0 57 6 L18 100",
    "M30 48 C-6 48 -4 0 30 0 C64 0 66 48 30 48 C-9 48 -7 100 30 100 C67 100 69 48 30 48 Z",
    "M6 91 C35 114 58 91 58 53 V29 C58 -9 2 -9 2 29 C2 66 52 69 58 34",
).map { requireNotNull(PathParser.createPathFromPathData(it)) }

private val outlines by lazy {
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 10f
    }
    duct.map { path -> Path().also { stroke.getFillPath(path, it) } }
}

private val colonCenters = floatArrayOf(27f, 73f)

/** TextClock supplies local time, time-zone changes and the platform update cadence. */
private class StandClock(context: Context) : TextClock(context) {
    private val brush = Paint(Paint.ANTI_ALIAS_FLAG)
    private var glass: LinearGradient? = null
    private var config: Config? = null
    fun bind(c: Config) {
        if (config == c) return
        if (c.digitStyle == DigitStyle.MIST &&
            (glass == null || c.ink != config?.ink || c.accent != config?.accent)) {
            glass = LinearGradient(0f, 0f, 0f, 105f,
                intArrayOf(Color.WHITE, c.ink, c.accent, Color.WHITE), null, Shader.TileMode.CLAMP)
        } else if (c.digitStyle != DigitStyle.MIST) glass = null
        config = c
        timeZone = c.zone.ifEmpty { null }
        fun pattern(full: Boolean): String {
            val hour = if (full) "H" else "h"
            return (if (c.leadingZero) hour.repeat(2) else hour) + ":mm"
        }
        format12Hour = pattern(c.format == Format.H24)
        format24Hour = pattern(c.format != Format.H12)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val c = config ?: return
        val stamp = text
        val link = c.digitStyle == DigitStyle.LINK
        val echo = c.digitStyle == DigitStyle.ECHO
        val mist = c.digitStyle == DigitStyle.MIST
        val advance = (if (link) 60f else 81f) + c.tracking * .85f
        // The 1 ends at x=35. Tighten its right side bearing, letting the
        // next rounded stroke join it while keeping the colon separate.
        val trim = if (link) 14f else 17f
        val total = (stamp.length - 1) * advance + 37f - trim * stamp.count { it.digitToIntOrNull() == 1 }
        // The round cap on 4 extends 11.5 units past the nominal width.
        // Allow another 1.7 for the tightest tracking, plus anti-aliasing.
        val widthScale = width / (total + if (link) 32f else 20f)
        val sy = min(height / 136f, widthScale * c.digitHeight / 100f)
        val sx = min(widthScale, sy * 100 / c.digitHeight)
        if (sx <= 0f || sy <= 0f) return
        var x = (width - total * sx) * .5f + (advance - 60f) * sx / 2
        val y = (height - 100f * sy) * .5f
        var index = 0
        for (ch in stamp) {
            val digit = ch.digitToIntOrNull()
            val color = when {
                digit == null && link && ColorUtils.calculateLuminance(c.ink) >= .175 -> Color.WHITE
                link && index % 2 == 1 -> c.accent
                else -> c.ink
            }
            brush.reset()
            brush.isAntiAlias = true
            brush.color = color
            brush.alpha = c.digitOpacity * (if (link) 220 else 255) / 100
            if (digit == null) {
                for (t in colonCenters) {
                    brush.style = if (echo) Paint.Style.STROKE else Paint.Style.FILL
                    brush.strokeWidth = 1.65f * sx
                    canvas.drawCircle(x + 18f*sx, y + t*sy, (if (link) 11f else 7f)*sx, brush)
                    if (echo) canvas.drawCircle(x + 18f*sx, y + t*sy, 11f*sx, brush)
                }
                x += 37f * sx
                continue
            }
            canvas.withSave {
                translate(x, y)
                scale(sx, sy)
                brush.style = Paint.Style.STROKE
                brush.strokeCap = Paint.Cap.ROUND
                brush.strokeJoin = Paint.Join.ROUND
                brush.strokeWidth = when {
                    link -> 21f
                    echo -> 1.7f
                    mist -> 15f
                    else -> 11f
                }
                if (mist) brush.shader = glass
                drawPath(if (echo) outlines[digit] else duct[digit], brush)
            }
            x += (advance - if (digit == 1) trim else 0f) * sx
            index++
        }
    }
}

@Composable
fun NumeralStand(c: Config, change: (Config) -> Unit, close: () -> Unit) {
    val context = LocalContext.current
    val effective = context.resolve(c)
    val face = Catalog[c.face]
    val clear = c.surface == SurfaceMode.CLEAR
    val light = ColorUtils.calculateLuminance(effective.ink) < .175
    val base = if (light && clear) androidx.compose.ui.graphics.Color(0xfff6f6fc)
        else androidx.compose.ui.graphics.Color(effective.bg)
    val backdrop = if (clear && !light) Modifier.previewBackdrop(face, face.id == "vapour") else Modifier
    BoxWithConstraints(Modifier.fillMaxSize().background(base).then(backdrop)) {
        // Keep the same surface through style changes, including user photos.
        val width = constraints.maxWidth.coerceAtLeast(1)
        val height = constraints.maxHeight.coerceAtLeast(1)
        val surface = effective.copy(radius = 0, shadow = false, border = 0,
            digitStyle = DigitStyle.ORIGINAL, digitHeight = 100, digitOpacity = 100)
        val density = LocalDensity.current.density
        val image by produceState<Bitmap?>(null, surface, width, height, density) {
            value = withContext(Dispatchers.Default) {
                val ratio = min(1f, sqrt(480000f / width / height))
                Artwork.background(context, surface, (width * ratio).toInt().coerceAtLeast(1),
                    (height * ratio).toInt().coerceAtLeast(1), density * ratio)
            }
        }
        image?.let {
            Image(it.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.FillBounds)
        }
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val styles = listOf(DigitStyle.LINK, DigitStyle.TOWER, DigitStyle.ECHO, DigitStyle.MIST)
                val labels = names(R.string.digit_link, R.string.digit_tower, R.string.digit_echo, R.string.digit_mist)
                val index = styles.indexOf(c.digitStyle)
                val next = (index + 1) % styles.size
                val action = stringResource(R.string.next_digits, labels[next])
                FilledTonalButton(onClick = { change(c.withDigits(styles[next])) },
                    modifier = Modifier.semantics { contentDescription = action }) {
                    Text(labels[index])
                }
                FilledTonalButton(onClick = close) { Text(stringResource(R.string.close)) }
            }
            AndroidView(factory = { StandClock(it) }, modifier = Modifier.fillMaxWidth().weight(1f)) {
                it.bind(effective)
            }
            Spacer(Modifier.height(44.dp))
        }
    }
}

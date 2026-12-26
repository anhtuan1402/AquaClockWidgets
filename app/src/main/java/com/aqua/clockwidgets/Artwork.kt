package com.aqua.clockwidgets

import android.content.Context
import android.graphics.*
import android.util.LruCache
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withSave
import java.io.File
import kotlin.math.*

object Artwork {
    private val cache =
        object : LruCache<String, Bitmap>(8 * 1024 * 1024) {
            override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
        }

    private fun layer(key: String, w: Int, h: Int, paint: Canvas.() -> Unit): Bitmap {
        val id = "$key/$w/$h"
        cache.get(id)?.let {
            return it
        }
        val bitmap = createBitmap(w, h)
        Canvas(bitmap).paint()
        cache.put(id, bitmap)
        return bitmap
    }

    fun screen(c: Config, w: Int, h: Int) =
        layer("texture/${c.face}/${c.bg}", w, h) {
            val step = max(3, min(w / 44, h / 16))
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c.bg }
            when (c.face) {
                "drift" -> {
                    val tile = createBitmap(step, step)
                    Canvas(tile).apply {
                        drawColor(c.bg)
                        val hole =
                            Paint(Paint.ANTI_ALIAS_FLAG).apply { blendMode = BlendMode.CLEAR }
                        drawCircle(step / 2f, step / 2f, step * .455f, hole)
                    }
                    p.shader = BitmapShader(tile, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
                    drawPaint(p)
                }
                "segments" -> {
                    val stroke = max(1f, min(w / 125f, h / 30f))
                    for (i in -1..1) {
                        val y = h / 2f + i * min(w * .085f, h * .22f)
                        drawRect(0f, y - stroke / 2, w.toFloat(), y + stroke / 2, p)
                    }
                }
                "bits",
                "arcade" -> {
                    p.alpha = if (c.face == "bits") 235 else 160
                    p.strokeWidth = step * .22f
                    for (y in 0..h step step) drawLine(0f, y.toFloat(), w.toFloat(), y.toFloat(), p)
                    if (c.face == "arcade")
                        for (x in 0..w step step) drawLine(
                            x.toFloat(),
                            0f,
                            x.toFloat(),
                            h.toFloat(),
                            p,
                        )
                }
            }
        }

    private fun decodePhoto(file: File, width: Int, height: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        // Photos are center-cropped, so retain enough pixels in both dimensions.
        while (bounds.outWidth / (sample * 2) >= width &&
            bounds.outHeight / (sample * 2) >= height
        ) sample *= 2
        return BitmapFactory.decodeFile(
            file.path,
            BitmapFactory.Options().apply { inSampleSize = sample },
        )
    }

    fun background(context: Context, c: Config, w: Int, h: Int, dp: Float): Bitmap =
        layer(
            "bg/${c.face}/${c.bg}/${c.ink}/${c.accent}/${c.end}/${c.surface}/${c.photo}/${c.radius}/${c.glassDepth}/${c.border}/${c.shadow}/${c.date||c.weekday}/$dp",
            w,
            h,
        ) {
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            val inset = (if (c.shadow) 4f else 0f) * dp + c.border * dp / 2
            val bounds = RectF(inset, inset, w - inset, h - inset)
            val radius = min(c.radius * dp, min(bounds.width(), bounds.height()) / 2)
            val clip = Path().apply { addRoundRect(bounds, radius, radius, Path.Direction.CW) }
            if (c.surface != SurfaceMode.CLEAR) {
                p.color = c.bg
                if (c.shadow) p.setShadowLayer(4 * dp, 0f, 2 * dp, 0x77000000)
                if (c.surface == SurfaceMode.GRADIENT)
                    p.shader =
                        LinearGradient(
                            0f,
                            0f,
                            w.toFloat(),
                            h.toFloat(),
                            c.bg,
                            c.end,
                            Shader.TileMode.CLAMP,
                        )
                drawPath(clip, p)
                p.shader = null
                p.clearShadowLayer()
            }
            withSave {
                clipPath(clip)
                if (c.surface == SurfaceMode.PHOTO && c.photo != null) {
                    val file = File(context.filesDir, "photos/" + c.photo)
                    decodePhoto(file, w, h)?.let { photo ->
                        val scale = max(w.toFloat() / photo.width, h.toFloat() / photo.height)
                        val x = (w - photo.width * scale) / 2
                        val y = (h - photo.height * scale) / 2
                        p.isFilterBitmap = true
                        val crop = RectF(x, y, w - x, h - y)
                        if (Catalog[c.face].isGlass && c.glassDepth > 0)
                            refractPhoto(photo, crop, bounds, c.glassDepth)
                        else drawBitmap(photo, null, crop, p)
                        drawColor(0x44000000)
                    }
                }
                val face = Catalog[c.face]
                if (face.isDrop) drawDrop(c, bounds, radius)
                else if (!face.analog) decorate(c, w.toFloat(), h.toFloat(), p)
            }
            p.alpha = 255
            p.shader = null
            if (c.border > 0) {
                p.style = Paint.Style.STROKE
                p.strokeWidth = c.border * dp
                p.color = c.accent
                drawPath(clip, p)
            }
        }

    private fun Canvas.decorate(c: Config, w: Float, h: Float, p: Paint) {
        withSave {
            scale(w / 1000f, h / 500f)
            fun tone(alpha: Int = 50, color: Int = c.accent) {
                p.style = Paint.Style.FILL
                p.color = color
                p.alpha = alpha
            }
            fun stroke(thickness: Float = 4f) {
                p.style = Paint.Style.STROKE
                p.strokeWidth = thickness
            }
            fun box(l: Int, t: Int, r: Int, b: Int, radius: Int = 25) {
                drawRoundRect(
                    l.toFloat(),
                    t.toFloat(),
                    r.toFloat(),
                    b.toFloat(),
                    radius.toFloat(),
                    radius.toFloat(),
                    p,
                )
            }
            fun shape(vararg xy: Int) {
                val path =
                    Path().apply {
                        moveTo(xy[0].toFloat(), xy[1].toFloat())
                        for (i in 2 until xy.size step 2) lineTo(
                            xy[i].toFloat(),
                            xy[i + 1].toFloat(),
                        )
                        close()
                    }
                drawPath(path, p)
            }
            tone()
            when (c.face) {
                "icefold" -> {
                    tone(40, c.ink)
                    shape(0, 0, 630, 0, 260, 500, 0, 500)
                    tone(65)
                    shape(790, 0, 1000, 0, 1000, 500, 420, 500)
                    tone(110, c.ink); stroke(4f); box(16, 16, 984, 484, 100)
                }
                "afterglass" -> {
                    tone(56, c.ink); drawOval(-160f, -400f, 1160f, 310f, p)
                    tone(35); drawOval(380f, 200f, 1260f, 740f, p)
                    tone(110); stroke(3f); box(20, 20, 980, 480, 120)
                }
                "pillowy" -> {
                    tone(45, c.ink); box(20, 95, 480, 405, 150)
                    tone(36); box(520, 95, 980, 405, 150)
                    tone(150); box(485, 226, 515, 274, 15)
                }
                "confetti" -> {
                    tone(45); box(-30, 70, 442, 440, 96)
                    tone(40, c.ink); drawOval(560f, -80f, 1060f, 404f, p)
                    tone(140); drawCircle(510f, 94f, 18f, p)
                    drawCircle(548f, 408f, 12f, p)
                }
                "terminal" -> {
                    tone(55); stroke(4f); box(24, 27, 976, 473, 25)
                    tone(120); box(36, 42, 180, 54, 2)
                    for (i in 0..15) { tone(60); box(40 + i*58, 435, 65 + i*58, 446, 3) }
                    tone(80); box(493, 110, 507, 390, 2)
                }
                "punchcard" -> {
                    tone(125, c.ink)
                    for (i in 0..22) for (y in listOf(31f, 469f)) drawCircle(56f + i*40, y, 6f, p)
                    tone(30); box(57, 112, 943, 388, 16)
                    tone(100); box(58, 112, 74, 388, 4)
                }
                "horizon" -> {
                    tone(46); drawOval(-150f, 270f, 1150f, 700f, p)
                    tone(34, c.ink); drawOval(-270f, 330f, 900f, 760f, p)
                    tone(140); box(0, 330, 1000, 334, 0)
                }
                "aurora" -> {
                    tone(55); drawPath(Path().apply {
                        moveTo(-30f, 425f); cubicTo(220f, 80f, 670f, 520f, 1050f, 110f)
                        lineTo(1050f, 500f); lineTo(-30f, 500f); close()
                    }, p)
                    tone(33, c.ink); drawOval(420f, -380f, 1200f, 190f, p)
                }
                "bloom" -> {
                    tone(38); drawOval(-240f, 145f, 560f, 590f, p)
                    tone(52); drawOval(480f, -130f, 1240f, 360f, p)
                    tone(100); stroke(4f); drawOval(35f, 34f, 965f, 466f, p)
                }
                "folio2" -> {
                    tone(120); box(42, 70, 958, 76, 0); box(42, 419, 958, 423, 0)
                    tone(80, c.ink); box(355, 110, 359, 392, 0)
                }
                "baseline" -> {
                    tone(110); box(45, 380, 955, 386, 0)
                    box(45, 390, 390, 401, 2)
                    tone(33); box(0, 0, 36, 500, 0)
                }
                "marquee" -> {
                    tone(105); stroke(4f); box(54, 82, 946, 418, 58)
                    tone(220); for (i in 0..18) for (y in listOf(44f, 456f))
                        drawCircle(50f + i*50, y, 6f, p)
                    tone(45); box(474, 130, 526, 370, 26)
                }
                "tidal" ->
                    drawPath(
                        Path().apply {
                            moveTo(0f, 430f)
                            cubicTo(420f, 320f, 650f, 580f, 1000f, 370f)
                            lineTo(1000f, 500f)
                            lineTo(0f, 500f)
                            close()
                        },
                        p,
                    )
                "capsule" -> {
                    box(25, 104, 478, 421, 160)
                    tone(140)
                    stroke(5f)
                    box(522, 104, 975, 421, 160)
                }
                "poster" -> {
                    shape(629, 0, 745, 0, 520, 500, 404, 500)
                    tone(160)
                    box(65, 430, 275, 444, 0)
                }
                "drift" -> {
                    tone(80)
                    for (i in 0..22) for (y in listOf(24f, 476f)) drawCircle(60 + i * 40f, y, 5f, p)
                    tone(245)
                    drawCircle(930f, 73f, 13f, p)
                }
                "column" -> {
                    tone(110)
                    box(484, 246, 516, 254, 4)
                    stroke(4f)
                    box(200, 104, 800, 396, 115)
                }
                "lagoon" -> {
                    drawOval(-140f, 85f, 565f, 590f, p)
                    tone(32, c.ink)
                    drawOval(429f, -140f, 1055f, 375f, p)
                }
                "mosaic" -> {
                    box(30, 60, 482, 375, 48)
                    tone(24, c.ink)
                    box(518, 125, 970, 440, 48)
                    tone(180)
                    box(44, 406, 148, 440, 12)
                    box(852, 60, 956, 94, 12)
                }
                "folio" -> {
                    if (w > h * 1.62 && (c.date || c.weekday)) {
                        tone(27)
                        box(10, 10, 396, 490, 45)
                        tone(140)
                        box(116, 45, 140, 90, 9)
                        box(280, 45, 304, 90, 9)
                    } else {
                        tone(145)
                        box(350, 106, 650, 111, 2)
                    }
                }
                "lcd" -> {
                    tone(130, c.ink)
                    stroke(7f)
                    box(20, 13, 980, 487, 74)
                    tone(24, c.ink)
                    box(50, 110, 950, 390, 15)
                    for (i in 0..21) {
                        tone(26, c.ink)
                        box(52, 108 + i * 14, 948, 109 + i * 14, 0)
                    }
                }
                "console" -> {
                    tone(170)
                    stroke(8f)
                    shape(42, 98, 960, 98, 988, 129, 988, 380, 952, 410, 42, 410, 12, 380, 12, 128)
                    tone(120)
                    for (x in listOf(86, 127, 828, 869)) shape(
                        x,
                        65,
                        x + 20,
                        34,
                        x + 42,
                        34,
                        x + 22,
                        65,
                    )
                    box(494, 165, 506, 330, 2)
                }
                "flap" -> {
                    tone(32, c.ink)
                    box(24, 109, 484, 403, 42)
                    box(516, 109, 976, 403, 42)
                    tone(110, c.bg)
                    box(24, 250, 484, 403, 21)
                    box(516, 250, 976, 403, 21)
                    tone(90)
                    for (x in listOf(24, 458, 516, 950)) box(x, 227, x + 26, 273, 5)
                }
                "filament" -> {
                    for (x in listOf(38, 274, 516, 752)) {
                        tone(23)
                        box(x, 98, x + 210, 392, 100)
                        tone(104)
                        stroke(3f)
                        box(x, 98, x + 210, 392, 100)
                        tone(176)
                        box(x + 28, 387, x + 182, 397, 7)
                    }
                }
                "halo" -> {
                    for (i in 1..6) {
                        tone(180 / i)
                        stroke(i * 2f)
                        box(32, 14, 968, 486, 90)
                    }
                }
                "segments" -> {
                    tone(70)
                    box(130, 395, 870, 401, 0)
                    box(130, 99, 870, 105, 0)
                }
                "arcade" -> {
                    tone(205)
                    for (i in 0..5) for (x in listOf(35, 950)) box(
                        x,
                        126 + i * 47,
                        x + 15,
                        142 + i * 47,
                        0,
                    )
                    for (i in 0..4) box(60 + i * 28, 62, 82 + i * 28, 84, 0)
                }
                "bits" -> {
                    tone(145)
                    box(496, 92, 504, 412, 4)
                    for (i in 0..3) {
                        tone(102)
                        box(26, 126 + 76 * i, 42, 132 + 76 * i, 2)
                    }
                }
                "glass" -> {
                    p.shader =
                        LinearGradient(
                            0f,
                            0f,
                            950f,
                            500f,
                            0x5fffffff,
                            0x03ffffff,
                            Shader.TileMode.CLAMP,
                        )
                    p.alpha = 255
                    shape(0, 0, 892, 0, 207, 500, 0, 500)
                    p.shader = null
                    tone(130, c.ink)
                    stroke(4f)
                    box(15, 18, 985, 482, 77)
                }
                "ribbon" -> {
                    p.alpha = 255
                    p.shader =
                        LinearGradient(
                            0f,
                            0f,
                            1020f,
                            500f,
                            (c.accent and 0xffffff) or 0x60000000,
                            0x008a9fff,
                            Shader.TileMode.CLAMP,
                        )
                    shape(0, 0, 1000, 235, 1000, 500, 0, 275)
                    p.shader = null
                }
                "spine" -> {
                    tone(185)
                    box(401, 123, 410, 388, 0)
                    box(50, 383, 338, 391, 0)
                }
                "inverse" -> {
                    tone(255, c.ink)
                    box(20, 107, 498, 400, 28)
                    tone(175)
                    box(620, 390, 883, 395, 1)
                }
                "words" -> {
                    tone(120)
                    box(46, 245, 954, 249, 2)
                    box(45, 148, 56, 193, 0)
                    box(943, 306, 954, 351, 0)
                }
                "facet" -> {
                    shape(480, 0, 828, 0, 270, 500, 0, 500)
                    tone(25, c.ink)
                    shape(500, 0, 698, 0, 1000, 175, 1000, 500, 812, 500)
                }
                "steps" -> {
                    tone(150)
                    shape(
                        33,
                        352,
                        468,
                        352,
                        468,
                        192,
                        515,
                        192,
                        515,
                        150,
                        963,
                        150,
                        963,
                        157,
                        526,
                        157,
                        526,
                        200,
                        479,
                        200,
                        479,
                        360,
                        33,
                        360,
                    )
                }
                "pulse" -> {
                    tone(85)
                    box(492, 239, 508, 261, 8)
                }
            }
        }
    }

    fun dial(c: Config, size: Int) =
        layer("dial/${c.face}/${c.ink}/${c.accent}/${c.hours}/${c.minutes}", size, size) {
            drawDial(c, size)
        }

    fun hand(c: Config, size: Int, minute: Boolean) =
        layer("hand/${c.bg}/${c.ink}/${c.accent}/${c.hand}/${c.thickness}/$minute", size, size) {
            scale(size / 200f, size / 200f)
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            val color = if (minute) c.accent else c.ink
            val half =
                c.thickness *
                    when (c.hand) {
                        Hand.NEEDLE -> .014f
                        Hand.SWORD -> .042f
                        Hand.BATON -> .029f
                    }
            val tip = if (minute) 17f else 44f
            val path =
                Path().apply {
                    if (c.hand == Hand.SWORD) {
                        moveTo(100f, tip)
                        lineTo(100 + half, tip + 16)
                        lineTo(100 + half * .65f, 105f)
                        lineTo(100 - half * .65f, 105f)
                        lineTo(100 - half, tip + 16)
                        close()
                    } else
                        addRoundRect(
                            100 - half,
                            tip,
                            100 + half,
                            108f,
                            half,
                            half,
                            Path.Direction.CW,
                        )
                }
            p.color = c.bg
            p.style = Paint.Style.STROKE
            p.strokeWidth = 1.7f
            drawPath(path, p)
            p.color = color
            p.style = Paint.Style.FILL
            drawPath(path, p)
            drawCircle(100f, 100f, 5.2f, p)
        }
}

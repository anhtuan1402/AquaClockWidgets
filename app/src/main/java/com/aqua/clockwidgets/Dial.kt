package com.aqua.clockwidgets

import android.graphics.*
import androidx.core.graphics.withSave
import kotlin.math.*

/** All measurements use a 200-unit dial centered on the native hand pivot. */
internal fun Canvas.drawDial(c: Config, size: Int) {
    scale(size / 200f, size / 200f)
    translate(100f, 100f)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    fun ink(color: Int = c.ink, opacity: Int = 255, weight: Float = 0f) {
        p.color = color
        p.alpha = opacity
        p.style = if (weight > 0) Paint.Style.STROKE else Paint.Style.FILL
        p.strokeWidth = weight
    }
    fun ring(r: Float, width: Float, color: Int = c.ink, alpha: Int = 255) {
        ink(color, alpha, width)
        drawCircle(0f, 0f, r, p)
    }
    fun rotated(degrees: Float, block: () -> Unit) {
        withSave {
            rotate(degrees)
            block()
        }
    }
    fun numerals(
        labels: List<String>,
        radius: Float,
        font: Typeface = Typeface.DEFAULT_BOLD,
        height: Float = 14f,
    ) {
        if (!c.hours) return
        ink()
        p.typeface = font
        p.textSize = height
        p.textAlign = Paint.Align.CENTER
        labels.forEachIndexed { index, text ->
            val angle = 2 * PI * index / labels.size
            drawText(
                text,
                sin(angle).toFloat() * radius,
                -cos(angle).toFloat() * radius + height * .34f,
                p,
            )
        }
    }
    fun polygon(sides: Int, r: Float) {
        val path = Path()
        repeat(sides) {
            val angle = 2 * PI * it / sides
            val x = sin(angle).toFloat() * r
            val y = -cos(angle).toFloat() * r
            if (it == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, p)
    }
    val quarters = listOf("12", "3", "6", "9")
    var outside = 91f
    var tickLength = 11f
    var heavy = 2.3f
    when (c.face) {
        "lens" -> {
            ink(c.accent, 40); drawCircle(0f, 0f, 96f, p)
            ring(95f, 2f, c.ink, 170); ring(87f, 1f, c.accent, 180)
            ring(55f, .7f, c.ink, 100); numerals(quarters, 66f, Typeface.DEFAULT, 20f)
            outside = 83f; tickLength = 5f
        }
        "pebble" -> {
            ink(c.accent, 35); drawRoundRect(-91f, -91f, 91f, 91f, 68f, 68f, p)
            numerals(quarters, 60f, Typeface.DEFAULT_BOLD, 22f)
            outside = 83f; tickLength = 8f; heavy = 3.8f
        }
        "porcelain" -> {
            ring(94f, 1f, c.accent); ring(89f, 5f, c.accent, 80)
            numerals((0..11).map { if (it == 0) "12" else it.toString() }, 66f, Typeface.SERIF, 14f)
            outside = 82f; tickLength = 5f
        }
        "sundial" -> {
            ink(c.accent, 45)
            repeat(12) { i -> rotated(i*30f) { drawRoundRect(-12f,-96f,12f,-66f,12f,12f,p) } }
            ring(61f, 1.6f, c.accent, 150); numerals(quarters, 47f, Typeface.DEFAULT_BOLD, 19f)
            outside = 86f; tickLength = 9f; heavy = 2f
        }
        "squircle" -> {
            ink(c.accent, 44); drawRoundRect(-92f,-92f,92f,92f,37f,37f,p)
            ink(c.accent, 160, 2f); drawRoundRect(-90f,-90f,90f,90f,35f,35f,p)
            numerals(quarters, 60f, Typeface.DEFAULT_BOLD, 24f)
            outside = 77f; heavy = 4f; tickLength = 9f
        }
        "pinboard" -> {
            ink(c.accent, 60)
            for (x in -5..5) for (y in -5..5) if (x*x+y*y <= 26)
                drawCircle(x*16f,y*16f,1.6f,p)
            ring(95f, 1.5f, c.accent, 150)
            numerals(quarters, 66f, Typeface.MONOSPACE, 18f)
            outside = 90f; tickLength = 6f
        }
        "eclipse" -> {
            ink(c.accent, 50); drawCircle(-19f, -14f, 75f, p)
            ink(c.ink, 40); drawCircle(25f, 10f, 65f, p)
            ring(94f, 1.2f, c.accent, 180)
            ink(c.accent, 230, 4f); drawArc(-92f,-92f,92f,92f,210f,100f,false,p)
            outside = 86f; tickLength = 8f
        }
        "lotus" -> {
            ink(c.accent, 35)
            repeat(8) { i -> rotated(i*45f) { drawOval(-30f,-95f,30f,-22f,p) } }
            ring(67f, 1f, c.accent, 180); numerals(quarters, 53f, Typeface.SERIF, 20f)
            outside = 88f; tickLength = 6f
        }
        "crescent" -> {
            ink(c.accent, 120, 13f); drawArc(-83f,-83f,83f,83f,55f,235f,false,p)
            ring(95f, .8f, c.ink, 180); numerals(quarters, 64f, Typeface.DEFAULT, 17f)
            outside = 92f; tickLength = 6f
        }
        "medallion" -> {
            ring(96f, 3f, c.accent); ring(88f, .8f, c.ink); ring(65f, .8f, c.accent)
            numerals(listOf("XII","III","VI","IX"), 51f, Typeface.SERIF, 16f)
            outside = 83f; tickLength = 11f
        }
        "tessera" -> {
            ink(c.accent, 47); repeat(4) { i -> rotated(i*90f) {
                drawRoundRect(4f, -91f, 91f, -4f, 18f, 18f, p)
            } }
            numerals(quarters, 61f, Typeface.DEFAULT_BOLD, 20f)
            outside = 85f; tickLength = 8f
        }
        "apogee" -> {
            ring(95f, 1f, c.accent, 150)
            ink(c.accent, 160, 1.5f)
            rotated(35f) { drawOval(-95f,-43f,95f,43f,p) }
            rotated(-35f) { drawOval(-95f,-43f,95f,43f,p) }
            numerals(quarters, 66f, Typeface.DEFAULT, 16f)
            outside = 91f; tickLength = 8f
        }
        "meridian" -> {
            ring(96f, 1.3f)
            ring(74f, .5f, c.accent, 110)
            if (c.hours)
                repeat(4) { i ->
                    rotated(i * 90f) {
                        ink(c.accent)
                        drawPath(
                            Path().apply {
                                moveTo(-4f, -74f)
                                lineTo(4f, -74f)
                                lineTo(0f, -65f)
                                close()
                            },
                            p,
                        )
                    }
                }
        }
        "rail" -> {
            ring(93f, 1.6f)
            ring(84f, 1.4f)
            ring(98f, 1f)
            outside = 93f
            tickLength = 10f
            heavy = 1.6f
            numerals((0..11).map { if (it == 0) "12" else it.toString() }, 69f, Typeface.SERIF, 16f)
        }
        "bridge" -> {
            ring(95f, 4f, c.accent)
            ring(77f, 1.6f)
            ink(c.ink, 145, 1.8f)
            for (i in 0..5) rotated(i * 60f) {
                drawRoundRect(-7f, -75f, 7f, -23f, 6f, 6f, p)
                drawCircle(0f, -64f, 3f, p)
                drawLine(-7f, -55f, -31f, -33f, p)
            }
            ring(24f, 3f, c.accent, 190)
            ring(17f, 1f)
        }
        "register" -> {
            ring(96f, 1f)
            ring(89f, 1.4f)
            ring(68f, .8f)
            ring(44f, .9f, c.accent, 120)
            ink(c.accent, 135, 2f)
            for (i in 0..3) drawArc(-77f, -77f, 77f, 77f, i * 90f + 5, 80f, false, p)
            numerals(quarters, 56f, Typeface.MONOSPACE)
            tickLength = 10f
            heavy = 1f
        }
        "compass" -> {
            ink(c.ink, 160, 2f)
            rotated(22.5f) { polygon(8, 95f) }
            outside = 84f
            heavy = 2f
            numerals(quarters, 60f, Typeface.DEFAULT_BOLD, 20f)
            if (c.hours) {
                ink(c.accent)
                drawPath(
                    Path().apply {
                        moveTo(-7f, -90f)
                        lineTo(7f, -90f)
                        lineTo(0f, -76f)
                        close()
                    },
                    p,
                )
            }
            ink(c.ink, 130, 1f)
            drawLine(-32f, 0f, 32f, 0f, p)
            drawLine(0f, -32f, 0f, 32f, p)
        }
        "reef" -> {
            ring(88f, 18f, c.accent, 65)
            ring(97f, 2f)
            ring(78f, 1f)
            ink(c.accent, 215, 4f)
            drawArc(-95f, -95f, 95f, 95f, -90f, 90f, false, p)
            if (c.hours) numerals(listOf("00", "15", "30", "45"), 86f, Typeface.DEFAULT_BOLD, 10f)
            outside = 73f
            heavy = 3f
        }
        "rally" -> {
            ink(c.accent, 200, 8f)
            drawArc(-92f, -92f, 92f, 92f, 145f, 250f, false, p)
            ink(c.ink, 200)
            for (row in 0..1) for (i in 0..7) if ((row + i) % 2 == 0)
                drawRect(-24f + 6 * i, -57f + 6 * row, -18f + 6 * i, -51f + 6 * row, p)
            outside = 84f
        }
        "sector" -> {
            repeat(4) { i ->
                ink(if (i % 2 == 0) c.ink else c.accent, if (i % 2 == 0) 28 else 45)
                drawArc(-93f, -93f, 93f, 93f, i * 90f + 1, 88f, true, p)
            }
            ring(56f, 1f)
            ring(95f, 1.5f)
            numerals(quarters, 66f, Typeface.MONOSPACE, 15f)
        }
        "studio" -> {
            numerals(quarters, 71f, Typeface.DEFAULT_BOLD, 24f)
            if (c.hours) {
                ink(c.accent)
                drawCircle(-33f, -34f, 9f, p)
                ink(c.ink)
                drawRect(25f, -43f, 41f, -27f, p)
            }
            tickLength = 5f
            heavy = 2f
        }
        "heirloom" -> {
            ring(97f, 1f, c.accent)
            ring(92f, 1f, c.accent)
            ring(61f, 1.5f, c.accent)
            ring(57f, .5f)
            numerals(
                listOf("XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI"),
                73f,
                Typeface.SERIF,
                14f,
            )
            tickLength = 6f
            heavy = 1f
        }
        "quiet" -> {
            outside = 86f
            tickLength = 19f
            heavy = 1.2f
        }
        "isles" -> {
            if (c.hours)
                for (i in 0..11) rotated(i * 30f) {
                    ink(if (i % 3 == 0) c.accent else c.ink, 70)
                    drawRoundRect(-12f, -91f, 12f, -62f, 12f, 12f, p)
                }
            outside = 95f
        }
        "orbit" -> {
            ring(86f, .7f)
            ring(70f, .7f, c.accent)
            ring(48f, .6f, c.ink, 100)
            for (i in 0..2) rotated(i * 60f) {
                ink(c.accent, 100, .8f)
                drawOval(-68f, -29f, 68f, 29f, p)
            }
            outside = 87f
        }
        "fan" -> {
            repeat(24) { i ->
                rotated(15f * i) {
                    ink(c.accent, 22 + (i % 6) * 13)
                    drawPath(
                        Path().apply {
                            moveTo(0f, -29f)
                            lineTo(-10f, -91f)
                            lineTo(8f, -81f)
                            close()
                        },
                        p,
                    )
                }
            }
            tickLength = 14f
            heavy = 1.4f
        }
        "square" -> {
            ink(c.ink, 200, 2f)
            drawRoundRect(-91f, -91f, 91f, 91f, 22f, 22f, p)
            ink(c.accent, 110, 1f)
            drawRoundRect(-66f, -66f, 66f, 66f, 14f, 14f, p)
            outside = 85f
            numerals(quarters, 54f, Typeface.MONOSPACE, 16f)
        }
        "aperture" -> {
            ring(94f, 3f, c.accent)
            ring(87f, .7f)
            ink(c.accent, 110, 3f)
            drawArc(-56f, -56f, 56f, 56f, 28f, 124f, false, p)
            ink(c.ink, 125, 2f)
            drawArc(-54f, -54f, 54f, 54f, 201f, 138f, false, p)
            numerals(listOf("12", "", "", ""), 38f, Typeface.SERIF, 18f)
            outside = 84f
            tickLength = 12f
        }
    }
    for (i in 0 until 60) {
        val hour = i % 5 == 0
        val quarter = i % 15 == 0
        if (if (hour) !c.hours else !c.minutes) continue
        rotated(6f * i) {
            val angle = i * PI / 30
            val r =
                if (c.face == "square") outside / max(abs(sin(angle)), abs(cos(angle))).toFloat()
                else outside
            ink(if (quarter) c.accent else c.ink, if (hour) 255 else 165)
            when {
                !hour && c.face == "rail" -> drawRect(-.55f, -93f, .55f, -84f, p)
                !hour && c.face in listOf("quiet", "studio", "isles", "orbit", "heirloom") ->
                    drawCircle(0f, -r, .73f, p)
                !hour -> drawRect(-.55f, -r, .55f, -r + 4f, p)
                c.face == "isles" -> drawCircle(0f, -76f, if (quarter) 7f else 4f, p)
                c.face == "orbit" ->
                    drawCircle(0f, if (i % 2 == 0) -86f else -70f, if (quarter) 5.6f else 3.2f, p)
                c.face == "reef" && !quarter -> drawCircle(0f, -67f, 4.7f, p)
                c.face == "fan" ->
                    drawPath(
                        Path().apply {
                            moveTo(-4f, -r)
                            lineTo(4f, -r)
                            lineTo(0f, -71f)
                            close()
                        },
                        p,
                    )
                c.face == "quiet" && !quarter -> drawCircle(0f, -r, 1.5f, p)
                else -> drawRoundRect(-heavy, -r, heavy, -r + tickLength, heavy / 2, heavy / 2, p)
            }
        }
    }
}

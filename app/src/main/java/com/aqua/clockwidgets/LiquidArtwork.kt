package com.aqua.clockwidgets

import android.graphics.*
import androidx.core.graphics.withSave
import kotlin.math.*

/** Bend only a user-selected photo. Never access the launcher's wallpaper.
 * A fixed mesh keeps cost independent of the photo resolution. */
internal fun Canvas.refractPhoto(photo: Bitmap, crop: RectF, panel: RectF, depth: Int) {
    val n = 36
    val vertices = FloatArray(2 * (n + 1) * (n + 1))
    var k = 0
    fun warp(v: Float, origin: Float, length: Float): Float {
        val u = (v - origin) / length
        if (u !in 0f..1f) return v
        val edge = min(u, 1 - u)
        val shift = edge * exp(-edge * 12f) * length * depth / 110f
        return v + if (u < .5f) -shift else shift
    }
    for (j in 0..n) for (i in 0..n) {
        vertices[k++] = warp(crop.left + crop.width() * i / n, panel.left, panel.width())
        vertices[k++] = warp(crop.top + crop.height() * j / n, panel.top, panel.height())
    }
    drawBitmapMesh(photo, n, n, vertices, 0, null, 0, Paint(Paint.FILTER_BITMAP_FLAG))
}

/** Material is cached together with the static art. Digits remain native TextClocks. */
internal fun Canvas.drawDrop(c: Config, bounds: RectF, radius: Float) = withSave {
    translate(bounds.left, bounds.top)
    val w = bounds.width()
    val h = bounds.height()
    val s = min(w, h)
    if (s < 2f) return@withSave
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    val amount = c.glassDepth * .01f
    val glass = Catalog[c.face].isGlass
    val clear = c.surface == SurfaceMode.CLEAR
    val scenery = !clear && c.surface != SurfaceMode.PHOTO
    val panel = RectF(0f, 0f, w, h)
    fun tint(color: Int, alpha: Int) = (color and 0xffffff) or (alpha.coerceIn(0, 255) shl 24)
    fun glow(x: Float, y: Float, r: Float, color: Int, alpha: Int) {
        p.shader = RadialGradient(x, y, r, tint(color, alpha), tint(color, 0), Shader.TileMode.CLAMP)
        drawCircle(x, y, r, p)
        p.shader = null
    }
    fun lens(rect: RectF, corner: Float, power: Float) {
        if (power <= 0f) return
        val size = min(rect.width(), rect.height())
        val a = rect.left
        val b = rect.top
        val x = rect.right
        val y = rect.bottom
        val white = Color.WHITE
        fun light(alpha: Int) = tint(white, (alpha * power).roundToInt())
        p.shader = LinearGradient(a, b, x, y,
            intArrayOf(light(92), light(9), light(24), light(0), light(67)),
            floatArrayOf(0f, .32f, .54f, .77f, 1f), Shader.TileMode.CLAMP)
        drawRoundRect(rect, corner, corner, p)
        // Broad inner shade, dispersed reflection, then a hairline specular edge.
        p.style = Paint.Style.STROKE
        for (i in 1..9) {
            val inset = size * .0065f * i
            p.strokeWidth = size * .014f
            p.shader = LinearGradient(a, b, x, y,
                intArrayOf(light(13 - i), tint(c.accent, ((11-i)*power).toInt()),
                    tint(Color.BLACK, ((20-i*2)*power).toInt()), light(17-i)),
                null, Shader.TileMode.CLAMP)
            val r = max(0f, corner - inset)
            drawRoundRect(a+inset, b+inset, x-inset, y-inset, r, r, p)
        }
        p.shader = LinearGradient(a, b, x, y,
            intArrayOf(light(255), light(30), light(170), light(12), light(240)),
            floatArrayOf(0f,.29f,.48f,.64f,1f), Shader.TileMode.CLAMP)
        val line = max(1f, size * .011f)
        p.strokeWidth = line
        val r = max(0f, corner - line/2)
        drawRoundRect(a+line/2, b+line/2, x-line/2, y-line/2, r, r, p)
        p.style = Paint.Style.FILL
        p.shader = null
    }
    if (glass && clear) {
        // A cool translucent scrim keeps white type visible over bright wallpaper.
        p.color = tint(c.bg, (amount * 155).roundToInt())
        drawRoundRect(panel, radius, radius, p)
        p.color = Color.WHITE
    }
    when (c.face) {
        "surge" -> if (scenery) {
            glow(w*.98f, 0f, w*.64f, 0xff6679ff.toInt(), 155)
            glow(0f, h*.95f, w*.55f, 0xff00fff1.toInt(), 162)
            repeat(3) { i ->
                val offset = i * h * .065f
                val path = Path().apply {
                    moveTo(-w*.05f, h*.6f + offset)
                    cubicTo(w*.28f,h*1.41f + offset,w*.65f,h*.16f + offset,w*1.05f,h*.66f + offset)
                    lineTo(w*1.05f, h*1.2f); lineTo(-w*.05f,h*1.2f); close()
                }
                p.shader = LinearGradient(0f,h*.45f,0f,h, tint(c.accent, 112-i*24),
                    tint(c.bg, 82), Shader.TileMode.CLAMP)
                drawPath(path, p)
                p.shader = null
            }
        }
        "twinpool" -> {
            if (scenery) {
                glow(w*.17f, h, s, 0xffc65db8.toInt(), 128)
                glow(w*.91f, 0f, s, 0xff938aff.toInt(), 152)
            }
            val inset = .045f*s
            for (i in 0..1) {
                val x = i * .5f * w
                val pane = RectF(x + inset, inset, x + .5f*w - inset, h-inset)
                lens(pane, min(radius, pane.width()*.45f), amount)
            }
        }
        "cascade" -> if (scenery) {
            for (i in 0..3) {
                glow(w*(.3f+i*.22f), h*(1.15f-i*.39f), s*.62f, c.accent, 68)
            }
            p.style = Paint.Style.STROKE
            for (i in 0..8) {
                p.color = tint(c.accent, 100 - i*10)
                p.strokeWidth = s*.012f
                drawCircle(w*.91f, h*.8f, s*(.28f + i*.055f), p)
            }
            p.style = Paint.Style.FILL
            p.color = Color.WHITE
        }
        "puff" -> if (scenery) {
            p.color = tint(c.accent, 28)
            drawCircle(w*.94f, h*.2f, s*.41f, p)
            p.color = tint(c.accent, 21)
            drawCircle(0f, h, s*.52f, p)
        }
        "duet" -> if (scenery) {
            p.color = tint(c.accent, 32)
            if (w > h*1.38f) drawRoundRect(w*.51f, s*.05f, w-s*.05f, h-s*.05f, s*.4f,s*.4f,p)
            else drawRoundRect(s*.05f,h*.51f,w-s*.05f,h-s*.05f,s*.23f,s*.23f,p)
        }
        "almond" -> if (scenery && w > h*1.8f && (c.date || c.weekday)) {
            p.color = tint(c.accent, 28)
            drawRoundRect(w*.68f,h*.09f,w*.965f,h*.91f,s*.22f,s*.22f,p)
        }
        "daybreak" -> if (scenery) {
            glow(w*.74f, h*1.03f, s, c.accent, 139)
            p.color = tint(c.accent, 84)
            drawCircle(w*.74f,h*1.13f,s*.42f,p)
            p.color = tint(c.ink, 95)
            drawRect(0f,h*.86f,w,h*.868f,p)
        }
    }
    if (glass) lens(panel, radius, amount)
}

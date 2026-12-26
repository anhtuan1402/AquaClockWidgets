package com.aqua.clockwidgets

import android.graphics.*
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextClock
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class DigitalSheetTest {
    @Test fun glassAndSoftDigits() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val density = ctx.resources.displayMetrics.density
        val sheet = Bitmap.createBitmap(1440, 1640, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, 1440f, 1640f,
            intArrayOf(0xff6ba1be.toInt(), 0xff213b62.toInt(), 0xff702d58.toInt()), null, Shader.TileMode.CLAMP)
        canvas.drawPaint(paint)
        paint.shader = null
        paint.color = Color.WHITE
        paint.textSize = 28f
        paint.textAlign = Paint.Align.CENTER
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            DigitalDrop.featured.forEachIndexed { i, face ->
                val square = face.id == "duet" || face.id == "cascade"
                val box = if (square) Box(144, 144) else Box(296, 136)
                val width = (box.w * density).toInt()
                val height = (box.h * density).toInt()
                val remote = Renderer(ctx, face.defaults(), box).render()
                scenario.onActivity { activity ->
                    val parent = activity.findViewById<ViewGroup>(android.R.id.content)
                    val root = remote.apply(ctx, parent)
                    parent.addView(root, FrameLayout.LayoutParams(width, height))
                    try {
                        root.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY))
                        root.layout(0, 0, width, height)
                        assertNotNull(root.findViewById<TextClock>(R.id.clock))
                        val x = (i%2)*720f + 360f
                        val y = (i/2)*410f
                        canvas.save()
                        val scale = 300f/height
                        canvas.translate(x-width*scale/2, y+26f)
                        canvas.scale(scale, scale)
                        root.draw(canvas)
                        canvas.restore()
                        canvas.drawText(ctx.getString(face.name), x, y+371f, paint)
                    } finally {
                        parent.removeView(root)
                    }
                }
            }
        }
        File(ctx.cacheDir, "digital.png").outputStream().use {
            assertTrue(sheet.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
        sheet.recycle()
    }
}

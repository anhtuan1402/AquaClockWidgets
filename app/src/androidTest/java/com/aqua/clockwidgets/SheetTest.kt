package com.aqua.clockwidgets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class SheetTest {
    @Test
    fun contactSheets() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            val dp = context.resources.displayMetrics.density
            for (box in listOf(Box(144, 144), Box(296, 105), Box(68, 68), Box(145, 145))) {
                val columns = 8
                val rows = (Catalog.all.size + columns - 1) / columns
                val sheet = Bitmap.createBitmap(columns * 280, rows * 250, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(sheet)
                canvas.drawColor(0xffb9b8b4.toInt())
                val namePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xff232528.toInt()
                    textSize = 17f
                    textAlign = android.graphics.Paint.Align.CENTER
                }
                val width = (box.w * dp).toInt()
                val height = (box.h * dp).toInt()
                val scale = minOf(264f / width, 216f / height)
                Catalog.all.forEachIndexed { i, face ->
                    val rv = Renderer(context, face.defaults(), box, desk = box.w == 145).render()
                    scenario.onActivity { activity ->
                        val parent = activity.findViewById<ViewGroup>(android.R.id.content)
                        val root = rv.apply(context, parent)
                        parent.addView(root, FrameLayout.LayoutParams(width, height))
                        root.measure(
                            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
                        )
                        root.layout(0, 0, width, height)
                        canvas.save()
                        canvas.translate(
                            (i % columns) * 280 + (280 - width * scale) / 2,
                            (i / columns) * 250 + (220 - height * scale) / 2,
                        )
                        canvas.scale(scale, scale)
                        root.draw(canvas)
                        canvas.restore()
                        canvas.drawText(context.getString(face.name), (i % columns) * 280f + 140f,
                            (i / columns) * 250f + 242f, namePaint)
                        parent.removeView(root)
                    }
                }
                val out = File(context.cacheDir, "sheet-${box.w}.png")
                out.outputStream().use {
                    assertTrue(sheet.compress(Bitmap.CompressFormat.PNG, 100, it))
                }
                sheet.recycle()
            }
        }
    }
}

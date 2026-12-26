package com.aqua.clockwidgets

import android.os.Parcel
import android.widget.FrameLayout
import android.widget.TextClock
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test

class HostTest {
    @Test
    fun renderSizes() {
        val inst = InstrumentationRegistry.getInstrumentation()
        val context = inst.targetContext
        var peak = 0
        Catalog.all.forEach { face ->
            commonSizes.map(::sizeFor).forEach { box ->
                val view = Renderer(context, face.defaults(), box).render()
                val parcel = Parcel.obtain()
                view.writeToParcel(parcel, 0)
                peak = maxOf(peak, parcel.dataSize())
                parcel.setDataPosition(0)
                val copy = android.widget.RemoteViews.CREATOR.createFromParcel(parcel)
                parcel.recycle()
                inst.runOnMainSync {
                    val frame = FrameLayout(context)
                    val child = copy.apply(context, frame)
                    copy.reapply(context, child)
                    if (!face.analog) assertNotNull(child.findViewById<TextClock>(R.id.clock))
                    else assertNotNull(child.findViewById<android.view.View>(R.id.hands))
                }
            }
        }
        android.util.Log.i("AquaTest", "peak parcel $peak bytes")
        assertTrue(peak < 1000000)
    }

    @Test
    fun liveSecondsAndCompactWordFallback() {
        val inst = InstrumentationRegistry.getInstrumentation()
        val context = inst.targetContext
        fun clocks(view: android.view.View): List<TextClock> =
            when (view) {
                is TextClock -> listOf(view)
                is android.view.ViewGroup -> (0 until view.childCount).flatMap { clocks(view.getChildAt(it)) }
                else -> emptyList()
            }
        inst.runOnMainSync {
            fun patterns(c: Config, box: Box): List<String> {
                val frame = FrameLayout(context)
                val root = Renderer(context, c, box).render().apply(context, frame)
                return clocks(root).map { it.format24Hour.toString() }
            }
            val c = Config("tidal", seconds = true, format = Format.H24, date = false, weekday = false)
            assertTrue(patterns(c, Box(288, 144)).any { it.contains("ss") })
            assertFalse(patterns(c, Box(68, 68)).any { it.contains("ss") })
            assertFalse(patterns(c, Box(300, 42)).any { it.contains("ss") })
            val words = Config("words", format = Format.H24, date = false, weekday = false)
            assertTrue(patterns(words, Box(68, 68)).contains("HH:mm"))
            assertTrue(patterns(words, Box(144, 144)).containsAll(listOf("HH", "mm")))
        }
    }

    @Test
    fun dynamicResolutionPreservesSourceConfig() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = Config("tidal", dynamic = true, ink = 0xff123456.toInt())
        val effective = context.resolve(source)
        assertTrue(source.dynamic)
        assertEquals(0xff123456.toInt(), source.ink)
        if (android.os.Build.VERSION.SDK_INT < 31) {
            assertFalse(effective.dynamic)
            assertEquals(source.ink, effective.ink)
        } else {
            assertTrue(effective.dynamic)
        }
    }
}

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
}

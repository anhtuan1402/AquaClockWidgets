package com.aqua.clockwidgets

import android.appwidget.AppWidgetManager
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import org.junit.Assert.*
import org.junit.Test

class LifecycleOptionsTest {
    @Test
    fun undefinedOrInvalidOptionsFallbackToBoundedLegacySizes() {
        val options = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, -1)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, Int.MAX_VALUE)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 68)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 144)
            if (Build.VERSION.SDK_INT >= 31) {
                putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, arrayListOf<SizeF>())
            }
        }
        assertEquals(listOf(Box(144, 144), Box(1200, 68)), options.sizes())
    }

    @Test
    fun responsiveSizesDeduplicateAndBound() {
        if (Build.VERSION.SDK_INT < 31) return
        val options = Bundle().apply {
            putParcelableArrayList(
                AppWidgetManager.OPTION_APPWIDGET_SIZES,
                arrayListOf(SizeF(0f, 0f), SizeF(68f, 68f), SizeF(68f, 68f), SizeF(0.1f, 48f),
                    SizeF(3000f, 144f), SizeF(144f, 144f), SizeF(296f, 296f)),
            )
        }
        assertEquals(listOf(Box(68, 68), Box(24, 48), Box(1200, 144), Box(144, 144)), options.sizes())
    }
}

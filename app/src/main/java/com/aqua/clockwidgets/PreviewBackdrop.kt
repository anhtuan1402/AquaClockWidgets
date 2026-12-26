package com.aqua.clockwidgets

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path

/** Demo wallpaper for placing translucent clocks, outside the RemoteViews hierarchy. */
internal fun Modifier.previewBackdrop(face: Face, alternate: Boolean = false) = drawWithCache {
    val w = size.width
    val h = size.height
    val warm = alternate || face.id == "twinpool" || face.id == "daybreak"
    val base = Brush.linearGradient(if (warm)
        listOf(Color(0xff261a46),Color(0xff873d79),Color(0xfff69c79))
        else listOf(Color(0xff102951),Color(0xff36649a),Color(0xff45baba)))
    val glow = Brush.radialGradient(
        listOf(if (warm) Color(0xffffcbb5) else Color(0xff94f6de), Color.Transparent),
        Offset(w*.14f, h*.18f), maxOf(w*.65f,h*.55f,1f))
    val ribbon = Path().apply {
        moveTo(0f,h*.81f)
        cubicTo(w*.33f,h*.91f,w*.6f,h*.12f,w,0f)
        lineTo(w,h)
        lineTo(0f,h)
        close()
    }
    val silk = Brush.linearGradient(if (warm)
        listOf(Color(0xffff9d8a),Color(0xff583065),Color(0xffb862b6))
        else listOf(Color(0xff5377d7),Color(0xff192e60),Color(0xff42d5ca)),
        Offset(w*.4f,h), Offset(w,h*.12f))
    val sheen = Brush.radialGradient(listOf(Color(0x9fffffff),Color.Transparent),
        Offset(w*.92f,h*.05f), maxOf(h*.71f,1f))
    onDrawBehind {
        drawRect(base)
        drawRect(glow)
        drawPath(ribbon, silk)
        drawRect(sheen)
    }
}

package com.aqua.clockwidgets

import android.graphics.*
import androidx.compose.foundation.Canvas as SurfaceCanvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.graphics.withSave
import kotlin.math.*

/** 100 unit grid. Shared by the forecast and the compact host raster. */
class WeatherArt {
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeJoin=Paint.Join.ROUND
        strokeCap=Paint.Cap.ROUND
    }
    private val shape=Path()
    fun draw(c:Canvas,x:Float,y:Float,size:Float,code:Int?,day:Boolean,family:Int,mono:Int) {
        if(size<=0) return
        c.withSave {
            translate(x,y);scale(size/100f,size/100f)
            fun pen(color:Int,width:Float=0f,shine:Int=Color.WHITE) {
                ink.shader=null
                ink.color=if(family==3 || family==1) mono else color
                ink.style=if(width>0 || family==1) Paint.Style.STROKE else Paint.Style.FILL
                ink.strokeWidth=if(width>0) width else 4.5f
                if(family==0 && width==0f) ink.shader=LinearGradient(32f,16f,62f,84f,shine,color,Shader.TileMode.CLAMP)
            }
            if(code==null) {
                pen(mono,6f);drawLine(35f,50f,65f,50f,ink)
                return@withSave
            }
            val snow=code in 71..77 || code==85 || code==86
            val wet=code>=51
            if(code<3 || !day) withSave {
                translate(if(code==0) 50f else 35f,if(code==0) 50f else 35f)
                if(code!=0) scale(.73f,.73f)
                if(day) {
                    pen(0xffffa20a.toInt(),5f)
                    repeat(8) { drawLine(0f,34f,0f,42f,ink);rotate(45f) }
                    pen(0xffff9718.toInt(),shine=0xffffed78.toInt())
                    drawCircle(0f,0f,25f,ink)
                } else {
                    shape.reset();shape.moveTo(9f,-34f)
                    shape.cubicTo(-46f,-31f,-39f,54f,29f,24f)
                    shape.cubicTo(4f,23f,-12f,-11f,9f,-34f);shape.close()
                    pen(0xff989bf5.toInt(),shine=0xfffff5b5.toInt());drawPath(shape,ink)
                    pen(0xffeffaff.toInt(),4f);drawLine(21f,-19f,21f,-7f,ink);drawLine(15f,-13f,27f,-13f,ink)
                }
            }
            if(code==0) return@withSave
            withSave {
                if(wet || code>=45) translate(0f,-10f)
                shape.reset();shape.moveTo(24f,75f)
                shape.cubicTo(2f,75f,0f,44f,26f,42f)
                shape.cubicTo(30f,13f,73f,11f,76f,45f)
                shape.cubicTo(100f,45f,99f,75f,77f,75f);shape.close()
                pen(if(wet)0xff7996bd.toInt() else 0xff9ccbea.toInt(),shine=0xfff7ffff.toInt())
                drawPath(shape,ink)
                if(family==0) { pen(0xcfffffff.toInt(),2.5f);drawPath(shape,ink) }
            }
            when {
                code>=95 -> {
                    pen(0xffffba25.toInt(),shine=0xfffffa82.toInt())
                    shape.reset();shape.moveTo(48f,48f);shape.lineTo(34f,74f);shape.lineTo(48f,74f)
                    shape.lineTo(43f,96f);shape.lineTo(69f,63f);shape.lineTo(55f,63f);shape.lineTo(64f,48f)
                    shape.close();drawPath(shape,ink)
                }
                snow -> {
                    pen(0xff79dafe.toInt(),3.3f)
                    for(j in 0..2) withSave {
                        translate(26f+j*24,80f+j%2*6)
                        repeat(3) {drawLine(-7f,0f,7f,0f,ink);rotate(60f)}
                    }
                }
                wet -> {
                    pen(0xff55bcff.toInt(),5.5f)
                    val count=if(code in listOf(65,67,82)) 5 else 3
                    for(j in 0 until count) {
                        val left=29f+j*48f/(count-1)
                        drawLine(left,74f,left-5f,if(code<60)80f else 86f+j%2*7,ink)
                    }
                }
                code>=45 -> {pen(0xffbadaf2.toInt(),5f);drawLine(14f,76f,72f,76f,ink);drawLine(34f,87f,85f,87f,ink)}
            }
        }
    }
}

@Composable
fun WeatherGlyph(code:Int?,day:Boolean,family:Int,dpSize:Int) {
    val title=skyLabel(code,localLanguage().language=="vi",!day)
    val color=if(dpSize>50) Color.WHITE else MaterialTheme.colorScheme.onSurface.toArgb()
    val art=remember { WeatherArt() }
    SurfaceCanvas(Modifier.size(dpSize.dp).semantics {contentDescription=title}) {
        art.draw(drawContext.canvas.nativeCanvas,0f,0f,size.minDimension,code,day,family,color)
    }
}

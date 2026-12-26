package com.aqua.clockwidgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.format.DateTimeFormatter
import kotlin.math.*

/** Draw only when the card or the forecast changes. No per-frame weather loop. */
fun Modifier.skyScene(point:Point,theme:Int) = drawWithCache {
    val w=size.width
    val h=size.height
    val night=point.day==false
    val code=point.code ?: 0
    val glow=Brush.radialGradient(listOf(if(night) Color(0x609987ff) else Color(0x68b4fbff),
        Color.Transparent),Offset(.83f*w,.21f*h),max(1f,w*.5f))
    val haze=Brush.verticalGradient(listOf(Color.Transparent,Color(0x44132348)))
    val ridges=(0..2).map { n ->
        Path().apply {
            moveTo(0f,h)
            lineTo(0f,h*(.73f+n*.08f))
            cubicTo(w*.31f,h*(.48f+n*.16f),w*.55f,h*(1.14f-n*.21f),w,h*(.49f+n*.14f))
            lineTo(w,h); close()
        }
    }
    onDrawBehind {
        if(theme!=3) {
            drawRect(glow)
            if(theme==6 || night || code>=51) for(i in 1..40) {
                val x=((i*79)%101)*w/101f
                val y=((i*107)%83)*h/83f
                val ink=Color.White.copy(alpha=if(theme==6).09f else .23f)
                if(code in 51..67 || code in 80..82 || code>=95)
                    drawLine(ink,Offset(x,y),Offset(x-w*.011f,y+h*.06f),1.dp.toPx())
                else drawCircle(ink,(.45f+i%3*.35f).dp.toPx(),Offset(x,y))
            }
            ridges.forEachIndexed { i,path ->
                drawPath(path,if(i==0) Color(0x19edffff) else Color(0x26121d39))
            }
            drawRect(haze)
        }
    }
}

@Composable
fun DayArc(f:Forecast,d:Outlook,now:Long) {
    val rise=d.rise ?: return
    val set=d.set ?: return
    if(set<=rise) return
    val tone=MaterialTheme.colorScheme.primary
    val axis=MaterialTheme.colorScheme.outlineVariant
    val progress=((now-rise).toFloat()/(set-rise)).coerceIn(0f,1f)
    Column(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=6.dp)) {
        Text(stringResource(R.string.wx_sun),style=MaterialTheme.typography.titleMedium)
        Canvas(Modifier.fillMaxWidth().height(86.dp)) {
            val w=size.width
            val h=size.height
            val left=w*.06f
            val top=h*.18f
            val base=h*.88f
            val dims=Size(w*.88f,2*(base-top))
            drawLine(axis,Offset(0f,base),Offset(w,base),2.dp.toPx())
            drawArc(axis,180f,180f,false,Offset(left,top),dims,style=Stroke(2.dp.toPx()))
            drawArc(tone,180f,180f*progress,false,Offset(left,top),dims,style=Stroke(3.dp.toPx(),cap=StrokeCap.Round))
            if(now in rise..set) drawCircle(tone,7.dp.toPx(),Offset(w*.5f-w*.44f*cos(PI*progress).toFloat(),
                base-(base-top)*sin(PI*progress).toFloat()))
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
            Text(f.clock(rise))
            Text(f.at(now).format(DateTimeFormatter.ofPattern("HH:mm z")),style=MaterialTheme.typography.labelMedium)
            Text(f.clock(set))
        }
    }
}

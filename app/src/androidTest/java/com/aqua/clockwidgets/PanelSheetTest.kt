package com.aqua.clockwidgets

import android.graphics.*
import android.os.Parcel
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextClock
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import org.junit.Test
import org.junit.Assert.*

/** Run only on a test profile with non-private forecast and diary data. */
class PanelSheetTest {
    private val inst=InstrumentationRegistry.getInstrumentation()
    private val context=inst.targetContext
    private fun save(bitmap:Bitmap,name:String) {
        File(context.cacheDir,name+".png").outputStream().use {
            assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,it))
        }
        bitmap.recycle()
    }
    @Test fun glyphs() {
        val b=Bitmap.createBitmap(1680,960,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(b)
        canvas.drawColor(0xff18293b.toInt())
        val art=WeatherArt()
        for(row in 0..7) {
            listOf(0,1,2,3,45,51,61,65,71,80,82,85,95,99).forEachIndexed { i,code ->
                art.draw(canvas,i*120f,row*120f,112f,code,row%2==0,row/2,Color.WHITE)
            }
        }
        save(b,"sky-icons")
    }
    @Test fun panelContactSheets() {
        val dp=context.resources.displayMetrics.density
        for(group in listOf(Collection.SKY,Collection.DATES,Collection.SMART))
            for(box in listOf(Box(296,144),Box(296,296))) for(dark in listOf(false,true)) {
                val faces=PanelCatalog.faces.filter {it.group==group}
                val bitmap=Bitmap.createBitmap(1560,faces.size/4*420,Bitmap.Config.ARGB_8888)
                val canvas=Canvas(bitmap)
                canvas.drawColor(if(dark)0xff112031.toInt() else 0xffc9dfef.toInt())
                val paint=Paint(Paint.ANTI_ALIAS_FLAG).apply {color=if(dark)Color.WHITE else Color.BLACK;textSize=19f}
                faces.forEachIndexed { i,face ->
                    val config=face.defaults()
                    val parcel=Parcel.obtain()
                    val copy=try {
                        Renderer(context,config,box).render().writeToParcel(parcel,0)
                        parcel.setDataPosition(0)
                        RemoteViews.CREATOR.createFromParcel(parcel)
                    } finally {parcel.recycle()}
                    inst.runOnMainSync {
                        val root=copy.apply(context,FrameLayout(context))
                        copy.reapply(context,root)
                        val w=(box.w*dp).toInt()
                        val h=(box.h*dp).toInt()
                        root.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),
                            View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY))
                        root.layout(0,0,w,h)
                        if(Module.TIME in config.panel.parts)assertNotNull(root.findViewById<TextClock>(R.id.clock))
                        canvas.save()
                        canvas.translate(i%4*390f+15,i/4*420f+12)
                        canvas.drawText(context.getString(face.name),0f,388f,paint)
                        canvas.scale(360f/w,360f/w)
                        root.draw(canvas)
                        canvas.restore()
                    }
                }
                save(bitmap,"panel-$group-${box.h}-$dark")
            }
    }
}

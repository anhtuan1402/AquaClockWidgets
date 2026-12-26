package com.aqua.clockwidgets

import android.content.Context
import android.graphics.*
import android.os.BatteryManager
import androidx.core.graphics.withSave
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.*

class PanelArt(val context:Context,val c:Config,val locale:Locale) {
    private var ink=c.ink
    private val local=androidx.core.content.ContextCompat.getContextForLanguage(context)
    val p=c.panel
    val style=PanelCatalog.specs[c.face]?.pattern ?: Pattern.STACK
    val vi=locale.language=="vi"
    val now=Instant.now().epochSecond
    val forecast=if(p.usesWeather) context.aqua.weather.cached(p.city) else null
    val brush=Paint(Paint.ANTI_ALIAS_FLAG)
    private val weatherArt=WeatherArt()
    private val text=mutableListOf<String>()
    val description get() = text.joinToString(", ")
    val us=p.imperial
    val today=LocalDate.now(VietCalendar.zone).let { if(it.year in 1900..2100) it else LocalDate.of(it.year.coerceIn(1900,2100),1,1) }
    lateinit var canvas:Canvas
    var w=0f
    var h=0f
    fun label(value:String,x:Float,y:Float,width:Float,height:Float,color:Int=ink,bold:Boolean=false) {
        if(value.isBlank() || width<1 || height<1) return
        text.add(value)
        brush.reset();brush.isAntiAlias=true;brush.color=color
        brush.typeface=if(bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        brush.textAlign=Paint.Align.CENTER
        brush.textSize=100f
        brush.textSize=min(height*.84f,width*96f/brush.measureText(value).coerceAtLeast(1f))
        canvas.drawText(value,x,y-(brush.ascent()+brush.descent())*.5f,brush)
    }
    fun title(value:String) = label(value,w/2,h/2,w,h,ink,true)
    fun pair(a:String,b:String) {
        if(h<37 || w>h*4) title("$a  $b")
        else { label(a,w*.5f,h*.22f,w,h*.34f,c.accent);label(b,w*.5f,h*.68f,w,h*.58f,ink,true) }
    }
    fun line(x:Float,y:Float,x2:Float,y2:Float,width:Float,color:Int) {
        brush.reset();brush.isAntiAlias=true;brush.color=color;brush.strokeWidth=width;brush.strokeCap=Paint.Cap.ROUND
        canvas.drawLine(x,y,x2,y2,brush)
    }
    fun layer(base:Bitmap,scale:Float,m:Measure,cells:List<Cell>):Bitmap {
        val image=base.copy(Bitmap.Config.ARGB_8888,true)
        canvas=Canvas(image)
        canvas.scale(scale,scale)
        canvas.translate(m.pad.toFloat(),m.pad.toFloat())
        if(style in listOf(Pattern.GLASS,Pattern.ICE,Pattern.ISLAND)) {
            val area=RectF(-3f,-3f,m.width+3f,m.height+3f)
            brush.shader=LinearGradient(0f,0f,area.width(),area.height(),
                intArrayOf(0x50ffffff,0x07ffffff,0x20ffffff,0x04ffffff),null,Shader.TileMode.CLAMP)
            canvas.drawRoundRect(area,c.radius.toFloat(),c.radius.toFloat(),brush)
            brush.shader=null;brush.style=Paint.Style.STROKE;brush.strokeWidth=1f;brush.color=0x6affffff
            canvas.drawRoundRect(area,c.radius.toFloat(),c.radius.toFloat(),brush)
        }
        for(cell in cells) canvas.withSave {
            ink=if(c.dynamic)c.ink else p.colors[cell.part] ?: c.ink
            translate(cell.x.toFloat(),cell.y.toFloat())
            w=cell.w.toFloat();h=cell.h.toFloat()
            clipRect(0f,0f,w,h)
            if(style==Pattern.GRID || style==Pattern.ICE) {
                brush.reset();brush.isAntiAlias=true;brush.color=0x18ffffff
                drawRoundRect(0f,0f,w,h,14f,14f,brush)
            }
            if(cell.part==Module.TIME) return@withSave
            if(cell.part in Panel.weatherParts) drawForecast(cell.part)
            else when(cell.part) {
                Module.BATTERY -> {
                    val level=context.getSystemService(BatteryManager::class.java)?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                    val stamp=Instant.ofEpochSecond(now).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm",locale))
                    pair((if(vi) "Pin · " else "Battery · ")+stamp,level?.takeIf {it in 0..100}.percent())
                }
                Module.NOTE -> title(p.note)
                else -> drawDates(cell.part)
            }
        }
        return image
    }
    private fun dial(name:String,value:String,ratio:Float?,angle:Int?=null) {
        if(style!=Pattern.DIAL || min(w,h)<55) {pair(name,value);return}
        val r=min(w,h)*.39f
        val arc=RectF(w/2-r,h/2-r,w/2+r,h/2+r)
        brush.reset();brush.isAntiAlias=true;brush.style=Paint.Style.STROKE;brush.strokeCap=Paint.Cap.ROUND
        brush.strokeWidth=r*.104f;brush.color=0x44ffffff
        canvas.drawArc(arc,145f,250f,false,brush)
        brush.color=c.accent
        if(ratio!=null) canvas.drawArc(arc,145f,250f*ratio.coerceIn(0f,1f),false,brush)
        if(angle!=null) canvas.withSave {rotate(angle.toFloat(),w/2,h/2);line(w/2,h/2-r*1.06f,w/2,h/2-r*.72f,4f,c.accent)}
        label(value,w/2,h*.48f,r*1.64f,r*.86f,ink,true)
        label(name,w/2,h*.8f,w*.84f,h*.21f,c.accent)
    }
    private fun drawForecast(mod:Module) {
        val f=forecast
        if(f==null) {
            if(mod==p.parts.firstOrNull {it in Panel.weatherParts}) {
                val iw=min(w*.32f,h)
                weatherArt.draw(canvas,0f,(h-iw)/2,iw,null,true,p.icon,ink)
                label(local.getString(R.string.wx_empty),(w+iw)/2,h/2,w-iw,h)
            }
            return
        }
        val current=f.current
        val day=f.daily(now).firstOrNull()
        val hourly=f.upcoming(now)
        val days=f.daily(now).take(p.days)
        val stale=f.stale(now)
        val stamp=f.at(f.fetched).format(DateTimeFormatter.ofPattern("d/M HH:mm",locale))
        if(mod==p.parts.firstOrNull {it in Panel.weatherParts}) {
            val value=if(stale) (if(vi)"Đã lưu " else "Saved ")+stamp else if(w>=116) "Open-Meteo · "+f.clock(f.fetched) else f.clock(f.fetched)
            val sh=min(13f,h*.27f)
            h-=sh
            label(value,w/2,h+sh/2,w,sh,c.accent)
        }
        when(mod) {
            Module.CITY -> title(f.place.name.substringBefore(','))
            Module.WEATHER -> {
                val temp=current.temp.temp(us)
                val sky=skyLabel(current.code,vi,current.day==false)
                val extra=if(p.range && day!=null)" ↑"+day.high.temp(us)+" ↓"+day.low.temp(us) else ""
                if(style==Pattern.HERO) {title(temp);return}
                if(style==Pattern.ORB) {
                    val r=min(w,h)*.49f
                    brush.reset();brush.isAntiAlias=true;brush.color=0x28ffffff
                    canvas.drawCircle(w/2,h/2,r,brush)
                    weatherArt.draw(canvas,w/2-r*.46f,h/2-r*.89f,r*.92f,current.code,current.day!=false,p.icon,ink)
                    label(temp,w/2,h/2+r*.42f,r*1.5f,r*.8f,ink,true)
                    return
                }
                val iw=min(w*.42f,h)
                weatherArt.draw(canvas,0f,(h-iw)/2,iw,current.code,current.day!=false,p.icon,ink)
                val show=p.labels && h>=33 && style!=Pattern.PILL
                label(temp,(w+iw)/2,if(show)h*.34f else h*.5f,w-iw,if(show)h*.72f else h,ink,true)
                if(show)label(sky+extra,(w+iw)/2,h*.84f,w-iw,h*.3f,c.accent)
            }
            Module.AIR -> dial("US AQI",f.air?.aqi?.toString() ?: "—",f.air?.aqi?.div(300f))
            Module.WIND -> dial((current.direction?.let {"$it°"} ?: local.getString(R.string.wx_wind)),current.wind.speed(us),null,current.direction)
            Module.HUMIDITY -> pair(local.getString(R.string.wx_humidity),current.humidity.percent())
            Module.DETAILS -> pair(local.getString(R.string.wx_feel)+" "+current.feel.temp(us),current.pressure.unit(" hPa"))
            Module.UV -> dial("UV max",day?.uv.unit(""),day?.uv?.toFloat()?.div(11f))
            Module.SUN -> {
                val sunrise=day?.rise;val sunset=day?.set
                dial(local.getString(R.string.wx_sun),f.clock(sunrise)+" · "+f.clock(sunset),
                    if(sunrise!=null && sunset!=null && sunset>sunrise)(now-sunrise).toFloat()/(sunset-sunrise) else null)
            }
            Module.RANGE, Module.DAILY -> {
                if(days.isEmpty()) {title("—");return}
                val isList=mod==Module.RANGE || style==Pattern.LIST
                val list=days.take(if(isList)max(1,(h/19).toInt()) else max(1,(w/38).toInt()))
                val lo=list.mapNotNull {it.low}.minOrNull() ?: 0.0
                val range=((list.mapNotNull {it.high}.maxOrNull() ?: lo)-lo).coerceAtLeast(1.0)
                val cw=w/list.size
                val rh=h/list.size
                for((i,d) in list.withIndex()) {
                    val x=cw*(i+.5f)
                    val y=rh*(i+.5f)
                    val name=LocalDate.parse(d.date).dayOfWeek.getDisplayName(TextStyle.SHORT,locale)
                    if(isList) {
                        label(name,w*.105f,y,w*.19f,rh*.78f)
                        label(d.low.temp(us),w*.32f,y,w*.2f,rh*.78f)
                        label(d.high.temp(us),w*.89f,y,w*.2f,rh*.78f)
                        if(d.low!=null && d.high!=null && mod==Module.RANGE) {
                            fun pos(v:Double)=w*(.46f+.3f*((v-lo)/range).toFloat())
                            line(pos(d.low),y,pos(d.high),y,4f,c.accent)
                        } else {
                            val iw=min(w*.18f,rh)
                            weatherArt.draw(canvas,w*.6f-iw/2,y-iw/2,iw,d.code,true,p.icon,ink)
                        }
                    } else {
                        label(name,x,h*.14f,cw,h*.27f)
                        val iw=min(cw*.8f,h*.42f)
                        weatherArt.draw(canvas,x-iw/2,h*.48f-iw/2,iw,d.code,true,p.icon,ink)
                        label(d.high.temp(us)+" "+d.low.temp(us),x,h*.84f,cw*.94f,h*.29f,c.accent)
                    }
                }
            }
            Module.RAIN,Module.HOURLY -> {
                val list=hourly.take(min(p.hours,max(1,(w/33).toInt())))
                if(list.isEmpty()) {title("—");return}
                val cw=w/list.size
                val lo=list.mapNotNull {it.temp}.minOrNull() ?: 0.0
                val span=((list.mapNotNull {it.temp}.maxOrNull() ?: lo)-lo).coerceAtLeast(1.0)
                var prev:Float?=null
                for((i,v) in list.withIndex()) {
                    val x=cw*(i+.5f)
                    label(f.clock(v.time),x,h*.12f,cw*.93f,h*.24f)
                    if(mod==Module.RAIN) {
                        v.rain?.let { line(x,h*.66f,x,h*(.66f-.34f*it/100),min(8f,cw*.23f),c.accent) }
                    } else if(style==Pattern.CURVE) {
                        val y=v.temp?.let {h*(.64f-.33f*((it-lo)/span).toFloat())}
                        if(y!=null) { prev?.let {line(x-cw,it,x,y,2f,c.accent)};line(x,y,x+.1f,y,5f,ink) }
                        prev=y
                    } else {
                        val iw=min(cw*.8f,h*.45f)
                        weatherArt.draw(canvas,x-iw/2,h*.46f-iw/2,iw,v.code,v.day!=false,p.icon,ink)
                    }
                    label(if(mod==Module.RAIN)v.rain.percent() else v.temp.temp(us)+if(p.rain && cw>54) " "+v.rain.percent() else "",
                        x,h*.84f,cw*.95f,h*.28f,c.accent,true)
                }
            }
            else -> Unit
        }
    }
    private fun drawDates(mod:Module) {
        val lunar=VietCalendar.lunar(today)
        val civil=context.diary.getBoolean("civil",true)
        val date=today.format(DateTimeFormatter.ofPattern("EEE, d MMM",locale))
        val holiday=VietCalendar.holiday(today,civil,vi)
        when(mod) {
            Module.DATE -> when {
                style==Pattern.HERO -> pair(today.format(DateTimeFormatter.ofPattern("EEEE · MMM",locale)),today.dayOfMonth.toString())
                else -> title(date)
            }
            Module.LUNAR -> when {
                c.face=="dates_term" -> pair(date,VietCalendar.term(today))
                style==Pattern.TALL -> pair((if(vi)"Tháng ${lunar.traditional()}" else "Month ${lunar.month}")+
                    " · "+lunar.yearName,lunar.day.toString())
                style==Pattern.STACK -> pair(lunar.yearName+" · "+VietCalendar.dayName(today),lunar.short(vi))
                else -> title((if(vi)"Âm " else "Lunar ")+lunar.short(vi))
            }
            Module.HOLIDAY -> {
                val tet=c.face=="dates_tet"
                val next=if(tet) VietCalendar.next(today,tet=true)
                    else (0L..385L).asSequence().map { today.plusDays(it) }.firstOrNull {
                        it.year<=2101 && (VietCalendar.holiday(it,civil,vi)!=null || context.annual(it).isNotBlank())
                    } ?: today
                val name=if(tet)"Tết" else context.annual(next).ifBlank { VietCalendar.holiday(next,civil,vi).orEmpty() }
                val remaining=next.toEpochDay()-today.toEpochDay()
                if(remaining==0L) title(name) else pair(name,"$remaining "+if(vi)"ngày" else "days")
            }
            Module.EVENTS -> title(context.noteFor(today).lineSequence().first().take(36).ifBlank {
                context.annual(today).ifBlank { holiday ?: VietCalendar.term(today) }
            })
            Module.MOON -> {
                val age=(lunar.day-1).toFloat()/lunar.length
                val r=min(w*.2f,h*.44f)
                val x=w*.23f
                val y=h*.5f
                brush.reset();brush.isAntiAlias=true;brush.color=0x3affffff
                canvas.drawCircle(x,y,r,brush)
                val phase=cos(2*PI*age).toFloat()
                brush.color=c.accent
                val shape=Path()
                val outline=RectF(x-r,y-r,x+r,y+r)
                val narrow=RectF(x-r*abs(phase),y-r,x+r*abs(phase),y+r)
                val sign=if(age<.5f) 1f else -1f
                shape.arcTo(outline,-90f,180*sign)
                shape.arcTo(narrow,90f,if(phase>0) -180*sign else 180*sign)
                shape.close();canvas.drawPath(shape,brush)
                val next=VietCalendar.next(today,full=true)
                label(local.getString(R.string.cal_full),w*.72f,y*.56f,w*.52f,h*.37f)
                label(next.format(DateTimeFormatter.ofPattern("d MMM",locale)),w*.72f,y*1.4f,w*.52f,h*.42f,c.accent,true)
            }
            Module.WEEK,Module.MONTH -> {
                val month=mod==Module.MONTH && h>=108 && w>=110
                if(w<88 || h<32) {title(date);return}
                val focus=if(month) today.plusMonths(p.monthOffset.toLong()).let {if(it.year in 1900..2100) it else today} else today
                val start=(if(month)focus.withDayOfMonth(1) else focus).startOfWeek(p.monday)
                val top=if(month)min(h*.22f,48f) else 0f
                if(month) {
                    label(focus.format(DateTimeFormatter.ofPattern("MMM yyyy",locale)),w/2,top/2,w*.52f,top*.78f,ink,true)
                    if(w>=156 && h>=174) {
                        label("‹",24f,top/2,32f,top)
                        label("›",w-24,top/2,32f,top)
                    }
                }
                val rows=if(month)6 else 1
                val cw=w/7
                val ch=(h-top)/(rows+.68f)
                val dual=p.showLunar && ch>=23 && cw>=18
                for(col in 0..6) {
                    val x=cw*(col+.5f)
                    label(start.plusDays(col.toLong()).dayOfWeek.getDisplayName(TextStyle.SHORT,locale),
                        x,top+ch*.33f,cw*.95f,ch*.57f,c.accent)
                    for(row in 0 until rows) {
                        val d=start.plusDays(row*7L+col)
                        if(month && d.month!=focus.month) continue
                        val y=top+ch*(row+1.18f)
                        if(d==today) {
                            brush.reset();brush.isAntiAlias=true;brush.color=0x42ffffff
                            canvas.drawRoundRect(x-cw*.48f,y-ch*.5f,x+cw*.48f,y+ch*.5f,7f,7f,brush)
                        }
                        val l=VietCalendar.lunar(d)
                        label(d.dayOfMonth.toString(),x,if(dual)y-ch*.18f else y,cw*.95f,ch*if(dual).59f else .88f,
                            if(d==today || d.dayOfWeek.value>5)c.accent else ink,d==today)
                        if(dual) label(if(l.day==1)"1/${l.month}" else l.day.toString(),x,y+ch*.26f,cw,ch*.4f,
                            if(l.day==1 || l.day==15)c.accent else (ink and 0xffffff) or 0xb0000000.toInt())
                    }
                }
            }
            else -> Unit
        }
    }
}

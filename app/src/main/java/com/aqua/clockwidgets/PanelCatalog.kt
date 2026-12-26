package com.aqua.clockwidgets

enum class Pattern { HERO, FLOAT, GLASS, ICE, SKY, PILL, ISLAND, ORB, STACK, SIDE, STRIP, CURVE, BARS, LIST, DIAL, GRID, CLEAR, DARK, TALL, SPLIT }
data class LayoutSpec(val id:String,val name:Int,val group:Collection,val pattern:Pattern,val parts:List<Module>)

object PanelCatalog {
    val all = listOf(
        LayoutSpec("sky_minimal", R.string.f_sky_minimal, Collection.SKY, Pattern.HERO, listOf(Module.WEATHER)),
        LayoutSpec("sky_float", R.string.f_sky_float, Collection.SKY, Pattern.FLOAT, listOf(Module.WEATHER, Module.CITY)),
        LayoutSpec("sky_glass", R.string.f_sky_glass, Collection.SKY, Pattern.GLASS, listOf(Module.CITY, Module.WEATHER, Module.RANGE)),
        LayoutSpec("sky_ice", R.string.f_sky_ice, Collection.SKY, Pattern.ICE, listOf(Module.WEATHER, Module.HUMIDITY, Module.WIND)),
        LayoutSpec("sky_atmos", R.string.f_sky_atmos, Collection.SKY, Pattern.SKY, listOf(Module.WEATHER, Module.DETAILS, Module.HOURLY)),
        LayoutSpec("sky_pill", R.string.f_sky_pill, Collection.SKY, Pattern.PILL, listOf(Module.WEATHER)),
        LayoutSpec("sky_island", R.string.f_sky_island, Collection.SKY, Pattern.ISLAND, listOf(Module.WEATHER, Module.CITY, Module.HUMIDITY)),
        LayoutSpec("sky_orb", R.string.f_sky_orb, Collection.SKY, Pattern.ORB, listOf(Module.WEATHER)),
        LayoutSpec("sky_city", R.string.f_sky_city, Collection.SKY, Pattern.STACK, listOf(Module.CITY, Module.WEATHER)),
        LayoutSpec("sky_humid", R.string.f_sky_humid, Collection.SKY, Pattern.SIDE, listOf(Module.WEATHER, Module.HUMIDITY)),
        LayoutSpec("sky_hours", R.string.f_sky_hours, Collection.SKY, Pattern.STRIP, listOf(Module.HOURLY)),
        LayoutSpec("sky_hourglass", R.string.f_sky_hourglass, Collection.SKY, Pattern.GLASS, listOf(Module.CITY, Module.HOURLY)),
        LayoutSpec("sky_curve", R.string.f_sky_curve, Collection.SKY, Pattern.CURVE, listOf(Module.HOURLY)),
        LayoutSpec("sky_rain", R.string.f_sky_rain, Collection.SKY, Pattern.BARS, listOf(Module.RAIN)),
        LayoutSpec("sky_five", R.string.f_sky_five, Collection.SKY, Pattern.STRIP, listOf(Module.DAILY)),
        LayoutSpec("sky_week", R.string.f_sky_week, Collection.SKY, Pattern.LIST, listOf(Module.DAILY)),
        LayoutSpec("sky_range", R.string.f_sky_range, Collection.SKY, Pattern.BARS, listOf(Module.RANGE)),
        LayoutSpec("sky_dashboard", R.string.f_sky_dashboard, Collection.SKY, Pattern.GRID, listOf(Module.WEATHER, Module.WIND, Module.HUMIDITY, Module.UV)),
        LayoutSpec("sky_air", R.string.f_sky_air, Collection.SKY, Pattern.DIAL, listOf(Module.AIR)),
        LayoutSpec("sky_uv", R.string.f_sky_uv, Collection.SKY, Pattern.DIAL, listOf(Module.UV)),
        LayoutSpec("sky_wind", R.string.f_sky_wind, Collection.SKY, Pattern.DIAL, listOf(Module.WIND)),
        LayoutSpec("sky_sun", R.string.f_sky_sun, Collection.SKY, Pattern.DIAL, listOf(Module.SUN)),
        LayoutSpec("sky_details", R.string.f_sky_details, Collection.SKY, Pattern.GRID, listOf(Module.DETAILS, Module.HUMIDITY, Module.WIND, Module.AIR)),
        LayoutSpec("sky_clear", R.string.f_sky_clear, Collection.SKY, Pattern.CLEAR, listOf(Module.WEATHER, Module.DAILY)),
        LayoutSpec("dates_date", R.string.f_dates_date, Collection.DATES, Pattern.HERO, listOf(Module.DATE)),
        LayoutSpec("dates_lunar", R.string.f_dates_lunar, Collection.DATES, Pattern.FLOAT, listOf(Module.LUNAR)),
        LayoutSpec("dates_dual", R.string.f_dates_dual, Collection.DATES, Pattern.SIDE, listOf(Module.DATE, Module.LUNAR)),
        LayoutSpec("dates_large", R.string.f_dates_large, Collection.DATES, Pattern.TALL, listOf(Module.LUNAR)),
        LayoutSpec("dates_heritage", R.string.f_dates_heritage, Collection.DATES, Pattern.STACK, listOf(Module.LUNAR, Module.DATE, Module.HOLIDAY)),
        LayoutSpec("dates_modern", R.string.f_dates_modern, Collection.DATES, Pattern.SPLIT, listOf(Module.DATE, Module.LUNAR, Module.EVENTS)),
        LayoutSpec("dates_glass", R.string.f_dates_glass, Collection.DATES, Pattern.GLASS, listOf(Module.DATE, Module.WEEK)),
        LayoutSpec("dates_week", R.string.f_dates_week, Collection.DATES, Pattern.STRIP, listOf(Module.WEEK)),
        LayoutSpec("dates_month", R.string.f_dates_month, Collection.DATES, Pattern.LIST, listOf(Module.MONTH)),
        LayoutSpec("dates_both", R.string.f_dates_both, Collection.DATES, Pattern.ICE, listOf(Module.MONTH)),
        LayoutSpec("dates_today", R.string.f_dates_today, Collection.DATES, Pattern.STACK, listOf(Module.DATE, Module.EVENTS, Module.MOON)),
        LayoutSpec("dates_holiday", R.string.f_dates_holiday, Collection.DATES, Pattern.PILL, listOf(Module.HOLIDAY)),
        LayoutSpec("dates_tet", R.string.f_dates_tet, Collection.DATES, Pattern.ORB, listOf(Module.HOLIDAY)),
        LayoutSpec("dates_phase", R.string.f_dates_phase, Collection.DATES, Pattern.DARK, listOf(Module.MOON)),
        LayoutSpec("dates_term", R.string.f_dates_term, Collection.DATES, Pattern.CLEAR, listOf(Module.LUNAR, Module.MOON)),
        LayoutSpec("dates_events", R.string.f_dates_events, Collection.DATES, Pattern.GLASS, listOf(Module.MONTH, Module.EVENTS)),
        LayoutSpec("smart_now", R.string.f_smart_now, Collection.SMART, Pattern.SIDE, listOf(Module.TIME, Module.WEATHER)),
        LayoutSpec("smart_lunar", R.string.f_smart_lunar, Collection.SMART, Pattern.STACK, listOf(Module.TIME, Module.LUNAR)),
        LayoutSpec("smart_dual", R.string.f_smart_dual, Collection.SMART, Pattern.TALL, listOf(Module.DATE, Module.TIME, Module.LUNAR)),
        LayoutSpec("smart_viet", R.string.f_smart_viet, Collection.SMART, Pattern.GLASS, listOf(Module.TIME, Module.LUNAR, Module.WEATHER)),
        LayoutSpec("smart_charge", R.string.f_smart_charge, Collection.SMART, Pattern.GRID, listOf(Module.TIME, Module.WEATHER, Module.BATTERY)),
        LayoutSpec("smart_hour", R.string.f_smart_hour, Collection.SMART, Pattern.STRIP, listOf(Module.TIME, Module.HOURLY)),
        LayoutSpec("smart_days", R.string.f_smart_days, Collection.SMART, Pattern.STACK, listOf(Module.TIME, Module.DAILY)),
        LayoutSpec("smart_sun", R.string.f_smart_sun, Collection.SMART, Pattern.SIDE, listOf(Module.TIME, Module.SUN)),
        LayoutSpec("smart_month", R.string.f_smart_month, Collection.SMART, Pattern.STACK, listOf(Module.TIME, Module.MONTH)),
        LayoutSpec("smart_air", R.string.f_smart_air, Collection.SMART, Pattern.DARK, listOf(Module.TIME, Module.AIR)),
        LayoutSpec("smart_humid", R.string.f_smart_humid, Collection.SMART, Pattern.SPLIT, listOf(Module.TIME, Module.HUMIDITY)),
        LayoutSpec("smart_moon", R.string.f_smart_moon, Collection.SMART, Pattern.GRID, listOf(Module.TIME, Module.MOON, Module.WEATHER)),
        LayoutSpec("smart_compact", R.string.f_smart_compact, Collection.SMART, Pattern.ISLAND, listOf(Module.TIME, Module.WEATHER, Module.DATE)),
        LayoutSpec("smart_full", R.string.f_smart_full, Collection.SMART, Pattern.GRID, listOf(Module.TIME, Module.CITY, Module.WEATHER, Module.LUNAR, Module.HOURLY, Module.BATTERY)),
        LayoutSpec("smart_liquid", R.string.f_smart_liquid, Collection.SMART, Pattern.GLASS, listOf(Module.TIME, Module.CITY, Module.WEATHER, Module.HOURLY)),
        LayoutSpec("smart_crystal", R.string.f_smart_crystal, Collection.SMART, Pattern.ICE, listOf(Module.TIME, Module.DATE, Module.WEATHER, Module.DAILY)),
        LayoutSpec("smart_float", R.string.f_smart_float, Collection.SMART, Pattern.CLEAR, listOf(Module.TIME, Module.DATE, Module.LUNAR, Module.WEATHER)),
        LayoutSpec("smart_vertical", R.string.f_smart_vertical, Collection.SMART, Pattern.TALL, listOf(Module.TIME, Module.DATE, Module.WEATHER)),
        LayoutSpec("smart_wide", R.string.f_smart_wide, Collection.SMART, Pattern.SIDE, listOf(Module.TIME, Module.CITY, Module.WEATHER, Module.WIND)),
        LayoutSpec("smart_split", R.string.f_smart_split, Collection.SMART, Pattern.SPLIT, listOf(Module.TIME, Module.DATE, Module.WEATHER, Module.HUMIDITY)),
        LayoutSpec("smart_pill", R.string.f_smart_pill, Collection.SMART, Pattern.PILL, listOf(Module.TIME, Module.DATE)),
        LayoutSpec("smart_island", R.string.f_smart_island, Collection.SMART, Pattern.ISLAND, listOf(Module.TIME, Module.WEATHER, Module.HUMIDITY)),
        LayoutSpec("smart_night", R.string.f_smart_night, Collection.SMART, Pattern.DARK, listOf(Module.TIME, Module.LUNAR, Module.BATTERY)),
        LayoutSpec("smart_today", R.string.f_smart_today, Collection.SMART, Pattern.STACK, listOf(Module.TIME, Module.DATE, Module.LUNAR, Module.WEATHER, Module.HOURLY)),
    ) // templates
    val specs=all.associateBy { it.id }
    private val colors=listOf(
        listOf(0xff102742,0xff235685,0xff9be4ff), listOf(0xff261944,0xff683d80,0xffffbada),
        listOf(0xff143a42,0xff08736f,0xffadffdf),listOf(0xff472d30,0xff8e4040,0xffffd59c),
        listOf(0xff202645,0xff47428e,0xffc4cfff))
    val faces=all.mapIndexed { i,s ->
        val color=colors[i%colors.size]
        Face(s.id,s.name,s.group,false,if(s.pattern==Pattern.DARK) 0xff000000 else color[0],0xfff6fbff,color[2])
    }
    fun defaults(c:Config):Config {
        val s=specs[c.face] ?: return c
        val style=when(s.pattern) {
            Pattern.TALL -> DigitStyle.TOWER
            Pattern.GLASS,Pattern.ICE -> DigitStyle.MIST
            Pattern.SPLIT,Pattern.ISLAND -> DigitStyle.LINK
            else -> DigitStyle.ORIGINAL
        }
        return c.withDigits(if(Module.TIME in s.parts) style else DigitStyle.ORIGINAL).copy(
            surface=when(s.pattern) {
                Pattern.FLOAT,Pattern.CLEAR -> SurfaceMode.CLEAR
                Pattern.DARK -> SurfaceMode.SOLID
                else -> SurfaceMode.GRADIENT
            },
            radius=if(s.pattern==Pattern.PILL || s.pattern==Pattern.ISLAND)80 else 26,
            padding=8,scale=130,bold=true,period=false,date=false,weekday=false,
            end=colors[all.indexOf(s)%colors.size][1].toInt(),
            panel=Panel(parts=s.parts,days=if(s.id=="sky_week")7 else 5,
                showLunar=s.id!="dates_month",labels=s.pattern!=Pattern.HERO,
                range=s.pattern !in listOf(Pattern.HERO,Pattern.PILL,Pattern.FLOAT)))
    }
}

val Face.panelSpec get() = PanelCatalog.specs[id]
data class Cell(val part:Module,val x:Int,val y:Int,val w:Int,val h:Int)

fun arrange(c:Config,w:Int,h:Int):List<Cell> {
    val p=c.panel
    val style=PanelCatalog.specs[c.face]?.pattern
    val parts=p.parts
    if(parts.isEmpty()) return emptyList()
    val side=style in listOf(Pattern.SIDE,Pattern.SPLIT,Pattern.ISLAND,Pattern.GRID) && w>=144 && w>h*1.16
    val maxRows=(h/(23+p.spacing)).coerceAtLeast(1)
    val columns=when {
        style==Pattern.GRID && w>=156 && parts.size>2 -> 2
        side -> 2
        else -> 1
    }
    val shown=parts.take(maxRows*columns)
    if(shown.size==1) return listOf(Cell(shown.first(),0,0,w,h))
    val gap=p.spacing
    val lead=side && style!=Pattern.GRID
    val rows=if(lead) (shown.size-1).coerceAtMost(maxRows) else (shown.size+columns-1)/columns
    val rowParts=if(lead) shown.drop(1).take(rows) else shown
    val weights=(0 until rows).map { r ->
        val mod=rowParts[if(lead) r else r*columns]
        when {
            columns>1 -> 1f
            mod==Module.TIME -> 2.6f
            mod==Module.MONTH -> 5f
            mod in listOf(Module.HOURLY,Module.DAILY,Module.RANGE,Module.WEEK,Module.RAIN) -> 2.4f
            mod==Module.WEATHER && style!=Pattern.STRIP -> 1.8f
            else -> 1f
        } * (if (columns==2 && !lead) rowParts.drop(r*2).take(2).map {p.weights[it] ?: 100}.average().toFloat()
            else (p.weights[mod] ?: 100).toFloat())/100f
    }
    val left=if(lead) (w*(.53f+((p.weights[shown.first()] ?: 100)-100)*.003f)).toInt() else 0
    val out=mutableListOf<Cell>()
    if(lead) out.add(Cell(shown.first(),0,0,left-gap/2,h))
    var y=0
    val budget=h-gap*(rows-1)
    for(r in 0 until rows) {
        val rh=if(r==rows-1) h-y else (weights[r]/weights.sum()*budget).toInt()
        if(lead) out.add(Cell(rowParts[r],left+(gap+1)/2,y,w-left-(gap+1)/2,rh))
        else for(j in 0 until columns) {
            val i=r*columns+j
            if(i>=shown.size) break
            val cw=(w-gap*(columns-1))/columns
            out.add(Cell(shown[i],j*(cw+gap),y,if(j==0 && i==shown.lastIndex)w else cw,rh))
        }
        y+=rh+gap
    }
    return out
}

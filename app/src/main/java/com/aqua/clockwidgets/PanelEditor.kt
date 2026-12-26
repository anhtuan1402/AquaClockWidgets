package com.aqua.clockwidgets

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

@Composable
fun PanelEditor(c:Config,box:Box,change:(Config)->Unit) {
    val settings by LocalContext.current.aqua.weather.settings.collectAsState()
    val p=c.panel
    val labels=if(localLanguage().language=="vi") listOf("Giờ","Ngày","Âm lịch","Thời tiết","Theo giờ","Theo ngày",
        "Pin","Không khí","Mặt trời","Mặt trăng","Chữ riêng","Thành phố","Tháng","Tuần","Ngày lễ","Thông số",
        "Gió","UV","Mưa","Độ ẩm","Dải nhiệt","Ghi chú") else listOf("Time","Date","Lunar","Weather","Hourly","Daily",
        "Battery","Air","Sun","Moon","Text","City","Month","Week","Holiday","Details","Wind","UV","Rain","Humidity","Range","Notes")
    fun name(m:Module) = labels[m.ordinal]
    fun apply(next:Panel) = change(c.copy(panel=next))
    var index by rememberSaveable { mutableIntStateOf(0) }
    val row=index.coerceIn(0,p.parts.lastIndex)
    val m=p.parts[row]
    val size=measure(box,c)
    Heading(R.string.modules) { Cmd(R.string.module_reset) {apply(PanelCatalog.defaults(Config(c.face)).panel);index=0} }
    Muted(stringResource(R.string.module_tip))
    val visible=arrange(c,size.width,size.height).map {name(it.part)}
    Muted(stringResource(R.string.module_shown)+" · "+visible.joinToString(" • "))
    FlowRow(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)) {
        p.parts.forEachIndexed { i,mod -> FilterChip(i==row,{index=i},{Text(name(mod))}) }
    }
    fun move(delta:Int) {
        val parts=p.parts.toMutableList()
        parts.add(row+delta,parts.removeAt(row))
        index=row+delta;apply(p.copy(parts=parts))
    }
    FlowRow {
        if(row>0) Cmd(R.string.module_earlier) {move(-1)}
        if(row<p.parts.lastIndex) Cmd(R.string.module_later) {move(1)}
        if(p.parts.size>1) Cmd(R.string.module_drop) {
            apply(p.copy(parts=p.parts-m,colors=p.colors-m,weights=p.weights-m))
            index=0
        }
    }
    if(p.parts.size<8) {
        val free=Module.entries.filter {it !in p.parts}
        Pick(listOf(stringResource(R.string.module_add))+free.map(::name),0) { n ->
            if(n>0) {index=p.parts.size;apply(p.copy(parts=p.parts+free[n-1]))}
        }
    }
    if(!c.dynamic) ColorRow(R.string.text_color,p.colors[m] ?: c.ink) {apply(p.copy(colors=p.colors+(m to it)))}
    Adjust(R.string.module_weight,p.weights[m] ?: 100,60..140) {apply(p.copy(weights=p.weights+(m to it)))}
    Adjust(R.string.module_gap,p.spacing,0..16) {apply(p.copy(spacing=it))}
    if(m==Module.NOTE) OutlinedTextField(p.note,{apply(p.copy(note=it.filterNot(Char::isISOControl).take(80)))},
        label={Text(name(m))},singleLine=true)
    if(m==Module.TIME) {
        ZoneChoice(c.zone) {change(c.copy(zone=it))}
        FormatChoice(c.format) {change(c.copy(format=it))}
    }
    if(m==Module.MONTH || m==Module.WEEK) {
        Toggle(R.string.cal_mon,p.monday) {apply(p.copy(monday=it))}
        Toggle(R.string.cal_lunar,p.showLunar) {apply(p.copy(showLunar=it))}
    }
    if(p.usesWeather) {
        Heading(R.string.wx_city)
        if(settings.cities.isNotEmpty()) {
            val list=settings.cities
            Pick(listOf(stringResource(R.string.module_default))+list.map {it.name},
                list.indexOfFirst {it.id==p.city}+1) {apply(p.copy(city=if(it==0)"" else list[it-1].id))}
        } else Muted(stringResource(R.string.wx_empty))
        Choices(listOf("°C","°F"),if(p.imperial)1 else 0) {apply(p.copy(imperial=it==1))}
        Choices(iconFamilies(),p.icon) {apply(p.copy(icon=it))}
        if(Module.HOURLY in p.parts || Module.RAIN in p.parts) {
            Adjust(R.string.module_hours,p.hours,2..12) {apply(p.copy(hours=it))}
            Toggle(R.string.wx_rain,p.rain){apply(p.copy(rain=it))}
        }
        if(Module.DAILY in p.parts || Module.RANGE in p.parts)
            Adjust(R.string.module_days,p.days,2..14) {apply(p.copy(days=it))}
        if(Module.WEATHER in p.parts) {
            Toggle(R.string.module_range,p.range) {apply(p.copy(range=it))}
            Toggle(R.string.module_label,p.labels) {apply(p.copy(labels=it))}
        }
    }
}

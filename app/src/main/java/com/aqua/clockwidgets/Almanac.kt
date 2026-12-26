package com.aqua.clockwidgets

import android.content.Context
import androidx.core.content.edit
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment as Align
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlinx.coroutines.delay

val Context.diary get() = getSharedPreferences("local_notes", Context.MODE_PRIVATE)
fun Context.noteFor(date: LocalDate) = diary.getString(date.toString(), "").orEmpty()
fun Context.annual(date: LocalDate) = diary.getString(MonthDay.from(date).toString(),"").orEmpty()

@Composable
fun localLanguage() = LocalResources.current.configuration.locales[0]

@Composable
fun vietnamToday(): LocalDate {
    val day by produceState(LocalDate.now(VietCalendar.zone)) {
        while (true) {
            val now = ZonedDateTime.now(VietCalendar.zone)
            value = now.toLocalDate()
            delay(Duration.between(now,now.toLocalDate().plusDays(1).atStartOfDay(VietCalendar.zone)).toMillis().coerceAtLeast(500))
        }
    }
    return day
}

fun LocalDate.startOfWeek(monday: Boolean): LocalDate =
    minusDays(((dayOfWeek.value - if (monday) 1 else 0) % 7).toLong())

@Composable
fun Almanac() {
    val context = LocalContext.current
    val locale = localLanguage()
    val vi = locale.language == "vi"
    val today = vietnamToday()
    var manual by rememberSaveable { mutableStateOf<Long?>(null) }
    val day = manual?.let { LocalDate.ofEpochDay(it) } ?: today
    val moon = VietCalendar.lunar(day)
    var monday by rememberSaveable { mutableStateOf(context.diary.getBoolean("monday",true)) }
    var civil by rememberSaveable { mutableStateOf(context.diary.getBoolean("civil",true)) }
    var dual by rememberSaveable { mutableStateOf(true) }
    var weekly by rememberSaveable { mutableStateOf(false) }
    var jump by rememberSaveable { mutableStateOf(false) }
    fun go(d: LocalDate) { if (d.year in 1900..2100) manual = d.toEpochDay() }
    fun move(n: Long) = go(if (weekly) day.plusWeeks(n) else day.plusMonths(n))
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xff12364a),
            Color(0xff046e72), Color(0xff196079))), RoundedCornerShape(30.dp)).padding(20.dp)) {
            Text(day.format(DateTimeFormatter.ofPattern("EEEE  ·  d MMMM yyyy",locale)),color=Color.White)
            Text(moon.short(vi)+" · "+moon.yearName, color=Color(0xffb1fff0), fontSize=32.sp, lineHeight=40.sp)
            Text((if (vi) "Tháng ${moon.traditional()} · " else "Lunar month · ")+moon.monthName+
                "  /  "+moon.zodiac(vi), color=Color.White)
            Text((if (vi) "Ngày " else "Day ")+VietCalendar.dayName(day)+" · "+VietCalendar.term(day)+" · UTC+7",color=Color.White)
            listOfNotNull(VietCalendar.holiday(day,civil,vi),context.annual(day).takeIf { it.isNotBlank() })
                .forEach { Text(it,color=Color(0xffffdc92)) }
        }
        Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Align.CenterVertically) {
            IconButton({move(-1)}) { Glyph(Symbol.BACK,stringResource(R.string.cal_prev)) }
            Cmd(R.string.cal_now) { manual=null }
            Cmd(R.string.cal_jump) { jump=true }
            IconButton({move(1)}) { Glyph(Symbol.NEXT,stringResource(R.string.cal_next)) }
        }
        Choices(names(R.string.cal_month,R.string.cal_week), if (weekly) 1 else 0) { weekly = it == 1 }
        val start = (if (weekly) day else day.withDayOfMonth(1)).startOfWeek(monday)
        AnimatedContent(start, label="Month") { first ->
            Column(Modifier.fillMaxWidth().pointerInput(day, weekly) {
                var dx=0f
                detectHorizontalDragGestures(onDragStart={dx=0f}, onDragEnd={
                    if (kotlin.math.abs(dx)>48.dp.toPx()) move(if(dx<0) 1 else -1)
                }) { _,x -> dx+=x }
            }) {
                Row { repeat(7) { col ->
                    Box(Modifier.weight(1f),contentAlignment=Align.Center) {
                        Text(first.plusDays(col.toLong()).dayOfWeek.getDisplayName(TextStyle.SHORT,locale),
                            style=MaterialTheme.typography.labelSmall)
                    }
                } }
                repeat(if(weekly) 1 else 6) { row ->
                    Row { repeat(7) { col ->
                        val d=first.plusDays((row*7+col).toLong())
                        val l=VietCalendar.lunar(d)
                        val scheme=MaterialTheme.colorScheme
                        val selected=d==day
                        val highlight = l.day == 1 || l.day == 15
                        val holiday = VietCalendar.holiday(d,civil,vi) ?: context.annual(d)
                        val bg = when { selected -> scheme.primary; d==today -> scheme.secondaryContainer; else -> Color.Transparent }
                        val ink = when {
                            selected -> scheme.onPrimary
                            !weekly && d.month!=day.month -> scheme.onSurfaceVariant.copy(alpha=.55f)
                            holiday.isNotBlank() || d.dayOfWeek.value>5 -> scheme.tertiary
                            else -> scheme.onSurface
                        }
                        Column(Modifier.weight(1f).background(bg,RoundedCornerShape(14.dp))
                            .clickable(enabled=d.year in 1900..2100) { go(d) }
                            .heightIn(min=50.dp).clearAndSetSemantics {
                                contentDescription="$d, ${l.short(vi)} $holiday"
                                this.selected = selected
                                onClick { go(d); true }
                            },horizontalAlignment=Align.CenterHorizontally,verticalArrangement=Arrangement.Center) {
                            Text(d.dayOfMonth.toString(),color=ink,style=MaterialTheme.typography.titleSmall)
                            if(dual) Text(if(l.day==1) "1/${l.month}" else l.day.toString(),
                                color=if(highlight && !selected) scheme.primary else ink,
                                fontWeight=if(highlight) androidx.compose.ui.text.font.FontWeight.Bold else null,
                                style=MaterialTheme.typography.labelSmall)
                        }
                    } }
                }
            }
        }
        Surface(shape=RoundedCornerShape(24.dp),color=MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                listOf("Tết" to VietCalendar.next(day,tet=true), stringResource(R.string.cal_full) to VietCalendar.next(day,full=true),
                    stringResource(R.string.cal_new) to VietCalendar.next(day)).forEach { (name,d) ->
                    Row { Text(name,Modifier.weight(1f)); Text("$d  ·  +${d.toEpochDay()-day.toEpochDay()}"+if(vi)" ngày" else " days") }
                }
            }
        }
        var note by rememberSaveable(day) { mutableStateOf(context.noteFor(day)) }
        var annual by rememberSaveable(day) { mutableStateOf(context.annual(day)) }
        OutlinedTextField(note,{ note=it.take(180) },Modifier.fillMaxWidth(),label={Text(stringResource(R.string.cal_note))})
        OutlinedTextField(annual,{annual=it.take(60)},Modifier.fillMaxWidth(),singleLine=true,
            label={Text(stringResource(R.string.cal_custom)+" "+day.toString().takeLast(5))})
        Cmd(R.string.save) {
            context.diary.edit { putString(day.toString(),note).putString(MonthDay.from(day).toString(),annual) }
            context.aqua.refreshAll()
            context.note(R.string.success)
        }
        Toggle(R.string.cal_lunar,dual) { dual=it }
        Toggle(R.string.cal_mon,monday) { monday=it; context.diary.edit { putBoolean("monday",it) } }
        Toggle(R.string.cal_civil,civil) { civil=it; context.diary.edit { putBoolean("civil",it) };context.aqua.refreshAll() }
        Spacer(Modifier.height(36.dp))
    }
    if(jump) {
        var lunar by remember { mutableStateOf(false) }
        var leap by remember { mutableStateOf(false) }
        var input by remember { mutableStateOf(day.toString()) }
        val target=runCatching {
            if (!lunar) LocalDate.parse(input)
            else input.split('-').map(String::toInt).let {
                if(it.size==3) VietCalendar.gregorian(it[0],it[1],it[2],leap) else null
            }
        }.getOrNull()?.takeIf { it.year in 1900..2100 }
        AlertDialog(onDismissRequest={jump=false}, confirmButton={
            TextButton({ target?.let(::go); jump=false },enabled=target!=null) {Text(stringResource(R.string.done))}
        },dismissButton={Cmd(R.string.cancel){jump=false}},text={
            Column {
                Toggle(R.string.cal_lunar,lunar) {lunar=it}
                if(lunar) Toggle(R.string.cal_leap,leap) {leap=it}
                OutlinedTextField(input,{input=it.take(10)},singleLine=true,label={Text("YYYY-MM-DD")})
                Text(if(target!=null) "$target  ·  ${VietCalendar.lunar(target).short(vi)}" else stringResource(R.string.cal_error))
            }
        })
    }
}

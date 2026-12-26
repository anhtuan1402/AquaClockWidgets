package com.aqua.clockwidgets

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment as Align
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

enum class Symbol {
    SUN, CALENDAR,
    HOME,
    EXPLORE,
    WIDGETS,
    SETTINGS,
    MORE,
    HEART,
    LIKED,
    BACK,
    NEXT,
    CLOSE,
    UNDO,
    REDO,
    ADD,
}

@Composable
fun Glyph(icon: Symbol, label: String? = null, tint: Color = LocalContentColor.current) {
    Canvas(Modifier.size(24.dp).semantics { label?.let { contentDescription = it } }) {
        scale(size.width / 24f, pivot = Offset.Zero) {
            val stroke = Stroke(1.9f, cap = StrokeCap.Round)
            fun line(x: Float, y: Float, a: Float, b: Float) =
                drawLine(tint, Offset(x, y), Offset(a, b), 1.9f, StrokeCap.Round)
            fun ring(r: Float, x: Float = 12f, y: Float = 12f) =
                drawCircle(tint, r, Offset(x, y), style = stroke)
            when (icon) {
                Symbol.SUN -> { ring(5f); for(i in 0..7) { val a=i*Math.PI/4;val x=kotlin.math.cos(a).toFloat(); val y=kotlin.math.sin(a).toFloat();line(12+8*x,12+8*y,12+10*x,12+10*y) } }
                Symbol.CALENDAR -> { drawRoundRect(tint,Offset(3f,5f),Size(18f,16f),androidx.compose.ui.geometry.CornerRadius(4f),stroke); line(3f,10f,21f,10f); line(8f,3f,8f,7f); line(16f,3f,16f,7f); line(9f,15f,14f,15f) }
                Symbol.HOME -> {
                    ring(9.4f)
                    line(12f, 6.5f, 12f, 12f)
                    line(12f, 12f, 16.5f, 14.5f)
                }
                Symbol.EXPLORE -> {
                    ring(7.2f, 10.5f, 10.5f)
                    line(16f, 16f, 21f, 21f)
                }
                Symbol.WIDGETS ->
                    for (x in listOf(3f, 14f)) for (y in listOf(3f, 14f)) drawRoundRect(
                        tint,
                        Offset(x, y),
                        Size(7f, 7f),
                        androidx.compose.ui.geometry.CornerRadius(2f),
                        stroke,
                    )
                Symbol.SETTINGS -> {
                    for (i in 0..2) {
                        val y = 5f + i * 7
                        val x = if (i == 1) 16f else 8f
                        line(2f, y, x - 2.7f, y)
                        ring(2.5f, x, y)
                        line(x + 2.7f, y, 22f, y)
                    }
                }
                Symbol.MORE -> for (i in 0..2) drawCircle(tint, 1.8f, Offset(12f, 5f + i * 7))
                Symbol.HEART,
                Symbol.LIKED -> {
                    val path =
                        Path().apply {
                            moveTo(12f, 20.5f)
                            cubicTo(8f, 17f, 2.5f, 13.5f, 2.5f, 8.5f)
                            cubicTo(2.5f, 3f, 9f, 1.4f, 12f, 6.6f)
                            cubicTo(15f, 1.4f, 21.5f, 3f, 21.5f, 8.5f)
                            cubicTo(21.5f, 13.5f, 16f, 17f, 12f, 20.5f)
                            close()
                        }
                    drawPath(
                        path,
                        tint,
                        style =
                            if (icon == Symbol.LIKED) androidx.compose.ui.graphics.drawscope.Fill
                            else stroke,
                    )
                }
                Symbol.ADD -> {
                    line(4f, 12f, 20f, 12f)
                    line(12f, 4f, 12f, 20f)
                }
                Symbol.CLOSE -> {
                    line(5f, 5f, 19f, 19f)
                    line(5f, 19f, 19f, 5f)
                }
                Symbol.UNDO,
                Symbol.REDO -> {
                    val a = if (icon == Symbol.UNDO) 3f else 21f
                    val d = if (a < 12f) 1 else -1
                    line(a, 9f, a + 5 * d, 4f)
                    line(a, 9f, a + 5 * d, 14f)
                    line(a, 9f, 12f, 9f)
                    drawArc(
                        tint,
                        270f,
                        if (d == 1) 110f else -110f,
                        false,
                        Offset(4f, 9f),
                        Size(16f, 16f),
                        style = stroke,
                    )
                }
                else -> {
                    val a = if (icon == Symbol.NEXT) 16f else 7f
                    line(23f - a, 5f, a, 12f)
                    line(a, 12f, 23f - a, 19f)
                }
            }
        }
    }
}

@Composable
fun Heading(id: Int, action: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Align.CenterVertically) {
        Text(
            stringResource(id),
            Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        action?.invoke()
    }
}

@Composable
fun Muted(text: String) =
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

@Composable
fun Cmd(id: Int, run: () -> Unit) {
    TextButton(onClick = run) { Text(stringResource(id)) }
}

@Composable
fun Confirm(text: String, action: Int, close: () -> Unit, run: () -> Unit) {
    AlertDialog(
        onDismissRequest = close,
        text = { Text(text) },
        confirmButton = { Cmd(action, run) },
        dismissButton = { Cmd(R.string.cancel, close) },
    )
}

@Composable
fun NameDialog(initial: String, close: () -> Unit, save: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf(initial.take(80)) }
    AlertDialog(
        onDismissRequest = close,
        text = {
            OutlinedTextField(
                name,
                { name = it.take(80).filterNot(Char::isISOControl) },
                singleLine = true,
                label = { Text(stringResource(R.string.preset)) },
            )
        },
        confirmButton = {
            TextButton({ save(name.trim()) }, enabled = name.isNotBlank()) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = { Cmd(R.string.cancel, close) },
    )
}

@Composable
fun OptionRow(title: Int, value: String = "", click: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = click).heightIn(min = 56.dp),
        verticalAlignment = Align.CenterVertically,
    ) {
        Text(stringResource(title), Modifier.weight(1f))
        if (value.isNotEmpty())
            Text(
                value,
                Modifier.weight(1f, false).padding(horizontal = 6.dp),
                color = MaterialTheme.colorScheme.primary,
            )
        Glyph(Symbol.NEXT)
    }
}

@Composable
fun Toggle(title: Int, on: Boolean, change: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .toggleable(on, role = Role.Switch, onValueChange = change)
            .heightIn(min = 52.dp),
        verticalAlignment = Align.CenterVertically,
    ) {
        Text(stringResource(title), Modifier.weight(1f))
        Switch(on, null)
    }
}

@Composable
fun Choices(labels: List<String>, current: Int, change: (Int) -> Unit) {
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { index, label ->
            FilterChip(
                selected = current == index,
                onClick = { change(index) },
                label = { Text(label) },
                shape = RoundedCornerShape(18.dp),
            )
        }
    }
}

@Composable fun names(vararg ids: Int) = ids.map { stringResource(it) }

@Composable
fun FormatChoice(value: Format, change: (Format) -> Unit) {
    Heading(R.string.time_format)
    Choices(names(R.string.system, R.string.hour_12, R.string.hour_24), value.ordinal) {
        change(Format.entries[it])
    }
}

@Composable
fun ZoneChoice(zone: String, change: (String) -> Unit) {
    var show by rememberSaveable { mutableStateOf(false) }
    val system = stringResource(R.string.system)
    OptionRow(R.string.timezone, zone.ifEmpty { system }) { show = true }
    if (show)
        Dialog(onDismissRequest = { show = false }) {
            Surface(shape = RoundedCornerShape(24.dp)) {
                Column(Modifier.padding(20.dp).heightIn(max = 490.dp)) {
                    var q by rememberSaveable { mutableStateOf("") }
                    OutlinedTextField(
                        q,
                        { q = it },
                        label = { Text(stringResource(R.string.search_zone)) },
                        singleLine = true,
                    )
                    val zones =
                        remember(q) {
                            listOf("") +
                                ClockTime.zones
                                    .filter { it.replace('_', ' ').contains(q, true) }
                                    .sorted()
                        }
                    LazyColumn(Modifier.weight(1f).selectableGroup()) {
                        items(zones, key = { it }) { key ->
                            Text(
                                key.ifEmpty { system },
                                Modifier.fillMaxWidth()
                                    .selectable(
                                        selected = key == zone,
                                        role = Role.RadioButton,
                                        onClick = {
                                            change(key)
                                            show = false
                                        },
                                    )
                                    .heightIn(min = 48.dp)
                                    .padding(vertical = 16.dp),
                                color =
                                    if (key == zone) MaterialTheme.colorScheme.primary
                                    else LocalContentColor.current,
                            )
                        }
                    }
                    Cmd(R.string.cancel) { show = false }
                }
            }
        }
}

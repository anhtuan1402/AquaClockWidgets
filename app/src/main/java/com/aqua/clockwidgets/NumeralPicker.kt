package com.aqua.clockwidgets

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment as Align
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/** Reference numerals for the selector only. The editor preview above uses live RemoteViews. */
@Composable
fun NumeralPicker(c: Config, change: (Config) -> Unit, openDesk: () -> Unit) {
    Heading(R.string.group_numerals) {
        if (c.hasLettering) Cmd(R.string.desk, openDesk)
    }
    val labels = names(R.string.digit_original, R.string.digit_link, R.string.digit_tower,
        R.string.digit_echo, R.string.digit_mist, R.string.digit_print)
    val scroll = rememberLazyListState()
    LaunchedEffect(c.digitStyle) {
        if (scroll.layoutInfo.visibleItemsInfo.none { it.index == c.digitStyle.ordinal })
            scroll.scrollToItem(c.digitStyle.ordinal)
    }
    LazyRow(Modifier.fillMaxWidth().selectableGroup(), state = scroll,
        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(DigitStyle.entries, key = { it.name }) { style ->
            val active = c.digitStyle == style
            val scheme = MaterialTheme.colorScheme
            val shape = RoundedCornerShape(18.dp)
            val text = if (active) scheme.onSecondaryContainer else scheme.onSurface
            val paint = remember(style) {
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = when (style) {
                        DigitStyle.LINK -> Typeface.create("sans-serif-black", Typeface.NORMAL)
                        DigitStyle.ECHO -> Typeface.create("sans-serif-thin", Typeface.NORMAL)
                        DigitStyle.MIST -> Typeface.create("sans-serif-medium", Typeface.NORMAL)
                        DigitStyle.PRINT -> Typeface.create(Typeface.SERIF, Typeface.BOLD)
                        else -> Typeface.DEFAULT
                    }
                }
            }
            Column(
                Modifier.width(114.dp).clip(shape)
                    .background(if (active) scheme.secondaryContainer else scheme.surface)
                    .then(if (active) Modifier.border(2.dp, scheme.primary, shape) else Modifier)
                    .selectable(active, role = Role.RadioButton, onClick = {
                        if (!active) change(c.withDigits(style))
                    }).padding(8.dp),
                horizontalAlignment = Align.CenterHorizontally,
            ) {
                Canvas(Modifier.fillMaxWidth().height(64.dp)) {
                    val canvas = drawContext.canvas.nativeCanvas
                    paint.textScaleX = 100f / style.initialHeight
                    paint.textSize = 100f
                    paint.textSize = minOf(size.height * .95f, 94f * size.width / paint.measureText("17:25"))
                    paint.color = text.copy(alpha = style.opacity / 100f).toArgb()
                    val x = (size.width - paint.measureText("17:25")) / 2
                    val y = size.height / 2 - (paint.ascent() + paint.descent()) / 2
                    if (style == DigitStyle.LINK) {
                        canvas.drawText("17:", x, y, paint)
                        paint.color = scheme.primary.toArgb()
                        canvas.drawText("25", x + paint.measureText("17:"), y, paint)
                    } else {
                        canvas.drawText("17:25", x, y, paint)
                        if (style == DigitStyle.ECHO) {
                            val d = paint.textSize * .052f
                            canvas.drawText("17:25", x+d, y+d, paint)
                        }
                    }
                }
                Text(labels[style.ordinal], color = text, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

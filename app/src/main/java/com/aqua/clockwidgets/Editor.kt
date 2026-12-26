package com.aqua.clockwidgets

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment as Align
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.toColorInt
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

data class History(
    val current: Config,
    val past: List<Config> = emptyList(),
    val future: List<Config> = emptyList(),
) {
    fun change(next: Config) =
        if (next == current) this else History(next, (past + current).takeLast(40))

    fun undo() =
        if (past.isEmpty()) this else History(past.last(), past.dropLast(1), future + current)

    fun redo() =
        if (future.isEmpty()) this else History(future.last(), past + current, future.dropLast(1))
}

private val historySaver =
    listSaver<History, String>(
        save = {
            listOf(
                Codec.json.encodeToString(it.current),
                Codec.json.encodeToString(it.past),
                Codec.json.encodeToString(it.future),
            )
        },
        restore = {
            History(
                Codec.json.decodeFromString(it[0]),
                Codec.json.decodeFromString(it[1]),
                Codec.json.decodeFromString(it[2]),
            )
        },
    )

private fun shuffle(c: Config): Config {
    val palette = Catalog.all.random()
    val dark = ColorUtils.calculateLuminance(palette.background.toInt()) < .4
    return c.copy(
        bg = palette.background.toInt(),
        ink = palette.foreground.toInt(),
        accent = palette.highlight.toInt(),
        end = if (dark) 0xff282447.toInt() else 0xffffdfa5.toInt(),
        surface = listOf(SurfaceMode.SOLID, SurfaceMode.GRADIENT).random(),
        radius = (6..40).random(),
        border = (0..3).random(),
        hand = Hand.entries.random(),
        font = Font.entries.random(),
        bold = listOf(false, true).random(),
        dynamic = false,
    )
}

@Composable
fun Editor(
    data: Library,
    initial: Config,
    id: Int,
    presetId: String?,
    back: () -> Unit,
    submit: (Config) -> Unit,
) {
    val context = LocalContext.current
    val view = androidx.compose.ui.platform.LocalView.current
    val scope = rememberCoroutineScope()
    var history by rememberSaveable(stateSaver = historySaver) { mutableStateOf(History(initial)) }
    fun change(next: Config) {
        history = history.change(next)
    }
    val c = history.current
    val face = Catalog[c.face]
    val name = stringResource(face.name)
    val preset = data.presets.find { it.id == presetId }
    val transfer = rememberTransfer(data, ::change)
    val actual =
        remember(id) {
            if (id > 0) context.manager.getAppWidgetOptions(id).sizes().firstOrNull() else null
        }
    var selected by rememberSaveable {
        mutableIntStateOf(if (actual != null) commonSizes.size+1 else if (Module.MONTH in c.panel.parts || c.panel.parts.size>=4) 6 else if (face.analog || face.id in listOf("summit", "vapour")) 2 else 5)
    }
    var width by rememberSaveable { mutableIntStateOf(260) }
    var height by rememberSaveable { mutableIntStateOf(128) }
    // A saved "actual size" choice may outlive the launcher ID after process
    // recreation. Do not index the current size menu with an obsolete selection.
    val availableSelected = if (selected in 0..(if (actual != null) commonSizes.size+1 else commonSizes.size)) selected else 2
    LaunchedEffect(availableSelected) {
        if (selected != availableSelected) selected = availableSelected
    }
    val size =
        when (availableSelected) {
            commonSizes.size -> Box(width, height)
            commonSizes.size+1 -> actual ?: sizeFor(commonSizes[2])
            else -> sizeFor(commonSizes[availableSelected])
        }
    val caps = ClockCapabilities.forConfig(c, size, Build.VERSION.SDK_INT)
    var group by rememberSaveable { mutableIntStateOf(if(c.panel.parts.isEmpty()) 0 else 3) }
    var warmBackdrop by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var saving by rememberSaveable { mutableStateOf(false) }
    var pick by rememberSaveable { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    val photo =
        rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
            if (uri != null)
                scope.launch {
                    importing = true
                    try {
                        val key = context.copyPhoto(uri)
                        change(history.current.copy(surface = SurfaceMode.PHOTO, photo = key))
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        context.note(R.string.photo_error)
                    } finally {
                        importing = false
                    }
                }
        }
    fun selectPhoto() = photo.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly))
    fun save(p: Preset) {
        scope.launch {
            try {
                context.aqua.edit { it.save(p) }
                context.note(R.string.success)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                context.note(R.string.save_error)
            }
        }
    }
    if (saving)
        NameDialog(name, { saving = false }) {
            save(Preset(it, c))
            saving = false
        }
    var desk by rememberSaveable { mutableStateOf(false) }
    if (desk) {
        androidx.activity.compose.BackHandler { desk = false }
        if (c.hasLettering && c.digitStyle != DigitStyle.PRINT) {
            NumeralStand(c, ::change) { desk = false }
            return
        }
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)) {
            Heading(R.string.desk) { Cmd(R.string.close) { desk = false } }
            ClockPreview(c, size, Modifier.weight(1f).fillMaxWidth(), true, desk = true)
            if (c.face == "bits") Muted(stringResource(R.string.bit_help))
            Muted(stringResource(R.string.desk_info))
        }
        return
    }
    if (pick) {
        androidx.activity.compose.BackHandler { pick = false }
        Column(Modifier.safeDrawingPadding().padding(horizontal = 16.dp)) {
            Heading(R.string.choose) { Cmd(R.string.cancel) { pick = false } }
            Explore(data) { next, _, _ ->
                change(next)
                pick = false
            }
        }
        return
    }
    Column(Modifier.safeDrawingPadding().fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            verticalAlignment = Align.CenterVertically,
        ) {
            IconButton(back) { Glyph(Symbol.BACK, stringResource(R.string.back)) }
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stringResource(R.string.editor_live), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton({ view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK); history = history.undo() }, enabled = history.past.isNotEmpty()) {
                Glyph(Symbol.UNDO, stringResource(R.string.undo))
            }
            IconButton({ view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK); history = history.redo() }, enabled = history.future.isNotEmpty()) {
                Glyph(Symbol.REDO, stringResource(R.string.redo))
            }
            Box {
                IconButton({ menu = true }) { Glyph(Symbol.MORE, stringResource(R.string.more)) }
                DropdownMenu(menu, { menu = false }) {
                    listOf<Pair<Int, () -> Unit>>(
                            R.string.change_design to { pick = true },
                            R.string.randomize to { change(shuffle(c)) },
                            R.string.reset to { change(face.defaults(data.settings)) },
                            R.string.import_json to { transfer.open(false) },
                            R.string.export_json to { transfer.export(Preset(name, c)) },
                        )
                        .forEach { (label, run) ->
                            DropdownMenuItem(
                                { Text(stringResource(label)) },
                                {
                                    menu = false
                                    run()
                                },
                            )
                        }
                    if (preset != null)
                        DropdownMenuItem(
                            { Text(stringResource(R.string.duplicate)) },
                            {
                                menu = false
                                saving = true
                            },
                        )
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
            val wide = maxWidth > maxHeight * 1.25f
            val preview: @Composable (Modifier) -> Unit = { mod ->
                Box(
                    mod.padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .then(if (face.isGlass || c.surface == SurfaceMode.CLEAR)
                            Modifier.previewBackdrop(face, warmBackdrop)
                        else Modifier.background(Brush.linearGradient(listOf(
                            MaterialTheme.colorScheme.surfaceContainer, MaterialTheme.colorScheme.surfaceVariant))))
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    contentAlignment = Align.Center,
                ) {
                    ClockPreview(c, size, Modifier.fillMaxSize().padding(bottom = 28.dp), true)
                    Surface(Modifier.align(Align.BottomEnd), shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = .94f)) {
                        Text("${size.w} × ${size.h} dp", Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            val controls: @Composable (Modifier) -> Unit = { mod ->
                val scroll = rememberScrollState()
                LaunchedEffect(group) { scroll.scrollTo(0) }
                Column(mod.clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow).padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val options =
                            commonSizes.map { "${it.first}×${it.second}" } +
                                stringResource(R.string.custom) +
                                (if (actual != null) listOf(stringResource(R.string.actual))
                                else emptyList())
                        Pick(options, availableSelected) { selected = it }
                        names(
                                R.string.style,
                                R.string.background,
                                R.string.layout,
                                if(c.panel.parts.isEmpty()) R.string.details else R.string.modules,
                                R.string.tap,
                            )
                            .forEachIndexed { i, t ->
                                FilterChip(
                                    group == i,
                                    { if (group != i) view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK); group = i },
                                    { Text(t) },
                                    shape = RoundedCornerShape(18.dp),
                                )
                            }
                    }
                    Column(
                        Modifier.fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(scroll)
                            .padding(bottom = 20.dp)
                    ) {
                        if (availableSelected == commonSizes.size) {
                            Adjust(R.string.width, width, 48..480) { width = it }
                            Adjust(R.string.height, height, 42..480) { height = it }
                        }
                        if (!caps.dateAvailable) Muted(stringResource(R.string.small_hint))
                        when (group) {
                            0 -> {
                                if (!face.analog && (c.panel.parts.isEmpty() || Module.TIME in c.panel.parts)) {
                                    NumeralPicker(c, ::change) { desk = true }
                                    if (c.hasLettering) {
                                        Adjust(R.string.digit_height, c.digitHeight, 80..350) {
                                            change(c.copy(digitHeight = it))
                                        }
                                        Adjust(R.string.digit_opacity, c.digitOpacity, 20..100) {
                                            change(c.copy(digitOpacity = it))
                                        }
                                        Toggle(R.string.digit_zero, c.leadingZero) {
                                            change(c.copy(leadingZero = it))
                                        }
                                        Muted(stringResource(R.string.digit_note))
                                    }
                                }
                                if (face.special && !c.hasLettering)
                                    OptionRow(R.string.desk, stringResource(R.string.desk_help)) {
                                        desk = true
                                    }
                                if (face.isGlass) {
                                    Adjust(R.string.glass_depth, c.glassDepth, 0..100) {
                                        change(c.copy(glassDepth = it))
                                    }
                                    if (c.surface == SurfaceMode.CLEAR) {
                                        Toggle(R.string.warm_preview, warmBackdrop) { warmBackdrop = it }
                                    }
                                    Muted(stringResource(R.string.glass_hint))
                                }
                                if (!caps.dynamicActive) StudioPaletteStrip(c, ::change)
                                Style(c, caps, ::change)
                            }
                            1 -> {
                                Heading(R.string.background)
                                Choices(
                                    names(
                                        R.string.solid,
                                        R.string.clear,
                                        R.string.gradient,
                                        R.string.photo,
                                    ),
                                    c.surface.ordinal,
                                ) {
                                    if (it == 3 && c.photo == null) selectPhoto()
                                    else change(c.copy(surface = SurfaceMode.entries[it]))
                                }
                                if (c.surface == SurfaceMode.PHOTO) {
                                    Cmd(R.string.select_photo) { selectPhoto() }
                                    Muted(stringResource(R.string.export_note))
                                }
                                if (importing) LinearProgressIndicator(Modifier.fillMaxWidth())
                                if (
                                    !caps.dynamicActive &&
                                        c.surface in listOf(SurfaceMode.SOLID, SurfaceMode.GRADIENT)
                                ) {
                                    ColorRow(R.string.color, c.bg) { change(c.copy(bg = it)) }
                                    if (c.surface == SurfaceMode.GRADIENT)
                                        ColorRow(R.string.end_color, c.end) {
                                            change(c.copy(end = it))
                                        }
                                }
                                if (c.surface != SurfaceMode.CLEAR)
                                    Toggle(R.string.shadow, c.shadow) {
                                        change(c.copy(shadow = it))
                                    }
                            }
                            2 -> {
                                Adjust(R.string.padding, c.padding, 0..32) {
                                    change(c.copy(padding = it))
                                }
                                Adjust(R.string.border, c.border, 0..8) {
                                    change(c.copy(border = it))
                                }
                                Adjust(R.string.radius, c.radius, 0..80) {
                                    change(c.copy(radius = it))
                                }
                                if (caps.alignmentAvailable) {
                                    Heading(R.string.align)
                                    Choices(
                                        names(R.string.start, R.string.center, R.string.end),
                                        c.align.ordinal,
                                    ) {
                                        change(c.copy(align = Alignment.entries[it]))
                                    }
                                }
                            }
                            3 -> {
                                if(!face.analog && face.panelSpec==null) {
                                    Toggle(R.string.enable_modules,c.panel.parts.isNotEmpty()) {
                                        change(c.copy(panel=if(it) Panel(parts=listOf(Module.TIME,Module.LUNAR)) else Panel()))
                                    }
                                }
                                if(!face.analog && c.panel.parts.isNotEmpty()) {
                                    PanelEditor(c,size,::change)
                                } else {
                                if (caps.zoneAvailable)
                                    ZoneChoice(c.zone) { change(c.copy(zone = it)) }
                                if (!face.analog) {
                                    FormatChoice(c.format) { change(c.copy(format = it)) }
                                    if (caps.periodAvailable)
                                        Toggle(R.string.period, c.period) {
                                            change(c.copy(period = it))
                                        }
                                    if (caps.secondsAvailable)
                                        Toggle(R.string.seconds, c.seconds) {
                                            change(c.copy(seconds = it))
                                        }
                                }
                                if (caps.dateAvailable) {
                                    Toggle(R.string.date, c.date) { change(c.copy(date = it)) }
                                    Toggle(R.string.weekday, c.weekday) { change(c.copy(weekday = it)) }
                                }
                                if (caps.batteryAvailable) {
                                    Toggle(R.string.battery, c.battery) { change(c.copy(battery = it)) }
                                    if (c.battery) Muted(stringResource(R.string.battery_hint))
                                }
                                if (
                                    !caps.dateAvailable || !caps.batteryAvailable ||
                                    (face.seconds && !caps.secondsAvailable) ||
                                    (!face.analog && c.format != Format.H24 && !caps.periodAvailable)
                                ) Muted(stringResource(R.string.size_preference_hint))
                                }
                            }
                            else -> {
                                Heading(R.string.tap)
                                Choices(
                                    names(
                                        R.string.edit,
                                        R.string.open_app,
                                        R.string.alarms,
                                        R.string.calendar,
                                        R.string.refresh,
                                        R.string.nothing,
                                    ),
                                    c.tap.ordinal,
                                ) {
                                    change(c.copy(tap = Tap.entries[it]))
                                }
                            }
                        }
                    }
                }
            }
            if (wide)
                Row {
                    preview(Modifier.weight(1f).fillMaxHeight())
                    controls(Modifier.weight(1f))
                }
            else
                Column {
                    preview(
                        Modifier.fillMaxWidth()
                            .height((this@BoxWithConstraints.maxHeight * .44f).coerceAtMost(310.dp))
                    )
                    controls(Modifier.weight(1f))
                }
        }
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                { if (preset == null) saving = true else save(preset.copy(config = c)) },
                Modifier.weight(1f),
                contentPadding = PaddingValues(8.dp),
            ) {
                Text(stringResource(if (preset == null) R.string.save_as else R.string.save_preset))
            }
            Button(
                { submit(c) },
                Modifier.weight(1f),
                contentPadding = PaddingValues(12.dp),
                enabled = !importing,
            ) {
                Text(stringResource(if (id > 0) R.string.apply_widget else R.string.add))
            }
        }
    }
}

@Composable
private fun Style(c: Config, caps: ClockCapabilities, change: (Config) -> Unit) {
    val face = Catalog[c.face]
    if (Build.VERSION.SDK_INT >= 31)
        Toggle(R.string.dynamic, c.dynamic) { change(c.copy(dynamic = it)) }
    if (Build.VERSION.SDK_INT < 31 && c.dynamic)
        Muted(stringResource(R.string.dynamic_legacy_hint))
    if (!caps.dynamicActive) {
        val legacy = Build.VERSION.SDK_INT < 31
        ColorRow(
            if (!face.analog) R.string.text_color
            else if (legacy) R.string.dial_color else R.string.hand_color,
            c.ink,
        ) {
            change(c.copy(ink = it))
        }
        ColorRow(if (face.analog && !legacy) R.string.minute_hand else R.string.accent, c.accent) {
            change(c.copy(accent = it))
        }
        val backgrounds = when (c.surface) {
            SurfaceMode.SOLID -> listOf(c.bg)
            SurfaceMode.GRADIENT -> listOf(c.bg, c.end)
            else -> emptyList()
        }
        if (backgrounds.any { bg ->
            listOf(c.ink, c.accent).any { ColorUtils.calculateContrast(it, bg) < 4.5 }
        }) Muted(stringResource(R.string.contrast))
        if (c.surface == SurfaceMode.PHOTO || c.surface == SurfaceMode.CLEAR)
            Muted(stringResource(R.string.wallpaper_contrast_hint))
    }
    if (face.analog) {
        Heading(R.string.hand)
        Choices(names(R.string.needle, R.string.sword, R.string.baton), c.hand.ordinal) {
            change(c.copy(hand = Hand.entries[it]))
        }
        if (Build.VERSION.SDK_INT >= 31)
            Adjust(R.string.hand_width, c.thickness, 50..200) { change(c.copy(thickness = it)) }
        else Muted(stringResource(R.string.legacy))
        Toggle(R.string.hour_marks, c.hours) { change(c.copy(hours = it)) }
        Toggle(R.string.minute_marks, c.minutes) { change(c.copy(minutes = it)) }
    } else if(c.panel.parts.isEmpty() || Module.TIME in c.panel.parts) {
        if (c.hasLettering) {
            Adjust(R.string.tracking, c.tracking, -4..20) { change(c.copy(tracking = it)) }
        } else if (!face.special) {
            Heading(R.string.font)
            Choices(names(R.string.sans, R.string.serif, R.string.mono), c.font.ordinal) {
                change(c.copy(font = Font.entries[it]))
            }
            Toggle(R.string.bold, c.bold) { change(c.copy(bold = it)) }
            Adjust(R.string.tracking, c.tracking, -4..20) { change(c.copy(tracking = it)) }
        }
        Adjust(R.string.font_size, c.scale, 60..140) { change(c.copy(scale = it)) }
    }
}

@Composable
internal fun Adjust(title: Int, value: Int, range: IntRange, select: (Int) -> Unit) {
    val name = stringResource(title)
    Text(stringResource(R.string.value, name, value), Modifier.padding(top = 8.dp))
    val slider =
        remember(title, range) {
            SliderState(value.toFloat(), trackRange = range.first.toFloat()..range.last.toFloat())
        }
    LaunchedEffect(value) { if (slider.value.roundToInt() != value) slider.value = value.toFloat() }
    Slider(
        slider,
        {
            slider.value = it
            val next = it.roundToInt()
            if (next != value) select(next)
        },
        modifier = Modifier.semantics { contentDescription = name },
    )
}

@Composable
internal fun ColorRow(title: Int, value: Int, select: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val hex = String.format(Locale.ROOT, "%06X", value and 0xffffff)
    Row(
        Modifier.fillMaxWidth().clickable { open = true }.heightIn(min = 52.dp),
        verticalAlignment = Align.CenterVertically,
    ) {
        Text(stringResource(title), Modifier.weight(1f))
        Muted("#$hex")
        Spacer(Modifier.width(12.dp))
        Box(
            Modifier.size(30.dp)
                .background(Color(value), RoundedCornerShape(10.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
        )
    }
    if (open) {
        var input by rememberSaveable { mutableStateOf(hex) }
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(stringResource(title)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    FlowRow(Modifier.selectableGroup()) {
                        listOf(
                                "FFFFFF",
                                "F1E9D4",
                                "FFBE73",
                                "FF8994",
                                "C7B2FF",
                                "88D6FF",
                                "83F9D3",
                                "B3EF7B",
                                "056B5E",
                                "143C42",
                                "562A47",
                                "14233C",
                                "252428",
                                "000000",
                            )
                            .forEach { code ->
                                Box(
                                    Modifier.size(48.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .selectable(
                                            selected = input == code,
                                            role = Role.RadioButton,
                                            onClick = { input = code },
                                        )
                                        .semantics { contentDescription = "#$code" }
                                        .padding(5.dp)
                                        .background(
                                            Color("#$code".toColorInt()),
                                            RoundedCornerShape(19.dp),
                                        )
                                        .border(
                                            if (input == code) 3.dp else 1.dp,
                                            MaterialTheme.colorScheme.outline,
                                            RoundedCornerShape(19.dp),
                                        )
                                )
                            }
                    }
                    OutlinedTextField(
                        input,
                        {
                            input =
                                it.filter { ch -> ch in "0123456789abcdefABCDEF" }
                                    .take(6)
                                    .uppercase()
                        },
                        label = { Text(stringResource(R.string.hex)) },
                        singleLine = true,
                        prefix = { Text("#") },
                    )
                }
            },
            confirmButton = {
                TextButton(
                    {
                        select("#$input".toColorInt())
                        open = false
                    },
                    enabled = input.length == 6,
                ) {
                    Text(stringResource(R.string.done))
                }
            },
            dismissButton = { Cmd(R.string.cancel) { open = false } },
        )
    }
}


/** One action preserves typography, face ID, details, time and undo history. */
@Composable
private fun StudioPaletteStrip(c: Config, change: (Config) -> Unit) {
    Heading(R.string.editor_palette)
    val palettes = remember { listOf("surge", "twinpool", "cascade", "duet", "puff", "almond", "daybreak", "lens", "pebble", "sundial", "terminal", "aurora", "lotus", "folio2").map { Catalog[it] } }
    LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(palettes, key = { it.id }) { palette ->
            val active = c.bg == palette.background.toInt() && c.ink == palette.foreground.toInt() &&
                c.accent == palette.highlight.toInt()
            Column(Modifier.width(76.dp).clip(RoundedCornerShape(18.dp))
                .selectable(active, role = androidx.compose.ui.semantics.Role.RadioButton, onClick = {
                    change(c.copy(bg = palette.background.toInt(), ink = palette.foreground.toInt(),
                        accent = palette.highlight.toInt(), end = palette.defaults().let {
                            if (it.surface == SurfaceMode.GRADIENT) it.end else it.bg
                        }, dynamic = false))
                }).padding(4.dp), horizontalAlignment = Align.CenterHorizontally) {
                Row(Modifier.fillMaxWidth().height(48.dp).clip(RoundedCornerShape(16.dp))
                    .border(if (active) 2.dp else 0.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))) {
                    Box(Modifier.weight(2f).fillMaxHeight().background(Color(palette.background)))
                    Box(Modifier.weight(1f).fillMaxHeight().background(Color(palette.foreground)))
                    Box(Modifier.weight(1f).fillMaxHeight().background(Color(palette.highlight)))
                }
                Text(stringResource(palette.name), style = MaterialTheme.typography.labelSmall,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

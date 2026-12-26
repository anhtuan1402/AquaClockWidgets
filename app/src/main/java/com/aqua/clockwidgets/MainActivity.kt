package com.aqua.clockwidgets

import android.content.Intent
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment as Align
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class ConfigureActivity : MainActivity()

open class MainActivity : AppCompatActivity() {
    private var submitting = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val id = if (this is ConfigureActivity) intent.widgetId() else 0
        if (this is ConfigureActivity) {
            setResult(RESULT_CANCELED, Intent().widgetId(id))
            if (!owns(id)) {
                finish()
                return
            }
        }
        if (this !is ConfigureActivity && savedInstanceState == null) aqua.reconcileWidgets()
        setContent {
            val state by aqua.store.data.collectAsStateWithLifecycle(null)
            state?.let { data ->
                AquaTheme(data.settings) {
                    val dark = MaterialTheme.colorScheme.surface.luminance() < .45
                    LaunchedEffect(dark) {
                        val style = if (dark) SystemBarStyle.dark(0) else SystemBarStyle.light(0, 0)
                        enableEdgeToEdge(style, style)
                    }
                    Surface(Modifier.fillMaxSize()) {
                        if (data.recovered)
                            Confirm(
                                stringResource(R.string.recovery),
                                R.string.done,
                                { change { it.copy(recovered = false) } },
                            ) {
                                change { it.copy(recovered = false) }
                            }
                        Studio(data, id, { finish() }, ::submit)
                    }
                }
            }
        }
    }

    private fun submit(id: Int, c: Config) {
        if (submitting) return
        submitting = true
        lifecycleScope.launch {
            try {
                if (id != 0) {
                    val full = aqua.applyWidget(id, c)
                    if (!full) note(R.string.widget_fallback)
                    if (this@MainActivity is ConfigureActivity) {
                        setResult(RESULT_OK, Intent().widgetId(id))
                        finish()
                    } else if (full) note(R.string.success)
                } else if (!aqua.pin(c)) note(R.string.picker_hint)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                note(R.string.save_error)
            } finally {
                submitting = false
            }
        }
    }
}

typealias EditClock = (Config, Int, String?) -> Unit

@Composable
private fun Studio(data: Library, request: Int, finish: () -> Unit, submit: (Int, Config) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val destinationState = rememberSaveableStateHolder()
    var target by rememberSaveable { mutableIntStateOf(request) }
    var preset by rememberSaveable { mutableStateOf<String?>(null) }
    var selected by rememberSaveable {
        mutableStateOf(data.installed[request]?.let { Codec.json.encodeToString(it) })
    }
    val config = remember(selected) { selected?.let { Codec.json.decodeFromString<Config>(it) } }
    val edit: EditClock = { c, id, key ->
        target = if (request > 0) request else id
        preset = key
        selected = Codec.json.encodeToString(c)
    }
    fun back() {
        if (selected != null) selected = null else if (request > 0) finish() else tab = 0
    }
    BackHandler(selected != null || tab != 0 || request > 0) { back() }
    if (config != null) {
        Editor(data, config, target, preset, { back() }, { c -> submit(target, c) })
        return
    }
    if (request > 0) {
        Column(Modifier.safeDrawingPadding().padding(horizontal = 16.dp)) {
            Heading(R.string.choose) { Cmd(R.string.cancel, finish) }
            if (data.presets.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(data.presets, key = { it.id }) { preset ->
                        SuggestionChip(
                            { edit(preset.config, request, null) },
                            { Text(preset.name, maxLines = 1) },
                        )
                    }
                }
            }
            Explore(data, edit)
        }
        return
    }
    val titles = names(R.string.home, R.string.explore, R.string.forecast, R.string.almanac, R.string.mine)
    val icons = listOf(Symbol.HOME, Symbol.EXPLORE, Symbol.SUN, Symbol.CALENDAR, Symbol.WIDGETS)
    BoxWithConstraints(Modifier.safeDrawingPadding()) {
        val wide = maxWidth >= 660.dp
        Row(Modifier.fillMaxSize()) {
            if (wide)
                NavigationRail {
                    titles.forEachIndexed { i, t ->
                        NavigationRailItem(
                            tab == i,
                            { tab = i },
                            { Glyph(icons[i]) },
                            label = { Text(t) },
                        )
                    }
                }
            Column(Modifier.weight(1f)) {
                Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 18.dp)) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 62.dp),
                        verticalAlignment = Align.CenterVertically,
                    ) {
                        if(tab==5) IconButton({tab=0}) { Glyph(Symbol.BACK,stringResource(R.string.home)) }
                        if (tab == 0) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary,
                            ) {
                                Box(Modifier.padding(7.dp)) { Glyph(Symbol.HOME) }
                            }
                            Spacer(Modifier.width(10.dp))
                        }
                        Text(
                            if (tab == 0) stringResource(R.string.app_name) else if (tab==5) stringResource(R.string.settings) else titles[tab],
                            Modifier.weight(1f),
                            fontWeight = FontWeight.Bold,
                            fontSize = 25.sp,
                            letterSpacing = (-.65).sp,
                        )
                        if (tab == 0) IconButton({ tab = 1 }) { Glyph(Symbol.EXPLORE, titles[1]) }
                        if(tab!=5) IconButton({tab=5}) { Glyph(Symbol.SETTINGS,stringResource(R.string.settings)) }
                    }
                    destinationState.SaveableStateProvider(tab) {
                        when (tab) {
                            0 -> Home(data, edit, { tab=2 }, { tab=3 }) { tab = 1 }
                            1 -> Explore(data, edit)
                            4 -> MyWidgets(data, edit)
                            3 -> Almanac()
                            2 -> WeatherScreen()
                            else -> Preferences(data)
                        }
                    }
                }
                if (!wide)
                    Surface(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                    NavigationBar(
                        windowInsets = WindowInsets(0, 0, 0, 0),
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        titles.forEachIndexed { i, t ->
                            NavigationBarItem(
                                tab == i,
                                { tab = i },
                                { Glyph(icons[i]) },
                                label = {
                                    Text(
                                        t,
                                        maxLines = 2,
                                        style = MaterialTheme.typography.labelSmall,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                    }
            }
        }
    }
}

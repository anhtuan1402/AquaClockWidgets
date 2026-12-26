package com.aqua.clockwidgets

import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment as Align
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MyWidgets(data: Library, edit: EditClock) {
    val context = LocalContext.current
    val transfer = rememberTransfer(data)
    var rename by remember { mutableStateOf<Preset?>(null) }
    var remove by remember { mutableStateOf<Preset?>(null) }
    LazyColumn(
        contentPadding = PaddingValues(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text(stringResource(R.string.collection_title), style = MaterialTheme.typography.headlineLarge)
            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(R.string.installed to data.installed.size, R.string.saved to data.presets.size).forEach { (label, count) ->
                    Surface(Modifier.weight(1f), shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainer) {
                        Column(Modifier.padding(20.dp)) {
                            Text(count.toString(), style = MaterialTheme.typography.displaySmall)
                            Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            Heading(R.string.installed)
            if (data.installed.isEmpty()) Muted(stringResource(R.string.installed_empty))
        }
        items(data.installed.toList(), key = { "w" + it.first }) { (id, c) ->
            val name = stringResource(R.string.widget_no, stringResource(Catalog[c.face].name), id)
            LibraryRow(
                name,
                c,
                { edit(c, id, null) },
                listOf(
                    R.string.edit to { edit(c, id, null) },
                    R.string.save_as to { rename = Preset(name, c) },
                    R.string.export_json to { transfer.export(Preset(name, c)) },
                ),
            )
        }
        item {
            Heading(R.string.saved) { Cmd(R.string.import_json) { transfer.open(false) } }
            if (data.presets.isEmpty()) Muted(stringResource(R.string.saved_empty))
        }
        items(data.presets, key = { "p" + it.id }) { p ->
            val copy = stringResource(R.string.copy, p.name)
            LibraryRow(
                p.name,
                p.config,
                { edit(p.config, 0, p.id) },
                listOf(
                    R.string.edit to { edit(p.config, 0, p.id) },
                    R.string.duplicate to { rename = Preset(copy, p.config) },
                    R.string.rename to { rename = p },
                    R.string.export_json to { transfer.export(p) },
                    R.string.delete to { remove = p },
                ),
            )
        }
    }
    rename?.let { p ->
        NameDialog(p.name, { rename = null }) { name ->
            context.change { it.save(p.copy(name = name)) }
            rename = null
        }
    }
    remove?.let { p ->
        Confirm(
            stringResource(R.string.confirm_delete, p.name),
            R.string.delete,
            { remove = null },
        ) {
            context.change { it.copy(presets = it.presets.filterNot { row -> row.id == p.id }) }
            remove = null
        }
    }
}

@Composable
private fun LibraryRow(
    name: String,
    c: Config,
    click: () -> Unit,
    options: List<Pair<Int, () -> Unit>>,
) {
    var show by remember { mutableStateOf(false) }
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = click)
            .padding(14.dp),
        verticalAlignment = Align.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ClockPreview(c, Box(120, 104), Modifier.width(120.dp).height(104.dp))
        Column(Modifier.weight(1f)) {
            Text(
                name,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Muted(c.zone.ifEmpty { stringResource(R.string.system) })
        }
        Box {
            IconButton({ show = true }) { Glyph(Symbol.MORE, stringResource(R.string.more)) }
            DropdownMenu(show, { show = false }) {
                options.forEach { (res, run) ->
                    DropdownMenuItem(
                        { Text(stringResource(res)) },
                        {
                            show = false
                            run()
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun Preferences(data: Library) {
    val context = LocalContext.current
    val transfer = rememberTransfer(data)
    val s = data.settings
    var info by remember { mutableIntStateOf(0) }
    fun save(next: Settings) {
        context.aqua.scope.launch {
            try {
                context.aqua.edit { it.copy(settings = next) }
                if (next.language != s.language)
                    withContext(Dispatchers.Main) {
                        applyLanguage(next.language)
                        context.aqua.refreshAll()
                    }
            } catch (e: java.io.IOException) {
                withContext(Dispatchers.Main) { context.note(R.string.save_error) }
            }
        }
    }
    LazyColumn(contentPadding = PaddingValues(bottom = 28.dp)) {
        item {
            Surface(shape = MaterialTheme.shapes.extraLarge, color = MaterialTheme.colorScheme.surfaceContainer) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Heading(R.string.theme)
            Choices(
                names(R.string.system, R.string.light, R.string.dark, R.string.black),
                s.theme.ordinal,
            ) {
                save(s.copy(theme = ThemeMode.entries[it]))
            }
            if (Build.VERSION.SDK_INT >= 31)
                Toggle(R.string.dynamic, s.dynamic) { save(s.copy(dynamic = it)) }
                }
            }
            Heading(R.string.language)
            val languages = listOf("", "en", "vi")
            val active = AppCompatDelegate.getApplicationLocales()[0]?.language.orEmpty()
            Choices(
                names(R.string.system, R.string.english, R.string.vietnamese),
                languages.indexOf(active),
            ) {
                save(s.copy(language = languages[it]))
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Heading(R.string.defaults)
            FormatChoice(s.format) { save(s.copy(format = it)) }
            ZoneChoice(s.zone) { save(s.copy(zone = it)) }
        }
        item {
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            Heading(R.string.transfer)
            Muted(stringResource(R.string.transfer_info))
            Row {
                Cmd(R.string.backup) { transfer.export(null) }
                Cmd(R.string.restore) { transfer.open(true) }
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            OptionRow(R.string.privacy) { info = R.string.privacy_body }
            OptionRow(R.string.licenses) { info = R.string.license_body }
            OptionRow(R.string.about) { info = R.string.about_body }
        }
    }
    if (info != 0) {
        val resources = androidx.compose.ui.platform.LocalResources.current
        val license by
            produceState("", info, resources) {
                if (info == R.string.license_body)
                    value =
                        withContext(Dispatchers.IO) {
                            resources.openRawResource(R.raw.apache_license).bufferedReader().use {
                                it.readText()
                            }
                        }
            }
        AlertDialog(
            onDismissRequest = { info = 0 },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(stringResource(info))
                    if (license.isNotBlank())
                        Text(license, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { Cmd(R.string.done) { info = 0 } },
        )
    }
}

package com.aqua.clockwidgets

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment as Align
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
private fun Favorite(face: Face, data: Library) {
    val context = LocalContext.current
    val liked = face.id in data.favorites
    val view = androidx.compose.ui.platform.LocalView.current
    val tint by animateColorAsState(if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(180), label = "favorite")
    IconToggleButton(
        checked = liked,
        onCheckedChange = { checked ->
            view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
            context.change {
                it.copy(favorites = if (checked) it.favorites + face.id else it.favorites - face.id)
            }
        },
    ) {
        Glyph(
            if (liked) Symbol.LIKED else Symbol.HEART,
            stringResource(if (liked) R.string.unfavorite else R.string.favorite),
            tint,
        )
    }
}

@Composable
private fun Tile(face: Face, data: Library, edit: EditClock, modifier: Modifier = Modifier) {
    val c = remember(face, data.settings) { face.defaults(data.settings) }
    val type = stringResource(when(face.group){ Collection.SKY -> R.string.forecast; Collection.DATES -> R.string.almanac; Collection.SMART -> R.string.smart_group; else -> if(face.analog) R.string.analog else R.string.digital })
    val title = stringResource(face.name)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(Modifier.padding(10.dp)) {
            // Separate the main action from the favorite action for touch and TalkBack.
            Column(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClickLabel = title) { edit(c, 0, null) }
            ) {
                BoxWithConstraints(Modifier.fillMaxWidth().then(
                    if (c.surface == SurfaceMode.CLEAR) Modifier.previewBackdrop(face).padding(8.dp)
                    else Modifier
                )) {
                    ClockPreview(
                        c,
                        if (face.panelSpec!=null) Box(296, if(c.panel.parts.size>=4 || Module.MONTH in c.panel.parts) 296 else 168) else if (face.analog) Box(144, 144) else Box(148, 112),
                        Modifier.fillMaxWidth().height((maxWidth * .95f).coerceIn(112.dp, 200.dp)),
                        exact = face.panelSpec!=null,
                    )
                }
                Text(
                    title,
                    Modifier.fillMaxWidth().padding(start = 4.dp, top = 10.dp, end = 4.dp),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp),
                verticalAlignment = Align.CenterVertically,
            ) {
                Text(
                    type,
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Favorite(face, data)
            }
        }
    }
}

@Composable
private fun Shelf(list: List<Face>, data: Library, edit: EditClock) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        items(list, key = { it.id }) { face -> Tile(face, data, edit, Modifier.width(154.dp)) }
    }
}

@Composable
fun Home(data: Library, edit: EditClock, weather: () -> Unit = {}, calendar: () -> Unit = {}, explore: () -> Unit) {
    val featured = remember { listOf(Catalog["smart_today"],Catalog["smart_liquid"]) + NumeralFaces.all + DigitalDrop.featured.take(2) }
    val pager = rememberPagerState { featured.size }
    val active = featured[pager.currentPage]
    val groups =
        names(
            R.string.modern,
            R.string.instrument,
            R.string.classic,
            R.string.electronic,
            R.string.graphic,
            R.string.group_prism,
            R.string.group_soft,
            R.string.group_kinetic,
            R.string.group_circuit,
            R.string.group_atmosphere,
            R.string.group_petal,
            R.string.group_journal,
            R.string.group_liquid,
            R.string.group_round,
            R.string.group_numerals,
            R.string.forecast,
            R.string.almanac,
            R.string.smart_group,
        )
    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        item { TodayStrip(weather,calendar) }
        item {
            Heading(if(active.panelSpec!=null) R.string.smart_group else R.string.digital) {
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    featured.indices.forEach { i ->
                        val width by animateDpAsState(if (pager.currentPage == i) 20.dp else 6.dp,
                            animationSpec = tween(200), label = "page indicator")
                        Box(
                            Modifier.size(width, 6.dp)
                                .background(
                                    if (pager.currentPage == i) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outlineVariant,
                                    RoundedCornerShape(4.dp),
                                )
                        )
                    }
                }
            }
            HorizontalPager(pager, pageSpacing = 14.dp, modifier = Modifier.fillMaxWidth()) { page
                ->
                val face = featured[page]
                val c = face.defaults(data.settings)
                Box(
                    Modifier.fillMaxWidth().height(254.dp).clip(RoundedCornerShape(32.dp))
                        .previewBackdrop(face)
                        .clickable { edit(c, 0, null) }.padding(24.dp),
                    contentAlignment = Align.Center,
                ) {
                    val square = face.id in listOf("duet", "cascade", "summit", "vapour")
                    ClockPreview(c, if (square) Box(168, 168) else if(face.panelSpec!=null) Box(296, 216) else Box(296, 128),
                        Modifier.fillMaxSize().widthIn(max = 440.dp), exact = true)
                }
            }
            Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Align.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(active.name),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 23.sp,
                    )
                    Muted(groups[active.group.ordinal])
                }
                Favorite(active, data)
                Button({ edit(active.defaults(data.settings), 0, null) }) {
                    Text(stringResource(R.string.quick))
                }
            }
        }
        item {
            Heading(R.string.group_numerals)
            Shelf(NumeralFaces.all, data, edit)
        }
        listOf(Collection.SMART,Collection.DATES,Collection.SKY).forEach { group ->
            item(key=group.name) {
                Heading(when(group){Collection.SMART -> R.string.smart_group;Collection.SKY -> R.string.forecast;else -> R.string.almanac}) {Cmd(R.string.see_all,explore)}
                Shelf(Catalog.all.filter {it.group==group},data,edit)
            }
        }
        item {
            Heading(R.string.group_liquid) { Cmd(R.string.see_all, explore) }
            Shelf(DigitalDrop.glass, data, edit)
        }
        item {
            Heading(R.string.group_round)
            Shelf(DigitalDrop.round, data, edit)
        }
        if (data.installed.isNotEmpty() || data.presets.isNotEmpty()) {
            item {
                Heading(R.string.edits)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(data.installed.toList().take(4)) { (id, c) ->
                        ClockPreview(
                            c,
                            Box(138, 102),
                            Modifier.width(138.dp).height(102.dp).clickable { edit(c, id, null) },
                        )
                    }
                    items(data.presets.take(4)) { p ->
                        ClockPreview(
                            p.config,
                            Box(138, 102),
                            Modifier.width(138.dp).height(102.dp).clickable {
                                edit(p.config, 0, p.id)
                            },
                        )
                    }
                }
            }
        }
        item {
            Heading(R.string.recommended) { Cmd(R.string.see_all, explore) }
            val curated =
                listOf("icefold", "terminal", "drift", "aurora", "horizon", "lcd", "poster", "words")
            Shelf(
                (data.favorites + curated).filter { it != active.id }.take(8).map { Catalog[it] },
                data,
                edit,
            )
        }
        StudioFaces.groups.forEach { group ->
            item(key = group.name) {
                Text(groups[group.ordinal], style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(bottom = 10.dp))
                Shelf(Catalog.all.filter { it.group == group }, data, edit)
            }
        }
    }
}

@Composable
fun Explore(data: Library, edit: EditClock) {
    var query by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableIntStateOf(0) }
    var look by rememberSaveable { mutableIntStateOf(0) }
    var collection by rememberSaveable { mutableIntStateOf(0) }
    var size by rememberSaveable { mutableIntStateOf(0) }
    val resources = androidx.compose.ui.platform.LocalResources.current
    val groups =
        names(
            R.string.collection,
            R.string.modern,
            R.string.instrument,
            R.string.classic,
            R.string.electronic,
            R.string.graphic,
            R.string.group_prism,
            R.string.group_soft,
            R.string.group_kinetic,
            R.string.group_circuit,
            R.string.group_atmosphere,
            R.string.group_petal,
            R.string.group_journal,
            R.string.group_liquid,
            R.string.group_round,
            R.string.group_numerals,
            R.string.forecast,
            R.string.almanac,
            R.string.smart_group,
        )
    val list =
        remember { NumeralFaces.all + DigitalDrop.featured + Catalog.all.filterNot { it.isDrop || it.group == Collection.NUMERALS }.sortedBy { it.analog } }.filter { face ->
            val matches =
                resources.getString(face.name).contains(query.trim(), true) ||
                    groups[face.group.ordinal + 1].contains(query.trim(), true)
            matches &&
                when (kind) {
                    1 -> face.analog
                    2 -> !face.analog && face.panelSpec==null
                    4 -> face.group==Collection.SKY
                    5 -> face.group==Collection.DATES
                    6 -> face.group==Collection.SMART
                    3 -> face.id in data.favorites
                    else -> true
                } &&
                when(look) {
                    1 -> face.defaults().surface==SurfaceMode.CLEAR
                    2 -> face.isGlass || face.panelSpec?.pattern in listOf(Pattern.ICE, Pattern.GLASS)
                    3 -> (face.panelSpec?.parts?.size ?: 1)<=2
                    4 -> (face.panelSpec?.parts?.size ?: 1)>2
                    5 -> android.graphics.Color.red(face.background.toInt())>android.graphics.Color.blue(face.background.toInt())
                    6 -> android.graphics.Color.red(face.background.toInt())<=android.graphics.Color.blue(face.background.toInt())
                    else -> true
                } &&
                (collection == 0 || face.group.ordinal + 1 == collection) &&
                (size == 0 || sizeFor(commonSizes[size - 1]).let { face.supports(it.w, it.h) })
        }
    val grid = rememberLazyGridState()
    val filterKey = "$look/$kind/$collection/$size/$query"
    var lastFilterKey by rememberSaveable { mutableStateOf(filterKey) }
    LaunchedEffect(filterKey) {
        if (lastFilterKey != filterKey) {
            grid.scrollToItem(0)
            lastFilterKey = filterKey
        }
    }
    LazyVerticalGrid(
        GridCells.Adaptive(142.dp),
        state = grid,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 20.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                OutlinedTextField(
                    query,
                    { query = it.take(80) },
                    Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.search)) },
                    leadingIcon = { Glyph(Symbol.EXPLORE) },
                    trailingIcon = {
                        if (query.isNotEmpty())
                            IconButton({ query = "" }) {
                                Glyph(Symbol.CLOSE, stringResource(R.string.close))
                            }
                    },
                    shape = RoundedCornerShape(20.dp),
                )
                Choices(
                    names(R.string.all, R.string.analog, R.string.digital, R.string.favorites, R.string.forecast, R.string.almanac, R.string.smart_group),
                    kind,
                ) {
                    kind = it
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pick(names(R.string.style,R.string.clear_filter,R.string.glass_filter,R.string.compact_filter,
                        R.string.dense_filter,R.string.warm_filter,R.string.cool_filter),look) {look=it}
                    Pick(groups, collection) { collection = it }
                    Pick(
                        listOf(stringResource(R.string.size)) +
                            commonSizes.map { "${it.first} × ${it.second}" },
                        size,
                    ) {
                        size = it
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Align.CenterVertically,
                ) {
                    val result = androidx.compose.ui.res.pluralStringResource(
                        R.plurals.design_count, list.size, list.size
                    )
                    Text(
                        result,
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (query.isNotEmpty() || kind != 0 || collection != 0 || size != 0)
                        Cmd(R.string.clear_filters) {
                            query = ""
                            kind = 0
                            collection = 0
                            size = 0
                        }
                }
                if (list.isEmpty()) Muted(stringResource(R.string.empty))
            }
        }
        items(list, key = { it.id }) { face -> Tile(face, data, edit) }
    }
}

@Composable
fun Pick(labels: List<String>, value: Int, choose: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        AssistChip({ open = true }, { Text(labels[value]) }, trailingIcon = { Text("▾") })
        DropdownMenu(open, { open = false }) {
            labels.forEachIndexed { i, t ->
                DropdownMenuItem(
                    { Text(t) },
                    {
                        choose(i)
                        open = false
                    },
                )
            }
        }
    }
}

@Composable
private fun TodayStrip(weather:()->Unit, calendar:()->Unit) {
    val locale=localLanguage()
    val vi=locale.language=="vi"
    val today=vietnamToday()
    val repo=LocalContext.current.aqua.weather
    val prefs by repo.settings.collectAsState()
    val rev by repo.revision.collectAsState()
    val f=remember(rev,prefs) {repo.cached()}
    val now by produceState(java.time.Instant.now().epochSecond) {
        while(true) { value=java.time.Instant.now().epochSecond;kotlinx.coroutines.delay(60000) }
    }
    Surface(shape=RoundedCornerShape(26.dp),color=MaterialTheme.colorScheme.surfaceContainerHigh) {
        Row(Modifier.fillMaxWidth().padding(8.dp),verticalAlignment=Align.CenterVertically) {
            Column(Modifier.weight(1.2f).clickable(onClick=calendar).padding(8.dp)) {
                Text(today.format(java.time.format.DateTimeFormatter.ofPattern("EEE, d MMM",locale)),
                    style=MaterialTheme.typography.titleMedium)
                val date=VietCalendar.lunar(today)
                Text((if(vi)"Âm " else "Lunar ")+date.short(vi)+" · "+date.yearName,style=MaterialTheme.typography.labelMedium)
            }
            Row(Modifier.weight(1f).clickable(onClick=weather).heightIn(min=52.dp),verticalAlignment=Align.CenterVertically) {
                WeatherGlyph(f?.current?.code,f?.current?.day!=false,prefs.icons,38)
                Column {
                    Text(f?.current?.temp?.temp(prefs.imperial) ?: stringResource(R.string.forecast),style=MaterialTheme.typography.titleMedium)
                    if(f!=null) Text(if(f.stale(now))stringResource(R.string.wx_stale) else f.place.name.substringBefore(','),
                        style=MaterialTheme.typography.labelSmall,maxLines=2,overflow=TextOverflow.Ellipsis)
                }
            }
        }
    }
}

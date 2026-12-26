package com.aqua.clockwidgets

import android.Manifest
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment as Align
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.time.format.DateTimeFormatter
import kotlin.math.round
import kotlinx.coroutines.*

val intervals = listOf(0,15,30,60,120,180,360)
@Composable fun iconFamilies() = if(localLanguage().language=="vi")
    listOf("Kính","Nét mảnh","Màu phẳng","Đơn sắc") else listOf("Glass","Outline","Flat","Mono")
fun skyColors(code:Int?,day:Boolean,theme:Int):List<Color> {
    val palette=when(theme) {
        1 -> listOf(0xff154967,0xff438298)
        2 -> listOf(0xff492d74,0xffb64e63)
        3 -> listOf(0xff000000,0xff000000)
        4 -> listOf(0xff7a4862,0xff5b6683)
        5 -> listOf(0xff24262a,0xff50515a)
        6 -> listOf(0xff141920,0xff313d48)
        7 -> listOf(0xff163f6a,0xff296d71)
        8 -> listOf(0xff2f215f,0xff007864)
        9 -> listOf(0xff051a31,0xff344080)
        else -> when {
            !day -> listOf(0xff0e1335,0xff463871)
            code!=null && code>=51 -> listOf(0xff172c43,0xff486278)
            code!=null && code>=3 -> listOf(0xff38495a,0xff61758a)
            else -> listOf(0xff1246a3,0xff0d7ea2)
        }
    }
    return palette.map { Color(it) }
}

@Composable
fun WeatherScreen() {
    val context=LocalContext.current
    val repo=context.aqua.weather
    val prefs by repo.settings.collectAsState()
    val rev by repo.revision.collectAsState()
    val scope=rememberCoroutineScope()
    val lang=localLanguage().language
    val vi=lang=="vi"
    var error by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var q by rememberSaveable { mutableStateOf("") }
    var result by remember { mutableStateOf(emptyList<Place>()) }
    var remove by remember { mutableStateOf<Place?>(null) }
    val forecast=remember(prefs,rev) { repo.cached() }
    val now=visibleWeatherTime(rev)
    fun load(action:suspend ()->Unit) {
        if(busy) return
        busy=true
        error=0
        scope.launch {
            try { action() } catch(e:CancellationException) {throw e}
            catch(e:Exception) { error=if((e as? WeatherHttp)?.status==429) R.string.wx_limit else R.string.wx_failed }
            finally { busy=false }
        }
    }
    fun select(p:Place) {
        if(!repo.settings.value.enabled) return
        val updated=listOf(p)+repo.settings.value.cities.filterNot { it.id==p.id }
        if(updated.size>8) { error=R.string.wx_max;return }
        repo.save(repo.settings.value.copy(cities=updated,active=p.id))
        q="";result=emptyList()
        load { repo.refresh(p.id,true);context.aqua.refreshAll() }
    }
    val nearLabel=stringResource(R.string.wx_my)
    val signal=remember(prefs.enabled) { CancellationSignal() }
    DisposableEffect(signal) { onDispose { signal.cancel() } }
    fun locate() {
        if(context.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED) {
            error=R.string.wx_perm; return
        }
        try {
            val manager=context.getSystemService(LocationManager::class.java) ?: kotlin.error("location")
            manager.getCurrentLocation(LocationManager.NETWORK_PROVIDER,signal,context.mainExecutor) { location ->
                if(location==null) error=R.string.wx_perm
                else if(!signal.isCanceled) select(Place("near",nearLabel,
                    round(location.latitude*100)/100,round(location.longitude*100)/100))
            }
        } catch(_:Exception) { error=R.string.wx_perm }
    }
    val permission=rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if(ok) locate() else error=R.string.wx_perm
    }
    val uri=LocalUriHandler.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(10.dp)) {
        if(!prefs.enabled) {
            WeatherGlyph(2,true,0,104)
            Text(stringResource(R.string.wx_hint),style=MaterialTheme.typography.bodyLarge)
            Button({repo.save(prefs.copy(enabled=true))}) {Text(stringResource(R.string.wx_enable))}
        } else {
            if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if(error!=0) Text(stringResource(error),color=MaterialTheme.colorScheme.error)
            prefs.place()?.let { active ->
                Row(verticalAlignment=Align.CenterVertically) {
                    Text(active.name,Modifier.weight(1f),style=MaterialTheme.typography.titleLarge)
                    Cmd(R.string.refresh) { load {repo.refresh(manual=true);context.aqua.refreshAll()} }
                }
            }
            if(forecast!=null) {
                val f=forecast
                val p=f.current
                val palette=skyColors(p.code,p.day!=false,prefs.theme)
                Column(Modifier.fillMaxWidth().background(Brush.linearGradient(palette),RoundedCornerShape(32.dp))
                    .clip(RoundedCornerShape(32.dp)).skyScene(p,prefs.theme).border(1.dp,Color.White.copy(alpha=.28f),RoundedCornerShape(32.dp)).padding(20.dp)) {
                    if(f.stale(now)) Text(stringResource(R.string.wx_stale),color=Color(0xffffde87))
                    Row(verticalAlignment=Align.CenterVertically) {
                        Text(p.temp.temp(prefs.imperial),Modifier.weight(1f),color=Color.White,fontSize=64.sp,lineHeight=76.sp)
                        WeatherGlyph(p.code,p.day!=false,prefs.icons,88)
                    }
                    Text(skyLabel(p.code,vi,p.day==false)+"   ·   "+stringResource(R.string.wx_feel)+" "+p.feel.temp(prefs.imperial),color=Color.White)
                    f.daily(now).firstOrNull()?.let {
                        Text("↑ "+it.high.temp(prefs.imperial)+"    ↓ "+it.low.temp(prefs.imperial)+"    ·    "+stringResource(R.string.wx_rain)+" "+it.rain.percent(),color=Color.White)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(stringResource(R.string.wx_time)+" "+f.at(f.fetched).format(DateTimeFormatter.ofPattern("d/M HH:mm z")),
                        color=Color.White,style=MaterialTheme.typography.labelMedium)
                }
            }
            if(prefs.cities.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                prefs.cities.forEach { city ->
                    FilterChip(prefs.active==city.id,{ select(city) },label={Text(city.name.substringBefore(','))})
                }
            }
            var expanded by rememberSaveable { mutableStateOf(forecast==null) }
            Heading(R.string.wx_saved) { Cmd(if(expanded)R.string.close else R.string.edit) { expanded=!expanded } }
            if(expanded || forecast==null) {
                OutlinedTextField(q,{ q=it.take(80);result=emptyList() },Modifier.fillMaxWidth(),singleLine=true,
                    label={Text(stringResource(R.string.wx_city))},trailingIcon={
                        IconButton(onClick={ val query=q.trim();load {
                            val matches=repo.search(query,lang)
                            if(q.trim()==query && repo.settings.value.enabled) {result=matches;if(matches.isEmpty())error=R.string.wx_none}
                        } }, enabled=q.trim().length>=2 && !busy) {Glyph(Symbol.EXPLORE,stringResource(R.string.search))}
                    })
                result.forEach { p -> TextButton({select(p)},enabled=!busy) {Text(p.name)} }
                Cmd(R.string.wx_geo) {permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)}
                prefs.cities.forEach { p ->
                    Row(verticalAlignment=Align.CenterVertically) { Text(p.name,Modifier.weight(1f));Cmd(R.string.delete) {remove=p} }
                }
            }
            if(forecast!=null) ForecastDetail(forecast,prefs,now)
            Heading(R.string.wx_options)
            Choices(listOf("°C · km/h · mm","°F · mph · in"),if(prefs.imperial)1 else 0) {repo.save(prefs.copy(imperial=it==1))}
            Heading(R.string.wx_theme)
            Pick(if(vi)listOf("Theo thời tiết","Sương","Hoàng hôn","AMOLED","Phấn","Đơn sắc","Than","Đại dương","Cực quang","Biển sâu")
                else listOf("Weather","Frost","Sunset","AMOLED","Pastel","Monochrome","Carbon","Ocean","Aurora","Depth"),prefs.theme) {repo.save(prefs.copy(theme=it))}
            Heading(R.string.wx_icons)
            Choices(iconFamilies(),prefs.icons) {repo.save(prefs.copy(icons=it))}
            Heading(R.string.wx_refresh)
            Pick(listOf(stringResource(R.string.wx_manual),"15 min","30 min","1 h","2 h","3 h","6 h"),intervals.indexOf(prefs.refresh)) {repo.save(prefs.copy(refresh=intervals[it]))}
            Cmd(R.string.wx_off) {remove=Place("","",0.0,0.0)}
        }
        TextButton({ runCatching {uri.openUri("https://open-meteo.com/")}.getOrNull() }) {Text("Open-Meteo · CAMS ENSEMBLE / Global · GeoNames")}
        TextButton({ runCatching {uri.openUri("https://creativecommons.org/licenses/by/4.0/")}.getOrNull() }) {Text("CC BY 4.0 · "+if(vi)"Đã chuyển đổi đơn vị và vẽ biểu đồ" else "Converted units and charts")}
        Spacer(Modifier.height(24.dp))
    }
    remove?.let { p ->
        Confirm(stringResource(if(p.id.isEmpty())R.string.wx_off else R.string.wx_remove),R.string.delete,{remove=null}) {
            val cities=prefs.cities-p
            repo.save(if(p.id.isEmpty()) WeatherPrefs() else prefs.copy(cities=cities,
                active=if(p.id==prefs.active) cities.firstOrNull()?.id.orEmpty() else prefs.active))
            remove=null;q="";result=emptyList();error=0
        }
    }
}

@Composable
fun visibleWeatherTime(revision:Long):Long {
    val owner=LocalLifecycleOwner.current
    val indicated by produceState(Instant.now().epochSecond,owner,revision) {
        owner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while(true) {
                value=Instant.now().epochSecond
                delay(60000L - System.currentTimeMillis()%60000L)
            }
        }
    }
    return indicated
}

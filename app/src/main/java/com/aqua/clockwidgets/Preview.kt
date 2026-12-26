package com.aqua.clockwidgets

import android.appwidget.AppWidgetHostView
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment as Align
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.*

private val inflateExecutor = Dispatchers.Default.limitedParallelism(2).asExecutor()
private val renderDispatcher = Dispatchers.Default.limitedParallelism(2)

private fun FrameLayout.clearPreview() {
    (getChildAt(0) as? AppWidgetHostView)?.setExecutor(null)
    removeAllViews()
    tag = null
    visibility = android.view.View.INVISIBLE
}

@Composable
fun ClockPreview(
    c: Config,
    box: Box,
    modifier: Modifier,
    exact: Boolean = false,
    desk: Boolean = false,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val description = stringResource(R.string.preview, stringResource(Catalog[c.face].name))
    BoxWithConstraints(
        modifier.clipToBounds().semantics { contentDescription = description },
        contentAlignment = Align.Center,
    ) {
        val requested = if (exact) box else Box(maxWidth.value.toInt(), maxHeight.value.toInt())
        val size = Box(requested.w.coerceIn(24, 1200), requested.h.coerceIn(24, 1200))
        val zoom = minOf(maxWidth.value / size.w, maxHeight.value / size.h)
        // A new input gets a new result container immediately. produceState's
        // original value can otherwise survive a key change and display the
        // previous face while a recycled item is being rendered.
        val weatherRevision = if(c.panel.usesWeather) context.aqua.weather.revision.collectAsState().value else 0L
        val result = remember(c, size, context, desk, configuration,weatherRevision) {
            mutableStateOf<Result<RemoteViews>?>(null)
        }
        LaunchedEffect(result) {
            try {
                val remote = withContext(renderDispatcher) {
                    context.aqua.providerInfo
                    ensureActive()
                    Renderer(context, c, size, desk = desk).render()
                }
                result.value = Result.success(remote)
            } catch (e: CancellationException) {
                throw e
            } catch (e: RuntimeException) {
                android.util.Log.w("Aqua", "Unable to render preview", e)
                result.value = Result.failure(e)
            }
        }
        val viewModifier =
            if (exact)
                Modifier.requiredSize(size.w.dp, size.h.dp).graphicsLayer {
                    scaleX = zoom
                    scaleY = zoom
                }
            else Modifier.fillMaxSize()
        AndroidView(
            // A preview is display-only. Let Compose own taps, paging and scroll gestures.
            factory = { context ->
                object : FrameLayout(context) {
                    override fun dispatchTouchEvent(event: android.view.MotionEvent) = false
                }
            },
            modifier = viewModifier,
            onReset = { it.clearPreview() },
            onRelease = { it.clearPreview() },
        ) { frame ->
            frame.importantForAccessibility =
                if (exact || desk) android.view.View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
                else android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
            val next = result.value?.getOrNull()
            if (next != null) {
                if (frame.tag !== next) {
                    try {
                        val host = frame.context.applicationContext
                        val info = context.aqua.providerInfo
                        if (info != null && !desk) {
                            val view =
                                frame.getChildAt(0) as? AppWidgetHostView
                                    ?: AppWidgetHostView(host).apply {
                                        setAppWidget(0, info)
                                        setPadding(0, 0, 0, 0)
                                        setExecutor(inflateExecutor)
                                        frame.clearPreview()
                                        frame.addView(this)
                                    }
                            view.updateAppWidget(next)
                        } else {
                            frame.clearPreview()
                            frame.addView(next.apply(host, frame))
                        }
                        frame.tag = next
                    } catch (e: RuntimeException) {
                        android.util.Log.w("Aqua", "Unable to inflate preview", e)
                        result.value = Result.failure(e)
                        frame.clearPreview()
                        return@AndroidView
                    }
                }
                frame.visibility = android.view.View.VISIBLE
            } else {
                frame.visibility = android.view.View.INVISIBLE
            }
        }
        if (result.value?.isFailure == true)
            Text(
                stringResource(R.string.preview_unavailable),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
    }
}

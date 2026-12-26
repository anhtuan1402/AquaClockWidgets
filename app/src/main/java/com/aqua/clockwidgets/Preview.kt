package com.aqua.clockwidgets

import android.appwidget.AppWidgetHostView
import android.widget.FrameLayout
import android.widget.RemoteViews
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment as Align
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.*

private val inflateExecutor = Dispatchers.Default.limitedParallelism(2).asExecutor()

@Composable
fun ClockPreview(
    c: Config,
    box: Box,
    modifier: Modifier,
    exact: Boolean = false,
    desk: Boolean = false,
) {
    val context = LocalContext.current
    val description = stringResource(R.string.preview, stringResource(Catalog[c.face].name))
    BoxWithConstraints(
        modifier.clipToBounds().semantics { contentDescription = description },
        contentAlignment = Align.Center,
    ) {
        val size = if (exact) box else Box(maxWidth.value.toInt(), maxHeight.value.toInt())
        val zoom = minOf(maxWidth.value / size.w, maxHeight.value / size.h)
        val remote by
            produceState<RemoteViews?>(null, c, size, context, desk) {
                value =
                    withContext(Dispatchers.Default) {
                        context.aqua.providerInfo
                        Renderer(context, c, size, desk = desk).render()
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
            onReset = { it.visibility = android.view.View.INVISIBLE },
            onRelease = { (it.getChildAt(0) as? AppWidgetHostView)?.setExecutor(null) },
        ) { frame ->
            val next = remote
            if (next != null) {
                frame.visibility = android.view.View.VISIBLE
                if (frame.tag !== next) {
                    val host = frame.context.applicationContext
                    val info = context.aqua.providerInfo
                    if (info != null && !desk) {
                        val view =
                            frame.getChildAt(0) as? AppWidgetHostView
                                ?: AppWidgetHostView(host).apply {
                                    setAppWidget(0, info)
                                    setPadding(0, 0, 0, 0)
                                    setExecutor(inflateExecutor)
                                    frame.removeAllViews()
                                    frame.addView(this)
                                }
                        view.updateAppWidget(next)
                    } else {
                        frame.removeAllViews()
                        frame.addView(next.apply(host, frame))
                    }
                    frame.tag = next
                }
            }
        }
    }
}

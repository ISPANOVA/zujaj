package com.smrh.zujaj.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import com.smrh.zujaj.data.Prefs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/*
 * What keeps the app light: heavy work waits while something is moving, nothing runs on the thread that draws,
 * and a page that is covered by another one rests.
 */

/** Something is being scrolled right now. Decorations (stars, glass blur, live widgets) stand still until it stops. */
object Busy {
    var on by mutableStateOf(false)
        private set
    private var last = 0L
    fun touch() { last = System.currentTimeMillis(); if (!on) on = true }
    /** One of these lives at the root of the app. */
    @Composable
    fun Watch() { LaunchedEffect(on) { while (on) { delay(90); if (System.currentTimeMillis() - last > 160) on = false } } }
    val scroll = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset { if (available != Offset.Zero) touch(); return Offset.Zero }
    }
}

/** False inside a page that another page covers. */
val LocalActive = androidx.compose.runtime.compositionLocalOf { true }

/** Pictures of widgets are drawn two at a time, so scrolling always has processor time left. */
@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
val previewWork = Dispatchers.Default.limitedParallelism(2)

/** Redraws the widgets on the home screen shortly, away from the thread that draws the app. Quick repeats become one. */
private var refreshJob: Job? = null
private val refreshScope = CoroutineScope(Dispatchers.Default)
fun refreshWidgets(ctx: android.content.Context) {
    refreshJob?.cancel()
    refreshJob = refreshScope.launch { delay(500); runCatching { com.smrh.zujaj.widget.WidgetUpdater.updateAll(ctx.applicationContext) } }
}

/** True once the page has finished arriving: the heavy half of a page is built then, not in the middle of the movement. */
@Composable
fun rememberArrived(ms: Long = 260): Boolean {
    var ok by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(com.smrh.zujaj.security.Guard.isTest) }
    LaunchedEffect(Unit) { if (!ok) { delay(if (Motion.reduced) 60 else ms); ok = true } }
    return ok
}

// ------------------------------------------------------------------------------------------------ language
/** The language changes behind a soft fade: the page goes out in the old one and comes back, in the same place, in the new one. */
object LangSwitch {
    internal val want = MutableStateFlow<String?>(null)
    fun to(code: String) { if (code != Prefs.appLanguage) want.value = code }
}

@Composable
fun LangStage(content: @Composable () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val p = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        LangSwitch.want.collect { code ->
            if (code == null) return@collect
            if (!Motion.reduced) p.animateTo(0f, tween(200, easing = Motion.exit))
            Prefs.appLanguage = code
            // two frames for the page to be rebuilt while nothing is visible
            repeat(2) { androidx.compose.runtime.withFrameNanos { } }
            refreshWidgets(ctx)
            if (!Motion.reduced) p.animateTo(1f, tween(460, easing = Motion.enter)) else p.snapTo(1f)
            LangSwitch.want.value = null
        }
    }
    Box(Modifier.fillMaxSize().background(Z.bg)) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = p.value; val s = 0.975f + 0.025f * p.value; scaleX = s; scaleY = s }) { content() }
    }
}

// ------------------------------------------------------------------------------------------------ wiping away
/**
 * Something with an × on it. Pressing it wipes the card to the side while the page closes the gap; only then is it
 * really gone ([onGone]).
 */
@Composable
fun Erasable(onGone: () -> Unit, content: @Composable (erase: () -> Unit) -> Unit) {
    var gone by remember { mutableStateOf(false) }
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    AnimatedVisibility(!gone, exit = if (Motion.reduced) fadeOut(tween(80)) else
        slideOutHorizontally(tween(300, easing = Motion.ease)) { (it * 0.45f).toInt() * (if (rtl) 1 else -1) } + fadeOut(tween(240)) + shrinkVertically(tween(360, 110, Motion.ease))) {
        content { gone = true }
    }
    if (gone) LaunchedEffect(Unit) { delay(if (Motion.reduced) 90 else 480); onGone() }
}

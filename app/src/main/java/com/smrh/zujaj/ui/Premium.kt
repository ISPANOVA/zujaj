package com.smrh.zujaj.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/*
 * The app's finish: how surfaces catch light, how glass bends what is behind it, how numbers turn, how a chosen pill
 * travels, how a title appears. The ideas come from the libraries the user picked (Liquid Glass, NumberFlow, Motion,
 * React Bits, Magic UI, Animate UI, dnd kit); the code is written here for Compose, for Android and iPhone alike.
 */

// ------------------------------------------------------------------------------------------------ surfaces
/** Light falls from above: a hairline that is bright on the top edge and fades down the sides. No box looks "drawn round". */
fun Modifier.lit(radius: Dp, fill: Color = Z.surface, edge: Float = 0.16f): Modifier = this
    .clip(RoundedCornerShape(radius))
    .background(fill)
    .border(1.dp, Brush.verticalGradient(listOf(Z.tint(edge), Z.tint(edge * 0.32f), Z.tint(edge * 0.22f))), RoundedCornerShape(radius))

/** A picture's own quiet inner edge, so dark pictures don't melt into the page. */
fun Modifier.inset(radius: Dp): Modifier = this.clip(RoundedCornerShape(radius)).border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(radius))

// ------------------------------------------------------------------------------------------------ liquid glass
/** What is behind the glass, recorded while it is drawn. Set by [GlassStage]; null = no glass here (old phones). */
class Behind(val layer: GraphicsLayer) { var at by mutableStateOf(Offset.Zero) }
val LocalBehind = staticCompositionLocalOf<Behind?> { null }

/** Blur needs Android 12; older phones get a solid smoked bar instead. */
private val canBlur get() = android.os.Build.VERSION.SDK_INT >= 31

/** The page that glass bars float over. [page] is recorded; [over] may use [liquidGlass]. */
@Composable
fun GlassStage(modifier: Modifier = Modifier, page: @Composable BoxScope.() -> Unit, over: @Composable BoxScope.() -> Unit) {
    val b = if (canBlur) Behind(rememberGraphicsLayer()).let { n -> remember { n } } else null
    Box(modifier) {
        Box(Modifier.matchParentSize().then(if (b == null) Modifier else Modifier.onGloballyPositioned { b.at = it.positionInRoot() }.drawWithContent {
            // while the page moves nothing looks through the glass (it has gone solid), so the page is drawn once, plainly
            if (Busy.on) drawContent() else { b.layer.record { this@drawWithContent.drawContent() }; drawLayer(b.layer) }
        }), content = page)
        CompositionLocalProvider(LocalBehind provides b) { over() }
    }
}

/**
 * Glass that bends what is behind it: frosted in the middle, and along the rim the page shows through sharp and
 * enlarged, the way a thick edge does. A thin highlight runs round it, brightest at the top left and bottom right.
 */
@Composable
fun Modifier.liquidGlass(radius: Dp, tint: Color = Color(0xFF131315), strength: Float = 0.56f): Modifier {
    val b = LocalBehind.current ?: return this.clip(RoundedCornerShape(radius)).background(tint.copy(alpha = 0.97f))
        .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.05f))), RoundedCornerShape(radius))
    val frost = rememberGraphicsLayer()
    var at by remember { mutableStateOf(Offset.Zero) }
    val density = LocalDensity.current.density
    // 1 = solid smoked glass (while scrolling: no blur at all), 0 = clear
    val solid = animateFloatAsState(if (Busy.on) 1f else 0f, tween(if (Busy.on) 90 else 260), label = "glass")
    return this.onGloballyPositioned { at = it.positionInRoot() }.drawBehind {
        val r = minOf(radius.toPx(), size.minDimension / 2)
        val body = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), androidx.compose.ui.geometry.CornerRadius(r))) }
        clipPath(body) {
            drawRect(Z.bg)
            val k = solid.value
            if (k < 1f) {
                val shift = b.at - at
                // blurred at a quarter of the size: sixteen times less work, and nobody can tell once it is blurred
                val q = 0.25f; val px = 18f * density * q
                frost.renderEffect = BlurEffect(px, px, TileMode.Clamp)
                frost.record(androidx.compose.ui.unit.IntSize((size.width * q).toInt().coerceAtLeast(1), (size.height * q).toInt().coerceAtLeast(1))) { scale(q, Offset.Zero) { translate(shift.x, shift.y) { drawLayer(b.layer) } } }
                scale(1 / q, Offset.Zero) { drawLayer(frost) }
                // the rim: the same page, sharp, a little larger, only in the outer ring
                val w = 7f * density
                val inner = Path().apply { addRoundRect(RoundRect(Rect(w, w, size.width - w, size.height - w), androidx.compose.ui.geometry.CornerRadius((r - w).coerceAtLeast(0f)))) }
                clipPath(inner, ClipOp.Difference) { scale(1.10f, 1.45f) { translate(shift.x, shift.y) { drawLayer(b.layer) } } }
            }
            drawRect(tint.copy(alpha = strength + (0.97f - strength) * k))
            drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.10f), Color.Transparent, Color.White.copy(alpha = 0.03f))))
        }
        val line = 1.2f * density
        drawRoundRect(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.06f), Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.32f)), Offset.Zero, Offset(size.width, size.height)),
            topLeft = Offset(line / 2, line / 2), size = Size(size.width - line, size.height - line), cornerRadius = androidx.compose.ui.geometry.CornerRadius(r), style = Stroke(line))
    }.clip(RoundedCornerShape(radius))
}

// ------------------------------------------------------------------------------------------------ numbers that turn
/**
 * A number whose digits roll to their new value while everything that isn't a digit stays where it is.
 * Digits turn up when the number grows and down when it shrinks (700 ms, soft landing).
 */
@Composable
fun RollingNumber(text: String, modifier: Modifier = Modifier, style: TextStyle = LocalTextStyle.current, color: Color = Z.text, fontSize: TextUnit = TextUnit.Unspecified, fontWeight: FontWeight? = null) {
    val st = style.copy(fontSize = if (fontSize == TextUnit.Unspecified) style.fontSize else fontSize, fontWeight = fontWeight ?: style.fontWeight, fontFeatureSettings = "tnum", color = color)
    fun v(s: String) = s.filter { it.isDigit() }.takeLast(15).toLongOrNull() ?: 0L
    // numbers read left to right in every language
    CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr) {
        Row(modifier.clearAndSetSemantics { contentDescription = text }) {
            // counted from the end, so 9 → 10 keeps the last digit in its place
            text.forEachIndexed { i, _ ->
                val back = text.length - i
                androidx.compose.runtime.key(back) {
                    AnimatedContent(text[i] to v(text), transitionSpec = {
                        val same = targetState.first == initialState.first || !targetState.first.isDigit() || !initialState.first.isDigit()
                        val up = if (targetState.second >= initialState.second) 1 else -1
                        if (same || Motion.reduced) fadeIn(tween(0)).togetherWith(fadeOut(tween(0)))
                        else (slideInVertically(Motion.arrive(700)) { it * up } + fadeIn(tween(240))).togetherWith(slideOutVertically(Motion.arrive(700)) { -it * up } + fadeOut(tween(300)))
                    }, contentKey = { it.first }, label = "digit") { (c, _) -> Text(c.toString(), style = st, maxLines = 1, softWrap = false) }
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------ titles that appear
/**
 * A title uncovered in reading direction by a soft edge of light. The letters are never split, so joined Arabic letters
 * stay joined. Runs once, when it first appears.
 */
@Composable
fun RevealText(text: String, modifier: Modifier = Modifier, fontSize: TextUnit = 34.sp, fontWeight: FontWeight = FontWeight.Bold, color: Color = Z.text, delay: Int = 0, maxLines: Int = 1, lineHeight: TextUnit = TextUnit.Unspecified) {
    val still = Motion.reduced || com.smrh.zujaj.security.Guard.isTest
    val p = remember(text) { Animatable(if (still) 1f else 0f) }
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    LaunchedEffect(text) { if (p.value < 1f) { if (delay > 0) kotlinx.coroutines.delay(delay.toLong()); p.animateTo(1f, tween(900, easing = Motion.enter)) } }
    Text(text, color = color, fontSize = fontSize, fontWeight = fontWeight, maxLines = maxLines, lineHeight = lineHeight, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        modifier = modifier.graphicsLayer { compositingStrategy = if (p.value < 1f) CompositingStrategy.Offscreen else CompositingStrategy.Auto; translationY = (1f - p.value) * 6.dp.toPx() }
            .drawWithContent {
                drawContent()
                if (p.value < 1f) {
                    val soft = size.width * 0.45f; val x = (size.width + soft) * p.value
                    val (a, b) = if (rtl) size.width - x + soft to size.width - x else x - soft to x
                    drawRect(Brush.horizontalGradient(if (rtl) listOf(Color.Transparent, Color.Black) else listOf(Color.Black, Color.Transparent), minOf(a, b), maxOf(a, b)), blendMode = BlendMode.DstIn)
                }
            })
}

/** Rises into place once: used for the parts of a page as it opens, [step] apart. */
@Composable
fun Modifier.rise(order: Int, key: Any? = Unit, step: Int = 55): Modifier {
    val still = Motion.reduced || com.smrh.zujaj.security.Guard.isTest
    val p = remember(key) { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(key) { if (p.value < 1f) { delay((order.coerceAtMost(8) * step).toLong()); p.animateTo(1f, Motion.arrive(620)) } }
    return this.graphicsLayer { alpha = p.value; translationY = (1f - p.value) * 22.dp.toPx() }
}

// ------------------------------------------------------------------------------------------------ pills that travel
/**
 * A scrolling row of choices with one light that travels: the pill slides and stretches from the old choice to the new
 * one instead of one box switching off and another on.
 */
@Composable
fun <T> SlidingTabs(items: List<T>, selected: T, label: (T) -> String, modifier: Modifier = Modifier, edge: Dp = 16.dp, floating: Boolean = false, dot: ((T) -> Color?)? = null, onSelect: (T) -> Unit) {
    val ctx = LocalContext.current
    val d = LocalDensity.current
    val scroll = rememberScrollState()
    val spots = remember { mutableStateMapOf<Any?, Pair<Float, Float>>() }
    var view by remember { mutableStateOf(0) }
    val now = spots[selected]
    val still = Motion.reduced
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val x by animateFloatAsState(now?.first ?: 0f, if (still) tween(0) else Motion.snappy(), label = "tx")
    val w by animateFloatAsState(now?.second ?: 0f, if (still) tween(0) else Motion.snappy(), label = "tw")
    // keep the chosen one in view, a little of its neighbour showing
    LaunchedEffect(selected, now != null) { now?.let { (l, wd) -> if (view > 0) scroll.animateScrollTo((l + wd / 2 - view / 2f).toInt().coerceAtLeast(0).let { t -> if (rtl) (scroll.maxValue - t).coerceIn(0, scroll.maxValue) else t.coerceAtMost(scroll.maxValue) }, Motion.std(Motion.SLOW)) } }
    Box(modifier.fillMaxWidth().onPlaced { view = it.size.width }.horizontalScroll(scroll).padding(horizontal = edge)) {
        Row(Modifier.drawBehind {
            val h = 38.dp.toPx(); val y = (size.height - h) / 2
            if (floating) items.forEach { k -> spots[k]?.let { (l, wd) -> drawRoundRect(Z.surface2, Offset(l, y), Size(wd, h), androidx.compose.ui.geometry.CornerRadius(h / 2)) } }
            if (w > 0f) {
                drawRoundRect(Z.text, Offset(x, y), Size(w, h), androidx.compose.ui.geometry.CornerRadius(h / 2))
            }
        }, horizontalArrangement = Arrangement.spacedBy(if (floating) 6.dp else 2.dp)) {
            items.forEach { it ->
                val on = it == selected
                val fg by androidx.compose.animation.animateColorAsState(if (on) Z.bg else Z.text.copy(alpha = 0.66f), Motion.color(), label = "tf")
                Box(Modifier.heightIn(min = 48.dp).onPlaced { c -> val v = c.positionInParent().x to c.size.width.toFloat(); if (spots[it] != v) spots[it] = v }
                    .clip(RoundedCornerShape(50)).selectable(on, remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, role = Role.Tab) { if (!on) Haptics.tick(ctx); onSelect(it) }
                    .padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        dot?.invoke(it)?.let { c -> Box(Modifier.size(10.dp).clip(RoundedCornerShape(50)).background(c)); androidx.compose.foundation.layout.Spacer(Modifier.width(7.dp)) }
                        Text(label(it), color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------ switch
/** On / off: the thumb stretches while the finger is down and glides across (as in Animate UI). */
@Composable
fun ZSwitch(on: Boolean, modifier: Modifier = Modifier, pressed: Boolean = false) {
    val p by animateFloatAsState(if (on) 1f else 0f, Motion.snappy(), label = "sw")
    val st by animateDpAsState(if (pressed) 6.dp else 0.dp, Motion.snappy(), label = "sws")
    val acc = LocalAccent.current
    Box(modifier.size(50.dp, 30.dp).drawBehind {
        val r = size.height / 2
        drawRoundRect(lerp(Z.tint(0.14f).compositeOver(Z.surface), acc, p.coerceIn(0f, 1f)), cornerRadius = androidx.compose.ui.geometry.CornerRadius(r))
        val pad = 3.dp.toPx(); val h = size.height - pad * 2; val w = h + st.toPx()
        val run = size.width - pad * 2 - w
        val k = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) 1f - p else p
        drawRoundRect(Color.Black.copy(alpha = 0.22f), Offset(pad + run * k, pad + 1.dp.toPx()), Size(w, h), androidx.compose.ui.geometry.CornerRadius(h / 2))
        drawRoundRect(Color.White, Offset(pad + run * k, pad), Size(w, h), androidx.compose.ui.geometry.CornerRadius(h / 2))
    })
}
/** The same switch on its own, with its own tap area. */
@Composable
fun Toggle(on: Boolean, onChange: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    var down by remember { mutableStateOf(false) }
    Box(Modifier.size(58.dp, 48.dp).onPressed { down = it }.toggleable(on, remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, role = Role.Switch) { Haptics.tick(ctx); onChange(it) }, contentAlignment = Alignment.Center) { ZSwitch(on, pressed = down) }
}
private fun Color.compositeOver(b: Color): Color = Color(red * alpha + b.red * (1 - alpha), green * alpha + b.green * (1 - alpha), blue * alpha + b.blue * (1 - alpha), 1f)

/** Whether a finger is down on this, without taking the tap from anyone. */
fun Modifier.onPressed(change: (Boolean) -> Unit): Modifier = this.pointerInput(Unit) { awaitEachGesture { awaitFirstDown(requireUnconsumed = false); change(true); waitForUpOrCancellation(); change(false) } }

// ------------------------------------------------------------------------------------------------ light that travels
/** A short light travelling round the edge, slowly. One per page at most: it says "this one". */
fun Modifier.beam(radius: Dp, color: Color, period: Int = 6000): Modifier = composed {
    val still = Motion.reduced || com.smrh.zujaj.security.Guard.isTest
    val t = if (still) null else rememberInfiniteTransition(label = "beam").animateFloat(0f, 1f, infiniteRepeatable(tween(period, easing = LinearEasing)), label = "b")
    drawWithCache {
        val r = radius.toPx(); val line = 1.5.dp.toPx()
        val path = Path().apply { addRoundRect(RoundRect(Rect(line / 2, line / 2, size.width - line / 2, size.height - line / 2), androidx.compose.ui.geometry.CornerRadius(r))) }
        val m = androidx.compose.ui.graphics.PathMeasure().apply { setPath(path, true) }
        val len = m.length; val seg = Path()
        onDrawWithContent {
            drawContent()
            val at = (t?.value ?: 0.06f) * len; val tail = len * 0.22f; val n = 14
            for (i in 0 until n) {
                val a = at - tail * (i + 1) / n; val b = at - tail * i / n
                seg.reset()
                if (a >= 0) m.getSegment(a, b, seg, true) else { m.getSegment(len + a, len + minOf(b, 0f), seg, true); if (b > 0) m.getSegment(0f, b, seg, true) }
                drawPath(seg, color.copy(alpha = (1f - i / n.toFloat()) * 0.9f), style = Stroke(line))
            }
        }
    }
}

/** Glass that has been polished: light crosses it once, when it appears. For the membership card only. */
fun Modifier.sheen(): Modifier = composed {
    if (Motion.reduced || com.smrh.zujaj.security.Guard.isTest) return@composed this
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { delay(500); t.animateTo(1f, tween(1600, easing = Motion.ease)) }
    drawWithContent {
        drawContent()
        val k = t.value
        if (k > 0f && k < 1f) { val x = size.width * (-0.4f + 1.8f * k); val w = size.height * 1.1f
            drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.16f), Color.Transparent), Offset(x - w, 0f), Offset(x, size.height))) }
    }
}

/** Which page of several: one thin line each, the current one longer and lit. */
@Composable
fun PageLine(count: Int, page: Int, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(count) { i -> Box(Modifier.weight(if (i == page) 2.6f else 1f).height(3.dp).clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = if (i == page) 1f else 0.26f))) }
    }
}

// ------------------------------------------------------------------------------------------------ drag and drop
/** Moves item [from] to [to] while the finger drags; neighbours make room and the card settles where it is dropped. */
class DragOrder(val grid: androidx.compose.foundation.lazy.grid.LazyGridState, val move: (Int, Int) -> Unit) {
    var key by mutableStateOf<Any?>(null)
    var by by mutableStateOf(Offset.Zero)
    private var home = Offset.Zero
    fun start(p: Offset) {
        val it = grid.layoutInfo.visibleItemsInfo.firstOrNull { i -> p.x.toInt() in i.offset.x..(i.offset.x + i.size.width) && p.y.toInt() in i.offset.y..(i.offset.y + i.size.height) && i.key is String && (i.key as String).startsWith("d_") } ?: return
        key = it.key; by = Offset.Zero; home = Offset(it.offset.x.toFloat(), it.offset.y.toFloat())
    }
    fun drag(d: Offset) {
        val k = key ?: return; by += d
        val me = grid.layoutInfo.visibleItemsInfo.firstOrNull { it.key == k } ?: return
        val mid = Offset(home.x + by.x + me.size.width / 2f, home.y + by.y + me.size.height / 2f)
        val over = grid.layoutInfo.visibleItemsInfo.firstOrNull { it.key != k && it.key is String && (it.key as String).startsWith("d_") && mid.x.toInt() in it.offset.x..(it.offset.x + it.size.width) && mid.y.toInt() in it.offset.y..(it.offset.y + it.size.height) } ?: return
        // the page must stay put when the card at its top changes places
        val top = grid.firstVisibleItemIndex
        if (me.index == top || over.index == top) grid.requestScrollToItem(top, grid.firstVisibleItemScrollOffset)
        move(me.index, over.index)
    }
    /** pixels to scroll this frame, when the card is held against the top or bottom of the page */
    fun edge(): Float {
        val me = grid.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return 0f
        val y = home.y + by.y; val h = grid.layoutInfo.viewportEndOffset - grid.layoutInfo.afterContentPadding
        return if (y < -20f) (y / 14f).coerceAtLeast(-18f) else if (y + me.size.height > h) ((y + me.size.height - h) / 14f).coerceAtMost(18f) else 0f
    }
    /** how far the lifted card is from its present slot */
    fun shift(k: Any): Offset { if (k != key) return Offset.Zero; val me = grid.layoutInfo.visibleItemsInfo.firstOrNull { it.key == k } ?: return Offset.Zero; return Offset(home.x + by.x - me.offset.x, home.y + by.y - me.offset.y) }
    fun end() { key = null; by = Offset.Zero }
}

package com.smrh.zujaj.ui

import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.layout.widthIn
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smrh.zujaj.catalog.Catalog
import com.smrh.zujaj.data.Prefs
import com.smrh.zujaj.model.WidgetConfig
import com.smrh.zujaj.render.Renderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

// ------------------------------------------------------------------ backdrop
@Composable
fun AppBackdrop(content: @Composable BoxScope.() -> Unit) {
    val accent = LocalAccent.current
    Box(Modifier.fillMaxSize().background(Z.bg)) {
        if (!Z.black) Canvas(Modifier.fillMaxSize()) {
            fun glow(c: Color, a: Float, x: Float, y: Float, r: Float) =
                drawCircle(Brush.radialGradient(listOf(c.copy(alpha = a), Color.Transparent), center = Offset(x, y), radius = r), radius = r, center = Offset(x, y))
            val k = if (Z.light) 0.45f else 1f
            val r = minOf(size.width, 900f * density)
            glow(Color(0xFF6C5CE7), 0.22f * k, size.width * 0.12f, -r * 0.18f, r * 1.05f)
            glow(accent, 0.07f * k, size.width * 0.92f, size.height * 1.04f, r * 0.9f)
        }
        Stars(accent)
        content()
    }
}

/**
 * A quiet field of stars behind every screen: each one slowly brightens and fades on its own rhythm.
 * White-ish on dark themes, a soft accent tint on light ones. Static under reduced motion and in tests.
 * Only the draw phase reads the clock, so nothing above it recomposes.
 */
private class Star(val x: Float, val y: Float, val r: Float, val phase: Float, val speed: Float, val base: Float, val tint: Boolean)
private val starField: List<Star> = java.util.Random(11).let { rnd ->
    List(46) { Star(rnd.nextFloat(), rnd.nextFloat(), 0.6f + rnd.nextFloat() * 1.3f, rnd.nextFloat(), 0.05f + rnd.nextFloat() * 0.12f, 0.25f + rnd.nextFloat() * 0.5f, rnd.nextInt(4) == 0) }
}

@Composable
private fun Stars(accent: Color) {
    val still = Motion.reduced || com.smrh.zujaj.security.Guard.isTest
    val t = if (still) null else androidx.compose.animation.core.rememberInfiniteTransition(label = "stars").animateFloat(
        0f, 100f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(100_000, easing = androidx.compose.animation.core.LinearEasing)), label = "st")
    val light = Z.light
    val white = if (light) Color(0xFF3B3560) else Color.White
    Canvas(Modifier.fillMaxSize()) {
        val time = t?.value ?: 0f
        val dp = density
        for (s in starField) {
            // a slow sine, sharpened so each star spends most of its time dim and briefly glints
            val w = ((kotlin.math.sin((time * s.speed + s.phase) * 2f * Math.PI.toFloat()) + 1f) / 2f)
            val glint = w * w * w
            val a = (s.base * (0.35f + 0.65f * glint)) * (if (light) 0.45f else 0.8f)
            val c = if (s.tint) accent else white
            val cx = s.x * size.width; val cy = s.y * size.height
            drawCircle(c.copy(alpha = a), radius = s.r * dp, center = Offset(cx, cy))
            if (glint > 0.7f) drawCircle(Brush.radialGradient(listOf(c.copy(alpha = a * 0.35f), Color.Transparent), center = Offset(cx, cy), radius = s.r * dp * 5f),
                radius = s.r * dp * 5f, center = Offset(cx, cy))
        }
    }
}

@Composable
fun Glass(modifier: Modifier = Modifier, radius: Dp = 22.dp, alpha: Float = 0.06f, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .clip(RoundedCornerShape(radius))
            .background(Z.tint(alpha + 0.015f))
            .border(1.dp, Z.tint(0.08f), RoundedCornerShape(radius)),
        content = content,
    )
}

@Composable
fun TopBar(title: String, onBack: (() -> Unit)?, actions: @Composable () -> Unit = {}) {
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = Sp.xs), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) {
            // the keyboard goes away first, so leaving never leaves it floating over the previous screen
            IconButton(onClick = { focus.clearFocus(); onBack() }) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, tr("Back", "رجوع"), tint = Z.text) }
        } else Spacer(Modifier.width(Sp.m))
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        actions()
    }
}

// ------------------------------------------------------------------ chips & badges
@Composable
fun ZChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val accent = LocalAccent.current
    val ctx = LocalContext.current
    val bg by animateColorAsState(if (selected) accent.copy(alpha = 0.16f) else Z.tint(0.045f), Motion.color(), label = "chip")
    val bd by animateColorAsState(if (selected) accent.copy(alpha = 0.7f) else Z.tint(0.07f), Motion.color(), label = "chipb")
    val fg by animateColorAsState(if (selected) accent else Z.text.copy(alpha = 0.86f), Motion.color(), label = "chipf")
    Box(
        Modifier.heightIn(min = 40.dp).clip(RoundedCornerShape(Rad.s)).background(bg)
            .border(1.dp, bd, RoundedCornerShape(Rad.s))
            .selectable(selected, role = Role.Button) { Haptics.tick(ctx); onClick() }.padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = fg, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
fun ProBadge(modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(50))
            .background(Brush.linearGradient(listOf(Color(0xFFF6D98B), Color(0xFFC9963A))))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) { Text("PRO", color = Color(0xFF2A1C05), fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp) }
}

@Composable
fun NewBadge(modifier: Modifier = Modifier) {
    Row(
        modifier.clip(RoundedCornerShape(50)).background(Color(0xCC0B0B12)).padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFF3DDC97)))
        Spacer(Modifier.width(4.dp))
        Text(tr("NEW", "جديد"), color = Color.White, fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold)
    }
}

/** Mini "wallpapers" the widgets are shown on, so previews look like a real home screen. */
object Backdrops {
    private val sets = listOf(
        listOf(Color(0xFF1B1830), Color(0xFF0B0B14), Color(0xFF231536)),
        listOf(Color(0xFF3A1C5C), Color(0xFF14243F), Color(0xFF0E3B44)),
        listOf(Color(0xFF4A2A1A), Color(0xFF1E1420), Color(0xFF3A1730)),
        listOf(Color(0xFF0E3446), Color(0xFF0A1622), Color(0xFF123A35)),
        listOf(Color(0xFF2E2B26), Color(0xFF14130F), Color(0xFF3A3020)),
        listOf(Color(0xFFD9D4CC), Color(0xFFB8B0A4), Color(0xFFE8E2D8)),
    )
    val count get() = sets.size
    fun brush(i: Int): Brush = Brush.linearGradient(sets[i.mod(sets.size)])
}

@Composable
fun Segmented(items: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    val accent = LocalAccent.current
    val ctx = LocalContext.current
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(Rad.m)).background(Z.surface2)
            .border(1.dp, Z.line, RoundedCornerShape(Rad.m)).padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items.forEachIndexed { i, label ->
            val sel = i == selected
            var shrink by remember(label) { mutableStateOf(1f) }
            val segBg by animateColorAsState(if (sel) accent else Color.Transparent, Motion.color(), label = "seg")
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(Rad.m - 4.dp))
                    .background(segBg)
                    .selectable(sel, role = Role.Tab) { if (i != selected) Haptics.tick(ctx); onSelect(i) }.heightIn(min = 44.dp).padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = if (sel) Color(0xFF14110A) else Z.sub, style = MaterialTheme.typography.labelLarge, lineHeight = 18.sp,
                    // a single word is never broken in two: it gets smaller until it fits (large text settings)
                    fontSize = MaterialTheme.typography.labelLarge.fontSize * shrink, softWrap = ' ' in label, maxLines = if (' ' in label) 2 else 1,
                    onTextLayout = { if (it.hasVisualOverflow && shrink > 0.62f) shrink *= 0.93f },
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

// ------------------------------------------------------------------ setting rows
/** Search index for the settings page: every row registers its label under its section. */
class SettingsIndex {
    val labels = androidx.compose.runtime.snapshots.SnapshotStateMap<String, Set<String>>()
    val requesters = mutableMapOf<String, androidx.compose.foundation.relocation.BringIntoViewRequester>()
    fun add(section: String, label: String) { val cur = labels[section].orEmpty(); if (label !in cur) labels[section] = cur + label }
}
val LocalSettingsIndex = androidx.compose.runtime.compositionLocalOf<SettingsIndex?> { null }
private val LocalSectionTitle = androidx.compose.runtime.compositionLocalOf<String?> { null }

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    val index = LocalSettingsIndex.current
    val req = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
    if (index != null) index.requesters[title] = req
    Text(title.uppercase(), modifier = Modifier.then(if (index != null) Modifier.bringIntoViewRequester(req) else Modifier)
        .padding(start = Sp.l + 4.dp, end = Sp.l + 4.dp, top = Sp.l, bottom = Sp.s), color = Z.sub, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, letterSpacing = if (Prefs.isArabicUi) 0.sp else 1.2.sp)
    androidx.compose.runtime.CompositionLocalProvider(LocalSectionTitle provides title) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = Sp.l).clip(RoundedCornerShape(Rad.l))
                .background(Z.surface)
                .border(1.dp, Z.line, RoundedCornerShape(Rad.l)),
            content = content,
        )
    }
}

/** Coloured rounded square with an icon, used at the start of setting rows. */
@Composable
fun IconTile(icon: ImageVector, color: Color, size: Dp = 32.dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).background(color.copy(alpha = if (Z.light) 0.12f else 0.15f)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = color, modifier = Modifier.size(size * 0.56f))
    }
}

@Composable
fun RowBase(label: String, sub: String? = null, onClick: (() -> Unit)? = null, toggled: Boolean? = null, icon: ImageVector? = null, iconColor: Color = Color(0xFF8B7CFF), trailing: @Composable () -> Unit) {
    val index = LocalSettingsIndex.current; val sec = LocalSectionTitle.current
    if (index != null && sec != null) androidx.compose.runtime.SideEffect { index.add(sec, label) }
    Row(
        Modifier.fillMaxWidth().then(when {
            onClick == null -> Modifier
            // a switch row is one control: the whole row flips it and the screen reader says on / off
            toggled != null -> Modifier.toggleable(toggled, role = Role.Switch) { onClick() }
            else -> Modifier.clickable(role = Role.Button, onClick = onClick)
        }).heightIn(min = 56.dp).padding(horizontal = Sp.l, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { IconTile(icon, iconColor); Spacer(Modifier.width(14.dp)) }
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium, fontSize = 15.sp), color = Z.text)
            if (sub != null) Text(sub, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp), color = Z.sub, modifier = Modifier.padding(top = 1.dp))
        }
        Spacer(Modifier.width(12.dp))
        trailing()
    }
}

@Composable
fun SwitchRow(label: String, value: Boolean, sub: String? = null, icon: ImageVector? = null, iconColor: Color = Color(0xFF8B7CFF), onChange: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    RowBase(label, sub, { Haptics.tick(ctx); onChange(!value) }, toggled = value, icon = icon, iconColor = iconColor) {
        Switch(value, null, colors = SwitchDefaults.colors(checkedTrackColor = LocalAccent.current, checkedThumbColor = Color.White))
    }
}

@Composable
fun <T> ChoiceRow(label: String, value: T, options: List<Pair<T, String>>, icon: ImageVector? = null, iconColor: Color = Color(0xFF8B7CFF), onChange: (T) -> Unit) {
    val ctx = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val accent = LocalAccent.current
    RowBase(label, onClick = { Haptics.tick(ctx); open = true }, icon = icon, iconColor = iconColor) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(options.firstOrNull { it.first == value }?.second ?: "", color = accent, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Icon(Icons.Rounded.UnfoldMore, null, tint = accent.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
        }
    }
    // a proper sheet instead of a cramped pop-up menu: big rows, the current one ticked
    if (open) @OptIn(ExperimentalMaterial3Api::class) ModalBottomSheet(onDismissRequest = { open = false }, containerColor = Z.surface, dragHandle = {
        Box(Modifier.padding(top = 10.dp, bottom = 6.dp).size(36.dp, 4.dp).clip(CircleShape).background(Z.tint(0.2f)))
    }) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState())) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = Z.text, modifier = Modifier.padding(start = 6.dp, bottom = 10.dp, top = 4.dp))
            options.forEach { (v, l) ->
                val on = v == value
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(16.dp))
                    .background(if (on) accent.copy(alpha = 0.14f) else Color.Transparent)
                    .selectable(on, role = Role.RadioButton) { Haptics.tick(ctx); onChange(v); open = false }.padding(horizontal = 14.dp, vertical = 15.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(l, color = if (on) Z.text else Z.text.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (on) androidx.compose.ui.text.font.FontWeight.SemiBold else androidx.compose.ui.text.font.FontWeight.Normal, modifier = Modifier.weight(1f))
                    if (on) Box(Modifier.size(24.dp).clip(CircleShape).background(accent), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Check, null, tint = Color.Black.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun StepperRow(label: String, value: Int, range: IntRange, step: Int = 1, suffix: String = "", icon: ImageVector? = null, iconColor: Color = Color(0xFF8B7CFF), onChange: (Int) -> Unit) {
    RowBase(label, icon = icon, iconColor = iconColor) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RoundIcon(Icons.Rounded.Remove, tr("Decrease $label", "قلّل $label")) { onChange((value - step).coerceIn(range)) }
            Text("$value$suffix", modifier = Modifier.widthIn(min = 48.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center, style = MaterialTheme.typography.labelLarge)
            RoundIcon(Icons.Rounded.Add, tr("Increase $label", "زوّد $label")) { onChange((value + step).coerceIn(range)) }
        }
    }
}

@Composable
fun RoundIcon(icon: ImageVector, label: String?, size: Dp = 34.dp, onClick: () -> Unit) {
    val ctx = LocalContext.current
    TapBox(label, { Haptics.tick(ctx); onClick() }, Modifier.pressScale()) {
        Box(Modifier.size(size).clip(CircleShape).background(Z.tint(0.1f)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Z.text, modifier = Modifier.size(size * 0.58f))
        }
    }
}

/** A 48dp tap area around something smaller, with a name for the screen reader. */
@Composable
fun TapBox(label: String?, onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.size(48.dp).clip(CircleShape).clickable(onClickLabel = null, role = Role.Button, onClick = onClick)
        .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier), contentAlignment = Alignment.Center, content = content)
}

@Composable
fun ColorDot(color: Int, size: Dp = 30.dp, onClick: () -> Unit) {
    val ctx = LocalContext.current
    TapBox(tr("Choose the colour", "اختار اللون"), { Haptics.tick(ctx); onClick() }) { Box(Modifier.size(size).clip(CircleShape).background(Color(color)).border(2.dp, if (Z.light) Color.Black.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.7f), CircleShape)) }
}

@Composable
fun Divider() = Box(Modifier.fillMaxWidth().padding(start = Sp.l + 46.dp, end = Sp.l).height(1.dp).background(Z.tint(0.055f)))

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, onClick: () -> Unit) {
    val accent = LocalAccent.current
    val ctx = LocalContext.current
    // a soft breathing glow under the button and a light sweep across it
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "btn")
    val breathe by t.animateFloat(0.35f, 0.7f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1600), androidx.compose.animation.core.RepeatMode.Reverse), label = "b")
    val sweep by t.animateFloat(-0.5f, 1.6f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(2600, delayMillis = 900)), label = "s")
    Row(
        modifier.pressScale().clip(RoundedCornerShape(50))
            .drawWithContent {
                // the button itself glows: a bright core that breathes, a lit top edge and a light sweep
                val lit = androidx.compose.ui.graphics.lerp(accent, Color.White, 0.18f + 0.22f * (breathe - 0.35f) / 0.35f)
                drawRect(Brush.horizontalGradient(listOf(accent, lit, accent)))
                drawRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.28f), Color.Transparent), 0f, size.height * 0.55f))
                val x = size.width * sweep
                drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent), Offset(x - size.height * 1.4f, 0f), Offset(x, size.height)))
                drawContent()
            }
            .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.08f))), RoundedCornerShape(50))
            .clickable { Haptics.click(ctx); onClick() }.padding(horizontal = 26.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) { Icon(icon, null, tint = Color(0xFF14110A), modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, color = Color(0xFF14110A), style = MaterialTheme.typography.labelLarge, fontSize = 15.sp)
    }
}

/** Shrinks a touch while pressed and springs back — makes every tap feel physical. */
fun Modifier.pressScale(min: Float = 0.94f): Modifier = composed {
    var down by remember { mutableStateOf(false) }
    val k by androidx.compose.animation.core.animateFloatAsState(if (down) min else 1f, androidx.compose.animation.core.spring(0.45f, 700f), label = "press")
    this.graphicsLayer { scaleX = k; scaleY = k }.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false); down = true
            waitForUpOrCancellation(); down = false
        }
    }
}

/** A coloured halo behind the element (drawn outside its bounds). */
fun Modifier.glow(color: Color, radius: Dp, alpha: Float = 0.5f): Modifier = this.drawBehind {
    val r = radius.toPx()
    drawRoundRect(
        Brush.radialGradient(listOf(color.copy(alpha = alpha), Color.Transparent), center = Offset(size.width / 2, size.height / 2 + r * 0.25f), radius = maxOf(size.width, size.height) / 2 + r),
        topLeft = Offset(-r, -r * 0.6f), size = androidx.compose.ui.geometry.Size(size.width + 2 * r, size.height + 2 * r),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2 + r),
    )
}

// ------------------------------------------------------------------ live preview of a widget
object PreviewCache {
    private val cache = object : LruCache<String, Bitmap>(48 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    private fun key(cfg: WidgetConfig, density: Float, stamp: Long) = "${cfg.hashCode()}|$density|$stamp|${Prefs.version.value}|${com.smrh.zujaj.render.LiveFx.mode.get() ?: 0}"
    /** Already-rendered bitmap, so a screen coming back (Back) shows its widgets on the very first frame. */
    fun peek(cfg: WidgetConfig, density: Float, stamp: Long): Bitmap? = cache.get(key(cfg, density, stamp))
    fun get(ctx: android.content.Context, cfg: WidgetConfig, density: Float, stamp: Long): Bitmap {
        val key = key(cfg, density, stamp)
        cache.get(key)?.let { return it }
        val st = Catalog.byId(cfg.styleId)!!
        val res = Renderer.render(ctx, cfg, st.shape.dw, st.shape.dh, preview = true, density = density)
        val b = res.bitmap
        val sp = res.lives.filterIsInstance<com.smrh.zujaj.render.LiveSpin>()
        if (sp.isNotEmpty()) spinCache.put(key, sp.map { Spin(it.kind, it.rect.left / b.width, it.rect.top / b.height, it.rect.width() / b.width, it.rect.height() / b.height, it.color) })
        cache.put(key, b)
        return b
    }

    /** Smooth spinners of a live widget (fractions of the picture), found while rendering it. */
    class Spin(val kind: String, val x: Float, val y: Float, val w: Float, val h: Float, val color: Int)
    private val spinCache = LruCache<String, List<Spin>>(200)
    fun spins(cfg: WidgetConfig, density: Float, stamp: Long): List<Spin> = spinCache.get(key(cfg, density, stamp)) ?: emptyList()

    /** The moving layer of a live widget: [LiveFx.FRAMES] small frames, cached like the pictures. */
    private val frameCache = object : LruCache<String, List<Bitmap>>(40 * 1024 * 1024) {
        override fun sizeOf(key: String, value: List<Bitmap>) = value.sumOf { it.byteCount }.coerceAtLeast(1)
    }
    fun peekFrames(cfg: WidgetConfig, density: Float): List<Bitmap>? = frameCache.get("${cfg.hashCode()}|$density|${Prefs.version.value}")
    fun frames(ctx: android.content.Context, cfg: WidgetConfig, density: Float): List<Bitmap> {
        val key = "${cfg.hashCode()}|$density|${Prefs.version.value}"
        frameCache.get(key)?.let { return it }
        val st = Catalog.byId(cfg.styleId)!!
        val n = com.smrh.zujaj.render.LiveFx.FRAMES
        val l = (0 until n).map { i ->
            com.smrh.zujaj.render.LiveFx.with(com.smrh.zujaj.render.LiveFx.FX_ONLY, i / n.toFloat()) {
                Renderer.render(ctx, cfg, st.shape.dw, st.shape.dh, preview = true, density = density).bitmap
            }
        }
        frameCache.put(key, l)
        return l
    }
}

@Composable
fun rememberTicker(periodMs: Long): Long {
    var t by remember { mutableLongStateOf(System.currentTimeMillis() / periodMs) }
    LaunchedEffect(periodMs) {
        while (true) {
            delay(periodMs - System.currentTimeMillis() % periodMs + 20)
            t = System.currentTimeMillis() / periodMs
        }
    }
    return t
}

@Composable
fun WidgetPreview(cfg: WidgetConfig, modifier: Modifier = Modifier, density: Float = 2.2f, live: Boolean = false) {
    val ctx = LocalContext.current
    val st = Catalog.byId(cfg.styleId) ?: return
    val ver by Prefs.version.collectAsState()
    val tick = rememberTicker(if (live && cfg.seconds) 1000L else 30_000L)
    // live widgets animate here too: the still part, then the moving frames on top (still in tests / reduced motion)
    val moving = st.fx != null && cfg.motion && !Motion.reduced && !com.smrh.zujaj.security.Guard.isTest
    val mode = if (moving) com.smrh.zujaj.render.LiveFx.BASE else com.smrh.zujaj.render.LiveFx.ALL
    val bmp by produceState(remember { com.smrh.zujaj.render.LiveFx.with(mode, 0f) { PreviewCache.peek(cfg, density, tick) }?.asImageBitmap() }, cfg, tick, ver, density, moving) {
        value = withContext(Dispatchers.Default) { runCatching { com.smrh.zujaj.render.LiveFx.with(mode, 0f) { PreviewCache.get(ctx, cfg, density, tick) }.asImageBitmap() }.getOrNull() }
    }
    val fd = (density * 0.6f).coerceAtMost(1.6f)
    val frames by produceState(if (moving) PreviewCache.peekFrames(cfg, fd)?.map { it.asImageBitmap() } else null, cfg, ver, fd, moving) {
        value = if (!moving) null else withContext(Dispatchers.Default) { runCatching { PreviewCache.frames(ctx, cfg, fd).map { it.asImageBitmap() } }.getOrNull() }
    }
    var idx by remember { mutableIntStateOf(0) }
    if (moving) LaunchedEffect(cfg.liveSpeed) {
        val step = com.smrh.zujaj.render.LiveFx.interval(cfg.liveSpeed).toLong()
        while (true) { delay(step); idx = (idx + 1) % com.smrh.zujaj.render.LiveFx.FRAMES }
    }
    Box(modifier.aspectRatio(st.shape.dw / st.shape.dh)) {
        bmp?.let { Image(it, null, Modifier.fillMaxSize()) }
        frames?.getOrNull(idx)?.let { Image(it, null, Modifier.fillMaxSize(), filterQuality = androidx.compose.ui.graphics.FilterQuality.Medium) }
        if (moving && bmp != null) {
            val spins = remember(bmp) { com.smrh.zujaj.render.LiveFx.with(mode, 0f) { PreviewCache.spins(cfg, density, tick) } }
            if (spins.isNotEmpty()) {
                val inf = androidx.compose.animation.core.rememberInfiniteTransition(label = "spin")
                androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
                    spins.forEach { s ->
                        val res = com.smrh.zujaj.render.LiveR.spinRes(s.kind) ?: return@forEach
                        val deg by inf.animateFloat(0f, 360f, androidx.compose.animation.core.infiniteRepeatable(
                            androidx.compose.animation.core.tween(com.smrh.zujaj.render.LiveR.spinPeriod(s.kind), easing = androidx.compose.animation.core.LinearEasing)), label = s.kind)
                        Image(androidx.compose.ui.res.painterResource(res), null,
                            colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(s.color)),
                            modifier = Modifier.offset(maxWidth * s.x, maxHeight * s.y).size(maxWidth * s.w, maxHeight * s.h).graphicsLayer { rotationZ = deg })
                    }
                }
            }
        }
    }
}

val pagePadding = PaddingValues(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 120.dp)

/** Reads a value so the caller recomposes when it changes. */
@Suppress("UNUSED_PARAMETER")
fun touch(v: Any?) {}

// ------------------------------------------------------------------ modern dialog + text field
/** A soft card dialog that pops in: icon on top, title, a line under it, then the content. */
@Composable
fun ZDialog(icon: ImageVector, title: String, sub: String? = null, iconColor: Color = LocalAccent.current, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss, properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        var shown by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { shown = true }
        val k by androidx.compose.animation.core.animateFloatAsState(if (shown) 1f else 0f, Motion.std(Motion.MED), label = "dlg")
        // a dialog keeps a dialog's proportions on every screen: never wider than 440dp, centred
        Column(
            Modifier.widthIn(max = 440.dp).fillMaxWidth().padding(horizontal = 22.dp).graphicsLayer { scaleX = 0.96f + 0.04f * k; scaleY = 0.96f + 0.04f * k; alpha = k.coerceIn(0f, 1f) }
                .clip(RoundedCornerShape(Rad.xl)).background(Z.surface)
                .border(1.dp, Z.line, RoundedCornerShape(Rad.xl)).padding(horizontal = 22.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(56.dp).clip(RoundedCornerShape(Rad.l)).background(iconColor.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = iconColor, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Z.text, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            if (sub != null) {
                Spacer(Modifier.height(6.dp))
                Text(sub, color = Z.sub, fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            }
            Spacer(Modifier.height(18.dp))
            content()
        }
    }
}

/** Filled rounded field: soft background, accent ring when focused, optional icon and show/hide for passwords. */
@Composable
fun ZField(
    value: String, onChange: (String) -> Unit, placeholder: String, icon: ImageVector? = null, password: Boolean = false, error: Boolean = false,
    keyboard: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
    center: Boolean = false, mono: Boolean = false, big: Boolean = false, singleLine: Boolean = true, modifier: Modifier = Modifier,
) {
    val accent = LocalAccent.current
    var focused by remember { mutableStateOf(false) }
    var show by remember { mutableStateOf(false) }
    val ring by animateColorAsState(when { error -> Color(0xFFE5484D); focused -> accent; else -> Color.Transparent }, label = "ring")
    val shake = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(error) { if (error) { for (x in listOf(10f, -10f, 7f, -7f, 3f, 0f)) shake.animateTo(x, androidx.compose.animation.core.tween(45)) } }
    val style = MaterialTheme.typography.bodyLarge.copy(
        color = Z.text, fontSize = if (big) 24.sp else 16.sp, letterSpacing = if (big) 6.sp else 0.sp,
        textAlign = if (center) androidx.compose.ui.text.style.TextAlign.Center else androidx.compose.ui.text.style.TextAlign.Start,
        fontFamily = if (mono) androidx.compose.ui.text.font.FontFamily.Monospace else MaterialTheme.typography.bodyLarge.fontFamily,
    )
    androidx.compose.foundation.text.BasicTextField(
        value, onChange, singleLine = singleLine, textStyle = style, keyboardOptions = keyboard,
        cursorBrush = androidx.compose.ui.graphics.SolidColor(accent),
        visualTransformation = if (password && !show) androidx.compose.ui.text.input.PasswordVisualTransformation() else androidx.compose.ui.text.input.VisualTransformation.None,
        modifier = modifier.fillMaxWidth().graphicsLayer { translationX = shake.value }.onFocusChanged { focused = it.isFocused }
            .semantics { contentDescription = placeholder },
        decorationBox = { inner ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Z.tint(0.07f)).border(1.5.dp, ring, RoundedCornerShape(18.dp))
                .heightIn(min = 52.dp).padding(start = 16.dp, end = if (password) 4.dp else 16.dp, top = if (password) 2.dp else if (big) 16.dp else 15.dp, bottom = if (password) 2.dp else if (big) 16.dp else 15.dp), verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) { Icon(icon, null, tint = if (focused) accent else Z.sub, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(12.dp)) }
                Box(Modifier.weight(1f), contentAlignment = if (center) Alignment.Center else Alignment.CenterStart) {
                    if (value.isEmpty()) Text(placeholder, style = style.copy(color = Z.sub))
                    inner()
                }
                if (password) IconButton(onClick = { show = !show }) {
                    Icon(if (show) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        if (show) tr("Hide the password", "اخفي كلمة السر") else tr("Show the password", "اظهر كلمة السر"), tint = Z.sub, modifier = Modifier.size(22.dp))
                }
            }
        },
    )
}

/** Loading placeholder: a soft band of light sweeping across (skeleton), instead of a spinner. */
fun Modifier.shimmer(): Modifier = composed {
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(-1f, 2f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1300, easing = androidx.compose.animation.core.LinearEasing)), label = "sx")
    val base = Z.tint(0.06f); val hi = Z.tint(0.14f)
    drawBehind {
        drawRect(base)
        val w = size.width
        drawRect(androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color.Transparent, hi, Color.Transparent),
            start = androidx.compose.ui.geometry.Offset(w * x - w * 0.6f, 0f), end = androidx.compose.ui.geometry.Offset(w * x, size.height * 0.4f)))
    }
}

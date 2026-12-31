package com.smrh.zujaj.ui

import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.smrh.zujaj.widget.WidgetUpdater
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FilterAltOff
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.animation.animateContentSize
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.togetherWith
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.zIndex
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smrh.zujaj.billing.Billing
import com.smrh.zujaj.catalog.Cat
import com.smrh.zujaj.catalog.Shape
import com.smrh.zujaj.catalog.WidgetStyle
import com.smrh.zujaj.data.Prefs
import com.smrh.zujaj.remote.Flags
import kotlinx.coroutines.delay
import java.time.LocalTime

// =============================================================================== shell
private data class Dest(val icon: ImageVector, val en: String, val ar: String)
private val dests = listOf(
    Dest(Icons.Rounded.Home, "Discover", "اكتشف"),
    Dest(Icons.Rounded.Collections, "Walls", "خلفيات"),
    Dest(Icons.Rounded.Favorite, "Saved", "المفضلة"),
    Dest(Icons.Rounded.Dashboard, "Mine", "ويدجتاتي"),
    Dest(Icons.Rounded.Settings, "Settings", "الإعدادات"),
)

/**
 * The app shell. Phones get a floating dock at the bottom; from 840dp (tablets, unfolded foldables,
 * landscape large phones) the destinations move to a side rail so the content gets the full height and
 * the grid gets the full remaining width. The selected tab is saved, so folding/unfolding keeps it.
 */
/* Tab the home screen opens on (screenshot tests). */
var homeStartTab = 0

@Composable
fun HomeScreen(nav: Nav) {
    var tab by rememberSaveable { mutableIntStateOf(homeStartTab) }
    val pane = LocalPaneWidth.current
    val rail = WidthClass.of(pane) == WidthClass.EXPANDED
    val ver by Prefs.version.collectAsState()
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    val content: @Composable () -> Unit = {
        androidx.compose.animation.AnimatedContent(
            targetState = tab,
            transitionSpec = {
                val dir = (if (targetState > initialState) 1 else -1) * (if (Prefs.isRtlUi) -1 else 1)
                if (Motion.reduced) androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(90)).togetherWith(androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(60)))
                // fade-through: old tab fades out fast, new one fades in with a short 16dp drift
                else (androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(170, 60)) +
                    androidx.compose.animation.slideInHorizontally(androidx.compose.animation.core.tween(220, 40, Motion.ease)) { (16 * density).toInt() * dir })
                    .togetherWith(androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(70)))
            },
            label = "tabs",
        ) { t ->
            when (t) {
                0 -> DiscoverTab(nav)
                1 -> WallLibraryTab(nav)
                2 -> FavoritesTab(nav) { tab = 0 }
                3 -> MyWidgetsTab(nav) { tab = 0 }
                else -> SettingsScreen(nav, asTab = true)
            }
        }
    }
    if (rail) {
        Row(Modifier.fillMaxSize()) {
            key(ver, Prefs.uiLang) { NavRail(tab) { tab = it } }
            Box(Modifier.weight(1f).fillMaxHeight()) {
                // the content pane is narrower than the window by the rail: grids size themselves to this
                androidx.compose.runtime.CompositionLocalProvider(LocalPaneWidth provides (pane - 88), LocalDockSpace provides 24.dp) { content() }
            }
        }
    } else {
        // scrolling down folds the dock into a small round button at the bottom left; scrolling up opens it again
        var folded by remember { mutableStateOf(false) }
        LaunchedEffect(tab) { folded = false }
        val watch = remember {
            object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
                var acc = 0f
                override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
                    val dy = available.y
                    if ((dy < 0 && acc > 0) || (dy > 0 && acc < 0)) acc = 0f
                    acc += dy
                    if (acc < -24 * density) folded = true else if (acc > 18 * density) folded = false
                    return androidx.compose.ui.geometry.Offset.Zero
                }
            }
        }
        GlassStage(Modifier.fillMaxSize().nestedScroll(watch), page = { content() }) {
            key(ver, Prefs.uiLang) { DockBar(tab, folded, Modifier.align(Alignment.BottomCenter), onUnfold = { folded = false }) { tab = it } }
        }
    }
}

/** Bottom space a tab leaves free for the floating dock (none beside a rail). */
val LocalDockSpace = androidx.compose.runtime.compositionLocalOf { 120.dp }

@Composable
private fun NavRail(tab: Int, onTab: (Int) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Column(
        Modifier.width(88.dp).fillMaxHeight().navigationBarsPadding().padding(vertical = Sp.l),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Sp.s),
    ) {
        Box(Modifier.size(44.dp).clip(RoundedCornerShape(13.dp)).background(androidx.compose.ui.res.colorResource(com.smrh.zujaj.R.color.ic_bg))) {
            androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(com.smrh.zujaj.R.drawable.ic_fg), null, Modifier.fillMaxSize())
        }
        Spacer(Modifier.height(Sp.xl))
        dests.forEachIndexed { i, d ->
            val sel = i == tab
            val pill by androidx.compose.animation.animateColorAsState(if (sel) Z.text else Color.Transparent, Motion.color(), label = "rp")
            val fg by androidx.compose.animation.animateColorAsState(if (sel) Z.text else Z.sub, Motion.color(), label = "rf")
            Column(
                Modifier.width(72.dp).clip(RoundedCornerShape(Rad.m)).clickable { Haptics.tick(ctx); onTab(i) }.padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(Modifier.width(56.dp).height(32.dp).clip(RoundedCornerShape(50)).background(pill), contentAlignment = Alignment.Center) {
                    Icon(d.icon, null, tint = if (sel) Z.bg else fg, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.height(4.dp))
                Text(tr(d.en, d.ar), color = fg, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

/**
 * The floating dock: a bar of liquid glass over the page, with a drop of thicker glass over the chosen icon. Slide a finger
 * along it and the drop follows, stretching with its speed, ticking as it passes each icon; let go to open that one. When folded (while scrolling down)
 * it shrinks to one round button with the current icon at the bottom left; tap it to open the dock again.
 */
@Composable
private fun DockBar(tab: Int, folded: Boolean, modifier: Modifier, onUnfold: () -> Unit, onTab: (Int) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // the gesture below is set up once, so it must read the CURRENT tab and callback, not the ones from the first frame
    val curTab by androidx.compose.runtime.rememberUpdatedState(tab)
    val curOnTab by androidx.compose.runtime.rememberUpdatedState(onTab)
    val n = dests.size
    val itemW = 62.dp; val barH = 66.dp; val pad = 6.dp; val ball = 58.dp
    val barW = itemW * n + pad * 2
    // finger position while scrubbing (as a fractional index); null when not touching
    var drag by remember { mutableStateOf<Float?>(null) }
    var hover by remember { mutableIntStateOf(tab) }
    val pos by androidx.compose.animation.core.animateFloatAsState(drag ?: tab.toFloat(),
        if (drag != null) androidx.compose.animation.core.spring(stiffness = 2200f) else androidx.compose.animation.core.spring(dampingRatio = 0.72f, stiffness = 380f), label = "disc")
    // the drop pulls long while it travels and is round again when it rests
    val pull = kotlin.math.abs((drag ?: tab.toFloat()) - pos).coerceAtMost(1f)
    // one progress value drives the whole fold: 0 = open bar in the middle, 1 = round button at the left
    val f by androidx.compose.animation.core.animateFloatAsState(if (folded) 1f else 0f,
        if (Motion.reduced) androidx.compose.animation.core.tween(0) else Motion.gentle(), label = "fold")
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val acc = LocalAccent.current
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 22.dp, bottom = 10.dp),
    ) {
        val full = maxWidth
        val w = barW + (ball - barW) * f
        val h = barH + (ball - barH) * f
        // the bar slides from centred to the left edge while it shrinks (always the left, in every language)
        val x = ((full - barW) / 2) * (1f - f)
        Box(
            Modifier.absoluteOffset(x = x).width(w).height(h).align(androidx.compose.ui.AbsoluteAlignment.CenterLeft)
                .shadow(22.dp, RoundedCornerShape(50), ambientColor = Color.Black, spotColor = Color.Black)
                .liquidGlass(33.dp)
                .pointerInput(n, rtl, folded) {
                    if (folded) {
                        detectTapGestures { Haptics.tick(ctx); onUnfold() }
                        return@pointerInput
                    }
                    val iw = itemW.toPx(); val p = pad.toPx()
                    fun idx(px: Float): Float { val v = ((px - p) / iw - 0.5f).coerceIn(0f, n - 1f); return if (rtl) (n - 1f - v) else v }
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        try {
                            drag = idx(down.position.x); hover = kotlin.math.round(drag!!).toInt()
                            while (true) {
                                val ev = awaitPointerEvent()
                                val c = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if (!c.pressed) break
                                drag = idx(c.position.x)
                                val hv = kotlin.math.round(drag!!).toInt()
                                if (hv != hover) { hover = hv; Haptics.tick(ctx) }
                                c.consume()
                            }
                            if (hover != curTab) { Haptics.tick(ctx); curOnTab(hover) }
                        } finally {
                            // whatever ended the gesture (lift, cancel, fold), never leave the disc stuck
                            drag = null
                        }
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            // open bar: fades out in the first part of the fold
            val openAlpha = (1f - f * 2.2f).coerceIn(0f, 1f)
            if (openAlpha > 0f) Box(Modifier.requiredWidth(barW).fillMaxHeight().graphicsLayer { alpha = openAlpha }) {
                val discX = pad + itemW * (if (rtl) (n - 1 - pos) else pos)
                Box(Modifier.align(androidx.compose.ui.AbsoluteAlignment.CenterLeft).absoluteOffset(x = discX).width(itemW).fillMaxHeight().padding(vertical = 5.dp)
                    .graphicsLayer { scaleX = 1f + 0.34f * pull; scaleY = 1f - 0.16f * pull }
                    .drawBehind {
                        val r = androidx.compose.ui.geometry.CornerRadius(size.height / 2)
                        drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.07f))), cornerRadius = r)
                        val l = 1.dp.toPx()
                        drawRoundRect(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.5f), Color.White.copy(alpha = 0.04f), Color.White.copy(alpha = 0.18f))), androidx.compose.ui.geometry.Offset(l / 2, l / 2),
                            androidx.compose.ui.geometry.Size(size.width - l, size.height - l), r, style = androidx.compose.ui.graphics.drawscope.Stroke(l))
                    })
                Row(Modifier.fillMaxSize().padding(horizontal = pad), verticalAlignment = Alignment.CenterVertically) {
                    dests.forEachIndexed { i, d ->
                        val near = 1f - kotlin.math.abs(pos - i).coerceAtMost(1f)
                        // touch goes through the sliding gesture above; the screen reader gets a real tab
                        Box(Modifier.width(itemW).fillMaxHeight().semantics(mergeDescendants = true) {
                            role = androidx.compose.ui.semantics.Role.Tab; selected = i == tab
                            onClick { curOnTab(i); true }
                        }, contentAlignment = Alignment.Center) {
                            Icon(d.icon, tr(d.en, d.ar), tint = lerp(Color.White.copy(alpha = 0.62f), acc, near),
                                modifier = Modifier.size(24.dp).graphicsLayer { val k = 1f + 0.12f * near; scaleX = k; scaleY = k })
                        }
                    }
                }
            }
            // round button: fades in at the end of the fold
            val ballAlpha = ((f - 0.55f) / 0.45f).coerceIn(0f, 1f)
            if (ballAlpha > 0f) Icon(dests[tab].icon, tr(dests[tab].en, dests[tab].ar), tint = Color.White,
                modifier = Modifier.align(Alignment.Center).size(24.dp).graphicsLayer { alpha = ballAlpha; val k = 0.7f + 0.3f * ballAlpha; scaleX = k; scaleY = k })
        }
    }
}

// =============================================================================== helpers
fun catIcon(c: Cat): ImageVector = when (c) {
    Cat.CLOCK -> Icons.Rounded.WatchLater
    Cat.DIGITAL -> Icons.Rounded.Schedule
    Cat.DATE -> Icons.Rounded.CalendarMonth
    Cat.WEATHER -> Icons.Rounded.WbSunny
    Cat.PRAYER -> Icons.Rounded.Explore
    Cat.ISLAMIC -> Icons.Rounded.AutoAwesome
    Cat.MEDIA -> Icons.Rounded.MusicNote
    Cat.PHOTO -> Icons.Rounded.Photo
    Cat.COUNTERS -> Icons.Rounded.Timer
    Cat.SPORT -> Icons.Rounded.SportsSoccer
    Cat.APPS -> Icons.Rounded.Apps
    Cat.PEOPLE -> Icons.Rounded.People
    Cat.SEARCH -> Icons.Rounded.Search
    Cat.SYSTEM -> Icons.Rounded.BatteryChargingFull
    Cat.QUOTES -> Icons.Rounded.FormatQuote
    Cat.TOOLS -> Icons.Rounded.Tune
    Cat.CALLI -> Icons.Rounded.Brush
    Cat.LIVE -> Icons.Rounded.AutoAwesome
    Cat.HABITS -> Icons.Rounded.TaskAlt
    Cat.NOTES -> Icons.Rounded.StickyNote2
    Cat.FOCUS -> Icons.Rounded.HourglassBottom
}

private val catColors = listOf(
    Color(0xFF7C6CF2), Color(0xFF13B5A8), Color(0xFFE7B75F), Color(0xFFFF8A4C), Color(0xFF4DB5FF),
    Color(0xFFE8478B), Color(0xFF3DDC97), Color(0xFFB45CFF),
)

fun catColor(c: Cat): Color = catColors[c.ordinal % catColors.size]

/** Lists for the special collections. */
fun collection(key: String): List<WidgetStyle> {
    val all = Flags.visible()
    return when (key) {
        "popular" -> all.filter { it.popular }
        // this update's widgets, all in one place
        "new" -> com.smrh.zujaj.catalog.NewCatalog.styles.map { it.id }.toSet().let { ids -> all.filter { it.id in ids } }
        "free" -> all.filter { !Flags.isPro(it) }
        "saved" -> all.filter { Prefs.favorites.contains(it.id) }
        "all" -> all
        "promo" -> Flags.flags.value.promo.mapNotNull { id -> all.firstOrNull { it.id == id } }
        "ramadan" -> all.filter { s -> s.id.startsWith("live_r_") || s.id.startsWith("live_e_") || s.id.contains("ramadan") || s.id.startsWith("sig_season") || s.id.startsWith("athkar") }
        else -> all.filter { it.cat.name == key }
    }
}

fun collectionTitle(key: String): String = when (key) {
    "popular" -> tr("Popular", "الأشهر")
    "new" -> tr("New", "الجديد")
    "free" -> tr("Free", "مجاني")
    "saved" -> tr("Saved", "المفضلة")
    "all" -> tr("All widgets", "كل الويدجت")
    "promo" -> Flags.flags.value.promoTitle.ifBlank { tr("New widgets", "ويدجت جديدة") }
    "ramadan" -> tr("Ramadan & Eid", "رمضان والعيد")
    else -> runCatching { Cat.valueOf(key) }.getOrNull()?.let { if (Prefs.isArabicUi) it.ar else it.en } ?: tr("Widgets", "ويدجت")
}

/** Size groups in the order they are shown: small first, big after. */
fun shapeOrder(s: Shape) = when (s) { Shape.SMALL -> 0; Shape.WIDE -> 1; Shape.BANNER -> 2; Shape.TALL -> 3; Shape.LARGE -> 4; Shape.XL -> 5 }

fun shapeGroupTitle(s: Shape) = when (s) {
    Shape.LARGE -> tr("Large", "كبيرة")
    Shape.WIDE -> tr("Wide", "عريضة")
    Shape.BANNER -> tr("Banners", "شرائط")
    Shape.SMALL -> tr("Small", "صغيرة")
    Shape.TALL -> tr("Tall", "طويلة")
    Shape.XL -> tr("Boards", "لوحات كاملة")
}

/** Tidy order: by size (big → small), then free before Pro, then the catalogue order. */
fun tidy(list: List<WidgetStyle>): List<WidgetStyle> =
    list.withIndex().sortedWith(compareBy({ shapeOrder(it.value.shape) }, { if (Flags.isPro(it.value)) 1 else 0 }, { it.index })).map { it.value }

/** How many cards share a row: small widgets 2 (3–4 on big screens), wide ones 2 (3 on big screens). */
fun perRow(shape: Shape, widthDp: Int): Int = when (shape) {
    // window-size classes: compact < 600 · medium < 840 · expanded < 1200 · large
    Shape.SMALL, Shape.TALL -> when { widthDp >= 1200 -> 6; widthDp >= 840 -> 5; widthDp >= 600 -> 4; widthDp >= 480 -> 3; else -> 2 }
    else -> when { widthDp >= 1200 -> 4; widthDp >= 840 -> 3; widthDp >= 600 -> 2; else -> 2 }
}

/** A widget on a soft stage that looks like a bit of a home screen; badge in the corner, name under it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PreviewTile(st: WidgetStyle, modifier: Modifier = Modifier, showName: Boolean = true, stage: androidx.compose.ui.unit.Dp? = null, compact: Boolean = false, share: Boolean = false, held: Boolean = false, onClick: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val small = st.shape == Shape.SMALL
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by androidx.compose.animation.core.animateFloatAsState(if (pressed) 0.965f else 1f, if (pressed) Motion.std(120) else androidx.compose.animation.core.spring(dampingRatio = 0.7f, stiffness = 420f), label = "press")
    var menu by remember { mutableStateOf(false) }
    // each design sits on one of our calm dark wallpapers, so it looks like it would on a real home screen
    val wall = remember(st.id) { stageWalls[(st.id.hashCode() and 0x7fffffff) % stageWalls.size] }
    val wallImg by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, wall) {
        // screenshot tests draw every tile in software; painting a wallpaper behind each one made them take over an hour
        if (!com.smrh.zujaj.security.Guard.isTest) value = WallLibrary.thumb(WallLibrary.all[wall])
    }
    val accent = LocalAccent.current
    Box(modifier) {
    Column(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }.clip(RoundedCornerShape(26.dp))
        // while it can be dragged, touches belong to the page and not to the card
        .then(if (held) Modifier else Modifier.combinedClickable(interactionSource = src, indication = null, onClick = onClick,
            onLongClick = { Haptics.click(ctx); menu = true }))) {
        Box(
            Modifier.fillMaxWidth().then(if (stage != null) Modifier.height(stage) else Modifier).then(if (share) Modifier.sharedWidget(st.id) else Modifier).clip(RoundedCornerShape(26.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF1B1B1E), Color(0xFF111113)))),
            contentAlignment = Alignment.Center,
        ) {
            wallImg?.let { androidx.compose.foundation.Image(it, null, Modifier.matchParentSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop, alpha = 0.85f) }
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.16f)).border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(26.dp)))
            Box(Modifier.padding(if (compact) 10.dp else if (small) 16.dp else 14.dp), contentAlignment = Alignment.Center) {
                if (stage == null) WidgetPreview(st.defaultConfig(), Modifier.fillMaxWidth(), density = 2f)
                // a fixed stage: the whole design fits inside it, whatever its shape
                else androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().padding(4.dp), contentAlignment = Alignment.Center) {
                    WidgetPreview(st.defaultConfig(), Modifier.width(minOf(maxWidth, maxHeight * (st.shape.dw.toFloat() / st.shape.dh))), density = 2f)
                }
            }
        }
        if (showName) {
            Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 10.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(st.name(Prefs.isArabicUi), color = Z.text.copy(alpha = 0.9f), fontSize = if (compact) 13.sp else 13.5.sp, fontWeight = FontWeight.Medium, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Spacer(Modifier.width(6.dp))
                if (Flags.isPro(st)) ProBadge() else if (Flags.isNew(st)) NewBadge()
            }
        }
    }
    // long press: quick actions without opening the editor
    androidx.compose.material3.DropdownMenu(menu, { menu = false }, modifier = Modifier.background(Z.surface2)) {
        val fav = st.id in Prefs.favorites
        androidx.compose.material3.DropdownMenuItem(text = { Text(tr("Add to home screen now", "ضيفها على طول")) },
            leadingIcon = { Icon(Icons.Rounded.AddCircle, null, tint = accent) }, onClick = {
                menu = false
                if (Flags.locked(st)) android.widget.Toast.makeText(ctx, tr("This one is Pro — open it to unlock", "دي برو — افتحها عشان تفتحها"), android.widget.Toast.LENGTH_SHORT).show()
                else { Haptics.success(ctx); pin(ctx, st.defaultConfig(), st.shape) }
            })
        androidx.compose.material3.DropdownMenuItem(text = { Text(if (fav) tr("Remove from saved", "شيلها من المفضلة") else tr("Save to favourites", "ضيفها للمفضلة")) },
            leadingIcon = { Icon(if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null, tint = accent) }, onClick = {
                menu = false; Haptics.tick(ctx)
                Prefs.favorites = if (fav) Prefs.favorites - st.id else Prefs.favorites + st.id
            })
        androidx.compose.material3.DropdownMenuItem(text = { Text(tr("Share", "شارك")) },
            leadingIcon = { Icon(Icons.Rounded.Share, null, tint = accent) }, onClick = {
                menu = false
                runCatching { ShareDesign.share(ctx, st.defaultConfig(), android.graphics.Color.argb(255, (accent.red * 255).toInt(), (accent.green * 255).toInt(), (accent.blue * 255).toInt())) }
            })
    }
    }
}

/** Dark, calm built-in wallpapers used behind widget previews (aurora, bokeh, night). */
private val stageWalls = listOf(5, 6, 7, 8, 25, 26, 27, 30, 31, 32, 33, 0)

fun sizeLabel(s: Shape) = when (s) {
    Shape.SMALL -> tr("Small · 2×2", "صغير · ٢×٢")
    Shape.WIDE -> tr("Wide · 4×2", "عريض · ٤×٢")
    Shape.BANNER -> tr("Banner · 4×1", "شريط · ٤×١")
    Shape.LARGE -> tr("Large · 4×3", "كبير · ٤×٣")
    Shape.TALL -> tr("Tall · 2×4", "طويل · ٢×٤")
    Shape.XL -> tr("Board · 4×5", "لوحة · ٤×٥")
}



/** Small subheading inside a list: the size on one side, how many on the other. */
@Composable
private fun GroupLabel(text: String) {
    val (a, b) = text.split(" · ").let { it[0] to it.getOrNull(1) }
    Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 18.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(a, color = Z.text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (b != null) Text(b, color = Z.sub, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

// =============================================================================== discover
/** The app's own "Editor's choice" when the control panel hasn't set one. */
val DEFAULT_PICKS = listOf("prayer_hub", "calli_lawn", "photo_verse", "event_card", "prayer_journey", "clock_neon", "w_today_tomorrow", "event_ring")

/**
 * Home: a living aurora header, an auto-sliding showcase, an animated Wallpapers card, collection
 * tabs that stay on top, and the chosen collection below — big widgets first, small ones in pairs,
 * free before Pro. Everything moves softly: tabs, cards and rows animate in.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DiscoverTab(nav: Nav) {
    val pro by Billing.pro.collectAsState()
    val flags by Flags.flags.collectAsState()
    val ctxStarter = androidx.compose.ui.platform.LocalContext.current
    val ver by Prefs.version.collectAsState()
    touch(ver)
    val accent = LocalAccent.current
    val all = Flags.visible()
    val cats = Cat.values().filter { c -> all.any { it.cat == c } }
    var chip by rememberSaveable { mutableStateOf("popular") }
    var jumpToTabs by remember { mutableStateOf(false) }
    // first visit: three easy picks to start with, until a widget is on the home screen
    var starterOff by remember { mutableStateOf(Prefs.getString("starter_done") == "1") }
    val starter = remember(starterOff, flags) {
        if (starterOff || WidgetUpdater.allIds(ctxStarter).isNotEmpty()) emptyList()
        else listOf(listOf(Cat.DIGITAL, Cat.CLOCK), listOf(Cat.PRAYER), listOf(Cat.DATE)).mapNotNull { cs ->
            all.filter { it.cat in cs && !Flags.isPro(it) && it.shape != Shape.XL && it.shape != Shape.TALL }.sortedByDescending { it.popular }.firstOrNull()
        }
    }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    // rows animate in once per visit to Discover; returning from a widget shows them in place at once
    var entered by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(900); entered = true }
    val featured = remember(flags) {
        flags.featured.ifEmpty { DEFAULT_PICKS }.mapNotNull { id -> all.firstOrNull { it.id == id } }
    }
    val hour = LocalTime.now().hour
    val greet = when (hour) { in 5..11 -> tr("Good morning", "صباح الخير"); in 12..16 -> tr("Good afternoon", "طاب يومك"); else -> tr("Good evening", "مساء الخير") }
    // the built-in announcement pop-ups are gone; announcements now come from the control panel (Popup)
    AnnouncementHost(nav)
    PromoHost(nav)

    val ctxHome = androidx.compose.ui.platform.LocalContext.current
    val list = remember(chip, flags, ver) { tidy(collection(chip)) }
    val screenDp = LocalPaneWidth.current
    val still = remember { Z.reducedMotion(ctxHome) }
    val wide = WidthClass.of(screenDp) != WidthClass.COMPACT
    val gut = Sp.gutter(screenDp)

    LazyColumn(Modifier.fillMaxSize().testTag("discover_list"), state = listState, contentPadding = PaddingValues(bottom = LocalDockSpace.current + 10.dp)) {
        // ---- header: greeting + wordmark on a still light wash (no looping motion on the home page —
        // it cost battery and pulled the eye away from the widgets), then a real search entry
        item(key = "head") {
            Column(Modifier.fillMaxWidth().padding(start = gut, end = gut, top = Sp.xl, bottom = Sp.s)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(greet, color = Z.sub, fontSize = 14.sp, fontWeight = FontWeight.Normal)
                        RevealText(tr("Zujaj", "زجاج"), fontSize = 40.sp, lineHeight = 54.sp)
                    }
                    Row(Modifier.pressScale().heightIn(min = 44.dp).lit(22.dp, Z.pro.copy(alpha = 0.12f), 0.24f)
                        .clickable { nav.go(Screen.Paywall) }.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.WorkspacePremium, if (pro) tr("Zujaj Pro", "زجاج برو") else null, tint = Z.pro, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("Pro", color = Z.pro, fontWeight = FontWeight.Bold, fontSize = 15.sp, fontFamily = Z.manrope)
                    }
                }
                Spacer(Modifier.height(Sp.l))
                // search as a field, not a lone icon: the first thing most people want is "find me a prayer clock"
                Row(Modifier.fillMaxWidth().pressScale(0.985f).heightIn(min = 54.dp).lit(27.dp, Z.tint(0.06f)).clickable { nav.go(Screen.Search) }.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Search, null, tint = Z.text.copy(alpha = 0.8f), modifier = Modifier.size(21.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(tr("Clock, prayer, calendar…", "ساعة، صلاة، تقويم…"), color = Z.sub, fontSize = 15.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
            }
        }
        // ---- showcase and the Wallpapers entry. Phones stack them; wide windows put them side by side so the
        // first screen shows both without a tall empty band.
        item(key = "show") {
            if (featured.isNotEmpty()) Showcase(featured, gut, wide, still, nav)
        }
        if (!pro && Prefs.getString("merged_seen") != "1") item(key = "merged") { MergedBanner(gut, onClose = { Prefs.setString("merged_seen", "1") }) { nav.go(Screen.Paywall) } }
        if (com.smrh.zujaj.remote.Flags.freeNow(flags)) item(key = "free") { FreeBanner(flags.freeUntil, gut) }
        if (!pro) item(key = "streak") { StreakCard(gut) }
        if (starter.isNotEmpty()) item(key = "starter") { StarterCard(starter, gut, nav) { starterOff = true } }
        if (flags.notice.isNotBlank() && !flags.noticeOnce) item(key = "notice") {
            Text(flags.notice, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth().padding(horizontal = gut, vertical = 6.dp)
                .clip(RoundedCornerShape(16.dp)).background(Z.tint(0.06f)).padding(14.dp))
        }
        // ---- jump straight to a kind of widget
        item(key = "cats") {
            val faces = remember(flags) { cats.mapNotNull { c -> all.filter { it.cat == c }.let { l -> l.firstOrNull { it.shape == Shape.SMALL && it.popular } ?: l.firstOrNull { it.shape == Shape.SMALL } ?: l.firstOrNull { it.shape == Shape.LARGE } ?: l.firstOrNull() }?.let { c to it } } }
            Column {
                Head(tr("Browse by kind", "كل نوع لوحده"), gut)
                LazyRow(contentPadding = PaddingValues(horizontal = gut), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(faces, key = { it.first.name }) { (c, st) -> KindCard(c, st) { Haptics.tick(ctxHome); chip = c.name; jumpToTabs = true } }
                }
            }
        }
        // ---- pick up where you left off
        val recent = Prefs.getString("recent").split(",").filter { it.isNotBlank() }.mapNotNull { id -> all.firstOrNull { it.id == id } }
        if (recent.isNotEmpty()) item(key = "recent") {
            Column {
                Head(tr("Recently opened", "فتحتها قريب"), gut)
                LazyRow(contentPadding = PaddingValues(horizontal = gut), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recent, key = { "rec_" + it.id }) { st ->
                        PreviewTile(st, Modifier.width(if (st.shape == Shape.SMALL) 144.dp else 236.dp), stage = 136.dp, compact = true) { nav.go(Screen.Editor(st.id)) }
                    }
                }
            }
        }
        // ---- most added (published by the admin from the stats)
        val top = flags.top.mapNotNull { id -> all.firstOrNull { it.id == id } }
        if (top.isNotEmpty()) item(key = "top") {
            Column {
                Head(tr("Most added", "الأكتر إضافة"), gut)
                LazyRow(contentPadding = PaddingValues(horizontal = gut), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(top, key = { "top_" + it.id }) { st ->
                        PreviewTile(st, Modifier.width(if (st.shape == Shape.SMALL) 144.dp else 236.dp), stage = 136.dp, compact = true) { nav.go(Screen.Editor(st.id)) }
                    }
                }
            }
        }
        // ---- ready-made sets and community designs: two matching cards
        item(key = "sets") {
            Row(Modifier.fillMaxWidth().padding(start = gut, end = gut, top = Sp.xl, bottom = Sp.m), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SetsCard(nav, Modifier.weight(1f))
                FeatureCard(tr("Community designs", "تصاميم الناس"), tr("Made by people — use any", "عملها ناس — استخدم أي واحدة"),
                    LocalAccent.current, Modifier.weight(1f), onClick = { nav.go(Screen.Gallery) }) {
                    val fan = remember(flags) { listOf("clock_neon", "calli_lawn", "event_ring", "w_today_tomorrow").mapNotNull { id -> all.firstOrNull { it.id == id } }.take(3) }
                    Box(Modifier.fillMaxSize().padding(top = 10.dp), contentAlignment = Alignment.Center) {
                        fan.forEachIndexed { i, st ->
                            Box(Modifier.width(if (st.shape == Shape.SMALL) 74.dp else 122.dp).offset(x = (if (i == 1) 26 else if (i == 0) -26 else 4).dp, y = (if (i == 2) 26 else if (i == 0) -14 else -20).dp)
                                .graphicsLayer { rotationZ = if (i == 0) -7f else if (i == 1) 8f else -2f }) { WidgetPreview(st.defaultConfig(), Modifier.fillMaxWidth(), density = 1.6f) }
                        }
                    }
                }
            }
        }
        // ---- collection tabs (stay on top while scrolling)
        stickyHeader(key = "tabs") {
            SlidingTabs(listOf("popular", "new", "free") + cats.map { it.name }, chip, { collectionTitle(it) }, Modifier.padding(vertical = 4.dp), edge = gut, floating = true) { chip = it }
        }
        if (list.isEmpty()) item(key = "empty_$chip") { EmptyNote() }
        // ---- the chosen collection, grouped by size; rows slide in one after another
        var rowsSinceAd = 0
        var slot = 0
        var idx = 0
        listOf(Shape.SMALL, Shape.WIDE, Shape.BANNER, Shape.TALL, Shape.LARGE, Shape.XL).forEach { shape ->
            val group = list.filter { it.shape == shape }
            if (group.isEmpty()) return@forEach
            item(key = "g_${chip}_$shape") { Box(Modifier.padding(horizontal = gut)) { GroupLabel("${shapeGroupTitle(shape)} · ${group.size}") } }
            val per = perRow(shape, screenDp)
            val rows = group.chunked(per)
            rows.forEach { row ->
                val order = idx++
                item(key = "r_${chip}_${row.joinToString { it.id }}") {
                    // rows rise in once, lightly staggered; scrolling back up doesn't replay it
                    val shown = remember { androidx.compose.animation.core.Animatable(if (still || entered) 1f else 0f) }
                    LaunchedEffect(Unit) { if (shown.value < 1f) { delay((order.coerceAtMost(5) * 55L)); shown.animateTo(1f, Motion.arrive(620)) } }
                    Row(Modifier.fillMaxWidth().padding(horizontal = gut, vertical = 7.dp)
                        .graphicsLayer { alpha = shown.value; translationY = (1f - shown.value) * 18.dp.toPx() },
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { st -> PreviewTile(st, Modifier.weight(1f), compact = shape != Shape.SMALL, share = true) { nav.go(Screen.Editor(st.id)) } }
                        repeat(per - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                rowsSinceAd++
                val homeEvery = com.smrh.zujaj.ads.AdPolicy.every(com.smrh.zujaj.ads.AdPolicy.Place.HOME)
                if (homeEvery > 0 && rowsSinceAd >= homeEvery) { rowsSinceAd = 0; val sl = slot++; item(key = "ad_${chip}_${row.first().id}") { com.smrh.zujaj.ads.AdBanner(sl) } }
            }
        }
    }
    // index of the sticky collection tabs in the list (items above it)
    fun tabsIndex() = 1 + (if (pro) 0 else 1 + (if (Prefs.getString("merged_seen") != "1") 1 else 0)) + (if (com.smrh.zujaj.remote.Flags.freeNow(flags)) 1 else 0) + (if (starter.isNotEmpty()) 1 else 0) + (if (flags.notice.isNotBlank() && !flags.noticeOnce) 1 else 0) +
        1 + 1 + (if (Prefs.getString("recent").split(",").any { id -> all.any { it.id == id } }) 1 else 0) +
        (if (flags.top.any { id -> all.any { it.id == id } }) 1 else 0) + 1
    LaunchedEffect(jumpToTabs) { if (jumpToTabs) { delay(60); listState.animateScrollToItem(tabsIndex()); jumpToTabs = false } }
    // a NEW collection starts from its top (tabs stay pinned). Only on an actual change of collection —
    // coming back from a widget re-runs this screen and must leave the scroll exactly where it was.
    var shownChip by rememberSaveable { mutableStateOf(chip) }
    LaunchedEffect(chip) {
        if (chip == shownChip) return@LaunchedEffect
        shownChip = chip
        val tabs = tabsIndex()
        if (listState.firstVisibleItemIndex > tabs) listState.scrollToItem(tabs)
    }
}



/**
 * The window display: one widget at a time, hung on its own wallpaper. The picture behind moves slower than the widget as
 * you swipe, and the line underneath fills until the next one comes in.
 */
@Composable
private fun Showcase(featured: List<WidgetStyle>, gut: androidx.compose.ui.unit.Dp, wide: Boolean, still: Boolean, nav: Nav) {
    val pager = rememberPagerState { featured.size }
    val fill = remember { androidx.compose.animation.core.Animatable(0f) }
    val calm = still || com.smrh.zujaj.security.Guard.isTest
    if (!calm) LaunchedEffect(pager.settledPage) {
        fill.snapTo(0f)
        fill.animateTo(1f, androidx.compose.animation.core.tween(6500, easing = androidx.compose.animation.core.LinearEasing))
        // the finger wins: a page being dragged is never pulled away
        if (!pager.isScrollInProgress) pager.animateScrollToPage((pager.currentPage + 1) % featured.size, animationSpec = Motion.arrive(1100))
    }
    HorizontalPager(pager, Modifier.padding(top = Sp.m, bottom = Sp.s), contentPadding = PaddingValues(horizontal = gut), pageSpacing = 12.dp) { page ->
        val st = featured[page]
        val wall = heroWalls[page % heroWalls.size]
        val img by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, wall) {
            value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { runCatching { heroPics.getOrPut(wall) { WallLibrary.paint(WallLibrary.all[wall], 540, 1170).asImageBitmap() } }.getOrNull() }
        }
        fun off() = ((pager.currentPage - page) + pager.currentPageOffsetFraction).coerceIn(-1f, 1f) * (if (Prefs.isRtlUi) -1 else 1)
        Box(Modifier.fillMaxWidth().height(if (wide) 340.dp else 372.dp).pressScale(0.985f).clip(RoundedCornerShape(Rad.xl)).background(Z.surface2).clickable { nav.go(Screen.Editor(st.id)) }) {
            img?.let { androidx.compose.foundation.Image(it, null, Modifier.matchParentSize().graphicsLayer { scaleX = 1.16f; scaleY = 1.16f; translationX = off() * 46.dp.toPx() }, contentScale = androidx.compose.ui.layout.ContentScale.Crop) }
            Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.10f), 0.5f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.72f)))
                .border(1.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.26f), Color.White.copy(alpha = 0.06f))), RoundedCornerShape(Rad.xl)))
            // sized to fit its stage, never cut by the words
            androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize().padding(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 104.dp), contentAlignment = Alignment.Center) {
                val fitW = minOf(maxWidth, maxHeight * (st.shape.dw.toFloat() / st.shape.dh))
                Box(Modifier.width(fitW).graphicsLayer { translationX = -off() * 34.dp.toPx() }) { WidgetPreview(st.defaultConfig(), Modifier.fillMaxWidth(), density = 2.6f) }
            }
            Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 22.dp, end = 22.dp, bottom = 20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(st.name(Prefs.isArabicUi), color = Color.White, fontSize = 21.sp, lineHeight = 30.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(12.dp))
                    if (Flags.isPro(st)) ProBadge() else Text(tr("Free", "مجاني"), color = Color.White.copy(alpha = 0.72f), fontSize = 13.sp)
                }
                Spacer(Modifier.height(14.dp))
                PageLine(featured.size, page, { if (calm) 1f else if (pager.settledPage == page) fill.value else 0f })
            }
        }
    }
}
private val heroWalls = listOf(6, 31, 26, 8, 33, 5, 27, 30)
private val heroPics = java.util.concurrent.ConcurrentHashMap<Int, androidx.compose.ui.graphics.ImageBitmap>()

/** A kind of widget, shown by one of its own designs instead of a coloured icon. */
@Composable
private fun KindCard(c: Cat, st: WidgetStyle, onClick: () -> Unit) {
    val wall = stageWalls[c.ordinal % stageWalls.size]
    val img by androidx.compose.runtime.produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, wall) { if (!com.smrh.zujaj.security.Guard.isTest) value = WallLibrary.thumb(WallLibrary.all[wall]) }
    Column(Modifier.width(112.dp).pressScale().clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)) {
        Box(Modifier.size(112.dp).clip(RoundedCornerShape(Rad.l)).background(Z.surface2), contentAlignment = Alignment.Center) {
            img?.let { androidx.compose.foundation.Image(it, null, Modifier.matchParentSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop) }
            Box(Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.14f)).border(1.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(Rad.l)))
            Box(Modifier.fillMaxSize().padding(if (st.shape == Shape.SMALL) 14.dp else 8.dp), contentAlignment = Alignment.Center) { WidgetPreview(st.defaultConfig(), Modifier.fillMaxWidth(), density = 1.4f) }
        }
        Text(if (Prefs.isArabicUi) c.ar else c.en, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = Z.text, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 6.dp, end = 6.dp, top = 9.dp))
    }
}

/** A heading on the home page. */
@Composable
private fun Head(title: String, gut: androidx.compose.ui.unit.Dp) =
    Text(title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = Z.text, modifier = Modifier.padding(start = gut + 4.dp, end = gut + 4.dp, top = Sp.xl, bottom = Sp.m))

@Composable
private fun EmptyNote() = EmptyState(Icons.Rounded.GridView, tr("Nothing here yet", "مفيش حاجة هنا لسه"), tr("Try another collection above.", "جرّب مجموعة تانية من فوق."))

/** One empty-state pattern for the whole app: a quiet icon, a line that says what's missing, and a way forward. */
@Composable
fun EmptyState(icon: ImageVector, title: String, body: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Column(Modifier.fillMaxWidth().padding(horizontal = Sp.xxl, vertical = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // three panes of glass, the front one lit
        Box(Modifier.size(width = 170.dp, height = 120.dp).rise(0), contentAlignment = Alignment.Center) {
            listOf(-1, 1).forEach { k -> Box(Modifier.offset(x = (k * 34).dp, y = 8.dp).graphicsLayer { rotationZ = k * 11f }.size(72.dp, 84.dp).lit(22.dp, Z.tint(0.035f))) }
            Box(Modifier.size(84.dp, 96.dp).lit(26.dp, Z.surface2, 0.34f), contentAlignment = Alignment.Center) { Icon(icon, null, tint = LocalAccent.current, modifier = Modifier.size(32.dp)) }
        }
        Spacer(Modifier.height(Sp.xl))
        Text(title, color = Z.text, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.rise(1))
        Spacer(Modifier.height(8.dp))
        Text(body, color = Z.sub, fontSize = 14.5.sp, lineHeight = 23.sp, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 340.dp).rise(2))
        if (action != null && onAction != null) {
            Spacer(Modifier.height(Sp.xl))
            PrimaryButton(action, Modifier.widthIn(min = 220.dp).rise(3)) { onAction() }
        }
    }
}

/** Page title used by the top-level tabs — compact, so content starts high on the screen. */
@Composable
fun TabTitle(title: String, sub: String? = null, trailing: @Composable () -> Unit = {}) {
    val gut = Sp.gutter(LocalPaneWidth.current)
    Row(Modifier.fillMaxWidth().padding(start = gut + 4.dp, end = gut, top = Sp.xl, bottom = Sp.l), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            RevealText(title, fontSize = 34.sp, lineHeight = 48.sp)
            if (sub != null) Text(sub, fontSize = 14.sp, color = Z.sub, maxLines = 2)
        }
        trailing()
    }
}






// =============================================================================== grids
/** Pair small (1-column) widgets so the 2-column grid never leaves an empty half row. */
fun pack(list: List<WidgetStyle>): List<WidgetStyle> {
    val out = ArrayList<WidgetStyle>(list.size)
    var pending: WidgetStyle? = null
    for (s in list) {
        if (s.shape == Shape.SMALL) {
            if (pending != null) { out += pending; out += s; pending = null } else pending = s
        } else out += s
    }
    pending?.let { out += it }
    return out
}

@Composable
fun StyleGrid(list: List<WidgetStyle>, header: (@Composable () -> Unit)? = null, ads: Boolean = true, adEvery: Int = com.smrh.zujaj.ads.AdPolicy.every(com.smrh.zujaj.ads.AdPolicy.Place.CATALOG), onPick: (WidgetStyle) -> Unit) {
    // small ones first, then the bigger sizes; each size under its own label, several per row;
    // free before Pro; a small ad every few rows
    val ordered = tidy(list)
    val w = LocalPaneWidth.current
    val cols = 60 // every row count used (2, 3, 4, 5, 6) divides 60
    LazyVerticalGrid(
        columns = GridCells.Fixed(cols),
        contentPadding = PaddingValues(start = Sp.gutter(w), end = Sp.gutter(w), top = 4.dp, bottom = LocalDockSpace.current),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        if (header != null) item(span = { GridItemSpan(cols) }) { header() }
        var slot = 0
        var rows = 0
        listOf(Shape.SMALL, Shape.WIDE, Shape.BANNER, Shape.TALL, Shape.LARGE, Shape.XL).forEach { shape ->
            val group = ordered.filter { it.shape == shape }
            if (group.isEmpty()) return@forEach
            val per = perRow(shape, w)
            item(key = "grp_$shape", span = { GridItemSpan(cols) }) { GroupLabel("${shapeGroupTitle(shape)} · ${group.size}") }
            group.chunked(per).forEach { row ->
                row.forEach { st ->
                    item(key = st.id, span = { GridItemSpan(cols / per) }) { PreviewTile(st, Modifier.animateItem(), compact = shape != Shape.SMALL) { onPick(st) } }
                }
                // keep the grid aligned when a row isn't full
                if (row.size < per) item(key = "pad_${row.first().id}", span = { GridItemSpan(cols / per * (per - row.size)) }) { Spacer(Modifier) }
                rows++
                if (ads && adEvery > 0 && rows % adEvery == 0) { val sl = slot++; item(key = "ad_g_${row.first().id}", span = { GridItemSpan(cols) }) { com.smrh.zujaj.ads.AdBanner(sl) } }
            }
        }
    }
}



@Composable
fun CategoryScreen(nav: Nav, s: Screen.Category) {
    var size by rememberSaveable { mutableStateOf("") }
    var tier by rememberSaveable { mutableIntStateOf(0) }
    val ver by Prefs.version.collectAsState()
    touch(ver)
    val base = collection(s.key)
    val list = base.filter { (size.isEmpty() || it.shape.name == size) && (tier == 0 || (tier == 1) == !Flags.isPro(it)) }
    Column(Modifier.fillMaxSize()) {
        TopBar(collectionTitle(s.key), { nav.back() })
        if (s.key != "free") Segmented(listOf(tr("All", "الكل"), tr("Free", "مجاني"), "Pro"), tier, Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) { tier = it }
        val shapes = listOf(Shape.XL, Shape.LARGE, Shape.TALL, Shape.WIDE, Shape.BANNER, Shape.SMALL).filter { sh -> base.any { it.shape == sh } }
        val names = mapOf("" to tr("All sizes", "كل المقاسات")) + shapes.associate { it.name to shapeGroupTitle(it) }
        if (shapes.size > 1) SlidingTabs(names.keys.toList(), size, { names[it].orEmpty() }, Modifier.padding(top = 4.dp)) { size = it }
        if (list.isEmpty()) EmptyState(Icons.Rounded.FilterAltOff, tr("Nothing matches these filters", "مفيش ويدجت بالفلاتر دي"),
            tr("Show every size and tier again.", "رجّع كل المقاسات والأنواع."), tr("Clear filters", "امسح الفلاتر")) { size = ""; tier = 0 }
        StyleGrid(list) { nav.go(Screen.Editor(it.id)) }
    }
}

/** Saved widgets, hung in the order you choose: "Arrange" turns the page into cards you can pick up and put down. */
@Composable
fun FavoritesTab(nav: Nav, onDiscover: () -> Unit = {}) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val ver by Prefs.version.collectAsState()
    touch(ver)
    val saved = collection("saved")
    val mine = saved.map { it.id }.toSet()
    // the order you left them in; new ones come first
    val order = remember { androidx.compose.runtime.mutableStateListOf<String>() }
    LaunchedEffect(mine) {
        val kept = (if (order.isEmpty()) Prefs.getString("fav_order").split(",") else order.toList()).filter { it in mine }
        order.clear(); order.addAll((mine - kept.toSet()).toList() + kept)
    }
    var arrange by rememberSaveable { mutableStateOf(false) }
    val pane = LocalPaneWidth.current; val gut = Sp.gutter(pane)
    val grid = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val drag = remember(grid) { DragOrder(grid) { a, b -> if (a in order.indices && b in order.indices) { order.add(b, order.removeAt(a)); Haptics.tick(ctx) } } }
    val byId = saved.associateBy { it.id }
    // carrying a card to the top or bottom edge scrolls the page under it
    LaunchedEffect(drag.key) { while (drag.key != null) { val v = drag.edge(); if (v != 0f) { grid.scrollBy(v); drag.drag(androidx.compose.ui.geometry.Offset.Zero) }; androidx.compose.runtime.withFrameNanos { } } }
    Column(Modifier.fillMaxSize()) {
        TabTitle(tr("Saved", "المفضلة"), if (saved.isEmpty()) null else if (arrange) tr("Hold a card, then move it", "دوس مطوّل على الكارت وحرّكه") else tr("${saved.size} widgets you kept", "${saved.size} ويدجت محفوظة")) {
            if (saved.size > 1) ZChip(if (arrange) tr("Done", "تمام") else tr("Arrange", "رتّب"), arrange) { arrange = !arrange; if (!arrange) Prefs.setString("fav_order", order.joinToString(",")) }
        }
        if (saved.isEmpty()) { EmptyState(Icons.Rounded.FavoriteBorder, tr("No saved widgets yet", "لسه مفيش ويدجت محفوظة"),
            tr("Tap ♥ in any widget's editor and it will wait for you here.", "اضغط ♥ جوه أي ويدجت وهتلاقيها مستنياك هنا."), tr("Discover widgets", "اكتشف الويدجت"), onDiscover); return@Column }
        LazyVerticalGrid(GridCells.Fixed(when { pane >= 1200 -> 5; pane >= 840 -> 4; pane >= 600 -> 3; else -> 2 }), Modifier.fillMaxSize().then(if (!arrange) Modifier else Modifier.pointerInput(drag) {
            detectDragGesturesAfterLongPress(onDragStart = { drag.start(it); Haptics.click(ctx) }, onDrag = { c, d -> c.consume(); drag.drag(d) },
                onDragEnd = { drag.end(); Haptics.tick(ctx); Prefs.setString("fav_order", order.joinToString(",")) }, onDragCancel = { drag.end() })
        }), state = grid, userScrollEnabled = drag.key == null, contentPadding = PaddingValues(start = gut, end = gut, bottom = LocalDockSpace.current), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            items(order.size, key = { "d_" + order[it] }) { i ->
                val st = byId[order[i]] ?: return@items
                val up = drag.key == "d_" + st.id
                val lift by androidx.compose.animation.core.animateFloatAsState(if (up) 1f else 0f, Motion.snappy(), label = "lift")
                Box(Modifier.then(if (up) Modifier else Modifier.animateItem(placementSpec = androidx.compose.animation.core.tween(320, easing = Motion.settle)))
                    .zIndex(if (up) 1f else 0f).graphicsLayer {
                        val s = drag.shift("d_" + st.id); translationX = s.x; translationY = s.y; scaleX = 1f + 0.05f * lift; scaleY = 1f + 0.05f * lift
                        shadowElevation = 22.dp.toPx() * lift; shape = RoundedCornerShape(26.dp)
                    }) {
                    PreviewTile(st, stage = 158.dp, compact = true, showName = !up, held = arrange) { nav.go(Screen.Editor(st.id)) }
                }
            }
            if (!arrange && com.smrh.zujaj.ads.AdPolicy.every(com.smrh.zujaj.ads.AdPolicy.Place.FAVORITES, saved.size) > 0) item(key = "ad", span = { GridItemSpan(maxLineSpan) }) { com.smrh.zujaj.ads.AdBanner(0) }
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(nav: Nav) {
    var q by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val all = Flags.visible()
    val res = if (q.isBlank()) emptyList() else all.filter { com.smrh.zujaj.catalog.WidgetSearch.matches(it, q) }
    Column(Modifier.fillMaxSize()) {
        TopBar(tr("Search", "بحث"), { nav.back() })
        ZField(q, { q = it }, tr("Clock, prayer, calendar…", "ساعة، صلاة، تقويم…"), Icons.Rounded.Search, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp).focusRequester(focus))
        if (q.isNotBlank() && res.isEmpty()) EmptyState(Icons.Rounded.SearchOff, tr("No widgets match “$q”", "مفيش نتايج لـ «$q»"), tr("Try a simpler word like clock, prayer or date.", "جرّب كلمة أبسط زي ساعة أو صلاة أو تاريخ."))
        else if (q.isBlank()) {
            // suggestions instead of a blank page
            androidx.compose.foundation.layout.FlowRow(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(tr("Clock", "ساعة"), tr("Prayer", "صلاة"), tr("Calendar", "تقويم"), tr("Weather", "طقس"), tr("Quran", "قرآن"), tr("Battery", "بطارية"), tr("Photo", "صورة")).forEach { w -> ZChip(w, false) { q = w } }
            }
        }
        StyleGrid(res, adEvery = com.smrh.zujaj.ads.AdPolicy.every(com.smrh.zujaj.ads.AdPolicy.Place.SEARCH, res.size)) { nav.go(Screen.Editor(it.id)) }
    }
}

/**
 * Launcher / lock-screen "configure" flow: every design is offered for this widget, whatever
 * size it was placed at (designs scale to fit). The one it shows now is listed first.
 */
@Composable
fun PickScreen(nav: Nav, s: Screen.Pick) {
    var chip by rememberSaveable { mutableStateOf("all") }
    val current = Prefs.widgetConfig(s.widgetId)?.styleId
    val all = Flags.visible()
    // every design fits any spot (the widget can be resized freely); the size they picked comes first
    val cats = Cat.values().filter { c -> all.any { it.cat == c } }
    val list = (if (chip == "all") all else all.filter { it.cat.name == chip })
        .sortedWith(compareBy<WidgetStyle>({ it.id != current }, { it.shape != s.shape }))
    Column(Modifier.fillMaxSize()) {
        TopBar(tr("Choose any widget", "اختار أي ويدجت"), null)
        Text(
            tr("Every design fits this spot — pick one, customise it, then Save.", "كل التصميمات تنفع للمكان ده — اختار واحدة، عدّلها، واضغط حفظ."),
            color = Z.sub, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 20.dp),
        )
        SlidingTabs(listOf("all") + cats.map { it.name }, chip, { if (it == "all") tr("All", "الكل") else collectionTitle(it) }, Modifier.padding(vertical = 6.dp)) { chip = it }
        StyleGrid(list, ads = false) { st ->
            nav.go(Screen.Editor(st.id, s.widgetId, configure = true))
        }
    }
}






/** Home: one of the two matching feature cards (sets, community). Art on top, title and a line below. */
@Composable
fun FeatureCard(title: String, sub: String, tint: Color, modifier: Modifier, onClick: () -> Unit, art: @Composable () -> Unit) {
    Column(modifier.height(224.dp).pressScale(0.975f).lit(Rad.l).clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(Rad.l)).drawBehind {
            drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = 0.20f), Color.Transparent), radius = size.width * 0.6f), size.width * 0.6f)
        }) { art() }
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 16.dp)) {
            Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Z.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(sub, fontSize = 13.sp, color = Z.sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** "Start here": three easy widgets for a first-time user, added one after another with one button. */
@Composable
private fun StarterCard(list: List<WidgetStyle>, gut: androidx.compose.ui.unit.Dp, nav: Nav, onClose: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Column(Modifier.fillMaxWidth().padding(horizontal = gut, vertical = Sp.s).lit(Rad.xl, Z.surface, 0.26f).padding(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("Start here", "ابدأ من هنا"), fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = Z.text)
                Text(tr("A clock, prayer times and the date — the three most people start with", "ساعة ومواقيت الصلاة والتاريخ — التلاتة اللي أغلب الناس بتبدأ بيهم"), fontSize = 13.sp, color = Z.sub)
            }
            IconButton(onClick = { Prefs.setString("starter_done", "1"); onClose() }) { Icon(Icons.Rounded.Close, tr("Hide", "إخفاء"), tint = Z.sub) }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            list.forEach { st ->
                Box(Modifier.weight(1f).height(92.dp).clip(RoundedCornerShape(Rad.m)).background(Backdrops.brush(1))
                    .clickable { nav.go(Screen.Editor(st.id)) }.semantics { contentDescription = st.name(Prefs.isArabicUi) }.padding(6.dp),
                    contentAlignment = Alignment.Center) { WidgetPreview(st.defaultConfig(), Modifier.fillMaxWidth(), density = 1.6f) }
            }
        }
        Spacer(Modifier.height(12.dp))
        PrimaryButton(tr("Add all ${list.size}", "ضيفهم مرة واحدة"), Modifier.fillMaxWidth(), icon = Icons.Rounded.AddCircle) {
            // Android asks once per widget, so they go one after another (the next one is offered after each)
            com.smrh.zujaj.widget.WidgetEvents.queue.clear()
            com.smrh.zujaj.widget.WidgetEvents.queue.addAll(list.drop(1).map { it.id })
            pin(ctx, list.first().defaultConfig(), list.first().shape)
        }
    }
}

/** "A new widget is here": once per announcement from the control panel, with a button straight to it. */
@Composable
private fun PromoHost(nav: Nav) {
    if (com.smrh.zujaj.security.Guard.isTest) return
    val flags by Flags.flags.collectAsState()
    val list = flags.promo.mapNotNull { id -> Flags.visible().firstOrNull { it.id == id } }
    var seen by remember { mutableStateOf(Prefs.getString("promo_seen")) }
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(flags.promoId) { delay(3500); while (!Onboarding.done() || announcing) delay(500); ready = true }
    if (!ready || announcing || list.isEmpty() || flags.promoId == 0L || seen == flags.promoId.toString()) return
    fun close() { Prefs.setString("promo_seen", flags.promoId.toString()); seen = flags.promoId.toString() }
    ZDialog(Icons.Rounded.AutoAwesome, flags.promoTitle.ifBlank { tr("New widget just landed", "ويدجت جديدة نزلت دلوقتي") },
        list.joinToString("  ·  ") { it.name(Prefs.isArabicUi) }, onDismiss = { close() }) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            list.take(2).forEach { st ->
                Box(Modifier.weight(1f).height(110.dp).clip(RoundedCornerShape(Rad.m)).background(Backdrops.brush(1)).padding(8.dp), contentAlignment = Alignment.Center) {
                    WidgetPreview(st.defaultConfig(), Modifier.fillMaxWidth(), density = 1.8f)
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        PrimaryButton(tr("Discover now", "اكتشف الآن"), Modifier.fillMaxWidth()) {
            close()
            if (list.size == 1) nav.go(Screen.Editor(list.first().id)) else nav.go(Screen.Category("promo"))
        }
        TextButton(onClick = { close() }) { Text(tr("Later", "بعدين"), color = Z.sub) }
    }
}


/** Home-page notice: Pro and the wallpapers subscription are now one subscription. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun MergedBanner(gut: androidx.compose.ui.unit.Dp, onClose: () -> Unit, onSubscribe: () -> Unit) {
    var gone by remember { mutableStateOf(false) }
    androidx.compose.animation.AnimatedVisibility(!gone, exit = androidx.compose.animation.shrinkVertically() + androidx.compose.animation.fadeOut()) {
        Box(Modifier.fillMaxWidth().padding(horizontal = gut, vertical = 6.dp).lit(Rad.l, Z.surface, 0.26f)) {
            Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(Z.pro.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.WorkspacePremium, null, tint = Z.pro, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr("One subscription for everything", "اشتراك واحد لكل حاجة"), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                        Text(tr("Pro now includes the wallpapers too", "برو بقى فيه الخلفيات كمان"), color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                    }
                    Box(Modifier.size(48.dp).clip(CircleShape).clickable { gone = true; onClose() }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, tr("Close", "اقفل"), tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(tr("All Pro widgets", "كل ويدجت برو"), tr("Wallpapers", "الخلفيات"), tr("No ads", "من غير إعلانات")).forEach {
                        Text("✓ $it", color = Color(0xFFE7C77A), fontSize = 12.sp, maxLines = 1, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.07f)).padding(horizontal = 9.dp, vertical = 4.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                PrimaryButton(tr("Subscribe now", "اشترك الآن"), Modifier.fillMaxWidth(), onClick = onSubscribe)
            }
        }
    }
}


/** "Come back 7 days in a row" — days so far, or the gift's time left. One slim line of the page, not a banner. */
@Composable
private fun StreakCard(gut: androidx.compose.ui.unit.Dp) {
    val gift = com.smrh.zujaj.data.StreakGift
    val on = gift.active(); val n = gift.streak()
    val accent = LocalAccent.current
    Column(Modifier.padding(horizontal = gut, vertical = Sp.s).fillMaxWidth().lit(Rad.l).padding(horizontal = 18.dp, vertical = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.LocalFireDepartment, null, tint = accent, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(10.dp))
            if (on) Text(tr("Pro is open for you", "البرو مفتوح ليك"), fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Z.text, modifier = Modifier.weight(1f))
            else Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Day ", "يوم "), fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Z.text)
                RollingNumber("$n", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(tr(" of ${gift.GOAL}", " من ${gift.GOAL}"), fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = Z.text)
            }
            if (!on) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(gift.GOAL) { i -> Box(Modifier.width(if (i == n - 1) 18.dp else 8.dp).height(8.dp).clip(CircleShape).background(if (i < n) accent else Z.tint(0.12f))) }
            }
        }
        Spacer(Modifier.height(4.dp))
        val h = ((gift.until() - System.currentTimeMillis()) / 3600_000L).coerceAtLeast(0)
        Text(if (on) tr("Every Pro widget, $h more hours", "كل ويدجت البرو، فاضل ${h} ساعة") else tr("Open Zujaj 7 days in a row and every Pro widget is free for 24 hours", "افتح زجاج ٧ أيام ورا بعض، وكل ويدجت البرو تبقى ببلاش ٢٤ ساعة"),
            fontSize = 13.sp, lineHeight = 20.sp, color = Z.sub)
    }
}

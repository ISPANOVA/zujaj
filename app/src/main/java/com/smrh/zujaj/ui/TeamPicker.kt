package com.smrh.zujaj.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smrh.zujaj.data.MatchRepo
import com.smrh.zujaj.data.Prefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A badge (club or league) loaded from the phone, downloading it the first time. */
@Composable
private fun Badge(url: String, size: androidx.compose.ui.unit.Dp) {
    val ctx = LocalContext.current
    val img by produceState<ImageBitmap?>(null, url) {
        value = withContext(Dispatchers.IO) { MatchRepo.logo(ctx, url, fetch = true)?.asImageBitmap() }
    }
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        img?.let { Image(it, null, Modifier.fillMaxSize()) } ?: Box(Modifier.size(size * 0.7f).clip(RoundedCornerShape(50)).background(Z.tint(0.08f)))
    }
}

/** The row of leagues and cups: small badges, one line. */
@Composable
private fun LeagueRow(selected: MatchRepo.League, onPick: (MatchRepo.League) -> Unit, only: (MatchRepo.League) -> Boolean = { true }) {
    val ctx = LocalContext.current
    val accent = LocalAccent.current
    val ar = Prefs.isArabicUi
    var logoVer by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        // league badges, all at once (not one after another)
        withContext(Dispatchers.IO) {
            kotlinx.coroutines.coroutineScope { MatchRepo.leagues.filter { MatchRepo.leagueLogo(it).isBlank() }.forEach { l -> launch { runCatching { MatchRepo.logo(ctx, MatchRepo.leagueLogo(l), fetch = true) } } } }
        }
        logoVer++
    }
    val list = MatchRepo.leagues.filter(only)
    LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        items(list.size) { i ->
            val l = list[i]; val on = l == selected
            val logo = remember(logoVer, l) { MatchRepo.leagueLogo(l) }
            Row(Modifier.height(44.dp).clip(RoundedCornerShape(50)).background(if (on) accent.copy(alpha = 0.18f) else Z.tint(0.05f))
                .border(1.dp, if (on) accent else Color.Transparent, RoundedCornerShape(50)).selectable(on) { onPick(l) }.padding(start = 8.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (logo.isNotBlank()) Badge(logo, 24.dp) else Box(Modifier.size(24.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (ar) l.ar else l.en, fontSize = 13.sp, color = if (on) Z.text else Z.sub, maxLines = 1, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

/** One line of club badges for a league (swipe sideways); the picked one is ringed. */
@Composable
private fun ClubRow(lg: MatchRepo.League, current: MatchRepo.Team?, onPick: (MatchRepo.Team) -> Unit) {
    val accent = LocalAccent.current
    val ar = Prefs.isArabicUi
    val list by produceState<List<MatchRepo.Team>?>(MatchRepo.teams.filter { it.league == lg.slug }.ifEmpty { null }, lg) {
        value = withContext(Dispatchers.IO) { MatchRepo.teamsOf(lg) }
    }
    val ts = list
    when {
        ts == null -> Text(tr("Loading the clubs…", "بنحمّل الفرق…"), color = Z.sub, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
        ts.isEmpty() -> Text(tr("Couldn't load the clubs — check your connection", "معرفناش نحمّل الفرق — اتأكد من النت"), color = Z.sub, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
        else -> {
            val state = androidx.compose.foundation.lazy.rememberLazyListState()
            LaunchedEffect(ts, current?.id) { val i = ts.indexOfFirst { it.id == current?.id }; if (i > 2) state.scrollToItem(i - 2) }
            LazyRow(state = state, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                items(ts.size) { i ->
                    val t = ts[i]; val on = current != null && t.src == current.src && t.id == current.id
                    Column(Modifier.width(76.dp).clip(RoundedCornerShape(12.dp)).background(if (on) accent.copy(alpha = 0.18f) else Color.Transparent)
                        .border(if (on) 1.5.dp else 0.dp, if (on) accent else Color.Transparent, RoundedCornerShape(12.dp))
                        .selectable(on) { onPick(t) }.padding(vertical = 6.dp, horizontal = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Badge(t.badge, 32.dp)
                        Spacer(Modifier.height(4.dp))
                        Text(t.name(ar), fontSize = 12.sp, lineHeight = 15.sp, color = if (on) Z.text else Z.sub, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/**
 * Pick ONE club: a line of leagues, then a line of club badges. Small, so the preview stays in view.
 */
@Composable
fun TeamPicker(current: MatchRepo.Team, onPick: (MatchRepo.Team) -> Unit) {
    var lg by remember { mutableStateOf(MatchRepo.leagues.firstOrNull { it.slug == current.league } ?: MatchRepo.leagues[0]) }
    Spacer(Modifier.height(8.dp))
    LeagueRow(lg, { lg = it })
    ClubRow(lg, current, onPick)
}

/**
 * League widgets (table, scorers, round) follow a league, not a club. For cups in groups the user can
 * also pick a club, to see its group; its row is highlighted.
 */
@Composable
fun LeaguePicker(league: String, highlight: MatchRepo.Team?, onLeague: (String) -> Unit, onClub: (MatchRepo.Team) -> Unit) {
    val lg = MatchRepo.leagues.firstOrNull { it.slug == league } ?: MatchRepo.leagues[2]
    Spacer(Modifier.height(8.dp))
    LeagueRow(lg, { onLeague(it.slug) }, only = { it.src == "espn" })
    if (lg.slug in MatchRepo.cups) {
        Text(tr("Your club in ${lg.en} — to show its group", "فريقك في ${lg.ar} — عشان تظهر مجموعته"), color = Z.sub, fontSize = 12.sp,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp))
        ClubRow(lg, highlight?.takeIf { it.league == lg.slug }, onClub)
    }
}

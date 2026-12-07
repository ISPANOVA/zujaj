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

/**
 * Pick ONE club: first the league or cup (with its badge), then the club from a grid of badges.
 * The widget follows that one club; the table, scorers and round come from the same league.
 */
@Composable
fun TeamPicker(current: MatchRepo.Team, onPick: (MatchRepo.Team) -> Unit) {
    val accent = LocalAccent.current
    val ar = Prefs.isArabicUi
    var lg by remember { mutableStateOf(MatchRepo.leagues.firstOrNull { it.slug == current.league } ?: MatchRepo.leagues[0]) }
    // league badges: known after a league's clubs were loaded once; load them all quietly
    var logoVer by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { MatchRepo.leagues.forEach { l -> if (MatchRepo.leagueLogo(l).isBlank()) runCatching { MatchRepo.teamsOf(l) } } }
        logoVer++
    }
    // the chosen club, big
    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Z.tint(0.05f)).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Badge(current.badge, 40.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(current.name(ar), fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Z.text)
            val l = MatchRepo.leagues.firstOrNull { it.slug == current.league }
            if (l != null) Text(if (ar) l.ar else l.en, fontSize = 12.sp, color = Z.sub)
        }
        Text(tr("Your team", "فريقك"), fontSize = 12.sp, color = accent, fontWeight = FontWeight.SemiBold)
    }
    // leagues
    LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(MatchRepo.leagues.size) { i ->
            val l = MatchRepo.leagues[i]; val on = l == lg
            val logo = remember(logoVer, l) { MatchRepo.leagueLogo(l) }
            Column(Modifier.width(84.dp).clip(RoundedCornerShape(16.dp)).background(if (on) accent.copy(alpha = 0.16f) else Z.tint(0.04f))
                .border(if (on) 1.5.dp else 1.dp, if (on) accent else Z.line, RoundedCornerShape(16.dp)).clickable { lg = l }.padding(vertical = 10.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                if (logo.isNotBlank()) Badge(logo, 34.dp) else Box(Modifier.size(34.dp))
                Spacer(Modifier.height(6.dp))
                Text(if (ar) l.ar else l.en, fontSize = 11.sp, lineHeight = 13.sp, color = if (on) Z.text else Z.sub, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
    // clubs
    val list by produceState<List<MatchRepo.Team>?>(null, lg) { value = null; value = withContext(Dispatchers.IO) { MatchRepo.teamsOf(lg) } }
    val ts = list
    when {
        ts == null -> Text(tr("Loading the clubs…", "بنحمّل الفرق…"), color = Z.sub, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
        ts.isEmpty() -> Text(tr("Couldn't load the clubs — check your connection", "معرفناش نحمّل الفرق — اتأكد من النت"), color = Z.sub, fontSize = 13.sp, modifier = Modifier.padding(16.dp))
        else -> {
            // a 4-column grid of badges
            Column(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ts.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { t ->
                            val on = t.src == current.src && t.id == current.id
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(if (on) accent.copy(alpha = 0.16f) else Z.tint(0.03f))
                                .border(if (on) 1.5.dp else 0.dp, if (on) accent else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(14.dp))
                                .clickable { onPick(t) }.padding(vertical = 10.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Badge(t.badge, 36.dp)
                                Spacer(Modifier.height(6.dp))
                                Text(t.name(ar), fontSize = 11.sp, lineHeight = 13.sp, color = if (on) Z.text else Z.sub, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

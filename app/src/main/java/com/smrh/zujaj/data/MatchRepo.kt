package com.smrh.zujaj.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Football: the next match and the latest results of the user's team (ESPN's public scoreboard data).
 * Cached per team; refreshed in the background (more often while a match is on).
 */
object MatchRepo {
    data class Team(val id: Int, val league: String, val en: String, val ar: String, val color: Int)
    data class Side(val name: String, val logo: String, val score: String, val home: Boolean)
    data class Match(val time: Long, val state: String, val clock: String, val comp: String, val home: Side, val away: Side) {
        val live get() = state == "in"
        val done get() = state == "post"
    }
    data class Data(val team: Team, val next: Match?, val last: List<Match>, val updated: Long) {
        /** the match on now, else the next one, else the last result */
        val focus: Match? get() = (last.firstOrNull { it.live } ?: next ?: last.firstOrNull())
    }

    private fun c(v: Long) = v.toInt()
    val teams = listOf(
        Team(10207, "all", "Al Ahly", "الأهلي", c(0xFFD7141A)),
        Team(8392, "all", "Zamalek", "الزمالك", c(0xFFF2F2F2)),
        Team(20220, "all", "Pyramids", "بيراميدز", c(0xFF1E5AA8)),
        Team(364, "eng.1", "Liverpool", "ليفربول", c(0xFFD11317)),
        Team(382, "eng.1", "Man City", "مانشستر سيتي", c(0xFF6CABDD)),
        Team(359, "eng.1", "Arsenal", "آرسنال", c(0xFFEF0107)),
        Team(360, "eng.1", "Man United", "مانشستر يونايتد", c(0xFFDA291C)),
        Team(363, "eng.1", "Chelsea", "تشيلسي", c(0xFF034694)),
        Team(367, "eng.1", "Tottenham", "توتنهام", c(0xFFEDEDED)),
        Team(86, "esp.1", "Real Madrid", "ريال مدريد", c(0xFFFEBE10)),
        Team(83, "esp.1", "Barcelona", "برشلونة", c(0xFFA50044)),
        Team(1068, "esp.1", "Atlético", "أتلتيكو مدريد", c(0xFFCB3524)),
        Team(132, "ger.1", "Bayern", "بايرن ميونخ", c(0xFFDC052D)),
        Team(124, "ger.1", "Dortmund", "دورتموند", c(0xFFFDE100)),
        Team(160, "fra.1", "PSG", "باريس سان جيرمان", c(0xFF004170)),
        Team(111, "ita.1", "Juventus", "يوفنتوس", c(0xFFEDEDED)),
        Team(110, "ita.1", "Inter", "إنتر ميلان", c(0xFF0068A8)),
        Team(103, "ita.1", "Milan", "ميلان", c(0xFFFB090B)),
        Team(929, "ksa.1", "Al Hilal", "الهلال", c(0xFF1E4FA3)),
        Team(817, "ksa.1", "Al Nassr", "النصر", c(0xFFFCD116)),
    )
    fun team(i: Int) = teams[i.coerceIn(0, teams.size - 1)]

    /** Arabic names for clubs often met (the rest keep ESPN's English name). */
    private val arNames = teams.associate { it.en to it.ar } + mapOf(
        "Manchester City" to "مانشستر سيتي", "Manchester United" to "مانشستر يونايتد", "Tottenham Hotspur" to "توتنهام",
        "Paris Saint-Germain" to "باريس سان جيرمان", "Internazionale" to "إنتر ميلان", "AC Milan" to "ميلان",
        "Bayern Munich" to "بايرن ميونخ", "Borussia Dortmund" to "دورتموند", "Atlético Madrid" to "أتلتيكو مدريد",
        "Newcastle United" to "نيوكاسل", "Aston Villa" to "أستون فيلا", "Everton" to "إيفرتون", "Napoli" to "نابولي",
        "AS Roma" to "روما", "Sevilla" to "إشبيلية", "Valencia" to "فالنسيا", "Al Ittihad" to "الاتحاد", "Al Ahli" to "الأهلي السعودي",
        "Pyramids FC" to "بيراميدز", "Egypt" to "مصر",
    )
    fun name(s: String, ar: Boolean) = if (ar) arNames[s] ?: s else s

    private fun key(t: Team) = "match_${t.id}"

    fun cached(t: Team): Data? = runCatching { parseCache(t, JSONObject(Prefs.getString(key(t)))) }.getOrNull()

    /** Sample shown in previews / before the first fetch. */
    fun sample(t: Team): Data {
        val now = System.currentTimeMillis()
        val opp = when (t.id) { 10207 -> "Zamalek"; 86 -> "Barcelona"; else -> "Real Madrid" }
        val me = Side(t.en, "", "", true)
        return Data(t, Match(now + 26 * 3600_000L, "pre", "", "", me, Side(opp, "", "", false)),
            listOf(Match(now - 4 * 86400_000L, "post", "FT", "", me.copy(score = "2"), Side(opp, "", "1", false))), now)
    }

    fun data(t: Team): Data = cached(t) ?: sample(t)

    /** Needs a refresh: older than 30 min, or 2 min while a match is on / about to start. */
    fun stale(t: Team): Boolean {
        val d = cached(t) ?: return true
        val now = System.currentTimeMillis()
        val hot = d.last.any { it.live } || (d.next?.time?.let { it - now in -3 * 3600_000L..15 * 60_000L } == true)
        return now - d.updated > if (hot) 2 * 60_000L else 30 * 60_000L
    }

    private fun get(u: String): JSONObject? = runCatching {
        val c = URL(u).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000; c.readTimeout = 10_000
        c.setRequestProperty("User-Agent", "Zujaj/1.0 (Android widgets)")
        try { if (c.responseCode != 200) null else JSONObject(c.inputStream.bufferedReader().readText()) } finally { c.disconnect() }
    }.getOrNull()

    private fun parseEvent(e: JSONObject): Match? = runCatching {
        val comp = e.getJSONArray("competitions").getJSONObject(0)
        val st = comp.optJSONObject("status") ?: e.optJSONObject("status")
        val type = st?.optJSONObject("type")
        val sides = comp.getJSONArray("competitors")
        fun side(i: Int): Side {
            val o = sides.getJSONObject(i); val tm = o.getJSONObject("team")
            val logo = tm.optJSONArray("logos")?.optJSONObject(0)?.optString("href") ?: tm.optString("logo")
            val sc = when (val s = o.opt("score")) { is JSONObject -> s.optString("displayValue"); is String -> s; is Number -> s.toString(); else -> "" }
            return Side(tm.optString("displayName"), logo.orEmpty(), sc, o.optString("homeAway") == "home")
        }
        val a = side(0); val b = side(1)
        val (h, w) = if (a.home) a to b else b to a
        Match(java.time.Instant.parse(e.getString("date").let { if (it.length == 17) it.dropLast(1) + ":00Z" else it }).toEpochMilli(),
            type?.optString("state") ?: "pre", st?.optString("displayClock").orEmpty(),
            e.optJSONObject("league")?.optString("abbreviation") ?: comp.optJSONObject("type")?.optString("abbreviation").orEmpty(), h, w)
    }.getOrNull()

    /** Fetches and caches; returns true when something new was stored. */
    fun refresh(ctx: Context, t: Team): Boolean {
        val base = "https://site.api.espn.com/apis/site/v2/sports/soccer/${t.league}/teams/${t.id}/schedule"
        val past = get(base)?.optJSONArray("events") ?: JSONArray()
        val fut = get("$base?fixture=true")?.optJSONArray("events") ?: JSONArray()
        val all = (0 until past.length()).mapNotNull { parseEvent(past.getJSONObject(it)) } + (0 until fut.length()).mapNotNull { parseEvent(fut.getJSONObject(it)) }
        if (all.isEmpty()) return false
        val now = System.currentTimeMillis()
        val done = all.filter { it.done || it.live }.distinctBy { it.time }.sortedByDescending { it.time }.take(5)
        val next = all.filter { it.state == "pre" && it.time > now - 3 * 3600_000L }.minByOrNull { it.time }
        val d = Data(t, next, done, now)
        Prefs.setString(key(t), toJson(d).toString())
        // team logos, kept as files so widgets can draw them offline
        (done + listOfNotNull(next)).flatMap { listOf(it.home.logo, it.away.logo) }.filter { it.isNotBlank() }.distinct().forEach { logo(ctx, it, fetch = true) }
        return true
    }

    private fun logoFile(ctx: Context, url: String) = File(File(ctx.filesDir, "logos").apply { mkdirs() }, url.hashCode().toUInt().toString() + ".png")

    fun logo(ctx: Context, url: String, fetch: Boolean = false): Bitmap? {
        if (url.isBlank()) return null
        val f = logoFile(ctx, url)
        if (!f.exists() && fetch) runCatching {
            val c = URL("https://a.espncdn.com/combiner/i?img=" + java.net.URLEncoder.encode(URL(url).path, "UTF-8") + "&w=96&h=96").openConnection() as HttpURLConnection
            c.connectTimeout = 10_000; c.readTimeout = 10_000
            val bytes = try { if (c.responseCode == 200) c.inputStream.readBytes() else null } finally { c.disconnect() }
                ?: (URL(url).openConnection() as HttpURLConnection).let { cc -> try { cc.inputStream.readBytes() } finally { cc.disconnect() } }
            f.writeBytes(bytes)
        }
        return if (f.exists()) runCatching { BitmapFactory.decodeFile(f.path) }.getOrNull() else null
    }

    private fun sideJson(s: Side) = JSONObject().put("n", s.name).put("l", s.logo).put("s", s.score).put("h", s.home)
    private fun matchJson(m: Match) = JSONObject().put("t", m.time).put("st", m.state).put("c", m.clock).put("cp", m.comp).put("h", sideJson(m.home)).put("a", sideJson(m.away))
    private fun toJson(d: Data) = JSONObject().put("u", d.updated).put("n", d.next?.let { matchJson(it) }).put("l", JSONArray(d.last.map { matchJson(it) }))
    private fun side(o: JSONObject) = Side(o.optString("n"), o.optString("l"), o.optString("s"), o.optBoolean("h"))
    private fun match(o: JSONObject) = Match(o.getLong("t"), o.optString("st"), o.optString("c"), o.optString("cp"), side(o.getJSONObject("h")), side(o.getJSONObject("a")))
    private fun parseCache(t: Team, o: JSONObject): Data {
        val l = o.optJSONArray("l") ?: JSONArray()
        return Data(t, o.optJSONObject("n")?.let { match(it) }, (0 until l.length()).map { match(l.getJSONObject(it)) }, o.optLong("u"))
    }

    /** Refreshes every team that a placed widget follows; true if any widget should redraw. */
    fun refreshPlaced(ctx: Context, force: Boolean = false): Boolean {
        val ids = com.smrh.zujaj.widget.WidgetUpdater.allIds(ctx)
        val followed = ids.mapNotNull { Prefs.widgetConfig(it) }.filter { it.styleId.startsWith("match_") }.map { team(it.variant) }.distinct()
        var any = false
        for (t in followed) if (force || stale(t)) any = refresh(ctx, t) || any
        return any
    }

    /** Called when a match widget draws: fetch in the background when the data is old, then redraw. */
    @Volatile private var inFlight = false
    fun kick(ctx: Context) {
        if (inFlight) return
        inFlight = true
        Thread {
            try { if (refreshPlaced(ctx)) com.smrh.zujaj.widget.WidgetUpdater.updateWhere(ctx) { it.id.startsWith("match_") } }
            finally { inFlight = false }
        }.start()
    }
}

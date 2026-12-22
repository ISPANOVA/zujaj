package com.smrh.zujaj.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * League-wide football data for the sport widgets: the table, top scorers, this round's fixtures and the
 * goals & cards of a match. ESPN leagues only (the Egyptian league's free source has none of these).
 */
object LeagueRepo {
    data class Row(val rank: Int, val team: String, val short: String, val logo: String, val played: Int, val gd: String, val pts: Int, val group: String = "")
    data class Scorer(val name: String, val team: String, val goals: Int, val assists: Int, val photo: String)
    data class Event(val minute: String, val kind: String, val player: String, val team: String, val photo: String)

    private fun get(u: String): JSONObject? = runCatching {
        val c = URL(u).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000; c.readTimeout = 12_000
        c.setRequestProperty("User-Agent", "Zujaj/1.0 (Android widgets)")
        try { if (c.responseCode != 200) null else JSONObject(c.inputStream.bufferedReader().readText()) } finally { c.disconnect() }
    }.getOrNull()

    private fun cache(key: String, ttl: Long, fetch: () -> String?): String? {
        val t = Prefs.getString(key + "_t").toLongOrNull() ?: 0L
        val v = Prefs.getString(key)
        if (v.isNotBlank() && System.currentTimeMillis() - t < ttl) return v
        val n = runCatching { fetch() }.getOrNull()
        if (!n.isNullOrBlank()) { Prefs.setString(key, n); Prefs.setString(key + "_t", System.currentTimeMillis().toString()); return n }
        return v.ifBlank { null }
    }
    private fun cachedOnly(key: String) = Prefs.getString(key).ifBlank { null }

    fun espn(league: String) = MatchRepo.leagues.any { it.slug == league && it.src == "espn" }
    private fun headshot(id: String) = if (id.isBlank()) "" else "https://a.espncdn.com/i/headshots/soccer/players/full/$id.png"

    // ------------------------------------------------------------------------------------------ table
    fun standings(league: String, fetch: Boolean): List<Row> {
        val key = "std_$league"
        val s = if (fetch && espn(league)) cache(key, 40 * 60_000L) {
            val j = get("https://site.api.espn.com/apis/v2/sports/soccer/$league/standings") ?: return@cache null
            // cups (Champions League phase) may nest groups; take every entry, ordered by rank
            val out = JSONArray()
            fun walk(o: JSONObject, gp: String) {
                o.optJSONObject("standings")?.optJSONArray("entries")?.let { en ->
                    for (i in 0 until en.length()) {
                        val e = en.getJSONObject(i); val t = e.getJSONObject("team")
                        val st = e.getJSONArray("stats"); val m = HashMap<String, String>()
                        for (k in 0 until st.length()) { val x = st.getJSONObject(k); m[x.optString("name")] = x.optString("displayValue") }
                        out.put(JSONObject().put("r", m["rank"]?.toIntOrNull() ?: (i + 1)).put("n", t.optString("displayName")).put("a", t.optString("abbreviation"))
                            .put("l", t.optJSONArray("logos")?.optJSONObject(0)?.optString("href").orEmpty())
                            .put("p", m["gamesPlayed"]?.toIntOrNull() ?: 0).put("g", m["pointDifferential"] ?: "0").put("s", m["points"]?.toIntOrNull() ?: 0).put("gp", gp))
                    }
                }
                o.optJSONArray("children")?.let { ch -> for (i in 0 until ch.length()) ch.getJSONObject(i).let { c -> walk(c, if (ch.length() > 1) c.optString("name", c.optString("abbreviation")) else "") } }
            }
            walk(j, ""); out.toString()
        } else cachedOnly(key)
        return runCatching { val a = JSONArray(s ?: return emptyList()); (0 until a.length()).map { a.getJSONObject(it) }.map { Row(it.getInt("r"), it.optString("n"), it.optString("a"), it.optString("l"), it.optInt("p"), it.optString("g"), it.optInt("s"), it.optString("gp")) }.sortedWith(compareBy({ it.group }, { it.rank })) }.getOrDefault(emptyList())
    }

    // ------------------------------------------------------------------------------------------ scorers
    fun scorers(league: String, fetch: Boolean): List<Scorer> {
        val key = "sco2_$league"
        val s = if (fetch && espn(league)) cache(key, 2 * 3600_000L) {
            val j = get("https://site.api.espn.com/apis/site/v2/sports/soccer/$league/statistics") ?: return@cache null
            val goals = j.optJSONArray("stats")?.let { st -> (0 until st.length()).map { st.getJSONObject(it) }.firstOrNull { it.optString("name") == "goalsLeaders" } } ?: return@cache null
            val ls = goals.getJSONArray("leaders"); val out = JSONArray()
            for (i in 0 until minOf(10, ls.length())) {
                val l = ls.getJSONObject(i); val a = l.getJSONObject("athlete")
                val assists = Regex("A: (\\d+)").find(l.optString("shortDisplayValue"))?.groupValues?.get(1)?.toIntOrNull() ?: 0
                out.put(JSONObject().put("n", a.optString("shortName", a.optString("displayName"))).put("fn", a.optString("displayName")).put("t", a.optJSONObject("team")?.optString("abbreviation") ?: l.optJSONObject("team")?.optString("abbreviation").orEmpty())
                    .put("g", l.optInt("value")).put("a", assists).put("p", headshot(a.optString("id"))))
            }
            out.toString()
        } else cachedOnly(key)
        return runCatching { val a = JSONArray(s ?: return emptyList()); (0 until a.length()).map { a.getJSONObject(it) }.map { Prefs.setString("fn_" + it.optString("p"), it.optString("fn")); Scorer(it.optString("n"), it.optString("t"), it.optInt("g"), it.optInt("a"), it.optString("p")) } }.getOrDefault(emptyList())
    }

    // ------------------------------------------------------------------------------------------ this round
    fun round(league: String, fetch: Boolean): List<MatchRepo.Match> {
        val key = "rnd_$league"
        val s = if (fetch && espn(league)) cache(key, 20 * 60_000L) {
            // the round around today: a couple of days back (results) and the coming week (fixtures), day by day
            val out = JSONArray(); val seen = HashSet<String>()
            val fmt = java.time.format.DateTimeFormatter.BASIC_ISO_DATE
            var ahead = 0
            for (k in -1..10) {
                val d = java.time.LocalDate.now().plusDays(k.toLong())
                val ev = get("https://site.api.espn.com/apis/site/v2/sports/soccer/$league/scoreboard?dates=${d.format(fmt)}")?.optJSONArray("events") ?: continue
                for (i in 0 until ev.length()) { val e = ev.getJSONObject(i); if (seen.add(e.optString("id"))) { out.put(e); if (k >= 0) ahead++ } }
                if (ahead >= 10) break
            }
            if (out.length() == 0) get("https://site.api.espn.com/apis/site/v2/sports/soccer/$league/scoreboard")?.optJSONArray("events")?.toString() else out.toString()
        } else cachedOnly(key)
        return runCatching { val a = JSONArray(s ?: return emptyList()); (0 until a.length()).mapNotNull { MatchRepo.parseEspnPublic(a.getJSONObject(it)) }.sortedBy { it.time }.let { all ->
            // live and coming matches first; finished ones only fill the space left (latest first)
            val now = System.currentTimeMillis()
            val ahead = all.filter { !it.done && (it.live || it.time > now - 3 * 3600_000L) }
            ahead + all.filter { it.done }.sortedByDescending { it.time }
        } }.getOrDefault(emptyList())
    }

    /** The stored round with the live scores of the matches being played now. */
    fun liveRound(league: String, boards: MatchRepo.Boards): List<MatchRepo.Match> {
        val key = "rnd_$league"
        runCatching {
            val a = JSONArray(Prefs.getString(key)); val out = JSONArray()
            for (i in 0 until a.length()) {
                val e = a.getJSONObject(i); val m = MatchRepo.parseEspnPublic(e)
                out.put(if (m != null && LiveScores.hot(m)) boards.event(league, m.id, m.time) ?: e else e)
            }
            Prefs.setString(key, out.toString())
        }
        return round(league, false)
    }

    /** After full time: tables and scorers are read again at the next refresh. */
    fun expireTables() = MatchRepo.leagues.forEach { l -> listOf("std_", "sco2_", "rnd_").forEach { Prefs.setString(it + l.slug + "_t", "0") } }

    // ------------------------------------------------------------------------------------------ goals & cards
    fun events(league: String, eventId: String, fetch: Boolean): List<Event> {
        if (eventId.isBlank()) return emptyList()
        val key = "ev_$eventId"
        val s = if (fetch && espn(league)) cache(key, 25_000L) {
            val j = get("https://site.api.espn.com/apis/site/v2/sports/soccer/$league/summary?event=$eventId") ?: return@cache null
            val ke = j.optJSONArray("keyEvents") ?: return@cache null
            val out = JSONArray()
            for (i in 0 until ke.length()) {
                val k = ke.getJSONObject(i); val type = k.optJSONObject("type")?.optString("text").orEmpty()
                val kind = when { type.contains("Goal", true) || k.optBoolean("scoringPlay") -> "goal"; type.contains("Red", true) -> "red"; type.contains("Yellow", true) -> "yellow"; else -> continue }
                val p = k.optJSONArray("participants")?.optJSONObject(0)?.optJSONObject("athlete")
                out.put(JSONObject().put("m", k.optJSONObject("clock")?.optString("displayValue").orEmpty()).put("k", kind)
                    .put("p", p?.optString("shortName", p.optString("displayName")).orEmpty()).put("t", k.optJSONObject("team")?.optString("abbreviation").orEmpty())
                    .put("ph", headshot(p?.optString("id").orEmpty())).put("fn", p?.optString("displayName").orEmpty()))
            }
            out.toString()
        } else cachedOnly(key)
        return runCatching { val a = JSONArray(s ?: return emptyList()); (0 until a.length()).map { a.getJSONObject(it) }.map { Event(it.optString("m"), it.optString("k"), it.optString("p"), it.optString("t"), it.optString("ph")) } }.getOrDefault(emptyList())
    }

    /** Downloads the badges and player photos the sport widgets will draw (kept on the phone). */
    fun prefetchImages(ctx: Context, league: String, eventId: String = "") {
        val urls = standings(league, false).map { it.logo } + round(league, false).flatMap { listOf(it.home.logo, it.away.logo) }
        val pool = java.util.concurrent.Executors.newFixedThreadPool(6)
        urls.filter { it.isNotBlank() }.distinct().forEach { u -> pool.execute { runCatching { MatchRepo.logo(ctx, u, fetch = true) } } }
        // player photos: ESPN's headshot, else the player's picture from TheSportsDB, saved under the same address
        val people = scorers(league, false).map { it.photo to Prefs.getString("fn_" + it.photo) } + eventsRaw(eventId)
        people.filter { it.first.isNotBlank() }.distinctBy { it.first }.forEach { (u, full) -> pool.execute { runCatching { playerPhoto(ctx, u, full) } } }
        pool.shutdown(); pool.awaitTermination(60, java.util.concurrent.TimeUnit.SECONDS)
    }
    private fun eventsRaw(eventId: String): List<Pair<String, String>> = runCatching {
        val a = JSONArray(Prefs.getString("ev_$eventId").ifBlank { return emptyList() })
        (0 until a.length()).map { a.getJSONObject(it) }.map { it.optString("ph") to it.optString("fn") }
    }.getOrDefault(emptyList())

    private val tsdbLock = Any()
    @Volatile private var tsdbAt = 0L
    fun playerPhoto(ctx: Context, url: String, full: String) {
        if (MatchRepo.logo(ctx, url, fetch = true) != null || full.isBlank()) return
        // look at most once a day per player (the free source is rate-limited)
        val last = Prefs.getString("phx_$url").toLongOrNull() ?: 0L
        if (System.currentTimeMillis() - last < 86400_000L) return
        // the free source allows ~30 calls a minute: one at a time, spaced out; a refused call is retried later
        val j = synchronized(tsdbLock) {
            val wait = tsdbAt + 2200 - System.currentTimeMillis(); if (wait > 0) Thread.sleep(wait)
            tsdbAt = System.currentTimeMillis()
            get("https://www.thesportsdb.com/api/v1/json/123/searchplayers.php?p=" + java.net.URLEncoder.encode(full, "UTF-8").replace("+", "%20"))
        } ?: return
        val arr = j.optJSONArray("player")
        val pl = (0 until (arr?.length() ?: 0)).map { arr!!.getJSONObject(it) }.firstOrNull { it.optString("strSport").equals("Soccer", true) }
        if (pl == null) { Prefs.setString("phx_$url", System.currentTimeMillis().toString()); return }
        val img = listOf("strCutout", "strThumb", "strRender").map { pl.optString(it) }.firstOrNull { it.isNotBlank() && it != "null" } ?: return
        MatchRepo.saveAs(ctx, url, "$img/small")
        Prefs.setString("phx_$url", System.currentTimeMillis().toString())
    }

    /** Background refresh for every sport widget on the screen; true if something changed. */
    fun refreshPlaced(ctx: Context): Boolean {
        val cfgs = com.smrh.zujaj.widget.WidgetUpdater.allIds(ctx).mapNotNull { Prefs.widgetConfig(it) }.filter { it.styleId.startsWith("sport_") }
        var any = false
        for (c in cfgs) {
            val t = MatchRepo.teamOf(c)
            val lg = MatchRepo.leagueOf(c)
            if (!espn(lg)) continue
            when {
                c.styleId.contains("table") || c.styleId.contains("myteam") || c.styleId.contains("card") -> any = standings(lg, true).isNotEmpty() || any
            }
            if (c.styleId.contains("scorers")) any = scorers(lg, true).isNotEmpty() || any
            if (c.styleId.contains("round")) any = round(lg, true).isNotEmpty() || any
            if (c.styleId.contains("events") || c.styleId.contains("card")) {
                val m = MatchRepo.cached(t)?.let { d -> d.last.firstOrNull { it.live } ?: d.last.firstOrNull() }
                if (m != null && m.id.isNotBlank()) any = events(MatchRepo.slugOf(m.comp, t.league), m.id, true).isNotEmpty() || any
            }
            val m0 = MatchRepo.cached(t)?.let { d -> d.last.firstOrNull { it.live } ?: d.last.firstOrNull() }
            prefetchImages(ctx, lg, m0?.id.orEmpty())
        }
        return any
    }

    @Volatile private var inFlight = false
    fun kick(ctx: Context) {
        if (inFlight) return
        inFlight = true
        Thread {
            try {
                MatchRepo.refreshPlaced(ctx)
                if (refreshPlaced(ctx)) com.smrh.zujaj.widget.WidgetUpdater.updateWhere(ctx) { it.id.startsWith("sport_") || it.id.startsWith("match_") }
            } finally { inFlight = false; com.smrh.zujaj.widget.Scheduler.liveTick(ctx) }
        }.start()
    }
}

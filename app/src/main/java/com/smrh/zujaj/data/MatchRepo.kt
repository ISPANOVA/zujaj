package com.smrh.zujaj.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.smrh.zujaj.model.WidgetConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Football: the next match and the latest results of the user's team.
 * Big leagues and cups come from ESPN's public data (live minute and score); the Egyptian league from
 * TheSportsDB (next match and last result). Cached per team, refreshed in the background.
 */
object MatchRepo {
    data class League(val key: String, val src: String, val slug: String, val en: String, val ar: String)
    data class Team(val src: String, val league: String, val id: String, val en: String, val ar: String, val color: Int, val logo: String = "") {
        fun encode() = listOf(src, league, id, en, color.toString(), logo).joinToString("|")
        fun name(ar: Boolean) = if (ar) this.ar.ifBlank { arNames[en] ?: en } else en
        /** the club badge: given, ESPN's standard address, or the one learnt from its fixtures */
        val badge: String get() = logo.ifBlank { if (src == "espn") "https://a.espncdn.com/i/teamlogos/soccer/500/$id.png" else Prefs.getString("badge_${src}_$id") }
    }
    data class Side(val name: String, val logo: String, val score: String, val home: Boolean)
    data class Match(val time: Long, val state: String, val clock: String, val comp: String, val home: Side, val away: Side, val id: String = "") {
        val live get() = state == "in"
        val done get() = state == "post"
    }
    data class Data(val team: Team, val next: Match?, val last: List<Match>, val updated: Long) {
        /** the match on now, the final score until 8 hours after kick-off, then the next one, else the last result */
        val focus: Match? get() = last.firstOrNull { it.live } ?: last.firstOrNull { it.done && LiveScores.now() - it.time < 8 * 3600_000L } ?: next ?: last.firstOrNull()
    }

    val leagues = listOf(
        League("egy", "tsdb", "4829", "Egyptian League", "الدوري المصري"),
        League("eng", "espn", "eng.1", "Premier League", "الدوري الإنجليزي"),
        League("esp", "espn", "esp.1", "LaLiga", "الدوري الإسباني"),
        League("ita", "espn", "ita.1", "Serie A", "الدوري الإيطالي"),
        League("ger", "espn", "ger.1", "Bundesliga", "الدوري الألماني"),
        League("fra", "espn", "fra.1", "Ligue 1", "الدوري الفرنسي"),
        League("ucl", "espn", "uefa.champions", "Champions League", "دوري أبطال أوروبا"),
        League("uel", "espn", "uefa.europa", "Europa League", "الدوري الأوروبي"),
        League("cafcl", "espn", "caf.champions", "CAF Champions League", "دوري أبطال أفريقيا"),
        League("cafcc", "espn", "caf.confed", "CAF Confederation Cup", "الكونفدرالية الأفريقية"),
        League("ksa", "espn", "ksa.1", "Saudi Pro League", "الدوري السعودي"),
        League("por", "espn", "por.1", "Liga Portugal", "الدوري البرتغالي"),
        League("ned", "espn", "ned.1", "Eredivisie", "الدوري الهولندي"),
        League("tur", "espn", "tur.1", "Süper Lig", "الدوري التركي"),
    )

    private fun c(v: Long) = v.toInt()
    /** Ready-made picks (the widgets' defaults), by index. */
    val teams = listOf(
        Team("tsdb", "4829", "138995", "Al Ahly", "الأهلي", c(0xFFD7141A)),
        Team("tsdb", "4829", "138997", "Zamalek", "الزمالك", c(0xFFF2F2F2)),
        Team("tsdb", "4829", "139838", "Pyramids", "بيراميدز", c(0xFF1E5AA8)),
        Team("espn", "eng.1", "364", "Liverpool", "ليفربول", c(0xFFD11317)),
        Team("espn", "eng.1", "382", "Manchester City", "مانشستر سيتي", c(0xFF6CABDD)),
        Team("espn", "eng.1", "359", "Arsenal", "آرسنال", c(0xFFEF0107)),
        Team("espn", "eng.1", "360", "Manchester United", "مانشستر يونايتد", c(0xFFDA291C)),
        Team("espn", "eng.1", "363", "Chelsea", "تشيلسي", c(0xFF034694)),
        Team("espn", "eng.1", "367", "Tottenham Hotspur", "توتنهام", c(0xFFEDEDED)),
        Team("espn", "esp.1", "86", "Real Madrid", "ريال مدريد", c(0xFFFEBE10)),
        Team("espn", "esp.1", "83", "Barcelona", "برشلونة", c(0xFFA50044)),
        Team("espn", "esp.1", "1068", "Atlético Madrid", "أتلتيكو مدريد", c(0xFFCB3524)),
        Team("espn", "ger.1", "132", "Bayern Munich", "بايرن ميونخ", c(0xFFDC052D)),
        Team("espn", "ger.1", "124", "Borussia Dortmund", "دورتموند", c(0xFFFDE100)),
        Team("espn", "fra.1", "160", "Paris Saint-Germain", "باريس سان جيرمان", c(0xFF004170)),
        Team("espn", "ita.1", "111", "Juventus", "يوفنتوس", c(0xFFEDEDED)),
        Team("espn", "ita.1", "110", "Internazionale", "إنتر ميلان", c(0xFF0068A8)),
        Team("espn", "ita.1", "103", "AC Milan", "ميلان", c(0xFFFB090B)),
        Team("espn", "ksa.1", "929", "Al Hilal", "الهلال", c(0xFF1E4FA3)),
        Team("espn", "ksa.1", "817", "Al Nassr", "النصر", c(0xFFFCD116)),
    )

    /** The team a widget follows: the one picked in the editor (kept in `text`), else a ready-made one. */
    fun teamOf(cfg: WidgetConfig): Team {
        val p = cfg.text.split("|")
        if (p.size >= 5 && (p[0] == "espn" || p[0] == "tsdb")) return Team(p[0], p[1], p[2], p[3], "", p[4].toIntOrNull() ?: 0xFF444444.toInt(), p.getOrNull(5).orEmpty())
        return teams[cfg.variant.coerceIn(0, teams.size - 1)]
    }
    fun team(i: Int) = teams[i.coerceIn(0, teams.size - 1)]

    /** Cups whose table is split in groups: there the user also picks a club, to see its group. */
    val leagueStyles = setOf("sport_table", "sport_table_w", "sport_scorers", "sport_scorers_w", "sport_round")
    val cups = setOf("uefa.champions", "uefa.europa", "caf.champions", "caf.confed")
    /** Widgets about a whole league (table, scorers, round): they follow a league, kept as "lg|slug[|team]". */
    fun leagueOf(cfg: WidgetConfig): String {
        val p = cfg.text.split("|")
        if (p.size >= 2 && p[0] == "lg") return p[1]
        return teamOf(cfg).league
    }
    /** The club highlighted in a league widget: the one picked for a cup, else the favourite when it plays there. */
    fun highlightOf(cfg: WidgetConfig): Team? {
        val lg = leagueOf(cfg)
        val p = cfg.text.split("|")
        if (p.size >= 2 && p[0] == "lg") {
            if (p.size >= 7) return Team(p[2], lg, p[3], p[4], "", p[5].toIntOrNull() ?: 0, p[6])
            return teams.firstOrNull { it.league == lg && it.en == favourite.en } ?: teams.firstOrNull { it.league == lg && it == teamOf(cfg) }
        }
        return teamOf(cfg)
    }
    fun encodeLeague(slug: String, t: Team? = null) = if (t == null) "lg|$slug" else "lg|$slug|${t.src}|${t.id}|${t.en}|${t.color}|${t.logo}"

    /** Arabic names for clubs (the rest keep their English name). */
    val arNames: Map<String, String> = mapOf(
        // Egypt
        "Al Ahly" to "الأهلي", "Zamalek" to "الزمالك", "Pyramids" to "بيراميدز", "Pyramids FC" to "بيراميدز", "Al Masry" to "المصري",
        "Ismaily" to "الإسماعيلي", "Smouha" to "سموحة", "Pharco" to "فاركو", "Modern Sport" to "مودرن سبورت", "Modern Future" to "مودرن سبورت",
        "Future FC" to "مودرن سبورت", "Tala'ea El Gaish" to "طلائع الجيش", "Talaea El Gaish" to "طلائع الجيش", "Wadi Degla" to "وادي دجلة",
        "Ghazl El Mahalla" to "غزل المحلة", "Haras El Hodoud" to "حرس الحدود", "National Bank of Egypt" to "البنك الأهلي", "National Bank" to "البنك الأهلي",
        "ZED" to "زد", "ZED FC" to "زد", "Petrojet" to "بتروجت", "El Gouna" to "الجونة", "ENPPI" to "إنبي", "Ceramica Cleopatra" to "سيراميكا كليوباترا",
        "Al Ittihad Alexandria" to "الاتحاد السكندري", "Al-Mokawloon al-Arab" to "المقاولون العرب", "Arab Contractors" to "المقاولون العرب",
        "Kahraba Ismailia" to "كهرباء الإسماعيلية", "El Qanah" to "القناة", "Abou Qir Fertilizers" to "أبوقير للأسمدة", "Asyut Petroleum" to "بترول أسيوط",
        "El Dakhleya" to "الداخلية", "Misr Lel Makkasa" to "مصر المقاصة", "Aswan" to "أسوان", "El Mokawloon" to "المقاولون العرب", "Egypt" to "مصر",
        // England
        "Liverpool" to "ليفربول", "Manchester City" to "مانشستر سيتي", "Arsenal" to "آرسنال", "Manchester United" to "مانشستر يونايتد",
        "Chelsea" to "تشيلسي", "Tottenham Hotspur" to "توتنهام", "Newcastle United" to "نيوكاسل", "Aston Villa" to "أستون فيلا", "Everton" to "إيفرتون",
        "West Ham United" to "وست هام", "Brighton & Hove Albion" to "برايتون", "Crystal Palace" to "كريستال بالاس", "Fulham" to "فولهام",
        "Wolverhampton Wanderers" to "ولفرهامبتون", "Nottingham Forest" to "نوتنغهام فورست", "Brentford" to "برينتفورد", "AFC Bournemouth" to "بورنموث",
        "Leeds United" to "ليدز", "Burnley" to "بيرنلي", "Sunderland" to "سندرلاند", "Leicester City" to "ليستر سيتي",
        // Spain
        "Real Madrid" to "ريال مدريد", "Barcelona" to "برشلونة", "Atlético Madrid" to "أتلتيكو مدريد", "Sevilla" to "إشبيلية", "Valencia" to "فالنسيا",
        "Villarreal" to "فياريال", "Real Betis" to "ريال بيتيس", "Real Sociedad" to "ريال سوسيداد", "Athletic Club" to "أتلتيك بيلباو", "Girona" to "جيرونا", "Celta Vigo" to "سيلتا فيجو", "Osasuna" to "أوساسونا", "Alavés" to "ألافيس", "Getafe" to "خيتافي", "Mallorca" to "مايوركا", "Rayo Vallecano" to "رايو فاييكانو", "Espanyol" to "إسبانيول", "Deportivo" to "ديبورتيفو", "Como" to "كومو",
        // Italy
        "Juventus" to "يوفنتوس", "Internazionale" to "إنتر ميلان", "AC Milan" to "ميلان", "Napoli" to "نابولي", "AS Roma" to "روما", "Lazio" to "لاتسيو",
        "Atalanta" to "أتالانتا", "Fiorentina" to "فيورنتينا",
        // Germany
        "Bayern Munich" to "بايرن ميونخ", "Borussia Dortmund" to "دورتموند", "Bayer Leverkusen" to "باير ليفركوزن", "RB Leipzig" to "لايبزيغ",
        "Eintracht Frankfurt" to "آينتراخت فرانكفورت", "VfB Stuttgart" to "شتوتغارت",
        // France
        "Paris Saint-Germain" to "باريس سان جيرمان", "Marseille" to "مارسيليا", "Monaco" to "موناكو", "Lyon" to "ليون", "Lille" to "ليل",
        // Saudi & others
        "Al Hilal" to "الهلال", "Al Nassr" to "النصر", "Al Ittihad" to "الاتحاد", "Al Ahli" to "الأهلي السعودي", "Al Qadsiah" to "القادسية",
        "Benfica" to "بنفيكا", "Porto" to "بورتو", "Sporting CP" to "سبورتنج لشبونة", "Ajax" to "أياكس", "PSV Eindhoven" to "آيندهوفن", "Feyenoord" to "فينورد",
        "Galatasaray" to "غلطة سراي", "Fenerbahçe" to "فنربخشة", "Besiktas" to "بشكتاش",
        "Wydad AC" to "الوداد", "Raja Casablanca" to "الرجاء", "Esperance de Tunis" to "الترجي", "Mamelodi Sundowns" to "صن داونز",
    )
    fun name(s: String, ar: Boolean) = if (ar) arNames[s] ?: s else s

    private fun key(t: Team) = "match_${t.src}_${t.id}"

    fun cached(t: Team): Data? = runCatching { parseCache(t, JSONObject(Prefs.getString(key(t)))) }.getOrNull()

    /** Sample shown in previews / before the first fetch. */
    fun sample(t: Team): Data {
        val now = System.currentTimeMillis()
        fun pre(en: String) = teams.firstOrNull { it.en == en }
        val oppT = when (t.en) { "Al Ahly" -> pre("Zamalek"); "Real Madrid" -> pre("Barcelona"); else -> pre("Real Madrid") }!!
        val me = Side(t.en, t.badge, "", true)
        val opp = Side(oppT.en, oppT.badge, "", false)
        val o2 = pre(if (t.en == "Atlético Madrid") "Bayern Munich" else "Atlético Madrid")!!; val o3 = pre(if (t.en == "Bayern Munich") "Liverpool" else "Bayern Munich")!!
        return Data(t, Match(now + 26 * 3600_000L, "pre", "", "LaLiga", me, opp),
            listOf(Match(now - 4 * 86400_000L, "post", "FT", "Champions League", me.copy(score = "3"), Side(o3.en, o3.badge, "1", false)),
                Match(now - 8 * 86400_000L, "post", "FT", "LaLiga", Side(o2.en, o2.badge, "1", true), me.copy(score = "1", home = false))), now)
    }
    /** Ready-made "Barcelona vs Real Madrid" look shown in the gallery before a team is picked. */
    val favourite get() = teams[10]

    /** Competitions a club plays besides its league: the domestic cups and Europe. */
    private fun compsFor(league: String): List<String> = listOf(league) + when (league) {
        "esp.1" -> listOf("esp.copa_del_rey", "esp.super_cup")
        "eng.1" -> listOf("eng.fa", "eng.league_cup")
        "ita.1" -> listOf("ita.coppa_italia", "ita.super_cup")
        "ger.1" -> listOf("ger.dfb_pokal")
        "fra.1" -> listOf("fra.coupe_de_france")
        "por.1" -> listOf("por.taca.portugal")
        "ned.1" -> listOf("ned.cup")
        "tur.1" -> listOf("tur.cup")
        "ksa.1" -> listOf("ksa.kings.cup", "afc.champions")
        else -> emptyList()
    } + (if (league.startsWith("caf.") || league == "ksa.1") emptyList() else listOf("uefa.champions", "uefa.europa", "uefa.europa.conf")) +
        (if (league.startsWith("caf.")) listOf("caf.champions", "caf.confed") else emptyList()) + listOf("fifa.cwc")

    /** Competition names for the slugs above (Arabic and English). */
    val comps: Map<String, Pair<String, String>> = mapOf(
        "esp.1" to ("LaLiga" to "الدوري الإسباني"), "eng.1" to ("Premier League" to "الدوري الإنجليزي"), "ita.1" to ("Serie A" to "الدوري الإيطالي"),
        "ger.1" to ("Bundesliga" to "الدوري الألماني"), "fra.1" to ("Ligue 1" to "الدوري الفرنسي"), "por.1" to ("Liga Portugal" to "الدوري البرتغالي"),
        "ned.1" to ("Eredivisie" to "الدوري الهولندي"), "tur.1" to ("Süper Lig" to "الدوري التركي"), "ksa.1" to ("Saudi League" to "الدوري السعودي"),
        "esp.copa_del_rey" to ("Copa del Rey" to "كأس الملك"), "esp.super_cup" to ("Supercopa" to "السوبر الإسباني"), "eng.fa" to ("FA Cup" to "كأس الاتحاد"),
        "eng.league_cup" to ("Carabao Cup" to "كأس الرابطة"), "ita.coppa_italia" to ("Coppa Italia" to "كأس إيطاليا"), "ita.super_cup" to ("Supercoppa" to "السوبر الإيطالي"),
        "ger.dfb_pokal" to ("DFB-Pokal" to "كأس ألمانيا"), "fra.coupe_de_france" to ("Coupe de France" to "كأس فرنسا"), "por.taca.portugal" to ("Taça de Portugal" to "كأس البرتغال"),
        "ned.cup" to ("KNVB Cup" to "كأس هولندا"), "tur.cup" to ("Turkish Cup" to "كأس تركيا"), "ksa.kings.cup" to ("King's Cup" to "كأس الملك"),
        "afc.champions" to ("AFC Champions" to "أبطال آسيا"), "uefa.champions" to ("Champions League" to "دوري الأبطال"), "uefa.europa" to ("Europa League" to "الدوري الأوروبي"),
        "uefa.europa.conf" to ("Conference League" to "دوري المؤتمر"), "caf.champions" to ("CAF Champions" to "أبطال أفريقيا"), "caf.confed" to ("CAF Confed. Cup" to "الكونفدرالية"),
        "fifa.cwc" to ("Club World Cup" to "كأس العالم للأندية"),
    )
    /** A match's competition in the reader's language. */
    fun compLabel(comp: String, ar: Boolean): String {
        val e = comps.values.firstOrNull { it.first.equals(comp, true) } ?: comps[comp]
        return if (e == null) comp else if (ar) e.second else e.first
    }

    fun data(t: Team): Data = cached(t) ?: sample(t)

    /** Needs a refresh: older than 30 min, or 2 min while a match is on / about to start. */
    fun stale(t: Team): Boolean {
        val d = cached(t) ?: return true
        val now = System.currentTimeMillis()
        val hot = d.last.any { it.live } || (d.next?.time?.let { it - now in -3 * 3600_000L..15 * 60_000L } == true)
        return now - d.updated > if (hot) 2 * 60_000L else 30 * 60_000L
    }

    private fun getText(u: String): String? = runCatching {
        val c = URL(u).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000; c.readTimeout = 12_000
        c.setRequestProperty("User-Agent", "Zujaj/1.0 (Android widgets)")
        try { if (c.responseCode != 200) null else c.inputStream.bufferedReader().readText() } finally { c.disconnect() }
    }.getOrNull()
    private fun get(u: String): JSONObject? = getText(u)?.let { runCatching { JSONObject(it) }.getOrNull() }

    // ------------------------------------------------------------------------------------------ team lists
    /** All clubs of a league (cached a week). Blocking: call off the main thread. */
    fun teamsOf(l: League): List<Team> {
        val ck = "teams_${l.key}"
        val cached = Prefs.getString(ck)
        val fresh = (Prefs.getString(ck + "_t").toLongOrNull() ?: 0L) > System.currentTimeMillis() - 7 * 86400_000L
        if (cached.isNotBlank() && fresh) parseTeams(cached).takeIf { it.isNotEmpty() }?.let { return it }
        val list = runCatching { if (l.src == "espn") espnTeams(l) else tsdbTeams(l) }.getOrDefault(emptyList())
        if (list.isNotEmpty()) {
            Prefs.setString(ck, JSONArray(list.map { it.encode() }).toString()); Prefs.setString(ck + "_t", System.currentTimeMillis().toString())
            return list
        }
        return parseTeams(cached).ifEmpty { teams.filter { it.league == l.slug } }
    }
    private fun parseTeams(s: String): List<Team> = runCatching {
        val a = JSONArray(s); (0 until a.length()).mapNotNull { i -> val p = a.getString(i).split("|"); if (p.size < 5) null else Team(p[0], p[1], p[2], p[3], "", p[4].toIntOrNull() ?: 0, p.getOrNull(5).orEmpty()) }
    }.getOrDefault(emptyList())

    private fun espnTeams(l: League): List<Team> {
        val j = get("https://site.api.espn.com/apis/site/v2/sports/soccer/${l.slug}/teams") ?: return emptyList()
        val lg = j.getJSONArray("sports").getJSONObject(0).getJSONArray("leagues").getJSONObject(0)
        lg.optJSONArray("logos")?.optJSONObject(0)?.optString("href")?.takeIf { it.isNotBlank() }?.let { Prefs.setString("lglogo_${l.key}", it) }
        val arr = lg.getJSONArray("teams")
        return (0 until arr.length()).map { i ->
            val t = arr.getJSONObject(i).getJSONObject("team")
            val col = runCatching { 0xFF000000.toInt() or Integer.parseInt(t.optString("color", "444444").take(6), 16) }.getOrDefault(0xFF444444.toInt())
            Team("espn", l.slug, t.getString("id"), t.optString("displayName"), "", col, t.optJSONArray("logos")?.optJSONObject(0)?.optString("href").orEmpty())
        }.sortedBy { it.en }
    }

    /** The league's own badge (known once its clubs were loaded). */
    fun leagueLogo(l: League): String = Prefs.getString("lglogo_${l.key}").ifBlank {
        if (l.src == "espn") runCatching { get("https://site.api.espn.com/apis/site/v2/sports/soccer/${l.slug}/scoreboard")?.optJSONArray("leagues")?.optJSONObject(0)?.optJSONArray("logos")?.optJSONObject(0)?.optString("href").orEmpty() }.getOrDefault("").also { if (it.isNotBlank()) Prefs.setString("lglogo_${l.key}", it) } else
        if (l.src == "tsdb") runCatching { get("https://www.thesportsdb.com/api/v1/json/123/lookupleague.php?id=${l.slug}")?.optJSONArray("leagues")?.optJSONObject(0)?.optString("strBadge").orEmpty() }.getOrDefault("").also { if (it.isNotBlank()) Prefs.setString("lglogo_${l.key}", it) } else ""
    }

    /** TheSportsDB's free key lists only part of a league, so the clubs are read from the season's fixtures. */
    private fun tsdbTeams(l: League): List<Team> {
        val now = java.time.LocalDate.now()
        val y = if (now.monthValue >= 8) now.year else now.year - 1
        val m = LinkedHashMap<String, Team>()
        for (season in listOf("$y-${y + 1}", "${y - 1}-$y")) {
            val ev = get("https://www.thesportsdb.com/api/v1/json/123/eventsseason.php?id=${l.slug}&s=$season")?.optJSONArray("events") ?: continue
            for (i in 0 until ev.length()) {
                val e = ev.getJSONObject(i)
                for (side in listOf("Home", "Away")) {
                    val id = e.optString("id${side}Team"); if (id.isBlank() || id in m) continue
                    m[id] = Team("tsdb", l.slug, id, e.optString("str${side}Team"), "", 0xFF444444.toInt(), e.optString("str${side}TeamBadge"))
                }
            }
            if (m.size >= 22) break
        }
        // the big three are always there, even if the season list is short
        teams.filter { it.league == l.slug }.forEach { if (it.id !in m) m[it.id] = it }
        return m.values.sortedBy { arNames[it.en] ?: it.en }
    }

    // ------------------------------------------------------------------------------------------ fixtures
    private fun parseEspn(e: JSONObject): Match? = runCatching {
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
            e.optJSONObject("league")?.optString("abbreviation") ?: comp.optJSONObject("type")?.optString("abbreviation").orEmpty(), h, w, e.optString("id"))
    }.getOrNull()
    fun parseEspnPublic(e: JSONObject) = parseEspn(e)

    private fun parseTsdb(e: JSONObject): Match? = runCatching {
        val ts = e.optString("strTimestamp").ifBlank { e.optString("dateEvent") + "T" + e.optString("strTime", "00:00:00") }
        val time = java.time.LocalDateTime.parse(ts.take(19)).toInstant(java.time.ZoneOffset.UTC).toEpochMilli()
        val st = e.optString("strStatus")
        val scored = e.optString("intHomeScore").let { it.isNotBlank() && it != "null" }
        val state = when {
            st in setOf("FT", "AET", "PEN", "Match Finished", "AP") -> "post"
            st in setOf("NS", "", "null", "Not Started", "TBD", "PST") -> if (scored && time < System.currentTimeMillis()) "post" else "pre"
            else -> "in"
        }
        fun sc(k: String) = e.optString(k).let { if (it == "null") "" else it }
        Match(time, state, if (state == "in") st else "", e.optString("strLeague"),
            Side(e.optString("strHomeTeam"), e.optString("strHomeTeamBadge"), sc("intHomeScore"), true),
            Side(e.optString("strAwayTeam"), e.optString("strAwayTeamBadge"), sc("intAwayScore"), false))
    }.getOrNull()

    /** Today's scoreboards, each read once per round of checks. The scoreboard is live; a club's schedule can lag minutes behind. */
    class Boards {
        private val seen = HashMap<String, Map<String, JSONObject>>()
        private fun load(url: String) = seen.getOrPut(url) {
            val ev = get(url)?.optJSONArray("events") ?: return@getOrPut emptyMap()
            (0 until ev.length()).map { ev.getJSONObject(it) }.associateBy { it.optString("id") }
        }
        /** ESPN files a match under its date in New York. */
        fun event(slug: String, id: String, time: Long): JSONObject? {
            val base = "https://site.api.espn.com/apis/site/v2/sports/soccer/$slug/scoreboard"
            val day = java.time.Instant.ofEpochMilli(time).atZone(java.time.ZoneId.of("America/New_York")).toLocalDate().format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE)
            return load("$base?dates=$day")[id] ?: load(base)[id]
        }
    }

    /** The same matches with the live score, minute and state of those being played around now. */
    private fun overlay(ms: List<Match>, league: String, boards: Boards): List<Match> = ms.map { m ->
        val age = LiveScores.now() - m.time
        if (m.id.isBlank() || age !in -2 * 60_000L..8 * 3600_000L) m
        else boards.event(slugOf(m.comp, league), m.id, m.time)?.let { parseEspn(it) }?.let { l ->
            m.copy(state = l.state, clock = l.clock, home = m.home.copy(score = l.home.score), away = m.away.copy(score = l.away.score))
        } ?: m
    }

    private fun arrange(t: Team, all: List<Match>, now: Long) = Data(t,
        all.filter { it.state == "pre" && it.time > now - 3 * 3600_000L }.minByOrNull { it.time },
        all.filter { it.done || it.live }.distinctBy { it.time }.sortedByDescending { it.time }.take(5), now)

    /** [d] brought up to the live score and stored. */
    fun withLive(d: Data, boards: Boards): Data? = runCatching {
        val n = arrange(d.team, overlay(listOfNotNull(d.next) + d.last, d.team.league, boards), LiveScores.now())
        Prefs.setString(key(d.team), toJson(n).toString()); n
    }.getOrNull()

    /** Fetches and caches; returns true when something new was stored. */
    fun refresh(ctx: Context, t: Team): Boolean {
        val all = if (t.src == "tsdb") {
            val b = "https://www.thesportsdb.com/api/v1/json/123/"
            val n = get(b + "eventsnext.php?id=${t.id}")?.optJSONArray("events") ?: JSONArray()
            val l = get(b + "eventslast.php?id=${t.id}")?.optJSONArray("results") ?: JSONArray()
            (0 until n.length()).mapNotNull { parseTsdb(n.getJSONObject(it)) } + (0 until l.length()).mapNotNull { parseTsdb(l.getJSONObject(it)) }
        } else {
            // the league, the domestic cups and Europe, fetched side by side, so "next" and "last" cover every competition
            val slugs = compsFor(t.league).distinct()
            val out = java.util.concurrent.ConcurrentLinkedQueue<Match>()
            val pool = java.util.concurrent.Executors.newFixedThreadPool(6)
            for (slug in slugs) for (fx in listOf(false, true)) pool.execute {
                val ev = get("https://site.api.espn.com/apis/site/v2/sports/soccer/$slug/teams/${t.id}/schedule" + if (fx) "?fixture=true" else "")?.optJSONArray("events") ?: return@execute
                val name = comps[slug]?.first ?: ""
                for (i in 0 until ev.length()) parseEspn(ev.getJSONObject(i))?.let { out.add(if (name.isNotBlank()) it.copy(comp = name) else it) }
            }
            pool.shutdown(); pool.awaitTermination(40, java.util.concurrent.TimeUnit.SECONDS)
            overlay(out.toList().distinctBy { it.id.ifBlank { it.time.toString() } }, t.league, Boards())
        }
        if (all.isEmpty()) return false
        // remember the club's own badge as its fixtures show it
        if (t.logo.isBlank()) all.flatMap { listOf(it.home, it.away) }.firstOrNull { (it.name.equals(t.en, true) || it.name.contains(t.en, true)) && it.logo.isNotBlank() }?.let { Prefs.setString("badge_${t.src}_${t.id}", it.logo) }
        val d = arrange(t, all, LiveScores.now())
        Prefs.setString(key(t), toJson(d).toString())
        (d.last + listOfNotNull(d.next)).flatMap { listOf(it.home.logo, it.away.logo) }.plus(t.badge).filter { it.isNotBlank() }.distinct().forEach { logo(ctx, it, fetch = true) }
        return true
    }

    private val mem = object : android.util.LruCache<String, Bitmap>(12 * 1024 * 1024) { override fun sizeOf(key: String, value: Bitmap) = value.byteCount }

    /**
     * Warms the badges and data the gallery shows (Barcelona, Real Madrid, the leagues), so pictures are
     * there before the user opens the sport widgets. Runs once per app start in the background.
     */
    @Volatile private var warmed = false
    fun warmUp(ctx: Context) {
        if (warmed) return; warmed = true
        Thread {
            if (Prefs.getString("logos_v3") != "1") { File(ctx.filesDir, "logos").listFiles()?.forEach { it.delete() }; Prefs.setString("logos_v3", "1"); mem.evictAll() }
            val pool = java.util.concurrent.Executors.newFixedThreadPool(8)
            teams.forEach { t -> pool.execute { runCatching { logo(ctx, t.badge, fetch = true) } } }
            leagues.forEach { l -> pool.execute { runCatching { logo(ctx, leagueLogo(l), fetch = true) } } }
            pool.execute { runCatching { if (stale(favourite)) refresh(ctx, favourite) } }
            pool.execute { runCatching { LeagueRepo.standings("esp.1", true); LeagueRepo.scorers("esp.1", true); LeagueRepo.round("esp.1", true); LeagueRepo.prefetchImages(ctx, "esp.1") } }
            pool.shutdown()
        }.start()
    }

    /**
     * A widget drew without a picture it needs (a badge or a player photo): download it in the background
     * and redraw the football widgets. Each address is tried at most once every 10 minutes.
     */
    private val wanted = java.util.concurrent.ConcurrentHashMap<String, Long>()
    private val fetcher = java.util.concurrent.Executors.newFixedThreadPool(4)
    private val redraw = java.util.concurrent.atomic.AtomicBoolean(false)
    fun want(ctx: Context, url: String, player: String = "") {
        val now = System.currentTimeMillis()
        if ((wanted[url] ?: 0L) > now - 10 * 60_000L) return
        wanted[url] = now
        val app = ctx.applicationContext
        fetcher.execute {
            val ok = runCatching {
                if ("headshots" in url) { LeagueRepo.playerPhoto(app, url, Prefs.getString("fn_$url").ifBlank { player }); logo(app, url) != null }
                else logo(app, url, fetch = true) != null
            }.getOrDefault(false)
            if (ok && redraw.compareAndSet(false, true)) Thread {
                Thread.sleep(1500); redraw.set(false)
                runCatching { com.smrh.zujaj.widget.WidgetUpdater.updateWhere(app) { it.id.startsWith("sport_") || it.id.startsWith("match_") } }
            }.start()
        }
    }

    private fun logoFile(ctx: Context, url: String) = File(File(ctx.filesDir, "logos").apply { mkdirs() }, url.hashCode().toUInt().toString() + ".png")

    /** The ESPN slug of a competition, from its name (falls back to the club's league). */
    fun slugOf(comp: String, fallback: String) = comps.entries.firstOrNull { it.value.first.equals(comp, true) }?.key ?: fallback

    /** Downloads [src] and keeps it as the picture of [url] (a stand-in when the first address has none). */
    fun saveAs(ctx: Context, url: String, src: String) {
        fun load(u: String): ByteArray? { val c = URL(u).openConnection() as HttpURLConnection; c.connectTimeout = 10_000; c.readTimeout = 10_000; return try { if (c.responseCode == 200) c.inputStream.readBytes() else null } finally { c.disconnect() } }
        val b = runCatching { load(src) ?: load(src.removeSuffix("/small")) }.getOrNull() ?: return
        if (BitmapFactory.decodeByteArray(b, 0, b.size) != null) { logoFile(ctx, url).writeBytes(b); mem.remove(url) }
    }

    fun logo(ctx: Context, url: String, fetch: Boolean = false): Bitmap? {
        if (url.isBlank()) return null
        val f = logoFile(ctx, url)
        if (!f.exists() && fetch) runCatching {
            val small = when {
                "espncdn.com" in url -> "https://a.espncdn.com/combiner/i?img=" + java.net.URLEncoder.encode(URL(url).path, "UTF-8") + "&w=200&h=200"
                "thesportsdb.com" in url -> "$url/tiny"
                else -> url
            }
            fun load(u: String): ByteArray? { val c = URL(u).openConnection() as HttpURLConnection; c.connectTimeout = 10_000; c.readTimeout = 10_000; return try { if (c.responseCode == 200) c.inputStream.readBytes() else null } finally { c.disconnect() } }
            val bytes = load(small) ?: load(url)
            if (bytes != null && BitmapFactory.decodeByteArray(bytes, 0, bytes.size) != null) f.writeBytes(bytes)
        }
        mem.get(url)?.let { return it }
        if (!f.exists()) return null
        return runCatching {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(f.path, o)
            var s = 1; while (o.outWidth / (s * 2) >= 200) s *= 2
            BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s })
        }.getOrNull()?.also { mem.put(url, it) }
    }

    private fun sideJson(s: Side) = JSONObject().put("n", s.name).put("l", s.logo).put("s", s.score).put("h", s.home)
    private fun matchJson(m: Match) = JSONObject().put("id", m.id).put("t", m.time).put("st", m.state).put("c", m.clock).put("cp", m.comp).put("h", sideJson(m.home)).put("a", sideJson(m.away))
    private fun toJson(d: Data) = JSONObject().put("u", d.updated).put("n", d.next?.let { matchJson(it) }).put("l", JSONArray(d.last.map { matchJson(it) }))
    private fun side(o: JSONObject) = Side(o.optString("n"), o.optString("l"), o.optString("s"), o.optBoolean("h"))
    private fun match(o: JSONObject) = Match(o.getLong("t"), o.optString("st"), o.optString("c"), o.optString("cp"), side(o.getJSONObject("h")), side(o.getJSONObject("a")), o.optString("id"))
    private fun parseCache(t: Team, o: JSONObject): Data {
        val l = o.optJSONArray("l") ?: JSONArray()
        return Data(t, o.optJSONObject("n")?.let { match(it) }, (0 until l.length()).map { match(l.getJSONObject(it)) }, o.optLong("u"))
    }

    /** Refreshes every team that a placed widget follows; true if any widget should redraw. */
    fun refreshPlaced(ctx: Context, force: Boolean = false): Boolean {
        val ids = com.smrh.zujaj.widget.WidgetUpdater.allIds(ctx)
        val followed = ids.mapNotNull { Prefs.widgetConfig(it) }.filter { it.styleId.startsWith("match_") || it.styleId.startsWith("sport_") }.map { teamOf(it) }.distinctBy { it.src + it.id }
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
            try { if (refreshPlaced(ctx)) com.smrh.zujaj.widget.WidgetUpdater.updateWhere(ctx) { it.id.startsWith("match_") || it.id.startsWith("sport_") } }
            finally { inFlight = false; com.smrh.zujaj.widget.Scheduler.liveTick(ctx) }
        }.start()
    }
}

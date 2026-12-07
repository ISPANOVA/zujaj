package com.smrh.zujaj.catalog

import android.graphics.RectF
import com.smrh.zujaj.model.Fill
import com.smrh.zujaj.model.WidgetConfig
import com.smrh.zujaj.render.*

/**
 * The 52 widgets of v1.0.1 (December 2026): couples, day streaks, football, living dhikr, living weather 2.
 * All of them carry the NEW badge.
 */
object NewCatalog {
    private val S = Shape.SMALL
    private val W = Shape.WIDE
    private val B = Shape.BANNER
    private val L = Shape.LARGE
    private val T = Shape.TALL
    private val dU = setOf(Upd.DAILY)
    private val pU = setOf(Upd.PRAYER, Upd.DAILY)
    private val wU = setOf(Upd.WEATHER, Upd.DAILY)

    private fun grad(top: Long, bottom: Long, accent: Long, accent2: Long = 0xFFE3C07A): (WidgetConfig) -> WidgetConfig = {
        it.copy(fill = Fill.GRADIENT, bgColor = top.toInt(), bgColor2 = bottom.toInt(), accent = accent.toInt(), accent2 = accent2.toInt(), color2 = 0xB3FFFFFF.toInt())
    }

    // ------------------------------------------------------------------ couple
    private val coupleF = setOf(Feat.PHOTOS, Feat.TITLE, Feat.TARGET_DATE, Feat.ACCENT)
    private fun couple(id: String, en: String, ar: String, shape: Shape, pro: Boolean, look: (WidgetConfig) -> WidgetConfig, popular: Boolean = false, draw: (RenderCtx) -> Unit) =
        WidgetStyle("couple_$id", Cat.PHOTO, en, ar, shape, pro = pro, isNew = true, popular = popular, feats = coupleF, maxItems = 2, upd = setOf(Upd.DAILY, Upd.PHOTO), defaults = { look(it.copy(title = "")) }, draw = draw)

    // ------------------------------------------------------------------ streak
    private val streakF = setOf(Feat.TITLE, Feat.GOAL, Feat.ACCENT)
    private fun streak(id: String, en: String, ar: String, shape: Shape, pro: Boolean, kind: Int, look: (WidgetConfig) -> WidgetConfig, popular: Boolean = false, draw: (RenderCtx) -> Unit) =
        WidgetStyle("streak_$id", Cat.HABITS, en, ar, shape, pro = pro, isNew = true, popular = popular, feats = streakF, defaults = { look(it.copy(title = "", variant = kind, goal = 30)) }, draw = draw)

    // ------------------------------------------------------------------ football
    private val matchF = setOf(Feat.TEAM, Feat.ACCENT, Feat.HOUR24)
    private fun match(id: String, en: String, ar: String, shape: Shape, pro: Boolean, team: Int, look: (WidgetConfig) -> WidgetConfig, popular: Boolean = false, draw: (RenderCtx) -> Unit) =
        WidgetStyle("match_$id", Cat.SPORT, en, ar, shape, pro = pro, isNew = true, popular = popular, feats = matchF, upd = dU, defaults = { look(it.copy(variant = 10)) }, draw = draw)

    // ------------------------------------------------------------------ sport (league data)
    private fun sport(id: String, en: String, ar: String, shape: Shape, pro: Boolean, popular: Boolean = false, draw: (RenderCtx) -> Unit) =
        WidgetStyle("sport_$id", Cat.SPORT, en, ar, shape, pro = pro, isNew = true, popular = popular, feats = matchF, upd = dU,
            defaults = { it.copy(fill = Fill.GRADIENT, bgColor = 0xFF1C1D21.toInt(), bgColor2 = 0xFF26272C.toInt(), accent = 0xFF3FA9F5.toInt(), color2 = 0x99FFFFFF.toInt(), variant = 10) }, draw = draw)

    // ------------------------------------------------------------------ living dhikr (moves; tap to count)
    private val dhikrF = setOf(Feat.ACCENT)
    private fun dhikr(id: String, en: String, ar: String, shape: Shape, pro: Boolean, look: (WidgetConfig) -> WidgetConfig, popular: Boolean = false,
                      fx: (RenderCtx, Float) -> Unit, draw: (RenderCtx) -> Unit) =
        WidgetStyle("dhikr_$id", Cat.ISLAMIC, en, ar, shape, pro = pro, isNew = true, popular = popular, feats = dhikrF, upd = pU, defaults = { look(it.copy(liveSpeed = 1)) }, fx = fx, draw = draw)

    // ------------------------------------------------------------------ living weather 2 (the real sky, new layouts)
    private val wxF = setOf(Feat.ACCENT, Feat.HOUR24)
    private val sky: (WidgetConfig) -> WidgetConfig = { it.copy(bg = true, fill = Fill.GRADIENT, bgColor = LiveR.SCENE, bgColor2 = 0xFF2D6CB5.toInt(), accent = 0xFFFFD58A.toInt(), accent2 = 0xFFDCE6F0.toInt(), color2 = 0xB3FFFFFF.toInt()) }
    private fun wx(id: String, en: String, ar: String, shape: Shape, pro: Boolean, popular: Boolean = false, fx: (RenderCtx, Float) -> Unit, draw: (RenderCtx) -> Unit) =
        WidgetStyle("wx2_$id", Cat.WEATHER, en, ar, shape, pro = pro, isNew = true, popular = popular, feats = wxF, upd = wU, defaults = sky, fx = fx,
            draw = { LiveR.skyScene(it); LiveR.weatherSpins(it); draw(it) })
    private val sceneFx: (RenderCtx, Float) -> Unit = { r, t -> LiveR.weatherScene(r, t); Weather3R.extraFx(r, t) }

    // palettes
    private val rose = grad(0xFF2A0F1C, 0xFF4A1830, 0xFFFF6B9A)
    private val wine = grad(0xFF1A0A12, 0xFF3A0F22, 0xFFE8456F)
    private val blush = grad(0xFF3B2430, 0xFF6B3E52, 0xFFFFB3C7)
    private val night = grad(0xFF0E1426, 0xFF1B2340, 0xFFE3C07A)
    private val ember = grad(0xFF1A0E08, 0xFF2E1810, 0xFFFF7A2F)
    private val forest = grad(0xFF0C1C18, 0xFF15302A, 0xFF34C759)
    private val ocean = grad(0xFF071A2B, 0xFF0F3150, 0xFF3FA9F5)
    private val violet = grad(0xFF140F24, 0xFF2A1F48, 0xFFB18CFF)
    private val pitch = grad(0xFF07170E, 0xFF0F2E1C, 0xFF3DDC84)
    private val red = grad(0xFF1E0507, 0xFF3D0A0E, 0xFFFF3B30)
    private val white = grad(0xFF1A1A1F, 0xFF2A2A33, 0xFFF2F2F2)
    private val gold = grad(0xFF16120A, 0xFF2C2312, 0xFFE7B75F)
    private val emerald = grad(0xFF0C1C18, 0xFF15302A, 0xFFE3C07A, 0xFFB89A5E)
    private val plum = grad(0xFF17111F, 0xFF2A1F38, 0xFFE0B7A8, 0xFFC9A45C)
    private val teal = grad(0xFF0D1C22, 0xFF173039, 0xFF9CCFC8, 0xFFD3B27A)
    private val sand = grad(0xFF1E1710, 0xFF33271A, 0xFFE6BE7E, 0xFFC4964F)
    private val indigo = grad(0xFF0F1022, 0xFF1F1D3D, 0xFFB7A6E8, 0xFF8FB8D8)

    private fun z(r: RenderCtx) = LiveR.zone(r)
    private fun full(r: RenderCtx) = RectF(0f, 0f, r.w, r.h)

    val styles: List<WidgetStyle> = listOf(
        // ========================================================= COUPLE (10)
        couple("wide", "Us · Days Together", "إحنا · أيام مع بعض", W, false, rose, popular = true) { CoupleR.wide(it) },
        couple("small", "Us · Heart", "إحنا · قلب", S, false, wine) { CoupleR.small(it) },
        couple("heart", "Two Halves Heart", "قلب بنصّين", S, true, blush, popular = true) { CoupleR.heart(it) },
        couple("banner", "Us · Banner", "إحنا · شريط", B, false, rose) { CoupleR.banner(it) },
        couple("large", "Our Story", "حكايتنا", L, true, wine, popular = true) { CoupleR.large(it) },
        couple("count", "Years · Months · Days", "سنين · شهور · أيام", W, false, night) { CoupleR.count(it) },
        couple("polaroid", "Two Polaroids", "بولارويد لاتنين", W, true, blush) { CoupleR.polaroid(it) },
        couple("tall", "Us · Tall", "إحنا · طولي", T, true, rose) { CoupleR.tall(it) },
        couple("ring", "Anniversary Ring", "حلقة عيدنا", S, true, violet) { CoupleR.ring(it) },
        couple("minimal", "Our Names", "أسامينا", W, false, gold) { CoupleR.minimal(it) },

        // ========================================================= STREAK (10)
        streak("fire", "Day Streak", "تحدّي الأيام", S, false, 0, ember, popular = true) { StreakR.small(it) },
        streak("quran", "Quran Streak", "ورد القرآن", S, false, 1, emerald) { StreakR.small(it) },
        streak("gym", "Workout Streak", "سلسلة التمرين", S, false, 2, red) { StreakR.small(it) },
        streak("water", "Water Streak", "سلسلة المية", S, false, 3, ocean) { StreakR.small(it) },
        streak("week", "Streak · Week", "التحدّي · الأسبوع", W, false, 0, ember, popular = true) { StreakR.week(it) },
        streak("ring", "Streak Goal", "هدف التحدّي", S, true, 0, night) { StreakR.ring(it) },
        streak("banner", "Streak · Banner", "التحدّي · شريط", B, false, 1, forest) { StreakR.banner(it) },
        streak("heat", "Streak · 16 Weeks", "التحدّي · ١٦ أسبوع", L, true, 0, forest) { StreakR.heat(it) },
        streak("month", "Streak · Month", "التحدّي · الشهر", W, true, 4, violet) { StreakR.month(it) },
        streak("tall", "Streak · Tall", "التحدّي · طولي", T, true, 5, ember) { StreakR.tall(it) },

        // ========================================================= FOOTBALL (10)
        match("next", "Next Match", "الماتش الجاي", W, false, 0, red, popular = true) { MatchR.wide(it) },
        match("small", "Match · Small", "الماتش · صغير", S, false, 0, red) { MatchR.small(it) },
        match("banner", "Match · Banner", "الماتش · شريط", B, false, 1, white) { MatchR.banner(it) },
        match("hub", "Match Centre", "مركز الماتشات", L, true, 0, pitch, popular = true) { MatchR.large(it) },
        match("count", "Kick-off Countdown", "العد للماتش", W, true, 0, night) { MatchR.countdown(it) },
        match("form", "Team Form", "مستوى الفريق", W, false, 3, red) { MatchR.form(it) },
        match("tall", "Match · Tall", "الماتش · طولي", T, true, 0, pitch) { MatchR.tall(it) },
        match("score", "Big Score", "النتيجة الكبيرة", W, true, 9, white) { MatchR.score(it) },
        match("liverpool", "Match · Red", "الماتش · أحمر", W, false, 3, red) { MatchR.wide(it) },
        match("madrid", "Match · Gold", "الماتش · دهبي", W, false, 9, gold) { MatchR.wide(it) },

        // ========================================================= SPORT (10)
        sport("card", "Match Card", "كارت الماتش", Shape.XL, true, popular = true) { SportR.card(it) },
        sport("table", "League Table", "جدول الدوري", L, false, popular = true) { SportR.table(it) },
        sport("table_w", "Table · Wide", "الجدول · عريض", W, false) { SportR.table(it) },
        sport("scorers", "Top Scorers", "الهدافين", L, true, popular = true) { SportR.scorers(it) },
        sport("scorers_w", "Scorers · Wide", "الهدافين · عريض", W, false) { SportR.scorers(it) },
        sport("round", "This Round", "ماتشات الجولة", L, false) { SportR.round(it) },
        sport("events", "Goals & Cards", "الأهداف والكروت", L, true) { SportR.events(it) },
        sport("events_w", "Goals · Wide", "الأهداف · عريض", W, false) { SportR.events(it) },
        sport("fixtures", "My Matches", "ماتشاتي", W, false, popular = true) { SportR.fixtures(it) },
        sport("fixtures_l", "My Matches · Big", "ماتشاتي · كبير", L, false) { SportR.fixtures(it) },
        sport("myteam", "My Team", "فريقي", L, false, popular = true) { SportR.myTeam(it) },
        sport("myteam_xl", "My Team · Big", "فريقي · كبير", Shape.XL, true) { SportR.myTeam(it) },

        // ========================================================= LIVING DHIKR (11)
        dhikr("beads", "Living Dhikr · Beads", "الذكر الحي · سبحة", W, false, sand, popular = true,
            fx = { r, t -> LiveR.beadsRing(r, z(r), t) }) { DhikrLiveR.side(it) },
        dhikr("beads_s", "Living Dhikr · Small", "الذكر الحي · صغير", S, false, sand,
            fx = { r, t -> DhikrLiveR.ringFx(r, t, RectF(0f, 0f, r.w, r.h)) }) { DhikrLiveR.full(it) },
        dhikr("night", "Night Dhikr", "ذكر الليل", W, false, night,
            fx = { r, t -> LiveR.stars(r, t); LiveR.crescent(r, z(r), t, scale = 0.6f) }) { DhikrLiveR.side(it) },
        dhikr("lantern", "Lantern Dhikr", "ذكر الفانوس", W, true, plum, popular = true,
            fx = { r, t -> val zz = z(r); LiveR.lantern(r, zz.centerX(), zz.top, zz.height() * 0.85f, t) }) { DhikrLiveR.side(it) },
        dhikr("aurora", "Aurora Dhikr", "ذكر الشفق", W, true, indigo,
            fx = { r, t -> LiveR.aurora(r, t) }) { DhikrLiveR.full(it) },
        dhikr("fireflies", "Fireflies Dhikr", "ذكر اليراعات", S, true, forest,
            fx = { r, t -> LiveR.fireflies(r, t) }) { DhikrLiveR.full(it) },
        dhikr("rosette", "Rosette Dhikr", "ذكر الزخرفة", S, true, emerald,
            fx = { r, t -> LiveR.pattern(r, full(r), r.cfg.accent2, 0.05f); DhikrLiveR.ringFx(r, t, full(r)) }) { DhikrLiveR.full(it) },
        dhikr("mosque", "Mosque Dhikr", "ذكر المسجد", L, true, night, popular = true,
            fx = { r, t -> LiveR.stars(r, t); LiveR.mosque(r, RectF(0f, 0f, r.w, r.h * 0.45f), t) }) { DhikrLiveR.under(it) },
        dhikr("sparkle", "Sparkle Dhikr", "ذكر النجوم", W, false, teal,
            fx = { r, t -> LiveR.sparkles(r, t) }) { DhikrLiveR.full(it) },
        dhikr("garland", "Garland Dhikr", "ذكر الزينة", W, true, plum,
            fx = { r, t -> LiveR.garland(r, t) }) { DhikrLiveR.under(it) },
        dhikr("snow", "Calm Dhikr", "ذكر هادي", S, false, indigo,
            fx = { r, t -> LiveR.snow(r, t) }) { DhikrLiveR.full(it) },

        // ========================================================= LIVING WEATHER 2 (11)
        wx("hero", "Sky · Big Temperature", "السما · حرارة كبيرة", W, false, popular = true, fx = sceneFx) { Weather3R.hero(it) },
        wx("bubble", "Sky Bubble", "فقاعة السما", S, false, fx = sceneFx) { Weather3R.bubble(it) },
        wx("hours", "Sky · Next Hours", "السما · الساعات الجاية", W, false, popular = true, fx = sceneFx) { Weather3R.hours(it) },
        wx("week", "Sky · Week Ahead", "السما · الأسبوع", L, true, fx = sceneFx) { Weather3R.week(it) },
        wx("feel", "Sky · Humidity & Wind", "السما · رطوبة ورياح", W, true, fx = sceneFx) { Weather3R.feel(it) },
        wx("city", "Sky over the City", "سما المدينة", W, true, fx = { r, t -> sceneFx(r, t); LiveR.skylineLights(r, r.h * 0.97f, t) }) {
            LiveR.skyline(it, it.h * 0.97f, android.graphics.Color.argb(200, 8, 10, 18)); Weather3R.hero(it) },
        wx("tall", "Sky · Tall", "السما · طولي", T, true, fx = sceneFx) { Weather3R.bubble(it) },
        wx("hours_l", "Sky · Hours Large", "السما · الساعات كبير", L, true, fx = sceneFx) { Weather3R.hours(it) },
        wx("banner", "Sky · Banner", "السما · شريط", B, false, fx = sceneFx) { Weather3R.hero(it) },
        wx("window", "Sky through the Window", "السما من الشباك", S, true, fx = { r, t -> sceneFx(r, t); LiveR.bokeh(r, t) }) { Weather3R.bubble(it) },
        wx("feel_s", "Sky · Feel", "السما · الإحساس", S, false, fx = sceneFx) { Weather3R.bubble(it) },
    )
}

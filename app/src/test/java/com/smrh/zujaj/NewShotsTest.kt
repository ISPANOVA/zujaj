package com.smrh.zujaj

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import com.smrh.zujaj.catalog.NewCatalog
import com.smrh.zujaj.data.Prefs
import com.smrh.zujaj.model.Lang
import com.smrh.zujaj.render.Renderer
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** v1.0.1's new widgets in Arabic and English, with sample data: nw_<id>_ar.png / nw_<id>_en.png. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class NewShotsTest {
    @Test fun all() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        Prefs.init(ctx); Prefs.isPro = true
        val out = File(System.getProperty("user.dir"), "build/previews").apply { mkdirs() }
        val today = java.time.LocalDate.now().toEpochDay()
        // real football data (the CI machine is online): Real Madrid, LaLiga — and Al Ahly for the Egyptian source
        val rm = com.smrh.zujaj.data.MatchRepo.teams[10]
        runCatching {
            println("refresh RM: " + com.smrh.zujaj.data.MatchRepo.refresh(ctx, rm))
            println("refresh Ahly: " + com.smrh.zujaj.data.MatchRepo.refresh(ctx, com.smrh.zujaj.data.MatchRepo.teams[0]))
            println("table: " + com.smrh.zujaj.data.LeagueRepo.standings("esp.1", true).size)
            println("scorers: " + com.smrh.zujaj.data.LeagueRepo.scorers("esp.1", true).size)
            println("round: " + com.smrh.zujaj.data.LeagueRepo.round("esp.1", true).size)
            val m = com.smrh.zujaj.data.MatchRepo.cached(rm)?.last?.firstOrNull()
            println("events: " + (m?.let { com.smrh.zujaj.data.LeagueRepo.events("esp.1", it.id, true).size }))
            com.smrh.zujaj.data.LeagueRepo.prefetchImages(ctx, "esp.1", m?.id.orEmpty())
            println("egy teams: " + com.smrh.zujaj.data.MatchRepo.teamsOf(com.smrh.zujaj.data.MatchRepo.leagues[0]).size)
            com.smrh.zujaj.data.MatchRepo.cached(rm)?.let { d -> println("next: ${d.next?.comp} ${d.next?.home?.name}-${d.next?.away?.name}"); d.last.forEach { println("last: ${it.comp} ${it.home.name} ${it.home.score}-${it.away.score} ${it.away.name}") } }
            val ph = com.smrh.zujaj.data.LeagueRepo.scorers("esp.1", false).count { com.smrh.zujaj.data.MatchRepo.logo(ctx, it.photo) != null }
            println("player photos: $ph")
            com.smrh.zujaj.data.LeagueRepo.scorers("eng.1", true); com.smrh.zujaj.data.LeagueRepo.prefetchImages(ctx, "eng.1")
            println("eng photos: " + com.smrh.zujaj.data.LeagueRepo.scorers("eng.1", false).count { com.smrh.zujaj.data.MatchRepo.logo(ctx, it.photo) != null } + "/" + com.smrh.zujaj.data.LeagueRepo.scorers("eng.1", false).size)
            println("league logos: " + com.smrh.zujaj.data.MatchRepo.leagues.map { it.key + "=" + (com.smrh.zujaj.data.MatchRepo.leagueLogo(it).isNotBlank()) })
            println("round first: " + com.smrh.zujaj.data.LeagueRepo.round("esp.1", false).take(3).map { it.home.name + " " + it.state })
            val ucl = com.smrh.zujaj.data.LeagueRepo.standings("uefa.champions", true)
            println("ucl rows: ${ucl.size} groups: ${ucl.map { it.group }.distinct()}")
            com.smrh.zujaj.data.LeagueRepo.prefetchImages(ctx, "uefa.champions")
            println("ucl teams: " + com.smrh.zujaj.data.MatchRepo.teamsOf(com.smrh.zujaj.data.MatchRepo.leagues[6]).size)
        }.onFailure { println("football data: $it") }
        for (st in NewCatalog.styles) for (lang in listOf(Lang.AR, Lang.EN)) {
            runCatching {
                var cfg = st.defaultConfig().copy(language = lang)
                if (st.id.startsWith("streak_")) cfg = cfg.copy(days = (0L..11L).map { today - it } + (14L..20L).map { today - it })
                if (st.id.startsWith("couple_")) cfg = cfg.copy(title = if (lang == Lang.AR) "منة & سمير" else "Menna & Samir", targetMillis = System.currentTimeMillis() - 500L * 86400_000L)
                if (st.id.startsWith("dhikr_")) cfg = cfg.copy(counter = 21)
                if (st.id.startsWith("sport_") || st.id.startsWith("match_")) cfg = cfg.copy(text = rm.encode())
                if (st.id == "match_next") cfg = cfg.copy(text = com.smrh.zujaj.data.MatchRepo.teams[0].encode())
                if (st.id in com.smrh.zujaj.data.MatchRepo.leagueStyles) cfg = cfg.copy(text = com.smrh.zujaj.data.MatchRepo.encodeLeague("esp.1"))
                if (st.id == "sport_table_w") cfg = cfg.copy(text = com.smrh.zujaj.data.MatchRepo.encodeLeague("uefa.champions", rm.copy(league = "uefa.champions")))
                val b = Renderer.render(ctx, cfg, st.shape.dw, st.shape.dh, false, density = 2f).bitmap
                if (st.id == "match_wide" || st.id == "match_next") { val g = Renderer.render(ctx, st.defaultConfig().copy(language = lang), st.shape.dw, st.shape.dh, true, density = 2f).bitmap; FileOutputStream(File(out, "gal_${st.id}_${lang.name.lowercase()}.png")).use { g.compress(Bitmap.CompressFormat.PNG, 100, it) } }
                FileOutputStream(File(out, "nw_${st.id}_${lang.name.lowercase()}.png")).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }.onFailure { e -> println("nw ${st.id}: $e") }
        }
    }
}

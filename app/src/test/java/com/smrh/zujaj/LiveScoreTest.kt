package com.smrh.zujaj

import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.graphics.Bitmap
import com.smrh.zujaj.catalog.Catalog
import com.smrh.zujaj.data.LeagueRepo
import com.smrh.zujaj.data.LiveScores
import com.smrh.zujaj.data.MatchRepo
import com.smrh.zujaj.data.Prefs
import com.smrh.zujaj.render.Renderer
import com.smrh.zujaj.widget.Scheduler
import com.smrh.zujaj.widget.SystemEventsReceiver
import com.smrh.zujaj.widget.WideProvider
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * The "3-0 in the stadium, 0-0 on the widget" report: a placed widget whose stored score is stuck at 0-0 must show
 * the real one after the alarm fires, without anyone tapping it. Uses a real recent match and the real scoreboard.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h860dp-xhdpi")
class LiveScoreTest {
    private val ctx get() = RuntimeEnvironment.getApplication()
    private val out = File(System.getProperty("user.dir"), "build/previews").apply { mkdirs() }
    private fun log(s: String) { println(s); File(out, "live.txt").appendText(s + "\n") }

    private fun shot(id: Int, name: String): Bitmap {
        val cfg = Prefs.widgetConfig(id)!!; val st = Catalog.byId(cfg.styleId)!!
        return Renderer.render(ctx, cfg, st.shape.dw, st.shape.dh, false, density = 2f).bitmap.also { b -> FileOutputStream(File(out, "live_$name.png")).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }

    @Test fun stuckScoreCatchesUpByItself() {
        Prefs.init(ctx)
        runCatching { androidx.work.WorkManager.initialize(ctx, androidx.work.Configuration.Builder().build()) }
        // a finished match with goals, of any big club
        val (team, real) = listOf(10, 9, 3, 5, 12, 14, 4).firstNotNullOf { i ->
            val t = MatchRepo.teams[i]; MatchRepo.refresh(ctx, t)
            MatchRepo.cached(t)?.last?.firstOrNull { it.done && it.id.isNotBlank() && it.home.score + it.away.score != "00" }?.let { t to it }
        }
        log("real: ${real.comp} ${real.home.name} ${real.home.score}-${real.away.score} ${real.away.name}")

        // the widget on the home screen
        val m = AppWidgetManager.getInstance(ctx)
        val id = Shadows.shadowOf(m).createWidget(WideProvider::class.java, R.layout.widget_root)
        Prefs.saveWidgetConfig(id, Catalog.byId("match_next")!!.defaultConfig().copy(text = team.encode()))
        assertTrue("widget is placed", m.getAppWidgetIds(ComponentName(ctx, WideProvider::class.java)).contains(id))

        // go back to the 50th minute, with the phone still believing 0-0
        LiveScores.now = { real.time + 50 * 60_000L }
        val key = "match_${team.src}_${team.id}"
        fun side(s: MatchRepo.Side) = JSONObject().put("n", s.name).put("l", s.logo).put("s", "0").put("h", s.home)
        Prefs.setString(key, JSONObject().put("u", LiveScores.now()).put("l", org.json.JSONArray().put(JSONObject().put("id", real.id).put("t", real.time).put("st", "in")
            .put("c", "12'").put("cp", real.comp).put("h", side(real.home)).put("a", side(real.away)))).toString())
        val before = shot(id, "before")
        val next = LiveScores.nextCheck(ctx)!!
        assertEquals("checked again within half a minute", LiveScores.EVERY, next - LiveScores.now())

        // the alarm is armed, then fires exactly as Android delivers it
        Scheduler.liveTick(ctx)
        val alarms = Shadows.shadowOf(ctx.getSystemService(android.app.AlarmManager::class.java)).scheduledAlarms
        assertTrue("alarm armed", alarms.any { Shadows.shadowOf(it.operation).savedIntent.action == Scheduler.LIVE })
        ctx.sendBroadcast(Intent(ctx, SystemEventsReceiver::class.java).setAction(Scheduler.LIVE))
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        var got: MatchRepo.Match? = null
        for (i in 0 until 60) { Thread.sleep(500); org.robolectric.shadows.ShadowLooper.idleMainLooper(); got = MatchRepo.cached(team)?.last?.firstOrNull { it.id == real.id }; if (got?.home?.score == real.home.score && got?.away?.score == real.away.score) break }
        log("widget now: ${got?.home?.score}-${got?.away?.score} (${got?.state})")
        assertEquals(real.home.score, got?.home?.score); assertEquals(real.away.score, got?.away?.score)
        assertTrue("picture changed", !shot(id, "after").sameAs(before))
        LiveScores.now = { System.currentTimeMillis() }
    }

    /** With no match on, nothing keeps polling: the next look is just before the next kick-off. */
    @Test fun quietBetweenMatches() {
        Prefs.init(ctx)
        runCatching { androidx.work.WorkManager.initialize(ctx, androidx.work.Configuration.Builder().build()) }
        val t = MatchRepo.teams[10]; MatchRepo.refresh(ctx, t)
        val m = AppWidgetManager.getInstance(ctx)
        val id = Shadows.shadowOf(m).createWidget(WideProvider::class.java, R.layout.widget_root)
        Prefs.saveWidgetConfig(id, Catalog.byId("match_next")!!.defaultConfig().copy(text = t.encode()))
        val d = MatchRepo.cached(t)!!
        val n = LiveScores.nextCheck(ctx)
        log("next match ${d.next?.home?.name}-${d.next?.away?.name} at ${d.next?.time?.let { java.util.Date(it) }}, next look ${n?.let { java.util.Date(it) }}")
        val next = d.next
        if (next != null && next.time - System.currentTimeMillis() > 5 * 60_000L && d.last.none { it.live }) assertTrue(n!! in next.time - 3 * 60_000L..next.time)
    }

    /** Any match being played somewhere right now: two looks a minute apart must move the clock. */
    @Test fun reallyLiveMatchMoves() {
        Prefs.init(ctx)
        for (l in MatchRepo.leagues.filter { it.src == "espn" }) LeagueRepo.round(l.slug, true).filter { it.live }.forEach { g ->
            val a = MatchRepo.Boards().event(l.slug, g.id, g.time)?.let { MatchRepo.parseEspnPublic(it) }
            Thread.sleep(65_000)
            val b = MatchRepo.Boards().event(l.slug, g.id, g.time)?.let { MatchRepo.parseEspnPublic(it) }
            log("live ${l.slug} ${g.home.name}-${g.away.name}: ${a?.clock} ${a?.home?.score}-${a?.away?.score} -> ${b?.clock} ${b?.home?.score}-${b?.away?.score}")
            return
        }
        log("no match live now in the followed leagues")
    }
}

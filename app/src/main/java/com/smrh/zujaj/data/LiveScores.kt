package com.smrh.zujaj.data

import android.content.Context
import com.smrh.zujaj.widget.WidgetUpdater

/**
 * Keeps football widgets on the live score. While a followed match is on (or about to start) the competition's
 * scoreboard is read every half minute: one small request per competition, not the whole schedule. It is driven by a
 * non-waking alarm ([com.smrh.zujaj.widget.Scheduler.liveTick]), so nothing runs while the screen is off and the
 * score is refreshed the moment the phone wakes.
 */
object LiveScores {
    const val EVERY = 30_000L
    private const val BEFORE = 2 * 60_000L
    private const val AFTER = 4 * 3600_000L

    /** The clock (replaced in the tests, to replay a finished match). */
    @Volatile var now: () -> Long = { System.currentTimeMillis() }

    /** On now, or due to be: the only matches worth asking about every half minute. */
    fun hot(m: MatchRepo.Match): Boolean = !m.done && now() - m.time in -BEFORE..AFTER

    private fun placed(ctx: Context) = WidgetUpdater.allIds(ctx).mapNotNull { Prefs.widgetConfig(it) }
        .filter { it.styleId.startsWith("match_") || it.styleId.startsWith("sport_") }
    private fun teams(ctx: Context) = placed(ctx).filter { it.styleId !in MatchRepo.leagueStyles }.map { MatchRepo.teamOf(it) }.distinctBy { it.src + it.id }
    private fun rounds(ctx: Context) = placed(ctx).filter { it.styleId == "sport_round" }.map { MatchRepo.leagueOf(it) }.distinct().filter { LeagueRepo.espn(it) }
    private fun matches(ctx: Context): List<MatchRepo.Match> =
        teams(ctx).flatMap { t -> MatchRepo.cached(t)?.let { listOfNotNull(it.next) + it.last } ?: emptyList() } + rounds(ctx).flatMap { LeagueRepo.round(it, false) }

    /** When to look again: soon while a match is on, else just before the next kick-off; null = nothing to follow. */
    fun nextCheck(ctx: Context): Long? {
        val ms = matches(ctx)
        val t = now()
        if (ms.any { hot(it) }) return t + EVERY
        return ms.filter { !it.done && it.time - BEFORE > t }.minOfOrNull { it.time - BEFORE + 5_000 }
    }

    @Volatile private var lastPoll = 0L
    @Volatile private var lastLook = 0L
    /** Cheap check for the busy 5-second tick: is a poll due? */
    fun due(ctx: Context): Boolean {
        val t = System.currentTimeMillis()
        if (t - lastPoll < EVERY - 2_000 || t - lastLook < 20_000) return false
        lastLook = t
        return matches(ctx).any { hot(it) }
    }

    /** Reads the live scores and redraws the football widgets when anything changed. Blocking. */
    @Synchronized
    fun poll(ctx: Context, force: Boolean = false): Boolean {
        val t = System.currentTimeMillis()
        if (!force && t - lastPoll < 15_000) return false
        lastPoll = t
        var changed = false; var finished = false
        val boards = MatchRepo.Boards()
        for (team in teams(ctx)) {
            val d = MatchRepo.cached(team) ?: continue
            if ((listOfNotNull(d.next) + d.last).none { hot(it) }) continue
            if (team.src != "espn") {
                // the Egyptian league's free source has no live feed: ask it again every 3 minutes for the result
                if (t - d.updated > 3 * 60_000L) changed = MatchRepo.refresh(ctx, team) || changed
                continue
            }
            val n = MatchRepo.withLive(d, boards) ?: continue
            if (n.last != d.last || n.next != d.next) changed = true
            if (n.last.any { m -> m.done && d.last.none { it.id == m.id && it.done } }) finished = true
            // goals and cards of the match on now
            n.last.firstOrNull { it.live }?.let { m ->
                if (placed(ctx).any { c -> (c.styleId.contains("events") || c.styleId.contains("card")) && MatchRepo.teamOf(c).id == team.id } && m.id.isNotBlank()) {
                    val slug = MatchRepo.slugOf(m.comp, team.league)
                    val before = LeagueRepo.events(slug, m.id, false)
                    if (LeagueRepo.events(slug, m.id, true) != before) changed = true
                }
            }
        }
        for (lg in rounds(ctx)) {
            val before = LeagueRepo.round(lg, false)
            if (before.none { hot(it) }) continue
            val after = LeagueRepo.liveRound(lg, boards)
            if (after != before) changed = true
            if (after.count { it.done } > before.count { it.done }) finished = true
        }
        if (changed) WidgetUpdater.updateWhere(ctx) { it.id.startsWith("match_") || it.id.startsWith("sport_") }
        // full time: the table, the scorers and the next fixture change too
        if (finished) { LeagueRepo.expireTables(); runCatching { com.smrh.zujaj.widget.Scheduler.refreshNow(ctx) } }
        return changed
    }
}

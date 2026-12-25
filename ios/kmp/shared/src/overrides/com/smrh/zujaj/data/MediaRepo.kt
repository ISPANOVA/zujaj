package com.smrh.zujaj.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap

data class MediaState(val title: String, val artist: String, val pkg: String, val playing: Boolean, val duration: Long, val position: Long, val art: Bitmap?, val real: Boolean) {
    val progress: Float get() = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
}
/** Apple Music only: iOS shows other apps' music to itself alone. */
object MediaRepo {
    private var art: Pair<String, Bitmap?>? = null
    fun hasAccess(ctx: Context) = zcompat.Music.allowed()
    fun current(ctx: Context): MediaState {
        val s = zcompat.Music.now() ?: return MediaState("Midnight Drive", "Zujaj", "", false, 212_000, 84_000, null, false)
        if (art?.first != s.key) art = s.key to zcompat.Music.art()?.let { Bitmap.fromEncoded(it) }
        return MediaState(s.title, s.artist, "music", s.playing, s.length, s.at, art?.second, true)
    }
    fun cachedArt(ctx: Context): Bitmap? = art?.second
    fun command(ctx: Context, cmd: String) = zcompat.Music.command(cmd)
    fun launchIntent(ctx: Context): Intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("music://"))
}

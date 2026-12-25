@file:Suppress("unused", "UNUSED_PARAMETER")
package android.media
/** iOS doesn't let an app read or change the ringer; the volume buttons open the player. */
class AudioManager {
    val ringerMode = RINGER_MODE_NORMAL
    fun getStreamVolume(s: Int) = 5
    fun getStreamMaxVolume(s: Int) = 10
    companion object { const val RINGER_MODE_SILENT = 0; const val RINGER_MODE_VIBRATE = 1; const val RINGER_MODE_NORMAL = 2; const val STREAM_MUSIC = 3 }
}

@file:Suppress("unused")
package zcompat

import kotlinx.cinterop.*
import platform.CoreLocation.*
import platform.Foundation.*
import platform.MediaPlayer.*
import platform.UIKit.*
import platform.UserNotifications.*
import platform.darwin.*
import kotlin.concurrent.Volatile

/* What the phone itself knows: battery, place, music, notifications. Usable from the app and from the widgets. */

fun device(): Device {
    val d = UIDevice.currentDevice; d.batteryMonitoringEnabled = true
    val a = NSFileManager.defaultManager.attributesOfFileSystemForPath(NSHomeDirectory(), null)
    fun n(k: String?) = (a?.get(k) as? NSNumber)?.longLongValue ?: 0L
    val ram = NSProcessInfo.processInfo.physicalMemory.toLong()
    val free = memScoped { val s = alloc<vm_statistics64>(); val c = alloc<UIntVar>(); c.value = (sizeOf<vm_statistics64>() / 4).toUInt()
        if (host_statistics64(mach_host_self(), HOST_VM_INFO64, s.ptr.reinterpret(), c.ptr) == 0) (s.free_count.toLong() + s.inactive_count.toLong()) * 16384L else 0L }
    val lv = d.batteryLevel
    return Device(if (lv < 0) 100 else (lv * 100 + 0.5f).toInt(), d.batteryState == UIDeviceBatteryState.UIDeviceBatteryStateCharging || d.batteryState == UIDeviceBatteryState.UIDeviceBatteryStateFull,
        n(NSFileSystemSize), n(NSFileSystemFreeSize), ram, free, NSProcessInfo.processInfo.systemUptime.toLong())
}

object Place {
    private val m by lazy { CLLocationManager() }
    private var asker: ((Boolean) -> Unit)? = null
    private val delegate = object : NSObject(), CLLocationManagerDelegateProtocol {
        override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) { if (manager.authorizationStatus != kCLAuthorizationStatusNotDetermined) { val a = asker; asker = null; if (allowed()) manager.startUpdatingLocation(); a?.invoke(allowed()) } }
        override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) { manager.stopUpdatingLocation() }
        override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {}
    }
    fun allowed() = m.authorizationStatus.let { it == kCLAuthorizationStatusAuthorizedWhenInUse || it == kCLAuthorizationStatusAuthorizedAlways }
    /** On the main thread. */
    fun ask(done: (Boolean) -> Unit) {
        m.delegate = delegate; m.desiredAccuracy = kCLLocationAccuracyKilometer
        if (allowed()) { m.startUpdatingLocation(); done(true) } else if (m.authorizationStatus == kCLAuthorizationStatusNotDetermined) { asker = done; m.requestWhenInUseAuthorization() }
        else { done(false); Host.open("app-settings:") }
    }
    /** The last known position; waits a moment for the first one. Off the main thread. */
    fun now(): Pair<Double, Double>? {
        if (!allowed()) return null
        dispatch_async(dispatch_get_main_queue()) { m.delegate = delegate; m.desiredAccuracy = kCLLocationAccuracyKilometer; m.startUpdatingLocation() }
        repeat(if (NSThread.isMainThread) 1 else 40) { m.location?.let { l -> return l.coordinate.useContents { latitude to longitude } }; if (!NSThread.isMainThread) NSThread.sleepForTimeInterval(0.2) }
        return null
    }
    fun city(lat: Double, lng: Double, lang: String): String? {
        var out: String? = null; val sem = dispatch_semaphore_create(0)
        CLGeocoder().reverseGeocodeLocation(CLLocation(lat, lng), NSLocale(lang)) { l, _ -> val p = l?.firstOrNull() as? CLPlacemark; out = p?.locality ?: p?.subAdministrativeArea ?: p?.administrativeArea; dispatch_semaphore_signal(sem) }
        dispatch_semaphore_wait(sem, dispatch_time(DISPATCH_TIME_NOW, 6_000_000_000)); return out
    }
}

/** What plays in Apple Music (iOS keeps the other players to themselves). */
object Music {
    fun allowed() = MPMediaLibrary.authorizationStatus() == MPMediaLibraryAuthorizationStatusAuthorized
    fun ask(done: (Boolean) -> Unit) = MPMediaLibrary.requestAuthorization { s -> dispatch_async(dispatch_get_main_queue()) { done(s == MPMediaLibraryAuthorizationStatusAuthorized) } }
    private val p get() = MPMusicPlayerController.systemMusicPlayer
    class Song(val title: String, val artist: String, val length: Long, val at: Long, val playing: Boolean, val key: String)
    fun now(): Song? { if (!allowed()) return null; val i = p.nowPlayingItem ?: return null
        return Song(i.title ?: "—", i.artist ?: "", (i.playbackDuration * 1000).toLong(), (p.currentPlaybackTime.takeIf { !it.isNaN() } ?: 0.0).times(1000).toLong(), p.playbackState == MPMusicPlaybackState.MPMusicPlaybackStatePlaying, i.persistentID.toString()) }
    fun art(): ByteArray? = p.nowPlayingItem?.artwork?.imageWithSize(platform.CoreGraphics.CGSizeMake(300.0, 300.0))?.let { UIImageJPEGRepresentation(it, 0.9) }?.toBytes()
    fun command(c: String) { when (c) { "play_pause" -> if (p.playbackState == MPMusicPlaybackState.MPMusicPlaybackStatePlaying) p.pause() else p.play(); "next" -> p.skipToNextItem(); "prev" -> p.skipToPreviousItem()
        "shuffle" -> p.shuffleMode = if (p.shuffleMode == MPMusicShuffleMode.MPMusicShuffleModeOff) MPMusicShuffleMode.MPMusicShuffleModeSongs else MPMusicShuffleMode.MPMusicShuffleModeOff
        "repeat" -> p.repeatMode = if (p.repeatMode == MPMusicRepeatMode.MPMusicRepeatModeNone) MPMusicRepeatMode.MPMusicRepeatModeAll else MPMusicRepeatMode.MPMusicRepeatModeNone } }
}
private fun NSData.toBytes(): ByteArray { val n = length.toInt(); val o = ByteArray(n); if (n > 0) o.usePinned { platform.posix.memcpy(it.addressOf(0), bytes, length) }; return o }

object Notes {
    @Volatile private var ok = false
    private val c get() = UNUserNotificationCenter.currentNotificationCenter()
    fun allowed() = ok
    fun check() = c.getNotificationSettingsWithCompletionHandler { s -> ok = s?.authorizationStatus == UNAuthorizationStatusAuthorized }
    fun ask(done: (Boolean) -> Unit) = c.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { y, _ -> ok = y; dispatch_async(dispatch_get_main_queue()) { done(y) } }
    private fun content(t: String, b: String, open: String) = UNMutableNotificationContent().apply { setTitle(t); setBody(b); setSound(UNNotificationSound.defaultSound); setUserInfo(mapOf<Any?, Any?>("open" to open)) }
    /** Hands the coming reminders of one kind to iOS, replacing the earlier ones. */
    fun plan(group: String, list: List<Triple<Long, String, String>>) {
        c.removePendingNotificationRequestsWithIdentifiers((0 until 40).map { "$group$it" })
        val now = System.currentTimeMillis()
        list.take(40).forEachIndexed { i, (at, t, b) -> c.addNotificationRequest(UNNotificationRequest.requestWithIdentifier("$group$i", content(t, b, "home"), UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(((at - now) / 1000.0).coerceAtLeast(1.0), false)), null) }
    }
    fun now(id: Int, title: String, body: String, open: String) = c.addNotificationRequest(UNNotificationRequest.requestWithIdentifier("n$id", content(title, body, open), UNTimeIntervalNotificationTrigger.triggerWithTimeInterval(1.0, false)), null)
}

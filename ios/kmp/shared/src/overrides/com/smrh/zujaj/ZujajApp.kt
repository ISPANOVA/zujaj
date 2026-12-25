package com.smrh.zujaj

import android.content.Context
import com.smrh.zujaj.billing.Billing
import com.smrh.zujaj.data.Prefs
import com.smrh.zujaj.remote.Flags
import com.smrh.zujaj.widget.Scheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.launch

/** Everything the app switches on when it starts. */
object ZujajApp {
    private var up = false
    fun start(ctx: Context) {
        if (up) return; up = true
        Prefs.init(ctx); Flags.init(ctx); Billing.init(ctx)
        com.smrh.zujaj.ads.Ads.init(ctx); com.smrh.zujaj.ads.AdUnlock.init(ctx)
        runCatching { Scheduler.ensure(ctx) }
        CoroutineScope(Dispatchers.IO).launch { com.smrh.zujaj.remote.Codes.revalidate(ctx); com.smrh.zujaj.remote.Codes.watch(ctx) }
    }
}
/** The last crash, kept in a private file; offered for sending at the next start. */
object CrashLog {
    var lastIntent = ""
    fun file() = java.io.File("/zujaj/files/last_crash.txt")
    fun take(ctx: Context): String? { val f = file(); if (!f.exists()) return null; return runCatching { f.readText() }.getOrNull().also { f.delete() } }
}

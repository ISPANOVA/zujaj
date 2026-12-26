package com.smrh.zujaj.billing

import android.app.Activity
import android.content.Context
import com.smrh.zujaj.data.Prefs
import com.smrh.zujaj.widget.WidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class Plan(val productId: String) { MONTHLY("zujaj_pro_monthly"), YEARLY("zujaj_pro_yearly"), LIFETIME("zujaj_pro_lifetime") }
const val WALL_PRODUCT = "zujaj_wallpapers_lifetime"
const val WALL_MONTHLY = "zujaj_wall_monthly"
const val WALL_YEARLY = "zujaj_wall_yearly"
val WALL_IDS = setOf(WALL_PRODUCT, WALL_MONTHLY, WALL_YEARLY)
data class WallPlan(val id: String, val price: String)
data class PlanPrice(val plan: Plan, val price: String, val trial: Boolean)

/** The App Store side lives in Swift (StoreKit 2, Store.swift); it plugs itself in here. */
object StoreLink {
    /** asks for the products; answers with id, price, has a free trial */
    var load: ((id: String, price: String, trial: Boolean) -> Unit) -> Unit = {}
    /** buys; answers "ok", "pending", "cancel" or "error" */
    var buy: (id: String, (String) -> Unit) -> Unit = { _, d -> d("error") }
    /** the products owned right now */
    var owned: ((List<String>) -> Unit) -> Unit = {}
    /** a copy installed outside the App Store: nothing can be bought in it, so Settings has a switch to try Pro */
    var trialBuild = false
}

object Billing {
    private val _prices = MutableStateFlow<Map<Plan, PlanPrice>>(emptyMap())
    val prices: StateFlow<Map<Plan, PlanPrice>> = _prices
    private val _pro = MutableStateFlow(false)
    val pro: StateFlow<Boolean> = _pro
    private val _wallPlans = MutableStateFlow<Map<String, WallPlan>>(emptyMap())
    val wallPlans: StateFlow<Map<String, WallPlan>> = _wallPlans
    private val _wall = MutableStateFlow(false)
    val wall: StateFlow<Boolean> = _wall
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message
    fun refreshWall() { _wall.value = Prefs.wallOwned }
    fun consumeMessage() { _message.value = null }
    fun init(ctx: Context) {
        // earlier trial copies opened Pro by themselves: it is off again until the user turns it on
        if (StoreLink.trialBuild && Prefs.getString("trial_real") != "1") { Prefs.purchasedPro = false; Prefs.purchasedWall = false; Prefs.setString("trial_real", "1") }
        _pro.value = Prefs.isPro; _wall.value = Prefs.wallOwned
        if (StoreLink.trialBuild) return
        StoreLink.load { id, price, trial -> Plan.entries.firstOrNull { it.productId == id }?.let { _prices.value += it to PlanPrice(it, price, trial) } ?: run { _wallPlans.value += id to WallPlan(id, price) } }
        restore()
    }
    /** the switch in the Settings of a trial copy */
    fun tryPro(on: Boolean) { if (!StoreLink.trialBuild) return; Prefs.purchasedPro = on; Prefs.purchasedWall = on; refreshPro() }
    fun recheck() = restore()
    fun restore() { if (!StoreLink.trialBuild) StoreLink.owned { apply(it) } }
    private fun apply(ids: List<String>) {
        val pro = ids.firstOrNull { it !in WALL_IDS }; Prefs.proPlan = pro ?: ""; Prefs.purchasedPro = pro != null
        val w = ids.any { it in WALL_IDS }; if (Prefs.purchasedWall != w) Prefs.purchasedWall = w
        refreshPro()
    }
    fun refreshPro() { _wall.value = Prefs.wallOwned; val now = Prefs.isPro; val ch = _pro.value != now; _pro.value = now; if (ch) WidgetUpdater.updateAll(zcompat.Host.context) }
    private fun start(id: String): Boolean { StoreLink.buy(id) { r -> when (r) { "ok" -> { restore(); _message.value = if (id in WALL_IDS) "wall_ok" else "pro_ok" }; "cancel" -> {}; else -> _message.value = r } }; return true }
    fun buyWall(activity: Activity, id: String) = id in _wallPlans.value && start(id)
    fun buy(activity: Activity, plan: Plan) = plan in _prices.value && start(plan.productId)
}

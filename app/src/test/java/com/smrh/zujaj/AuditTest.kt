package com.smrh.zujaj

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.smrh.zujaj.data.Prefs
import com.smrh.zujaj.ui.Nav
import com.smrh.zujaj.ui.Root
import com.smrh.zujaj.ui.Screen
import com.smrh.zujaj.ui.ZujajTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Design audit: walks the app's screens and lists every control that is too small to tap (48dp) or has no
 * name for the screen reader; takes a picture of each. The report is previews/audit*.txt.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h860dp-xhdpi")
open class AuditTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()
    open val tag = ""
    open val langs = listOf("ar", "en")
    open val names: Set<String>? = null

    @Test
    fun audit() {
        Prefs.init(rule.activity)
        Prefs.setString("onboarded", "1")
        val out = File(System.getProperty("user.dir"), "build/previews").apply { mkdirs() }
        val screens = listOf(
            "home" to Screen.Home, "tab1" to Screen.Home, "tab2" to Screen.Home, "tab3" to Screen.Home,
            "cat_sport" to Screen.Category("SPORT"), "cat_clock" to Screen.Category("CLOCK"),
            "ed_team" to Screen.Editor("sport_fixtures"), "ed_league" to Screen.Editor("sport_table"), "ed_xl" to Screen.Editor("sport_myteam_xl"),
            "ed_clock" to Screen.Editor("clock_dots"), "ed_prayer" to Screen.Editor("prayer_grid"), "ed_couple" to Screen.Editor("couple_wide"),
            "ed_colours" to Screen.Editor("prayer_grid"), "ed_back" to Screen.Editor("prayer_grid"), "ed_text" to Screen.Editor("digital_stacked"),
            "settings" to Screen.Settings, "paywall" to Screen.Paywall, "tutorial" to Screen.Tutorial, "search" to Screen.Search,
            "gallery" to Screen.Gallery, "sets" to Screen.Sets, "set_desert" to Screen.SetDetail("desert"), "wallpapers" to Screen.Wallpapers,
            "about" to Screen.About, "media" to Screen.MediaAccess,
        ).filter { names == null || it.first in names!! }
        rule.mainClock.autoAdvance = false
        val nav = Nav(Screen.Home)
        // keyed on the language like the real activity, so Arabic is laid out right to left
        rule.setContent { val v by Prefs.version.collectAsState(); androidx.compose.runtime.key(v.coerceAtMost(0), Prefs.uiLang) { ZujajTheme { Root(nav) } } }
        val rep = StringBuilder()
        val seen = HashSet<String>()
        for (lang in langs) for ((name, s) in screens) {
            rule.runOnUiThread {
                Prefs.appLanguage = lang
                com.smrh.zujaj.ui.editorStartTab = when (name) { "ed_colours" -> 1; "ed_back" -> 2; "ed_text" -> 3; else -> 0 }
                com.smrh.zujaj.ui.homeStartTab = when (name) { "tab1" -> 1; "tab2" -> 2; "tab3" -> 3; else -> 0 }
                nav.reset(s)
            }
            repeat(4) { rule.mainClock.advanceTimeBy(400); Thread.sleep(500) }
            runCatching {
                val d = rule.activity.resources.displayMetrics.density
                rule.onAllNodes(hasClickAction()).fetchSemanticsNodes(false).forEach { n ->
                    val t = n.touchBoundsInRoot; val b = n.boundsInRoot
                    if (b.width <= 0f || b.height <= 0f) return@forEach
                    val label = nameOf(n)
                    val w = (t.width / d).toInt(); val h = (t.height / d).toInt()
                    val vis = "${(b.width / d).toInt()}x${(b.height / d).toInt()}"
                    val id = "$name|$label|$vis"
                    if (label.isBlank() && seen.add("L$id")) rep.append("NO-NAME  $lang $name  $vis at ${(b.left / d).toInt()},${(b.top / d).toInt()}\n")
                    if ((w < 47 || h < 47) && seen.add("S$id")) rep.append("SMALL    $lang $name  touch ${w}x$h drawn $vis  '${label.take(40)}'\n")
                }
            }.onFailure { rep.append("ERR $name $it\n") }
            rule.runOnUiThread {
                val v = rule.activity.window.decorView
                val b = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
                v.draw(android.graphics.Canvas(b))
                FileOutputStream(File(out, "au${tag}_${name}_$lang.png")).use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
            File(out, "audit$tag.txt").writeText(rep.toString())
        }
    }

    private fun nameOf(n: SemanticsNode): String {
        val c = n.config
        return ((c.getOrNull(SemanticsProperties.ContentDescription) ?: emptyList()) + (c.getOrNull(SemanticsProperties.Text)?.map { it.text } ?: emptyList()) +
            listOfNotNull(c.getOrNull(SemanticsProperties.EditableText)?.text, c.getOrNull(SemanticsActions.OnClick)?.label)).joinToString(" ").trim()
    }
}

/** The same walk on a small phone with the biggest text size: nothing may be cut off. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class, qualifiers = "w360dp-h640dp-xhdpi")
class AuditTestBig : AuditTest() {
    override val tag = "_big"
    override val langs = listOf("ar")
    init { RuntimeEnvironment.setFontScale(1.5f) }
}

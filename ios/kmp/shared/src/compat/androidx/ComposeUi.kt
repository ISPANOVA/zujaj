@file:Suppress("unused")
package androidx.compose.ui.platform

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf

/** The one activity, so `ctx as? Activity` keeps working. */
val LocalContext = staticCompositionLocalOf<android.content.Context> { android.app.TheActivity }
val LocalConfiguration = compositionLocalOf { android.content.res.Configuration() }

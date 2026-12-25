@file:Suppress("unused")
package androidx.activity.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.activity.result.contract.ActivityResultContract

class Launcher<I, O>(private val c: ActivityResultContract<I, O>, private val cb: () -> (O) -> Unit) { fun launch(i: I) = c.run(i) { cb()(it) } }
@Composable fun <I, O> rememberLauncherForActivityResult(contract: ActivityResultContract<I, O>, onResult: (O) -> Unit): Launcher<I, O> { val r by rememberUpdatedState(onResult); return remember { Launcher(contract) { r } } }
@Composable fun BackHandler(enabled: Boolean = true, onBack: () -> Unit) = androidx.compose.ui.backhandler.BackHandler(enabled, onBack)

package com.smrh.zujaj.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider

/** Dialogs leave softly too: the system plays this when the window closes, whatever closed it. */
@Composable
fun DialogMotion() {
    val v = LocalView.current
    SideEffect { (v.parent as? DialogWindowProvider)?.window?.setWindowAnimations(com.smrh.zujaj.R.style.ZDialogMotion) }
}

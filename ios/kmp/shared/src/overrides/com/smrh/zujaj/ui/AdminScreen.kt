package com.smrh.zujaj.ui

import androidx.compose.runtime.Composable

/** The control panel stays on Android: Apple refuses apps with hidden screens. */
@Composable fun AdminScreen(nav: Nav) { androidx.compose.runtime.LaunchedEffect(Unit) { nav.back() } }

package androidx.compose.ui.res

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter

@Composable fun painterResource(id: Int): Painter = rememberVectorPainter(com.smrh.zujaj.R.vector(id))
fun colorResource(id: Int): Color = Color(com.smrh.zujaj.R.colors.getValue(id))

package com.handscript.app.auth

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.handscript.app.R
import com.handscript.app.presentation.studio.tr

@Composable
internal fun GoogleLoginButton(enabled: Boolean, onClick: (Context) -> Unit) {
    if (!GoogleLogin.enabled) return
    val context = LocalContext.current
    val font = remember { FontFamily(Font(R.font.google_sans_medium, FontWeight.Medium)) }
    OutlinedButton(
        onClick = { onClick(context) },
        modifier = Modifier.heightIn(min = 48.dp),
        enabled = enabled,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Color.White, contentColor = Color(0xFF1F1F1F),
            disabledContainerColor = Color.White, disabledContentColor = Color(0xFF747775)
        ),
        border = BorderStroke(1.dp, Color(0xFF747775))
    ) {
        Image(painterResource(R.drawable.google_signin_g), contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(tr("Mit Google fortfahren", "Continue with Google"), fontFamily = font, fontWeight = FontWeight.Medium,
            fontSize = 14.sp, lineHeight = 20.sp, letterSpacing = 0.sp)
    }
}

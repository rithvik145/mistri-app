package com.example.mistri.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val CardShape = RoundedCornerShape(26.dp)
private val PillShape = RoundedCornerShape(50)

/** White rounded card with a thin warm border. */
@Composable
fun Card(modifier: Modifier = Modifier, padding: Int = 18, content: @Composable () -> Unit) {
    Box(
        modifier.fillMaxWidth().clip(CardShape).background(Palette.Card)
            .border(1.5.dp, Palette.Line, CardShape).padding(padding.dp),
    ) { content() }
}

/** The big yellow pill: the one main action on a screen. */
@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
    Button(
        onClick = onClick, enabled = enabled, shape = PillShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = Palette.Yellow, contentColor = Palette.Ink,
            disabledContainerColor = Palette.Yellow.copy(alpha = 0.35f), disabledContentColor = Palette.Ink.copy(alpha = 0.45f),
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        modifier = modifier.fillMaxWidth().height(62.dp),
    ) { ButtonContent(text, icon) }
}

/** White pill with a border: secondary actions. */
@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
    OutlinedButton(
        onClick = onClick, enabled = enabled, shape = PillShape,
        border = BorderStroke(1.5.dp, Palette.Line),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = Palette.Card, contentColor = Palette.Ink,
            disabledContainerColor = Palette.Card, disabledContentColor = Palette.Ink.copy(alpha = 0.35f),
        ),
        modifier = modifier.fillMaxWidth().height(62.dp),
    ) { ButtonContent(text, icon) }
}

@Composable
private fun ButtonContent(text: String, icon: ImageVector?) {
    if (icon != null) { Icon(icon, null, Modifier.size(22.dp)); Spacer(Modifier.width(8.dp)) }
    Text(text, fontSize = 18.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
}

@Composable
fun PageTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, color = Palette.Ink, fontSize = 30.sp, fontWeight = FontWeight.Bold, modifier = modifier.padding(top = 8.dp, bottom = 4.dp))
}

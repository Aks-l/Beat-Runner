package com.bpmrun.core.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Reusable modifier extensions for consistent styling across the app.
 */

/** Glass card background with subtle border. 
 * 
 * @param cornerRadius Corner radius for the card shape.
 * @return Modified [Modifier] with glass card styling.
*/
fun Modifier.glassCard(cornerRadius: Dp = 16.dp): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .shadow(4.dp, shape, ambientColor = Color.Black.copy(0.3f), spotColor = Color.Black.copy(0.3f))
        .clip(shape)
        .background(DarkCard)
        .border(1.dp, GlassBorder, shape)
}

/** Primary gradient background (orange). 
 * 
 * @param cornerRadius Corner radius for the gradient shape.
 * @return Modified [Modifier] with primary gradient styling.
*/
fun Modifier.primaryGradient(cornerRadius: Dp = 16.dp): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .shadow(8.dp, shape, ambientColor = PrimaryOrange.copy(0.3f), spotColor = PrimaryOrange.copy(0.3f))
        .clip(shape)
        .background(Brush.linearGradient(listOf(PrimaryOrange, PrimaryCoral)))
}

/** Secondary gradient background (teal). 
 * 
 * @param cornerRadius Corner radius for the gradient shape.
 * @return Modified [Modifier] with secondary gradient styling.
*/
fun Modifier.secondaryGradient(cornerRadius: Dp = 16.dp): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .shadow(6.dp, shape, ambientColor = SecondaryCyan.copy(0.2f), spotColor = SecondaryCyan.copy(0.2f))
        .clip(shape)
        .background(Brush.linearGradient(listOf(SecondaryCyan, SecondaryTeal)))
}

/** Circular button style. 
 * 
 * @param color Background color for the button.
 * @return Modified [Modifier] with circular button styling.
*/
fun Modifier.circleButton(color: Color = DarkCard): Modifier = this
    .shadow(4.dp, CircleShape, ambientColor = Color.Black.copy(0.2f), spotColor = Color.Black.copy(0.2f))
    .clip(CircleShape)
    .background(color)
    .border(1.dp, GlassBorder, CircleShape)

/** Circular gradient button.
 * 
 * @param colors List of colors for the gradient.
 * @return Modified [Modifier] with circular gradient button styling.
*/
fun Modifier.circleGradientButton(colors: List<Color> = listOf(PrimaryOrange, PrimaryCoral)): Modifier = this
    .shadow(6.dp, CircleShape, ambientColor = colors.first().copy(0.3f), spotColor = colors.first().copy(0.3f))
    .clip(CircleShape)
    .background(Brush.linearGradient(colors))

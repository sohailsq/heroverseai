package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Corner scale.
 *
 * Posters and cards stay comparatively tight (12-18dp) so artwork reads as
 * printed key art; sheets and the floating nav go much rounder (28dp) so chrome
 * reads as a separate layer floating above the content.
 */
val HeroVerseShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

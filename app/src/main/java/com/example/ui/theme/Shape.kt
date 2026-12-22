package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Material 3 shape hierarchy for Biruk Taekwondo Academy.
 * Intentionally avoids rounding everything equally:
 * - 12.dp for controls, chips, and input fields
 * - 16.dp–20.dp for tonal surfaces and cards
 * - Full-round exclusively for avatars, pills, and progress indicators
 */
private val BirukShapeTokens = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

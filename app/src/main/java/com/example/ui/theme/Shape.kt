package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Quietie Warm Porcelain Tactile Shape System:
 * - ExtraSmall (10.dp): Dimensional app icons & compact tags
 * - Small (14.dp): Floating selection cards & input fields
 * - Medium (18.dp): Secondary containers & pebble controls
 * - Large (22.dp): Signature Frosted Porcelain Card (Home & Sheets)
 * - ExtraLarge (28.dp): Floating Frosted Bottom Dock & Modal Bottom Sheets
 */
val QuietieShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

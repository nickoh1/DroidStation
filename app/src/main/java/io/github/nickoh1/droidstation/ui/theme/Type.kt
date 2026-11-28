package io.github.nickoh1.droidstation.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Typography = the set of text styles the app uses (sizes, weights).
// "sp" = scale-independent pixels: like dp but also respects the user's
// font-size setting, which is good for accessibility.
//
// We use the system font for now. Sony's console font (SST) is THEIR
// property, so we must not bundle it. A free font (e.g. from Google Fonts)
// can be added later.
val DroidStationTypography = Typography(
    // Big game title shown on the home screen
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 40.sp,
    ),
    // Section headers / tab labels
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
    ),
    // Normal body text (descriptions)
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    // Small labels (clock, hints)
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
    ),
)

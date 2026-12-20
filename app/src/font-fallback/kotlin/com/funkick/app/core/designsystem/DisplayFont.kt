package com.funkick.app.core.designsystem

import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.funkick.app.R

/** Fallback when Satoshi isn't installed: the bundled Inter variable font at display weights. */
@OptIn(ExperimentalTextApi::class)
private fun interDisplay(weight: FontWeight) =
    Font(R.font.inter, weight, variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))

internal val DisplayFontFamily = FontFamily(
    interDisplay(FontWeight.Medium),
    interDisplay(FontWeight.Bold),
    interDisplay(FontWeight.Black),
)

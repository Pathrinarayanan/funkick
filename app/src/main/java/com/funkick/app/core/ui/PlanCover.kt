package com.funkick.app.core.ui

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.funkick.app.R
import com.funkick.app.core.designsystem.CoverArt
import com.funkick.app.core.model.Category
import com.funkick.app.core.model.Plan

@Composable
fun PlanCover(plan: Plan, modifier: Modifier = Modifier) {
    val photo = photoFor(plan.venue.name, plan.category, plan.title)
    if (photo == null) CoverArt(plan.category, plan.id.hashCode(), modifier)
    else Image(painterResource(photo), null, modifier.clipToBounds(), contentScale = ContentScale.Crop)
}

/** The photo's average colour, used to tint the page behind it. */
@Composable
fun ambientColor(plan: Plan): Color {
    val resources = LocalContext.current.resources
    val photo = photoFor(plan.venue.name, plan.category, plan.title)
    return remember(photo) {
        if (photo == null) return@remember Color(0xFF6B3A2A)
        val small = BitmapFactory.decodeResource(resources, photo, BitmapFactory.Options().apply { inSampleSize = 16 })
        Color(android.graphics.Bitmap.createScaledBitmap(small, 1, 1, true).getPixel(0, 0))
    }
}

/** A representative photo for places where there's no specific plan yet. */
@Composable
fun CategoryCover(category: Category, modifier: Modifier = Modifier) {
    val photo = when (category) {
        Category.TRIPS -> R.drawable.photo_shore
        Category.CAFE -> R.drawable.photo_coffee
        Category.SPORTS -> R.drawable.photo_football
        Category.EVENTS -> R.drawable.photo_music
        Category.MOVIES -> R.drawable.photo_cinema
        Category.EXPLORE -> R.drawable.photo_mylapore
    }
    Image(painterResource(photo), null, modifier.clipToBounds(), contentScale = ContentScale.Crop)
}

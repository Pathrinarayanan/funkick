package com.funkick.app.core.ui

import com.funkick.app.R
import com.funkick.app.core.model.Category

internal val VenuePhotos = mapOf(
    "Marina Beach Lighthouse" to R.drawable.photo_marina,
    "Elliot's Beach" to R.drawable.photo_elliot,
    "Mahabalipuram Shore Temple" to R.drawable.photo_shore,
    "Pondicherry Promenade" to R.drawable.photo_pondy,
    "Muttukadu Boat House" to R.drawable.photo_kayak,
    "Pulicat Lake Jetty" to R.drawable.photo_pulicat,
    "DakshinaChitra" to R.drawable.photo_heritage,
    "Kapaleeshwarar Temple Tank" to R.drawable.photo_mylapore,
    "Government Museum" to R.drawable.photo_museum,
    "Guindy National Park Gate" to R.drawable.photo_guindy,
    "The Music Academy" to R.drawable.photo_music,
    "Semmozhi Poonga" to R.drawable.photo_garden,
    "Turf Town Arena" to R.drawable.photo_football,
)

internal val CategoryPhotos = mapOf(
    Category.CAFE to R.drawable.photo_coffee,
    Category.MOVIES to R.drawable.photo_cinema,
)

/** A real photo of the place or the activity; null falls back to the drawn cover. */
fun photoFor(venue: String, category: Category, title: String = ""): Int? {
    val words = title.lowercase()
    return when {
        "cycl" in words -> R.drawable.photo_cycling
        "chai" in words -> R.drawable.photo_coffee2
        "coffee" in words -> R.drawable.photo_coffee2
        // A cafe plan is about the cup, except when it's on the beach.
        category == Category.CAFE && venue != "Elliot's Beach" -> R.drawable.photo_coffee
        else -> VenuePhotos[venue] ?: CategoryPhotos[category]
    }
}

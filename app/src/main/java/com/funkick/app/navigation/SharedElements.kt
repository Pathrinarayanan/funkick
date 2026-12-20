package com.funkick.app.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalScreenScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Marks an element that should fly between screens sharing the same [key]. */
@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.sharedKick(key: String): Modifier = composed {
    val shared = LocalSharedScope.current
    val screen = LocalScreenScope.current
    if (shared == null || screen == null) this
    else with(shared) { this@composed.sharedBounds(rememberSharedContentState(key), screen) }
}

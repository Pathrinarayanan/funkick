package com.funkick.app.navigation

import android.app.Activity
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import androidx.navigation.toRoute
import com.funkick.app.AppViewModel
import com.funkick.app.core.data.ThemeMode
import com.funkick.app.core.designsystem.FK
import com.funkick.app.core.designsystem.FunKickTheme
import com.funkick.app.core.designsystem.Motion
import com.funkick.app.feature.account.*
import com.funkick.app.feature.chat.ChatScreen
import com.funkick.app.feature.create.CreateScreen
import com.funkick.app.feature.discover.SearchScreen
import com.funkick.app.feature.entry.*
import com.funkick.app.feature.plan.PlanDetailScreen
import com.funkick.app.feature.plans.ManagePlanScreen
import com.funkick.app.feature.plans.ReviewScreen
import com.funkick.app.feature.profile.UserProfileScreen

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun FunKickRoot(app: AppViewModel = hiltViewModel()) {
    val settings by app.settings.collectAsStateWithLifecycle()
    var splashDone by rememberSaveable { mutableStateOf(false) }
    val dark = when (settings?.theme) {
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        else -> true
    }
    val view = LocalView.current
    // Read during composition so the effect re-runs when the splash finishes.
    val darkIcons = !dark && splashDone
    SideEffect {
        (view.context as? Activity)?.window?.let { window ->
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = darkIcons
                isAppearanceLightNavigationBars = darkIcons
            }
        }
    }
    FunKickTheme(dark) {
        ThemeReveal {
            Box(Modifier.fillMaxSize().background(FK.colors.sand)) {
                settings?.let { current ->
                    val nav = rememberNavController()
                    val actions = remember(nav) { NavActions(nav) }
                    // Fixed for this composition so later setting changes don't rebuild the graph.
                    val start: Any = remember {
                        when {
                            current.signedIn && current.setupDone -> Home
                            current.signedIn -> Setup
                            current.onboarded -> Auth
                            else -> Onboarding
                        }
                    }
                    // The graph builder must stay stable: a new builder rebuilds the graph and loses the back stack.
                    val latest by rememberUpdatedState(current)

                    fun reset(route: Any) = nav.navigate(route) {
                        popUpTo(nav.graph.id) { inclusive = true }
                        launchSingleTop = true
                    }
                    LaunchedEffect(current.signedIn, current.onboarded) {
                        val here = nav.currentDestination?.route.orEmpty()
                        val public = listOf("Onboarding", "Auth").any { here.endsWith(it) }
                        if (!current.signedIn && here.isNotEmpty() && !public) reset(if (current.onboarded) Auth else Onboarding)
                    }

                    SharedTransitionLayout {
                        CompositionLocalProvider(LocalSharedScope provides this) {
                            NavHost(
                                nav, start,
                                enterTransition = { slideInHorizontally(tween(Motion.STANDARD, easing = Motion.EaseOut)) { it / 6 } + fadeIn(tween(Motion.STANDARD)) },
                                exitTransition = { fadeOut(tween(Motion.QUICK)) },
                                popEnterTransition = { fadeIn(tween(Motion.STANDARD)) },
                                popExitTransition = { slideOutHorizontally(tween(Motion.STANDARD)) { it / 6 } + fadeOut(tween(Motion.QUICK)) },
                            ) {
                                screen<Onboarding> { OnboardingScreen { app.onboardingSeen(); reset(Auth) } }
                                screen<Auth> {
                                    AuthScreen {
                                        app.signIn()
                                        reset(if (latest.setupDone) Home else Setup)
                                    }
                                }
                                screen<Setup> {
                                    SetupScreen(app.me) { user -> app.saveProfile(user, finishSetup = true); reset(Home) }
                                }
                                screen<Home> { HomeScreen(actions) }
                                screen<Search> { SearchScreen(actions) }
                                composable<PlanDetail>(deepLinks = listOf(navDeepLink<PlanDetail>(basePath = "funkick://plan"))) { entry ->
                                    // A link must not skip sign-in.
                                    if (latest.signedIn && latest.setupDone) Scoped { entry.toRoute<PlanDetail>().let { PlanDetailScreen(it.id, it.from, actions) } }
                                    else LaunchedEffect(Unit) { reset(if (latest.signedIn) Setup else Auth) }
                                }
                                screen<Create>(enter = {
                                    scaleIn(Motion.settle(), 0.6f, androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.95f)) + fadeIn()
                                }) { CreateScreen(it.toRoute<Create>().planId, actions) }
                                screen<ManagePlan> { ManagePlanScreen(it.toRoute<ManagePlan>().id, actions) }
                                screen<Chat> { ChatScreen(it.toRoute<Chat>().planId, actions) }
                                screen<ReviewCrew> { ReviewScreen(it.toRoute<ReviewCrew>().planId, actions) }
                                screen<UserProfile> { UserProfileScreen(it.toRoute<UserProfile>().id, actions) }
                                screen<Notifications> { NotificationsScreen(actions) }
                                screen<Settings> { SettingsScreen(actions, app) }
                                screen<SafetyCentre> { SafetyScreen(actions) }
                                screen<EditProfile> { EditProfileScreen(actions, app) }
                            }
                        }
                    }
                }
                AnimatedVisibility(!splashDone, enter = EnterTransition.None, exit = fadeOut(tween(Motion.EMPHASIZED))) {
                    SplashOverlay { splashDone = true }
                }
            }
        }
    }
}

private inline fun <reified T : Any> NavGraphBuilder.screen(
    noinline enter: (AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition)? = null,
    noinline content: @Composable (NavBackStackEntry) -> Unit,
) {
    composable<T>(enterTransition = enter?.let { e -> { e() } }) { entry -> Scoped { content(entry) } }
}

@Composable
private fun AnimatedVisibilityScope.Scoped(content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalScreenScope provides this, content = content)

package com.nusaka.app.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute

internal object NavMotion {
    private const val DURATION = 300
    private const val SLIDE = 6

    private fun NavBackStackEntry.isLesson() = destination.hasRoute<AppRoute.Lesson>()
    private fun NavBackStackEntry.isSplash() = destination.hasRoute<AppRoute.Splash>()

    val enter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        when {
            initialState.isSplash() -> fadeIn(tween(300, delayMillis = 150))
            targetState.isLesson() -> slideInVertically(tween(DURATION, easing = LinearOutSlowInEasing)) { it / 4 } + fadeIn(tween(DURATION))
            else -> slideInHorizontally(tween(DURATION, easing = FastOutSlowInEasing)) { it / SLIDE } + fadeIn(tween(DURATION))
        }
    }

    val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        when {
            initialState.isSplash() -> fadeOut(tween(150))
            targetState.isLesson() -> fadeOut(tween(DURATION / 2))
            else -> slideOutHorizontally(tween(DURATION, easing = FastOutSlowInEasing)) { -it / SLIDE } + fadeOut(tween(DURATION / 2))
        }
    }

    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        if (initialState.isLesson()) fadeIn(tween(DURATION))
        else slideInHorizontally(tween(DURATION, easing = FastOutSlowInEasing)) { -it / SLIDE } + fadeIn(tween(DURATION))
    }

    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        if (initialState.isLesson()) slideOutVertically(tween(DURATION, easing = FastOutSlowInEasing)) { it / 4 } + fadeOut(tween(DURATION / 2))
        else slideOutHorizontally(tween(DURATION, easing = FastOutSlowInEasing)) { it / SLIDE } + fadeOut(tween(DURATION / 2))
    }

    val tabEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        fadeIn(tween(210, delayMillis = 90)) + scaleIn(tween(210, delayMillis = 90), initialScale = 0.96f)
    }
    val tabExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = { fadeOut(tween(90)) }
}

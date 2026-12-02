package com.nusaka.app.ui.navigation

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

internal object NavMotion {
    private const val DURATION = 300
    private const val SLIDE = 6

    private val NavBackStackEntry.route get() = destination.route.orEmpty()
    private fun isLesson(route: String) = route.startsWith("lesson/")
    private fun isSplash(route: String) = route == Routes.SPLASH

    val enter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        when {
            isSplash(initialState.route) -> fadeIn(tween(300, delayMillis = 150))
            isLesson(targetState.route) -> slideInVertically(tween(DURATION, easing = LinearOutSlowInEasing)) { it / 4 } + fadeIn(tween(DURATION))
            else -> slideInHorizontally(tween(DURATION, easing = FastOutSlowInEasing)) { it / SLIDE } + fadeIn(tween(DURATION))
        }
    }

    val exit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        when {
            isSplash(initialState.route) -> fadeOut(tween(150))
            isLesson(targetState.route) -> fadeOut(tween(DURATION / 2))
            else -> slideOutHorizontally(tween(DURATION, easing = FastOutSlowInEasing)) { -it / SLIDE } + fadeOut(tween(DURATION / 2))
        }
    }

    val popEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        if (isLesson(initialState.route)) fadeIn(tween(DURATION))
        else slideInHorizontally(tween(DURATION, easing = FastOutSlowInEasing)) { -it / SLIDE } + fadeIn(tween(DURATION))
    }

    val popExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        if (isLesson(initialState.route)) slideOutVertically(tween(DURATION, easing = FastOutSlowInEasing)) { it / 4 } + fadeOut(tween(DURATION / 2))
        else slideOutHorizontally(tween(DURATION, easing = FastOutSlowInEasing)) { it / SLIDE } + fadeOut(tween(DURATION / 2))
    }

    val tabEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        fadeIn(tween(210, delayMillis = 90)) + scaleIn(tween(210, delayMillis = 90), initialScale = 0.96f)
    }
    val tabExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = { fadeOut(tween(90)) }
}

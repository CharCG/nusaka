package com.nusaka.app.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.nusaka.app.domain.model.PasswordResetChallenge
import com.nusaka.app.ui.common.NavItem
import com.nusaka.app.ui.common.NusakaBottomNav
import com.nusaka.app.ui.common.NusakaIcon
import com.nusaka.app.ui.common.NusakaIcons
import com.nusaka.app.ui.feature.auth.ForgotPasswordScreen
import com.nusaka.app.ui.feature.auth.LoginScreen
import com.nusaka.app.ui.feature.auth.RegisterScreen
import com.nusaka.app.ui.feature.auth.ResetPasswordScreen
import com.nusaka.app.ui.feature.auth.VerifyResetOtpScreen
import com.nusaka.app.ui.feature.home.HomeScreen
import com.nusaka.app.ui.feature.leaderboard.LeaderboardScreen
import com.nusaka.app.ui.feature.lesson.LessonScreen
import com.nusaka.app.ui.feature.mission.MissionScreen
import com.nusaka.app.ui.feature.onboarding.OnboardingScreen
import com.nusaka.app.ui.feature.onboarding.SetupScreen
import com.nusaka.app.ui.feature.profile.ProfileScreen
import com.nusaka.app.ui.feature.profile.SettingsScreen
import com.nusaka.app.ui.feature.shop.ShopScreen
import com.nusaka.app.ui.feature.splash.SplashScreen
import com.nusaka.app.ui.feature.story.StoryDownloadsScreen
import com.nusaka.app.ui.feature.story.StoryListScreen
import com.nusaka.app.ui.feature.story.StoryReaderScreen
import com.nusaka.app.ui.theme.NusakaColors
import kotlinx.coroutines.flow.*

object Routes {
    const val SPLASH = "splash"
    const val ONBOARDING = "onboarding"
    const val SETUP = "setup"
    const val LOGIN = "login"
    const val REGISTER = "register"
    const val FORGOT = "forgot-password"
    const val VERIFY_RESET_OTP = "verify-reset-otp/{email}?cooldown={cooldown}&expires={expires}"
    const val RESET = "reset-password/{token}"
    fun verifyResetOtp(
        email: String,
        cooldown: Int = PasswordResetChallenge.DEFAULT_COOLDOWN_SECONDS,
        expires: Int = PasswordResetChallenge.DEFAULT_EXPIRES_MINUTES,
    ) = "verify-reset-otp/${Uri.encode(email)}?cooldown=$cooldown&expires=$expires"
    fun resetPassword(token: String) = "reset-password/" + Uri.encode(token)
    const val MAIN = "main"
    const val LESSON = "lesson/{lessonId}"
    const val STORY = "story/{storyId}?page={page}&finish={finish}"
    const val STORY_DOWNLOADS = "stories/downloads"
    const val SHOP = "shop"
    const val SETTINGS = "settings"
    fun lesson(id: String) = "lesson/$id"
    fun story(id: String, page: Int = -1, finish: Boolean = false) = "story/$id?page=$page&finish=$finish"
}

enum class Tab(val route: String, val label: String, val icon: NusakaIcon, val activeIcon: NusakaIcon) {
    HOME("tab_home", "Beranda", NusakaIcons.NavHome, NusakaIcons.NavHomeActive),
    STORY("tab_story", "Cerita", NusakaIcons.NavStory, NusakaIcons.NavStoryActive),
    MISSION("tab_mission", "Misi", NusakaIcons.NavMission, NusakaIcons.NavMissionActive),
    LEADERBOARD("tab_leaderboard", "Peringkat", NusakaIcons.NavLeaderboard, NusakaIcons.NavLeaderboardActive),
    PROFILE("tab_profile", "Profil", NusakaIcons.NavProfile, NusakaIcons.NavProfileActive),
}

private fun NavHostController.goClearing(route: String) = navigate(route) {
    popUpTo(graph.id) { inclusive = true }
}

@Composable
fun NusakaNavHost(app: AppViewModel = hiltViewModel()) {
    val start by app.startDestination.collectAsStateWithLifecycle()
    val loggedIn by app.isLoggedIn.collectAsStateWithLifecycle()
    val nav = rememberNavController()

    LaunchedEffect(loggedIn) {
        val current = nav.currentDestination?.route
        if (loggedIn == false && current != null && current !in listOf(
            Routes.SPLASH,
            Routes.LOGIN,
            Routes.REGISTER,
            Routes.ONBOARDING,
            Routes.SETUP,
            Routes.FORGOT,
            Routes.VERIFY_RESET_OTP,
            Routes.RESET,
        )) {
            nav.goClearing(Routes.LOGIN)
        }
    }

    NavHost(
        nav,
        startDestination = Routes.SPLASH,
        enterTransition = NavMotion.enter,
        exitTransition = NavMotion.exit,
        popEnterTransition = NavMotion.popEnter,
        popExitTransition = NavMotion.popExit,
    ) {
        composable(Routes.SPLASH) {
            var splashDone by remember { mutableStateOf(false) }
            LaunchedEffect(start, splashDone) {
                val target = start ?: return@LaunchedEffect
                if (!splashDone) return@LaunchedEffect
                nav.navigate(target) { popUpTo(Routes.SPLASH) { inclusive = true } }
            }
            SplashScreen(onFinished = { splashDone = true })
        }
        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                onStart = { nav.navigate(Routes.SETUP) },
                onLogin = { app.finishOnboarding(); nav.navigate(Routes.LOGIN) },
            )
        }
        composable(Routes.SETUP) {
            SetupScreen(
                onExit = { nav.popBackStack(); Unit },
                onFinished = { nav.navigate(Routes.REGISTER) { popUpTo(Routes.ONBOARDING) { inclusive = true } } },
            )
        }
        composable(Routes.LOGIN) {
            LoginScreen(
                onLoggedIn = { nav.goClearing(Routes.MAIN) },
                onGoRegister = { nav.navigate(Routes.REGISTER) { popUpTo(Routes.LOGIN) { inclusive = true } } },
                onForgotPassword = { nav.navigate(Routes.FORGOT) },
                onBack = if (nav.previousBackStackEntry != null) ({ nav.popBackStack(); Unit }) else null,
            )
        }
        composable(Routes.FORGOT) {
            ForgotPasswordScreen(
                onBack = { nav.popBackStack(); Unit },
                onSent = { email, challenge ->
                    nav.navigate(Routes.verifyResetOtp(email, challenge.cooldownSeconds, challenge.expiresInMinutes))
                },
            )
        }
        composable(
            Routes.VERIFY_RESET_OTP,
            arguments = listOf(
                navArgument("email") { type = NavType.StringType },
                navArgument("cooldown") { type = NavType.IntType; defaultValue = PasswordResetChallenge.DEFAULT_COOLDOWN_SECONDS },
                navArgument("expires") { type = NavType.IntType; defaultValue = PasswordResetChallenge.DEFAULT_EXPIRES_MINUTES },
            ),
        ) {
            VerifyResetOtpScreen(
                onBack = { nav.popBackStack(); Unit },
                onVerified = { token ->
                    nav.navigate(Routes.resetPassword(token)) {
                        popUpTo(Routes.VERIFY_RESET_OTP) { inclusive = true }
                    }
                },
            )
        }
        composable(
            Routes.RESET,
            arguments = listOf(navArgument("token") { type = NavType.StringType }),
        ) {
            ResetPasswordScreen(
                onDone = { nav.goClearing(Routes.LOGIN) },
                onRequestNewCode = { nav.navigate(Routes.FORGOT) { popUpTo(Routes.RESET) { inclusive = true } } },
            )
        }
        composable(Routes.REGISTER) {
            RegisterScreen(
                onRegistered = { nav.goClearing(Routes.MAIN) },
                onGoLogin = { nav.navigate(Routes.LOGIN) { popUpTo(Routes.REGISTER) { inclusive = true } } },
                onBack = if (nav.previousBackStackEntry != null) ({ nav.popBackStack(); Unit }) else null,
            )
        }
        composable(Routes.MAIN) {
            MainScreen(
                onOpenLesson = { nav.navigate(Routes.lesson(it)) },
                onOpenStory = { nav.navigate(Routes.story(it)) },
                onOpenStoryDownloads = { nav.navigate(Routes.STORY_DOWNLOADS) },
                onOpenShop = { nav.navigate(Routes.SHOP) },
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
            )
        }
        composable(Routes.LESSON, arguments = listOf(navArgument("lessonId") { type = NavType.StringType })) {
            LessonScreen(
                onClose = { nav.popBackStack() },
                onOpenShop = { nav.navigate(Routes.SHOP) { popUpTo(Routes.LESSON) { inclusive = true } } },
            )
        }
        composable(
            Routes.STORY,
            arguments = listOf(
                navArgument("storyId") { type = NavType.StringType },
                navArgument("page") { type = NavType.IntType; defaultValue = -1 },
                navArgument("finish") { type = NavType.BoolType; defaultValue = false },
            ),
        ) {
            StoryReaderScreen(onBack = { nav.popBackStack() })
        }
        composable(Routes.STORY_DOWNLOADS) {
            StoryDownloadsScreen(onBack = { nav.popBackStack() }, onRead = { nav.navigate(Routes.story(it)) })
        }
        composable(Routes.SHOP) { ShopScreen(onBack = { nav.popBackStack() }) }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { nav.popBackStack() },
                onOpenResetOtp = { email, challenge ->
                    nav.navigate(Routes.verifyResetOtp(email, challenge.cooldownSeconds, challenge.expiresInMinutes))
                },
            )
        }
    }
}

@Composable
fun MainScreen(
    onOpenLesson: (String) -> Unit,
    onOpenStory: (String) -> Unit,
    onOpenStoryDownloads: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val tabNav = rememberNavController()
    val backStack by tabNav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Tab.HOME.route
    val items = remember {
        listOf(Tab.STORY, Tab.MISSION, Tab.HOME, Tab.LEADERBOARD, Tab.PROFILE)
            .map { NavItem(it.route, it.label, it.icon, it.activeIcon, center = it == Tab.HOME) }
    }

    val goToTab: (Tab) -> Unit = { tab ->
        tabNav.navigate(tab.route) {
            popUpTo(tabNav.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = NusakaColors.Page,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            NusakaBottomNav(items, currentRoute) { item ->
                tabNav.navigate(item.route) {
                    popUpTo(tabNav.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        },
    ) { padding ->
        NavHost(
            tabNav, startDestination = Tab.HOME.route, modifier = Modifier.padding(padding),
            enterTransition = NavMotion.tabEnter, exitTransition = NavMotion.tabExit,
            popEnterTransition = NavMotion.tabEnter, popExitTransition = NavMotion.tabExit,
        ) {
            composable(Tab.HOME.route) {
                HomeScreen(
                    onOpenLesson = onOpenLesson,
                    onOpenShop = onOpenShop,
                )
            }
            composable(Tab.STORY.route) { Box(Modifier.statusBarsPadding()) { StoryListScreen(onOpenStory, onOpenStoryDownloads, onOpenShop) } }
            composable(Tab.MISSION.route) { Box(Modifier.statusBarsPadding()) { MissionScreen(onGoLearn = { goToTab(Tab.HOME) }) } }
            composable(Tab.LEADERBOARD.route) { Box(Modifier.statusBarsPadding()) { LeaderboardScreen() } }
            composable(Tab.PROFILE.route) { Box(Modifier.statusBarsPadding()) { ProfileScreen(onOpenShop, onOpenSettings) } }
        }
    }
}

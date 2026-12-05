package com.nusaka.app.navigation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import com.nusaka.app.core.ui.common.NavItem
import com.nusaka.app.core.ui.common.NusakaBottomNav
import com.nusaka.app.core.ui.common.NusakaIcon
import com.nusaka.app.core.ui.common.NusakaIcons
import com.nusaka.app.core.ui.theme.NusakaColors
import com.nusaka.app.feature.auth.ForgotPasswordScreen
import com.nusaka.app.feature.auth.LoginScreen
import com.nusaka.app.feature.auth.RegisterScreen
import com.nusaka.app.feature.auth.ResetPasswordScreen
import com.nusaka.app.feature.auth.VerifyResetOtpScreen
import com.nusaka.app.feature.leaderboard.LeaderboardScreen
import com.nusaka.app.feature.learning.HomeScreen
import com.nusaka.app.feature.learning.LessonScreen
import com.nusaka.app.feature.mission.MissionScreen
import com.nusaka.app.feature.onboarding.OnboardingScreen
import com.nusaka.app.feature.onboarding.SetupScreen
import com.nusaka.app.feature.profile.ProfileScreen
import com.nusaka.app.feature.profile.SettingsScreen
import com.nusaka.app.feature.shop.ShopScreen
import com.nusaka.app.feature.story.StoryDownloadsScreen
import com.nusaka.app.feature.story.StoryListScreen
import com.nusaka.app.feature.story.StoryReaderScreen

enum class Tab(val route: String, val label: String, val icon: NusakaIcon, val activeIcon: NusakaIcon) {
    HOME("tab_home", "Beranda", NusakaIcons.NavHome, NusakaIcons.NavHomeActive),
    STORY("tab_story", "Cerita", NusakaIcons.NavStory, NusakaIcons.NavStoryActive),
    MISSION("tab_mission", "Misi", NusakaIcons.NavMission, NusakaIcons.NavMissionActive),
    LEADERBOARD("tab_leaderboard", "Peringkat", NusakaIcons.NavLeaderboard, NusakaIcons.NavLeaderboardActive),
    PROFILE("tab_profile", "Profil", NusakaIcons.NavProfile, NusakaIcons.NavProfileActive),
}

private val PublicRoutes = listOf(
    AppRoute.Splash::class,
    AppRoute.Login::class,
    AppRoute.Register::class,
    AppRoute.Onboarding::class,
    AppRoute.Setup::class,
    AppRoute.ForgotPassword::class,
    AppRoute.VerifyResetOtp::class,
    AppRoute.ResetPassword::class,
)

private fun NavHostController.goClearing(route: AppRoute) = navigate(route) {
    popUpTo(graph.id) { inclusive = true }
}

@Composable
fun NusakaNavHost(app: AppViewModel = hiltViewModel()) {
    val start by app.startDestination.collectAsStateWithLifecycle()
    val loggedIn by app.isLoggedIn.collectAsStateWithLifecycle()
    val nav = rememberNavController()

    LaunchedEffect(loggedIn) {
        val dest = nav.currentDestination
        if (loggedIn == false && dest != null && PublicRoutes.none { dest.hasRoute(it) }) {
            nav.goClearing(AppRoute.Login)
        }
    }

    NavHost(
        nav,
        startDestination = AppRoute.Splash,
        enterTransition = NavMotion.enter,
        exitTransition = NavMotion.exit,
        popEnterTransition = NavMotion.popEnter,
        popExitTransition = NavMotion.popExit,
    ) {
        composable<AppRoute.Splash> {
            var splashDone by remember { mutableStateOf(false) }
            LaunchedEffect(start, splashDone) {
                val target = start ?: return@LaunchedEffect
                if (!splashDone) return@LaunchedEffect
                nav.navigate(target) { popUpTo<AppRoute.Splash> { inclusive = true } }
            }
            SplashScreen(onFinished = { splashDone = true })
        }
        composable<AppRoute.Onboarding> {
            OnboardingScreen(
                onStart = { nav.navigate(AppRoute.Setup) },
                onLogin = { app.finishOnboarding(); nav.navigate(AppRoute.Login) },
            )
        }
        composable<AppRoute.Setup> {
            SetupScreen(
                onExit = { nav.popBackStack(); Unit },
                onFinished = { nav.navigate(AppRoute.Register) { popUpTo<AppRoute.Onboarding> { inclusive = true } } },
            )
        }
        composable<AppRoute.Login> {
            LoginScreen(
                onLoggedIn = { nav.goClearing(AppRoute.Main) },
                onGoRegister = { nav.navigate(AppRoute.Register) { popUpTo<AppRoute.Login> { inclusive = true } } },
                onForgotPassword = { nav.navigate(AppRoute.ForgotPassword) },
                onBack = if (nav.previousBackStackEntry != null) ({ nav.popBackStack(); Unit }) else null,
            )
        }
        composable<AppRoute.ForgotPassword> {
            ForgotPasswordScreen(
                onBack = { nav.popBackStack(); Unit },
                onSent = { email, challenge ->
                    nav.navigate(AppRoute.VerifyResetOtp(email, challenge.cooldownSeconds, challenge.expiresInMinutes))
                },
            )
        }
        composable<AppRoute.VerifyResetOtp> {
            VerifyResetOtpScreen(
                onBack = { nav.popBackStack(); Unit },
                onVerified = { token ->
                    nav.navigate(AppRoute.ResetPassword(token)) {
                        popUpTo<AppRoute.VerifyResetOtp> { inclusive = true }
                    }
                },
            )
        }
        composable<AppRoute.ResetPassword> {
            ResetPasswordScreen(
                onDone = { nav.goClearing(AppRoute.Login) },
                onRequestNewCode = { nav.navigate(AppRoute.ForgotPassword) { popUpTo<AppRoute.ResetPassword> { inclusive = true } } },
            )
        }
        composable<AppRoute.Register> {
            RegisterScreen(
                onRegistered = { nav.goClearing(AppRoute.Main) },
                onGoLogin = { nav.navigate(AppRoute.Login) { popUpTo<AppRoute.Register> { inclusive = true } } },
                onBack = if (nav.previousBackStackEntry != null) ({ nav.popBackStack(); Unit }) else null,
            )
        }
        composable<AppRoute.Main> {
            MainScreen(
                onOpenLesson = { nav.navigate(AppRoute.Lesson(it)) },
                onOpenStory = { nav.navigate(AppRoute.Story(it)) },
                onOpenStoryDownloads = { nav.navigate(AppRoute.StoryDownloads) },
                onOpenShop = { nav.navigate(AppRoute.Shop) },
                onOpenSettings = { nav.navigate(AppRoute.Settings) },
            )
        }
        composable<AppRoute.Lesson> {
            LessonScreen(
                onClose = { nav.popBackStack() },
                onOpenShop = { nav.navigate(AppRoute.Shop) { popUpTo<AppRoute.Lesson> { inclusive = true } } },
            )
        }
        composable<AppRoute.Story> {
            StoryReaderScreen(onBack = { nav.popBackStack() })
        }
        composable<AppRoute.StoryDownloads> {
            StoryDownloadsScreen(onBack = { nav.popBackStack() }, onRead = { nav.navigate(AppRoute.Story(it)) })
        }
        composable<AppRoute.Shop> { ShopScreen(onBack = { nav.popBackStack() }) }
        composable<AppRoute.Settings> {
            SettingsScreen(
                onBack = { nav.popBackStack() },
                onOpenResetOtp = { email, challenge ->
                    nav.navigate(AppRoute.VerifyResetOtp(email, challenge.cooldownSeconds, challenge.expiresInMinutes))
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

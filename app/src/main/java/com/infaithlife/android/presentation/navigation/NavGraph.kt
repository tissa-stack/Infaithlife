package com.infaithlife.android.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.infaithlife.android.domain.model.AppStartDestination
import com.infaithlife.android.presentation.bible.screens.BibleBooksViewModel
import com.infaithlife.android.presentation.bible.screens.SelectBibleViewModel
import com.infaithlife.android.presentation.home.HomeViewModel
import com.infaithlife.android.presentation.onboarding.OnBoardingScreen
import com.infaithlife.android.presentation.onboarding.SelectInterestScreen
import com.infaithlife.android.presentation.onboarding.SelectInterestsViewModel
import com.infaithlife.android.presentation.onboarding.SignInRoute
import com.infaithlife.android.presentation.profile.ProfileEvent
import com.infaithlife.android.presentation.profile.ProfileViewModel

private fun AppStartDestination.toRoute(): String = when (this) {
    AppStartDestination.Onboarding -> Routes.ONBOARDING
    AppStartDestination.SignIn -> Routes.ONBOARDING_2
    AppStartDestination.SelectInterests -> Routes.SELECT_INTERESTS
    AppStartDestination.Main -> Routes.APP_BOTTOM_NAV
}

fun NavHostController.navigateToOnboardingRoot() {
    while (popBackStack()) {
        // drain back stack
    }
    navigate(Routes.ONBOARDING) {
        launchSingleTop = true
    }
}

/** After refresh failure / session theft — skip marketing onboarding and land on sign-in. */
fun NavHostController.navigateToSignInRoot() {
    while (popBackStack()) {
        // drain back stack
    }
    navigate(Routes.ONBOARDING_2) {
        launchSingleTop = true
    }
}

/**
 * Navigate to the main shell, unconditionally draining the entire back stack first.
 * Using while(popBackStack()) mirrors the pattern already used by [navigateToOnboardingRoot]
 * and [navigateToSignInRoot], and is more reliable than popUpTo(startDestinationId) whose
 * ID lookup can silently return the wrong value when called from inside a lazy lambda.
 */
fun NavHostController.navigateToMain() {
    while (popBackStack()) {
        // drain back stack
    }
    navigate(Routes.APP_BOTTOM_NAV) {
        launchSingleTop = true
    }
}

@Composable
fun InFaithNavHost(
    navController: NavHostController,
    startDestination: AppStartDestination,
    modifier: Modifier = Modifier,
) {
    val rootVm: RootNavViewModel = hiltViewModel()
    LaunchedEffect(rootVm, navController) {
        rootVm.forceLogout.collect {
            navController.navigateToSignInRoot()
        }
    }

    val startRoute = startDestination.toRoute()
    NavHost(
        navController = navController,
        startDestination = startRoute,
        modifier = modifier
    ) {
        composable(Routes.ONBOARDING) {
            OnBoardingScreen(
                onNext = { navController.navigate(Routes.ONBOARDING_2) }
            )
        }
        composable(Routes.ONBOARDING_2) {
            SignInRoute(
                onNavigateToInterests = {
                    navController.navigate(Routes.SELECT_INTERESTS) {
                        // Remove ONBOARDING_2 so back from interests never returns to sign-in.
                        popUpTo(Routes.ONBOARDING_2) { inclusive = true }
                    }
                },
                onNavigateToMain = { navController.navigateToMain() },
            )
        }
        composable(Routes.SELECT_INTERESTS) {
            val interestsVm: SelectInterestsViewModel = hiltViewModel()
            SelectInterestScreen(
                viewModel = interestsVm,
                onContinue = {
                    interestsVm.completeInterestsThen {
                        navController.navigateToMain()
                    }
                },
                onSkipToMainBecauseAlreadyConfigured = { navController.navigateToMain() },
            )
        }
        composable(Routes.APP_BOTTOM_NAV) { entry ->
            val profileVm: ProfileViewModel = hiltViewModel(entry)
            val shellVm: MainShellViewModel = hiltViewModel(entry)
            val homeVm: HomeViewModel = hiltViewModel(entry)
            val selectBibleVm: SelectBibleViewModel = hiltViewModel(entry)
            val bibleBooksVm: BibleBooksViewModel = hiltViewModel(entry)
            LaunchedEffect(profileVm, navController, shellVm) {
                profileVm.events.collect { event ->
                    when (event) {
                        ProfileEvent.SignedOut -> navController.navigateToSignInRoot()
                        ProfileEvent.ShowPaywall -> shellVm.openPaywall()
                    }
                }
            }
            AppBottomNavScreen(
                profileViewModel = profileVm,
                shellViewModel = shellVm,
                homeViewModel = homeVm,
                selectBibleViewModel = selectBibleVm,
                bibleBooksViewModel = bibleBooksVm,
                onNavigateToGoogleSignIn = {
                    navController.navigate(Routes.googleSignIn())
                },
            )
        }
        composable(
            route = "${Routes.GOOGLE_SIGN_IN}?google_only={google_only}",
            arguments = listOf(
                navArgument("google_only") {
                    type = NavType.BoolType
                    defaultValue = true
                }
            ),
        ) {
            SignInRoute(
                showGuestOption = false,
                onNavigateToInterests = {
                    navController.navigate(Routes.SELECT_INTERESTS)
                },
                onNavigateToMain = { navController.navigateToMain() },
                onCompletedFromMain = { navController.navigateToMain() },
            )
        }
    }
}

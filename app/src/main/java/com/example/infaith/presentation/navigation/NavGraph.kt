package com.example.infaith.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.infaith.presentation.onboarding.OnBoardingScreen
import com.example.infaith.presentation.onboarding.OnBoardingScreen2
import com.example.infaith.presentation.onboarding.SelectInterestScreen

@Composable
fun InFaithNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Routes.ONBOARDING,
        modifier = modifier
    ) {
        composable(Routes.ONBOARDING) {
            OnBoardingScreen(
                onNext = { navController.navigate(Routes.ONBOARDING_2) }
            )
        }
        composable(Routes.ONBOARDING_2) {
            OnBoardingScreen2(
                onSignInWithGoogle = { navController.navigate(Routes.SELECT_INTERESTS) },
                onContinueAsGuest = { navController.navigate(Routes.SELECT_INTERESTS) }
            )
        }
        composable(Routes.SELECT_INTERESTS) {
            SelectInterestScreen(
                onContinue = {
                    navController.navigate(Routes.APP_BOTTOM_NAV) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(Routes.APP_BOTTOM_NAV) { AppBottomNavScreen() }
    }
}

package com.infaithlife.android.presentation.navigation

object Routes {
    const val ONBOARDING = "onboarding"
    const val ONBOARDING_2 = "onboarding2"
    const val SELECT_INTERESTS = "select_interests"
    const val APP_BOTTOM_NAV = "app_bottom_nav"
    const val GOOGLE_SIGN_IN = "google_sign_in"

    /** Query matches [NavGraph] `google_only` nav argument (default true). */
    fun googleSignIn(): String = "$GOOGLE_SIGN_IN?google_only=true"
}

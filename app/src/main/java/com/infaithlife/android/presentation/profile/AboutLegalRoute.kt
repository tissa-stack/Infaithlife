package com.infaithlife.android.presentation.profile

object AboutLegalRoute {
    const val PRIVACY = "privacy"
    const val TERMS = "terms"
    const val LICENSES = "licenses"

    fun isValid(key: String): Boolean =
        key == PRIVACY || key == TERMS || key == LICENSES
}

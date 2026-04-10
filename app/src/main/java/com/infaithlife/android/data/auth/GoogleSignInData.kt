package com.infaithlife.android.data.auth

import com.infaithlife.android.domain.model.GoogleProfileSnapshot

data class GoogleSignInData(
    val idToken: String,
    val profile: GoogleProfileSnapshot,
)

package com.infaithlife.android.domain.model

data class OauthSession(
    val accessToken: String,
    val refreshToken: String,
    val tokenType: String,
    val isNewUser: Boolean,
    val expiresInSeconds: Long,
)

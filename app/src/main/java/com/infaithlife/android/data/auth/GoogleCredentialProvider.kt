package com.infaithlife.android.data.auth

import androidx.activity.ComponentActivity
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetCredentialResponse
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.infaithlife.android.di.AuthConfigModule
import com.infaithlife.android.domain.model.GoogleProfileSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class GoogleCredentialProvider @Inject constructor(
    @param:Named(AuthConfigModule.GOOGLE_WEB_CLIENT_ID) private val serverClientId: String,
) {

    suspend fun obtainGoogleSignIn(activity: ComponentActivity): Result<GoogleSignInData> {
        require(serverClientId.isNotBlank()) {
            "Configure default_web_client_id (Web OAuth client ID from Google Cloud, same project as your Android client)."
        }

        // Step 1 — One Tap bottom-sheet: fast, frictionless, shows accounts already on device.
        val oneTapResult = attemptOneTap(activity)
        if (oneTapResult.isSuccess) return oneTapResult

        // If the user explicitly cancelled, respect that decision and surface the error.
        if (oneTapResult.exceptionOrNull() is GetCredentialCancellationException) {
            return oneTapResult
        }

        // Step 2 — Full Google Sign-In button flow: guaranteed to work on every device/OEM.
        // This handles the common Credential Manager quirk where NoCredentialException is thrown
        // even when a Google account exists (seen on certain OEMs and Play Services versions).
        return attemptSignInWithGoogle(activity)
    }

    /**
     * Modern One Tap approach. May throw [androidx.credentials.exceptions.NoCredentialException]
     * on some devices even when accounts are present — caller handles the fallback.
     */
    private suspend fun attemptOneTap(
        activity: ComponentActivity,
    ): Result<GoogleSignInData> = runCatching {
        withContext(Dispatchers.Main.immediate) {
            val credentialManager = CredentialManager.create(activity)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .setServerClientId(serverClientId)
                .build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()
            extractSignInData(credentialManager.getCredential(activity, request))
        }
    }

    /**
     * Standard Google Sign-In button flow — opens the full Google account picker.
     * Works reliably across all Android devices and Play Services versions.
     */
    private suspend fun attemptSignInWithGoogle(
        activity: ComponentActivity,
    ): Result<GoogleSignInData> = runCatching {
        withContext(Dispatchers.Main.immediate) {
            val credentialManager = CredentialManager.create(activity)
            val signInOption = GetSignInWithGoogleOption.Builder(serverClientId).build()
            val request = GetCredentialRequest.Builder()
                .addCredentialOption(signInOption)
                .build()
            extractSignInData(credentialManager.getCredential(activity, request))
        }
    }

    private fun extractSignInData(response: GetCredentialResponse): GoogleSignInData {
        val credential = response.credential
        if (credential is CustomCredential &&
            credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
        ) {
            val googleCredential = GoogleIdTokenCredential.createFrom(credential.data)
            val token = googleCredential.idToken
            if (token.isNullOrBlank()) error("Google Sign-In did not return an ID token.")

            val email = IdTokenPayloadParser.parseEmail(token).orEmpty()
            val givenJwt = IdTokenPayloadParser.parseGivenName(token)
            val familyJwt = IdTokenPayloadParser.parseFamilyName(token)
            val given = googleCredential.givenName?.takeIf { it.isNotBlank() } ?: givenJwt.orEmpty()
            val family = googleCredential.familyName?.takeIf { it.isNotBlank() } ?: familyJwt.orEmpty()
            val display = googleCredential.displayName?.takeIf { it.isNotBlank() }
                ?: listOf(given, family).filter { it.isNotBlank() }.joinToString(" ").trim()

            val profile = GoogleProfileSnapshot(
                displayName = display,
                givenName = given,
                familyName = family,
                email = email,
                photoUrl = googleCredential.profilePictureUri?.toString()?.takeIf { it.isNotBlank() },
            )
            return GoogleSignInData(idToken = token, profile = profile)
        }
        error("Google Sign-In did not return an ID token.")
    }
}

package com.infaithlife.android.data.repository

import com.google.firebase.messaging.FirebaseMessaging
import com.infaithlife.android.data.auth.AuthTokenStore
import com.infaithlife.android.data.remote.api.InFaithApiService
import com.infaithlife.android.data.remote.dto.RegisterDeviceRequest
import com.infaithlife.android.domain.repository.FcmRepository
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Singleton
class FcmRepositoryImpl @Inject constructor(
    private val api: InFaithApiService,
    private val authTokenStore: AuthTokenStore,
) : FcmRepository {

    override suspend fun uploadToken(token: String) {
        if (authTokenStore.peekToken().isNullOrBlank()) return
        runCatching { api.registerDevice(RegisterDeviceRequest(fcmToken = token)) }
    }

    override suspend fun uploadCurrentToken() {
        if (authTokenStore.peekToken().isNullOrBlank()) return
        runCatching {
            val token = fetchFirebaseToken()
            api.registerDevice(RegisterDeviceRequest(fcmToken = token))
        }
    }

    private suspend fun fetchFirebaseToken(): String = suspendCancellableCoroutine { cont ->
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token -> cont.resume(token) }
            .addOnFailureListener { e -> cont.resumeWithException(e) }
    }
}

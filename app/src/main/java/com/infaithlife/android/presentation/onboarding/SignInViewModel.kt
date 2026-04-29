package com.infaithlife.android.presentation.onboarding

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infaithlife.android.R
import com.infaithlife.android.util.userMessage
import com.infaithlife.android.data.auth.GoogleCredentialProvider
import com.infaithlife.android.domain.model.AppStartDestination
import com.infaithlife.android.domain.repository.AuthRepository
import com.infaithlife.android.domain.repository.FcmRepository
import com.infaithlife.android.domain.repository.SessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.inject.Inject

@HiltViewModel
class SignInViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val fcmRepository: FcmRepository,
    private val sessionRepository: SessionRepository,
    private val googleCredentialProvider: GoogleCredentialProvider,
    @ApplicationContext private val appContext: Context,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val googleOnly: Boolean = savedStateHandle.get<Boolean>("google_only") ?: false

    private val _uiState = MutableStateFlow(SignInUiState())
    val uiState: StateFlow<SignInUiState> = _uiState.asStateFlow()

    private val _events = Channel<SignInEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun onGoogleSignInClick(activity: ComponentActivity) {
        if (_uiState.value.isGoogleLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isGoogleLoading = true, errorMessage = null) }
            val signInResult = googleCredentialProvider.obtainGoogleSignIn(activity)
            val signInData = signInResult.getOrElse { e ->
                _uiState.update {
                    it.copy(isGoogleLoading = false, errorMessage = e.toUserMessage(appContext))
                }
                return@launch
            }
            authRepository.signInWithGoogleIdToken(
                idToken = signInData.idToken,
                upgradeFromGuest = googleOnly,
                googleProfile = signInData.profile,
            ).fold(
                onSuccess = {
                    _uiState.update { it.copy(isGoogleLoading = false) }
                    launch { fcmRepository.uploadCurrentToken() }
                    sessionRepository.hydrateAuthFromDisk()
                    when (sessionRepository.resolveStartDestination()) {
                        AppStartDestination.SignIn ->
                            _events.send(SignInEvent.NavigateToMain)
                        AppStartDestination.SelectInterests ->
                            _events.send(SignInEvent.NavigateToInterests)
                        AppStartDestination.Main,
                        AppStartDestination.Onboarding,
                        -> _events.send(SignInEvent.NavigateToMain)
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isGoogleLoading = false,
                            errorMessage = e.toUserMessage(appContext),
                        )
                    }
                },
            )
        }
    }

    fun onContinueAsGuest() {
        if (_uiState.value.isGuestLoading || _uiState.value.isGoogleLoading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isGuestLoading = true, errorMessage = null) }
            authRepository.signInAsGuest().fold(
                onSuccess = {
                    _uiState.update { it.copy(isGuestLoading = false) }
                    launch { fcmRepository.uploadCurrentToken() }
                    _events.send(SignInEvent.NavigateToMain)
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isGuestLoading = false,
                            errorMessage = e.toUserMessage(appContext),
                        )
                    }
                },
            )
        }
    }

    fun consumeError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun Throwable.toUserMessage(context: Context): String = when (this) {
        is GetCredentialCancellationException -> context.getString(R.string.sign_in_cancelled)
        is NoCredentialException -> context.getString(R.string.sign_in_no_google_account)
        is HttpException -> userMessage(context)
        is UnknownHostException, is SocketTimeoutException, is IOException ->
            context.getString(R.string.network_connectivity_warning_body)
        else -> {
            // Check the cause chain for wrapped network errors (e.g. inside GetCredentialException).
            val hasNetworkCause = generateSequence(cause) { it.cause }
                .take(6)
                .any { it is UnknownHostException || it is SocketTimeoutException || it is IOException }
            when {
                hasNetworkCause -> context.getString(R.string.network_connectivity_warning_body)
                indicatesOAuthConsoleMisconfiguration() ->
                    context.getString(R.string.sign_in_oauth_misconfigured)
                else -> context.getString(
                    R.string.sign_in_failed_generic,
                    localizedMessage?.takeIf { it.isNotBlank() }
                        ?: context.getString(R.string.sign_in_unknown_error),
                )
            }
        }
    }

    private fun Throwable.indicatesOAuthConsoleMisconfiguration(): Boolean {
        val text = buildString {
            var t: Throwable? = this@indicatesOAuthConsoleMisconfiguration
            var depth = 0
            while (t != null && depth < 6) {
                t.localizedMessage?.let { msg -> if (msg.isNotBlank()) append(msg).append(' ') }
                if (t is GetCredentialException) {
                    t.errorMessage?.let { msg -> if (msg.isNotBlank()) append(msg).append(' ') }
                }
                t = t.cause
                depth++
            }
        }
        val lower = text.lowercase()
        return lower.contains("developer console") || lower.contains("28444")
    }
}

data class SignInUiState(
    val isGoogleLoading: Boolean = false,
    val isGuestLoading: Boolean = false,
    val errorMessage: String? = null,
)

sealed interface SignInEvent {
    data object NavigateToInterests : SignInEvent
    /** Guest: interests APIs are forbidden; go straight to main. */
    data object NavigateToMain : SignInEvent
    data object CompletedFromMain : SignInEvent
}

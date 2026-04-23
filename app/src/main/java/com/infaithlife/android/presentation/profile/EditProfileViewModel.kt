package com.infaithlife.android.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.content.Context
import android.net.Uri
import com.infaithlife.android.data.local.ProfileOfflineContentCache
import com.infaithlife.android.data.remote.dto.UpdateMyProfileRequestDto
import com.infaithlife.android.data.remote.dto.UserProfileResponseDto
import com.infaithlife.android.domain.model.GoogleProfileSnapshot
import com.infaithlife.android.domain.repository.SessionRepository
import com.infaithlife.android.domain.repository.UploadRepository
import com.infaithlife.android.domain.repository.UserProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.infaithlife.android.util.userMessage
import javax.inject.Inject

data class EditProfileUiState(
    val loading: Boolean = false,
    val saving: Boolean = false,
    val errorMessage: String? = null,
    val profile: UserProfileResponseDto? = null,
    val isVerified: Boolean = false,
)

sealed interface EditProfileEvent {
    data class Saved(val profile: UserProfileResponseDto) : EditProfileEvent
}

@HiltViewModel
class EditProfileViewModel @Inject constructor(
    private val userProfileRepository: UserProfileRepository,
    private val sessionRepository: SessionRepository,
    private val uploadRepository: UploadRepository,
    private val profileOfflineContentCache: ProfileOfflineContentCache,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditProfileUiState())
    val uiState: StateFlow<EditProfileUiState> = _uiState.asStateFlow()

    private val _events = Channel<EditProfileEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    fun loadMyProfile(shouldReload: Boolean = false) {
        val current = _uiState.value
        if (current.loading) return
        if (!shouldReload && current.profile != null) return

        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, errorMessage = null) }
            val result = userProfileRepository.getMyProfile()
            result
                .onSuccess { profile ->
                    _uiState.update { it.copy(loading = false, profile = profile, isVerified = profile.isVerified) }
                    profileOfflineContentCache.writeEditProfile(profile, profile.isVerified)
                }
                .onFailure { e ->
                    val cached = profileOfflineContentCache.readEditProfile()
                    if (cached != null) {
                        val (p, verified) = cached
                        _uiState.update {
                            it.copy(loading = false, profile = p, isVerified = verified, errorMessage = null)
                        }
                    } else {
                        _uiState.update { it.copy(loading = false, errorMessage = e.userMessage(appContext)) }
                    }
                }
        }
    }

    fun updateMyProfile(
        request: UpdateMyProfileRequestDto,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(saving = true, errorMessage = null) }
            val result = userProfileRepository.updateMyProfile(request)
            result
                .onSuccess { profile ->
                    _uiState.update { it.copy(saving = false, profile = profile, isVerified = profile.isVerified) }
                    profileOfflineContentCache.writeEditProfile(profile, profile.isVerified)
                    // Keep the rest of the app consistent (Profile header uses GoogleProfileSnapshot from DataStore).
                    val fullName: String? = profile.fullName
                    val firstName: String? = profile.firstName
                    val lastName: String? = profile.lastName
                    val email: String? = profile.email

                    sessionRepository.persistGoogleProfile(
                        GoogleProfileSnapshot(
                            displayName = fullName ?: "",
                            givenName = firstName ?: "",
                            familyName = lastName ?: "",
                            email = email ?: "",
                            photoUrl = profile.avatarUrl,
                        ),
                    )
                    _events.send(EditProfileEvent.Saved(profile))
                }
                .onFailure { e ->
                    _uiState.update { it.copy(saving = false, errorMessage = e.userMessage(appContext)) }
                }
        }
    }

    fun updateMyProfileWithOptionalAvatar(
        request: UpdateMyProfileRequestDto,
        avatarContentUri: String?,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(saving = true, errorMessage = null) }
            val finalRequest = if (avatarContentUri.isNullOrBlank()) {
                request
            } else {
                val uri = Uri.parse(avatarContentUri)
                val bytes = withContext(Dispatchers.IO) {
                    appContext.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                }
                if (bytes == null || bytes.isEmpty()) {
                    _uiState.update { it.copy(saving = false, errorMessage = "Couldn't read the selected photo.") }
                    return@launch
                }
                val contentType = appContext.contentResolver.getType(uri)?.takeIf { it.isNotBlank() }
                    ?: "image/jpeg"
                val filename = "avatar_${System.currentTimeMillis()}.jpg"

                val presign = uploadRepository.presignAvatarUpload(
                    filename = filename,
                    contentType = contentType,
                )
                if (presign.isFailure) {
                    _uiState.update { it.copy(saving = false, errorMessage = "Couldn't start upload. Try again.") }
                    return@launch
                }
                val p = presign.getOrThrow()
                val put = uploadRepository.putToUploadUrl(
                    uploadUrl = p.uploadUrl,
                    contentType = contentType,
                    bytes = bytes,
                )
                if (put.isFailure) {
                    _uiState.update { it.copy(saving = false, errorMessage = "Upload failed. Try again.") }
                    return@launch
                }

                request.copy(
                    avatarKey = p.tempKey,
                    avatarUrl = p.fileUrl,
                )
            }

            val result = userProfileRepository.updateMyProfile(finalRequest)
            result
                .onSuccess { profile ->
                    _uiState.update { it.copy(saving = false, profile = profile, isVerified = profile.isVerified) }
                    profileOfflineContentCache.writeEditProfile(profile, profile.isVerified)
                    val fullName: String? = profile.fullName
                    val firstName: String? = profile.firstName
                    val lastName: String? = profile.lastName
                    val email: String? = profile.email
                    sessionRepository.persistGoogleProfile(
                        GoogleProfileSnapshot(
                            displayName = fullName ?: "",
                            givenName = firstName ?: "",
                            familyName = lastName ?: "",
                            email = email ?: "",
                            photoUrl = profile.avatarUrl,
                        ),
                    )
                    _events.send(EditProfileEvent.Saved(profile))
                }
                .onFailure { e ->
                    _uiState.update { it.copy(saving = false, errorMessage = e.userMessage(appContext)) }
                }
        }
    }
}


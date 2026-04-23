package com.infaithlife.android.presentation.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import android.Manifest
import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import kotlinx.coroutines.launch
import com.infaithlife.android.data.remote.dto.UpdateMyProfileRequestDto
import com.infaithlife.android.R
import com.infaithlife.android.domain.model.GoogleProfileSnapshot
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.ui.theme.InFaithTheme

private val EditProfileCardShape = RoundedCornerShape(12.dp)
private val ChangePhotoButtonShape = RoundedCornerShape(8.dp)

// Must match backend validation:
// ^(under_18|18_24|25_34|35_44|45_54|55_64|65_plus)$
private val demoAgeGroups = listOf("under_18", "18_24", "25_34", "35_44", "45_54", "55_64", "65_plus")

private fun ageGroupLabel(key: String): String = when {
    key == "under_18" -> "Under 18"
    key == "65_plus" -> "65+"
    else -> key.replace('_', '-')
}
private val demoCountries = listOf(
    "United States of America",
    "United Kingdom",
    "Canada",
    "India",
    "Sri Lanka",
    "Australia"
)

@Composable
fun EditProfileScreen(
    googleProfile: GoogleProfileSnapshot = GoogleProfileSnapshot.Empty,
    isGuest: Boolean = false,
    profileLoading: Boolean = false,
    onBack: () -> Unit = {},
    onSave: () -> Unit = {},
    onChangePhoto: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    var firstName by rememberSaveable { mutableStateOf("") }
    var lastName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var zipcode by rememberSaveable { mutableStateOf("") }
    var selectedAgeGroup by rememberSaveable { mutableStateOf("35_44") }
    var selectedCountry by rememberSaveable { mutableStateOf("United States of America") }

    val editVm: EditProfileViewModel = hiltViewModel()
    val editUi by editVm.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var avatarUrl by rememberSaveable { mutableStateOf<String?>(if (isGuest) null else googleProfile.photoUrl) }
    /** Persisted so camera capture survives activity recreation (e.g. returning from camera in landscape). */
    var avatarPreviewUriStr by rememberSaveable { mutableStateOf<String?>(null) }
    var isPhotoDirty by rememberSaveable { mutableStateOf(false) }
    var isFormDirty by rememberSaveable { mutableStateOf(false) }

    var showPhotoSourceDialog by rememberSaveable { mutableStateOf(false) }

    val context = LocalContext.current
    /** Must be saveable: TakePicture callback runs after process/config changes; ephemeral state would be null. */
    var pendingCameraUriStr by rememberSaveable { mutableStateOf<String?>(null) }
    var profileLoadSettled by rememberSaveable { mutableStateOf(false) }

    val readImagesPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    // Permission launchers are declared after openCamera/openGallery so those functions are in scope.

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { success ->
        val uriString = pendingCameraUriStr ?: return@rememberLauncherForActivityResult
        pendingCameraUriStr = null
        if (!success) return@rememberLauncherForActivityResult

        coroutineScope.launch {
            avatarPreviewUriStr = uriString
            avatarUrl = uriString
            isPhotoDirty = true
            isFormDirty = true
            showPhotoSourceDialog = false
        }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val uriString = uri.toString()
        coroutineScope.launch {
            avatarPreviewUriStr = uriString
            avatarUrl = uriString
            isPhotoDirty = true
            isFormDirty = true
            showPhotoSourceDialog = false
        }
    }

    fun hasPermission(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == android.content.pm.PackageManager.PERMISSION_GRANTED

    fun openGallery() {
        pickImageLauncher.launch("image/*")
    }

    fun openCamera() {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "profile_${System.currentTimeMillis()}.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Infaith")
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: run {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Couldn't start camera.")
            }
            return
        }
        pendingCameraUriStr = uri.toString()
        takePictureLauncher.launch(uri)
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) openCamera() else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Camera permission is required to take a photo.")
            }
        }
    }

    val galleryPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) openGallery() else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Gallery permission is required to pick a photo.")
            }
        }
    }

    LaunchedEffect(
        googleProfile.email,
        googleProfile.displayName,
        googleProfile.givenName,
        googleProfile.familyName,
        isGuest,
    ) {
        if (isGuest || isFormDirty) return@LaunchedEffect
        var fn = googleProfile.givenName
        var ln = googleProfile.familyName
        if (fn.isBlank() && ln.isBlank() && googleProfile.displayName.isNotBlank()) {
            val parts = googleProfile.displayName.trim().split(" ", limit = 2)
            fn = parts.getOrElse(0) { "" }
            ln = parts.getOrElse(1) { "" }
        }
        firstName = fn
        lastName = ln
        email = googleProfile.email
        if (!isPhotoDirty) avatarUrl = googleProfile.photoUrl
    }

    LaunchedEffect(isGuest) {
        if (!isGuest) {
            profileLoadSettled = false
            editVm.loadMyProfile(shouldReload = true)
        } else {
            profileLoadSettled = true
        }
    }

    LaunchedEffect(Unit) {
        editVm.events.collect { event ->
            when (event) {
                is EditProfileEvent.Saved -> onSave()
            }
        }
    }

    LaunchedEffect(editUi.errorMessage) {
        val msg = editUi.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
    }

    LaunchedEffect(editUi.loading, editUi.profile, editUi.errorMessage, isGuest) {
        if (isGuest) {
            profileLoadSettled = true
            return@LaunchedEffect
        }
        if (!editUi.loading && (editUi.profile != null || editUi.errorMessage != null)) {
            profileLoadSettled = true
        }
    }

    LaunchedEffect(editUi.profile) {
        val profile = editUi.profile ?: return@LaunchedEffect
        if (isGuest) return@LaunchedEffect

        if (!isFormDirty) {
            val fn: String? = profile.firstName
            val ln: String? = profile.lastName
            val em: String? = profile.email
            if (!fn.isNullOrBlank()) firstName = fn
            if (!ln.isNullOrBlank()) lastName = ln
            if (!em.isNullOrBlank()) email = em

            // Phone is read-only; preserve existing display if server value is blank.
            val p = profile.phone.orEmpty()
            if (p.isNotBlank()) phone = p

            val z: String? = profile.zipcode
            val ag: String? = profile.ageGroup
            val c: String? = profile.country
            if (!z.isNullOrBlank()) zipcode = z
            if (!ag.isNullOrBlank()) selectedAgeGroup = ag
            if (!c.isNullOrBlank()) selectedCountry = c
        }
        if (!isPhotoDirty) {
            val pAvatar = profile.avatarUrl
            if (!pAvatar.isNullOrBlank()) avatarUrl = pAvatar
            avatarPreviewUriStr = null
        }
    }

    val cardColor = if (isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
    val borderColor = primary.copy(alpha = if (isDark) 0.85f else 0.45f)
    val labelColor = onBackground.copy(alpha = if (isDark) 0.9f else 0.75f)
    val subtitleColor = onBackground.copy(alpha = if (isDark) 0.75f else 0.6f)
    val emailVerified = editUi.isVerified && isEmailValid(email)
    val phoneVerified = editUi.isVerified && phone.filter { it.isDigit() }.length >= 9

    fun onSaveClicked() {
        if (editUi.saving) return

        val effectiveFirstName = firstName.trim().ifBlank {
            editUi.profile?.firstName?.trim().orEmpty().ifBlank { googleProfile.givenName.trim() }
        }
        val effectiveLastName = lastName.trim().ifBlank {
            editUi.profile?.lastName?.trim().orEmpty().ifBlank { googleProfile.familyName.trim() }
        }
        val effectiveEmail = email.trim().ifBlank {
            editUi.profile?.email?.trim().orEmpty().ifBlank { googleProfile.email.trim() }
        }
        val effectiveCountry = selectedCountry.trim().ifBlank { editUi.profile?.country?.trim().orEmpty() }
        val effectiveZipcode = zipcode.trim().ifBlank { editUi.profile?.zipcode?.trim().orEmpty() }
        val effectiveAgeGroup = selectedAgeGroup.trim().ifBlank { editUi.profile?.ageGroup?.trim().orEmpty() }

        if (effectiveFirstName.isBlank() || effectiveLastName.isBlank()) {
            coroutineScope.launch { snackbarHostState.showSnackbar("First and last name are required.") }
            return
        }
        if (!isEmailValid(effectiveEmail)) {
            coroutineScope.launch { snackbarHostState.showSnackbar("Enter a valid email address.") }
            return
        }
        if (effectiveCountry.isBlank()) {
            coroutineScope.launch { snackbarHostState.showSnackbar("Please select a country.") }
            return
        }
        if (effectiveZipcode.isBlank()) {
            coroutineScope.launch { snackbarHostState.showSnackbar("Zipcode is required.") }
            return
        }
        if (effectiveAgeGroup.isBlank()) {
            coroutineScope.launch { snackbarHostState.showSnackbar("Please select an age group.") }
            return
        }
        if (effectiveAgeGroup !in demoAgeGroups) {
            coroutineScope.launch { snackbarHostState.showSnackbar("Please select a valid age group.") }
            return
        }

        // Update local state so UI reflects what we're saving.
        firstName = effectiveFirstName
        lastName = effectiveLastName
        email = effectiveEmail
        selectedCountry = effectiveCountry
        zipcode = effectiveZipcode
        selectedAgeGroup = effectiveAgeGroup

        val fullName = listOf(effectiveFirstName, effectiveLastName).joinToString(" ").trim()
        val request = UpdateMyProfileRequestDto(
            fullName = fullName,
            email = effectiveEmail,
            firstName = effectiveFirstName,
            lastName = effectiveLastName,
            ageGroup = effectiveAgeGroup,
            country = effectiveCountry,
            zipcode = effectiveZipcode,
            avatarUrl = avatarUrl ?: "",
            avatarKey = "",
        )
        editVm.updateMyProfileWithOptionalAvatar(
            request = request,
            avatarContentUri = avatarPreviewUriStr,
        )
    }

    val scrollState = rememberScrollState()
    val shouldShimmer = !isGuest && !profileLoadSettled

    Box(modifier = modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                if (shouldShimmer) {
                    EditProfileScreenShimmer(modifier = Modifier.fillMaxWidth())
                } else {
                    TopRow(
                        onBack = onBack,
                        onSave = { onSaveClicked() },
                        saveEnabled = !editUi.saving,
                        saving = editUi.saving,
                        primary = primary,
                        onBackground = onBackground,
                        subtitleColor = subtitleColor,
                    )

                    Spacer(modifier = Modifier.height(28.dp))

                    Card(
                        shape = EditProfileCardShape,
                        colors = CardDefaults.cardColors(containerColor = cardColor),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            ProfileAvatarImage(
                                photoUrl = if (isGuest) null else (avatarPreviewUriStr?.takeIf { it.isNotBlank() } ?: avatarUrl),
                                contentDescription = stringResource(R.string.profile_avatar_content_description),
                                size = 92.dp,
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    if (!editUi.saving) {
                                        showPhotoSourceDialog = true
                                        onChangePhoto()
                                    }
                                },
                                shape = ChangePhotoButtonShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                                    horizontal = 16.dp,
                                    vertical = 8.dp,
                                ),
                            ) {
                                Text(
                                    text = stringResource(R.string.profile_edit_change_photo),
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Card(
                        shape = EditProfileCardShape,
                        colors = CardDefaults.cardColors(containerColor = cardColor),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 14.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.profile_edit_personal_information),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = OnboardingInter),
                                color = onBackground,
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp,
                            )
                            Spacer(modifier = Modifier.height(16.dp))

                            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                                val stackNames = maxWidth < 400.dp
                                if (stackNames) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        ProfileEditField(
                                            value = firstName,
                                            onValueChange = {
                                                firstName = it
                                                isFormDirty = true
                                            },
                                            label = stringResource(R.string.profile_edit_first_name),
                                            borderColor = borderColor,
                                            labelColor = labelColor,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        ProfileEditField(
                                            value = lastName,
                                            onValueChange = {
                                                lastName = it
                                                isFormDirty = true
                                            },
                                            label = stringResource(R.string.profile_edit_last_name),
                                            borderColor = borderColor,
                                            labelColor = labelColor,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                } else {
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        ProfileEditField(
                                            value = firstName,
                                            onValueChange = {
                                                firstName = it
                                                isFormDirty = true
                                            },
                                            label = stringResource(R.string.profile_edit_first_name),
                                            borderColor = borderColor,
                                            labelColor = labelColor,
                                            modifier = Modifier.weight(1f),
                                        )
                                        ProfileEditField(
                                            value = lastName,
                                            onValueChange = {
                                                lastName = it
                                                isFormDirty = true
                                            },
                                            label = stringResource(R.string.profile_edit_last_name),
                                            borderColor = borderColor,
                                            labelColor = labelColor,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            ProfileEditField(
                                value = email,
                                onValueChange = {
                                    val cleaned = it.replace('\n', ' ').replace('\r', ' ')
                                    email = cleaned
                                    isFormDirty = true
                                },
                                label = stringResource(R.string.profile_edit_email),
                                borderColor = borderColor,
                                labelColor = labelColor,
                                keyboardType = KeyboardType.Email,
                                showVerification = emailVerified,
                                maxLines = 4,
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            ProfileEditField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = stringResource(R.string.profile_edit_phone),
                                borderColor = borderColor,
                                labelColor = labelColor,
                                keyboardType = KeyboardType.Phone,
                                showVerification = phoneVerified,
                                enabled = false,
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            ProfileDropdownField(
                                value = selectedAgeGroup,
                                label = stringResource(R.string.profile_edit_age_group),
                                options = demoAgeGroups,
                                onSelect = {
                                    selectedAgeGroup = it
                                    isFormDirty = true
                                },
                                borderColor = borderColor,
                                labelColor = labelColor,
                                optionLabel = ::ageGroupLabel,
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            ProfileDropdownField(
                                value = selectedCountry,
                                label = stringResource(R.string.profile_edit_country),
                                options = demoCountries,
                                onSelect = {
                                    selectedCountry = it
                                    isFormDirty = true
                                },
                                borderColor = borderColor,
                                labelColor = labelColor,
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            ProfileEditField(
                                value = zipcode,
                                onValueChange = {
                                    zipcode = it
                                    isFormDirty = true
                                },
                                label = stringResource(R.string.profile_edit_zipcode),
                                borderColor = borderColor,
                                labelColor = labelColor,
                                keyboardType = KeyboardType.Number,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                tonalElevation = 3.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                ) {
                    Button(
                        onClick = { onSaveClicked() },
                        enabled = !editUi.saving && !shouldShimmer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        if (editUi.saving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                        }
                        Text(
                            text = stringResource(R.string.profile_edit_save),
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 88.dp)
                .padding(horizontal = 16.dp),
        )
    }

    if (showPhotoSourceDialog) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showPhotoSourceDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.profile_edit_change_photo),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = OnboardingInter),
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Column {
                    TextButton(
                        onClick = {
                            showPhotoSourceDialog = false
                            if (hasPermission(Manifest.permission.CAMERA)) {
                                openCamera()
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                    ) {
                        Text(text = "Take photo")
                    }
                    TextButton(
                        onClick = {
                            showPhotoSourceDialog = false
                            if (hasPermission(readImagesPermission)) {
                                openGallery()
                            } else {
                                galleryPermissionLauncher.launch(readImagesPermission)
                            }
                        },
                    ) {
                        Text(text = "Choose from gallery")
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showPhotoSourceDialog = false }) {
                    Text(text = stringResource(R.string.profile_dialog_cancel))
                }
            }
        )
    }
}

@Composable
private fun TopRow(
    onBack: () -> Unit,
    onSave: () -> Unit,
    saveEnabled: Boolean = true,
    saving: Boolean = false,
    primary: Color,
    onBackground: Color,
    subtitleColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_arrow_back),
            contentDescription = stringResource(R.string.profile_edit_back_content_description),
            modifier = Modifier
                .padding(top = 8.dp)
                .size(16.dp)
                .clickable(onClick = onBack),
            tint = onBackground
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.profile_edit_title),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = OnboardingInter),
                color = onBackground,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = stringResource(R.string.profile_edit_subtitle),
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                color = subtitleColor,
                fontSize = 13.sp
            )
        }
        Button(
            onClick = onSave,
            shape = RoundedCornerShape(8.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 22.dp, vertical = 10.dp)
            ,
            enabled = saveEnabled
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (saving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = stringResource(R.string.profile_edit_save),
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun ProfileEditField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    borderColor: Color,
    labelColor: Color,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    showVerification: Boolean = false,
    enabled: Boolean = true,
    maxLines: Int = 1,
) {
    val multiLine = maxLines > 1
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
            color = labelColor,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(5.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = !multiLine,
            minLines = 1,
            maxLines = maxLines,
            enabled = enabled,
            readOnly = !enabled,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = OnboardingInter,
                fontSize = 16.sp
            ),
            trailingIcon = if (showVerification) {
                { VerificationBadge() }
            } else {
                null
            },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            colors = textFieldColors(borderColor),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileDropdownField(
    value: String,
    label: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    borderColor: Color,
    labelColor: Color,
    optionLabel: (String) -> String = { it },
) {
    var expanded by remember { mutableStateOf(false) }
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
            color = labelColor,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(5.dp))
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded }
        ) {
            OutlinedTextField(
                value = optionLabel(value),
                onValueChange = {},
                readOnly = true,
                singleLine = false,
                minLines = 1,
                maxLines = 4,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = OnboardingInter,
                    fontSize = 16.sp
                ),
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                colors = textFieldColors(borderColor),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .menuAnchor()
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { option ->
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(text = optionLabel(option)) },
                        onClick = {
                            onSelect(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun VerificationBadge() {
    Box(
        modifier = Modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(Color.Transparent),
        contentAlignment = Alignment.Center
    ) {
        Image(painter=painterResource(R.drawable.ic_tick_circle), contentDescription = null,
            colorFilter = ColorFilter.tint(color= Color(0xFf00FF37)),
        )
    }
}

@Composable
private fun textFieldColors(borderColor: Color): androidx.compose.material3.TextFieldColors {
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = borderColor,
        unfocusedBorderColor = borderColor,
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        disabledContainerColor = Color.Transparent,
        errorContainerColor = Color.Transparent
    )
}

private fun isEmailValid(email: String): Boolean {
    val trimmed = email.trim()
    return trimmed.contains("@") && trimmed.substringAfter("@").contains(".")
}

@Preview(showBackground = true)
@Composable
private fun EditProfileScreenLightPreview() {
    InFaithTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            EditProfileScreen()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EditProfileScreenDarkPreview() {
    InFaithTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            EditProfileScreen()
        }
    }
}

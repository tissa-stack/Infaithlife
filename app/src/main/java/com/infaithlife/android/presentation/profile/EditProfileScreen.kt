package com.infaithlife.android.presentation.profile

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.domain.model.GoogleProfileSnapshot
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.ui.theme.InFaithTheme

private val EditProfileCardShape = RoundedCornerShape(12.dp)
private val ChangePhotoButtonShape = RoundedCornerShape(8.dp)

private val demoAgeGroups = listOf("13-17", "18-20", "21-50", "51+")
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
    var selectedAgeGroup by rememberSaveable { mutableStateOf("21-50") }
    var selectedCountry by rememberSaveable { mutableStateOf("United States of America") }

    LaunchedEffect(googleProfile.email, googleProfile.displayName, googleProfile.givenName, googleProfile.familyName, isGuest) {
        if (isGuest) return@LaunchedEffect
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
    }

    val cardColor = if (isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
    val borderColor = primary.copy(alpha = if (isDark) 0.85f else 0.45f)
    val labelColor = onBackground.copy(alpha = if (isDark) 0.9f else 0.75f)
    val subtitleColor = onBackground.copy(alpha = if (isDark) 0.75f else 0.6f)
    val emailVerified = remember(email) { isEmailValid(email) }
    val phoneVerified = remember(phone) { phone.filter { it.isDigit() }.length >= 9 }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        if (profileLoading && !isGuest) {
            EditProfileScreenShimmer(modifier = Modifier.fillMaxSize())
        } else {
        TopRow(
            onBack = onBack,
            onSave = onSave,
            primary = primary,
            onBackground = onBackground,
            subtitleColor = subtitleColor
        )

        Spacer(modifier = Modifier.height(28.dp))

        Card(
            shape = EditProfileCardShape,
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ProfileAvatarImage(
                    photoUrl = if (isGuest) null else googleProfile.photoUrl,
                    contentDescription = stringResource(R.string.profile_avatar_content_description),
                    size = 92.dp,
                )
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onChangePhoto,
                    shape = ChangePhotoButtonShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        horizontal = 16.dp,
                        vertical = 8.dp
                    )
                ) {
                    Text(
                        text = stringResource(R.string.profile_edit_change_photo),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Card(
            shape = EditProfileCardShape,
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 0.dp else 1.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp)
            ) {
                Text(
                    text = stringResource(R.string.profile_edit_personal_information),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = OnboardingInter),
                    color = onBackground,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProfileEditField(
                        value = firstName,
                        onValueChange = { firstName = it },
                        label = stringResource(R.string.profile_edit_first_name),
                        borderColor = borderColor,
                        labelColor = labelColor,
                        modifier = Modifier.weight(1f)
                    )
                    ProfileEditField(
                        value = lastName,
                        onValueChange = { lastName = it },
                        label = stringResource(R.string.profile_edit_last_name),
                        borderColor = borderColor,
                        labelColor = labelColor,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                ProfileEditField(
                    value = email,
                    onValueChange = { email = it },
                    label = stringResource(R.string.profile_edit_email),
                    borderColor = borderColor,
                    labelColor = labelColor,
                    keyboardType = KeyboardType.Email,
                    showVerification = emailVerified
                )

                Spacer(modifier = Modifier.height(12.dp))

                ProfileEditField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = stringResource(R.string.profile_edit_phone),
                    borderColor = borderColor,
                    labelColor = labelColor,
                    keyboardType = KeyboardType.Phone,
                    showVerification = phoneVerified
                )

                Spacer(modifier = Modifier.height(12.dp))

                ProfileDropdownField(
                    value = selectedAgeGroup,
                    label = stringResource(R.string.profile_edit_age_group),
                    options = demoAgeGroups,
                    onSelect = { selectedAgeGroup = it },
                    borderColor = borderColor,
                    labelColor = labelColor
                )

                Spacer(modifier = Modifier.height(12.dp))

                ProfileDropdownField(
                    value = selectedCountry,
                    label = stringResource(R.string.profile_edit_country),
                    options = demoCountries,
                    onSelect = { selectedCountry = it },
                    borderColor = borderColor,
                    labelColor = labelColor
                )

                Spacer(modifier = Modifier.height(12.dp))

                ProfileEditField(
                    value = zipcode,
                    onValueChange = { zipcode = it },
                    label = stringResource(R.string.profile_edit_zipcode),
                    borderColor = borderColor,
                    labelColor = labelColor,
                    keyboardType = KeyboardType.Number
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun TopRow(
    onBack: () -> Unit,
    onSave: () -> Unit,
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
                fontSize = 30.sp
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
        ) {
            Text(
                text = stringResource(R.string.profile_edit_save),
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                fontWeight = FontWeight.SemiBold
            )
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
    showVerification: Boolean = false
) {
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
            singleLine = true,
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
    labelColor: Color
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
                value = value,
                onValueChange = {},
                readOnly = true,
                singleLine = true,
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
                        text = { Text(text = option) },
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

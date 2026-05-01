package com.infaithlife.android.presentation.popup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.infaithlife.android.R
import com.infaithlife.android.presentation.onboarding.OnboardingInter

private val DestructiveButtonRed = Color(0xFFC62828)
private val DialogCorner = RoundedCornerShape(20.dp)

/**
 * Centered confirmation dialog: title, optional message, Cancel (outlined) + destructive confirm (red).
 * Theming follows light/dark surfaces and primary for the cancel outline.
 */
@Composable
fun DestructiveConfirmationDialog(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    title: String,
    message: String? = null,
    confirmButtonLabel: String,
    onConfirm: () -> Unit,
    cancelButtonLabel: String? = null
) {
    if (!visible) return

    val cancelLabel = cancelButtonLabel ?: stringResource(R.string.profile_dialog_cancel)

    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val titleColor = MaterialTheme.colorScheme.onSurface
    val messageColor = MaterialTheme.colorScheme.onSurface.copy(alpha = if (isDark) 0.75f else 0.72f)
    val dialogSurface =
        if (isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            shape = DialogCorner,
            color = dialogSurface,
            tonalElevation = if (isDark) 0.dp else 1.dp,
            shadowElevation = if (isDark) 0.dp else 2.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = OnboardingInter),
                    color = titleColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp
                )
                if (!message.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                        color = messageColor,
                        fontWeight = FontWeight.Normal,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp
                    )
                }
                Spacer(modifier = Modifier.height(if (message.isNullOrBlank()) 16.dp else 20.dp))
                val compactButtonPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackVertically = maxWidth < 292.dp
                    val labelStyle =
                        MaterialTheme.typography.labelLarge.copy(
                            fontFamily = OnboardingInter,
                            fontSize = 13.sp,
                        )
                    if (stackVertically) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = onDismissRequest,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, primary),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.Transparent,
                                    contentColor = primary,
                                ),
                                contentPadding = compactButtonPadding,
                            ) {
                                Text(
                                    text = cancelLabel,
                                    style = labelStyle,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Button(
                                onClick = {
                                    onConfirm()
                                    onDismissRequest()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DestructiveButtonRed,
                                    contentColor = Color.White,
                                ),
                                contentPadding = compactButtonPadding,
                            ) {
                                Text(
                                    text = confirmButtonLabel,
                                    style = labelStyle,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            OutlinedButton(
                                onClick = onDismissRequest,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(24.dp),
                                border = BorderStroke(1.dp, primary),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.Transparent,
                                    contentColor = primary,
                                ),
                                contentPadding = compactButtonPadding,
                            ) {
                                Text(
                                    text = cancelLabel,
                                    style = labelStyle,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            Button(
                                onClick = {
                                    onConfirm()
                                    onDismissRequest()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = DestructiveButtonRed,
                                    contentColor = Color.White,
                                ),
                                contentPadding = compactButtonPadding,
                            ) {
                                Text(
                                    text = confirmButtonLabel,
                                    style = labelStyle,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

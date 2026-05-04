package com.infaithlife.android.presentation.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import com.infaithlife.android.ui.theme.InFaithTheme

private val HelpFaqCardShape = RoundedCornerShape(16.dp)
private val RaiseConcernRed = Color(0xFFA00000)

@Composable
fun HelpSupportScreen(
    faqs: List<HelpFaqItem>,
    faqsLoading: Boolean,
    faqsError: String?,
    ticketSubmitting: Boolean,
    ticketError: String?,
    ticketSuccessNonce: Long,
    onAppear: () -> Unit,
    onRetryFaqs: () -> Unit,
    onSubmitConcern: (message: String) -> Unit,
    onDismissTicketError: () -> Unit,
    onDismissFaqsError: () -> Unit,
    onBack: () -> Unit = {},
    contentBottomPadding: Dp = 0.dp,
    modifier: Modifier = Modifier,
) {
    val statusBarsTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val isDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val primary = MaterialTheme.colorScheme.primary
    val onBackground = MaterialTheme.colorScheme.onBackground
    val subtitleColor = onBackground.copy(alpha = if (isDark) 0.78f else 0.62f)
    val cardColor = if (isDark) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface
    val cardBorderColor = primary.copy(alpha = if (isDark) 0.24f else 0.30f)

    val snackbarHostState = remember { SnackbarHostState() }

    var expandedIndex by rememberSaveable { mutableIntStateOf(0) }
    var showRaiseConcernDialog by rememberSaveable { mutableStateOf(false) }
    var lastHandledTicketSuccessNonce by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) { onAppear() }

    LaunchedEffect(faqs) {
        if (faqs.isEmpty()) {
            expandedIndex = -1
        } else if (expandedIndex !in faqs.indices) {
            expandedIndex = 0
        }
    }

    LaunchedEffect(ticketError) {
        val msg = ticketError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message = msg)
        onDismissTicketError()
    }

    LaunchedEffect(faqsError) {
        val msg = faqsError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message = msg)
        onDismissFaqsError()
    }

    LaunchedEffect(ticketSuccessNonce) {
        if (ticketSuccessNonce <= 0L) return@LaunchedEffect
        if (ticketSuccessNonce <= lastHandledTicketSuccessNonce) return@LaunchedEffect
        lastHandledTicketSuccessNonce = ticketSuccessNonce
        showRaiseConcernDialog = false
        snackbarHostState.showSnackbar(message = context.getString(R.string.profile_help_ticket_sent))
    }

    BoxWithSnackbarHost(
        snackbarHostState = snackbarHostState,
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 24.dp,
                    end = 24.dp,
                    top = 30.dp + statusBarsTopPadding,
                    bottom = 10.dp + contentBottomPadding,
                )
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
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = stringResource(R.string.profile_help_title),
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = OnboardingInter),
                        color = onBackground,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.profile_help_subtitle),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
                        color = subtitleColor,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = { showRaiseConcernDialog = true },
                enabled = !ticketSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = RaiseConcernRed,
                    contentColor = Color.White,
                    disabledContainerColor = RaiseConcernRed.copy(alpha = 0.45f),
                    disabledContentColor = Color.White.copy(alpha = 0.85f),
                )
            ) {
                Text(
                    text = stringResource(R.string.profile_help_raise_concern),
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(33.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = HelpFaqCardShape,
                border = if (!isDark) BorderStroke(1.dp, cardBorderColor) else null,
                colors = CardDefaults.cardColors(containerColor = cardColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                val showShimmer = faqsLoading && faqs.isEmpty()
                if (showShimmer) {
                    HelpFaqsListShimmer(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                } else if (faqs.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.profile_help_faqs_empty),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                            color = subtitleColor,
                            fontSize = 14.sp,
                        )
                        TextButton(onClick = onRetryFaqs) {
                            Text(
                                text = stringResource(R.string.profile_help_faqs_retry),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                                color = primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                } else {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        faqs.forEachIndexed { index, item ->
                            val expanded = expandedIndex == index
                            FaqRow(
                                question = item.question,
                                expanded = expanded,
                                onClick = { expandedIndex = if (expanded) -1 else index },
                                primary = primary,
                                onBackground = onBackground
                            )
                            if (expanded) {
                                Text(
                                    text = item.answer,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                                    color = onBackground,
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 25.dp, vertical = 20.dp)
                                )
                            }
                            if (index != faqs.lastIndex) {
                                HorizontalDivider(
                                    color = onBackground.copy(alpha = if (isDark) 0.22f else 0.10f),
                                    thickness = 1.dp
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRaiseConcernDialog) {
        RaiseConcernDialog(
            submitting = ticketSubmitting,
            onDismiss = { if (!ticketSubmitting) showRaiseConcernDialog = false },
            onCancel = { if (!ticketSubmitting) showRaiseConcernDialog = false },
            onSend = { message ->
                onSubmitConcern(message)
            },
        )
    }
}

@Composable
private fun RaiseConcernDialog(
    submitting: Boolean,
    onDismiss: () -> Unit,
    onCancel: () -> Unit,
    onSend: (String) -> Unit,
) {
    var message by rememberSaveable { mutableStateOf("") }
    val isDark = isSystemInDarkTheme()
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    val borderColor = primary.copy(alpha = if (isDark) 0.55f else 0.70f)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = onSurface,
        textContentColor = onSurface,
        title = {
            Text(
                text = stringResource(R.string.profile_help_concern_dialog_title),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = OnboardingInter),
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.profile_help_concern_dialog_body),
                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                    color = onSurface.copy(alpha = if (isDark) 0.86f else 0.72f),
                )
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !submitting,
                    minLines = 4,
                    maxLines = 8,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.profile_help_concern_hint),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                            color = onSurface.copy(alpha = if (isDark) 0.45f else 0.40f),
                        )
                    },
                    colors = helpOutlinedTextFieldColors(borderColor = borderColor),
                )
            }
        },
        confirmButton = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (submitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = primary,
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                TextButton(
                    onClick = {
                        val trimmed = message.trim()
                        if (trimmed.isNotBlank()) {
                            onSend(trimmed)
                        }
                    },
                    enabled = !submitting && message.trim().isNotBlank(),
                ) {
                    Text(
                        text = stringResource(R.string.profile_help_action_send),
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                        fontWeight = FontWeight.Bold,
                        color = primary,
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel, enabled = !submitting) {
                Text(
                    text = stringResource(R.string.profile_help_action_cancel),
                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = OnboardingInter),
                    color = onSurface.copy(alpha = if (isDark) 0.86f else 0.72f),
                )
            }
        },
    )
}

@Composable
private fun helpOutlinedTextFieldColors(borderColor: Color): androidx.compose.material3.TextFieldColors {
    return OutlinedTextFieldDefaults.colors(
        focusedBorderColor = borderColor,
        unfocusedBorderColor = borderColor,
        focusedContainerColor = Color.Transparent,
        unfocusedContainerColor = Color.Transparent,
        disabledContainerColor = Color.Transparent,
        errorContainerColor = Color.Transparent,
    )
}

@Composable
private fun BoxWithSnackbarHost(
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier) {
        content()
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun HelpFaqsListShimmer(modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(0.dp)) {
        repeat(8) { index ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ShimmerBox(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .height(16.dp),
                    shape = RoundedCornerShape(6.dp),
                )
                ShimmerBox(
                    modifier = Modifier
                        .size(18.dp),
                    shape = RoundedCornerShape(4.dp),
                )
            }
            if (index != 7) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.10f),
                    thickness = 1.dp
                )
            }
        }
    }
}

@Composable
private fun FaqRow(
    question: String,
    expanded: Boolean,
    onClick: () -> Unit,
    primary: Color,
    onBackground: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = question,
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = OnboardingInter),
            color = onBackground,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp
        )
        Icon(
            painter = painterResource(R.drawable.ic_arrow_down),
            contentDescription = null,
            tint = primary,
            modifier = Modifier
                .size(18.dp)
                .rotate(if (expanded) 180f else 0f)
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun HelpSupportLightPreview() {
    InFaithTheme(darkTheme = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HelpSupportScreen(
                faqs = emptyList(),
                faqsLoading = true,
                faqsError = null,
                ticketSubmitting = false,
                ticketError = null,
                ticketSuccessNonce = 0L,
                onAppear = {},
                onRetryFaqs = {},
                onSubmitConcern = {},
                onDismissTicketError = {},
                onDismissFaqsError = {},
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HelpSupportDarkPreview() {
    InFaithTheme(darkTheme = true) {
        Surface(color = MaterialTheme.colorScheme.background) {
            HelpSupportScreen(
                faqs = emptyList(),
                faqsLoading = true,
                faqsError = null,
                ticketSubmitting = false,
                ticketError = null,
                ticketSuccessNonce = 0L,
                onAppear = {},
                onRetryFaqs = {},
                onSubmitConcern = {},
                onDismissTicketError = {},
                onDismissFaqsError = {},
            )
        }
    }
}

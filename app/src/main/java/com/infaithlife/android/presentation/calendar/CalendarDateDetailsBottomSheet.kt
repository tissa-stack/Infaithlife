package com.infaithlife.android.presentation.calendar

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.data.remote.dto.CalendarItemDto
import com.infaithlife.android.presentation.bible.modal.BibleBottomSheetDragHandle
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarDateDetailsBottomSheet(
    visible: Boolean,
    items: List<CalendarItemDto>,
    dateStr: String,
    onDismiss: () -> Unit,
) {
    if (!visible || items.isEmpty()) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateLabel = remember(dateStr) { formatIsoDateLabel(dateStr) }
    val onSurface = MaterialTheme.colorScheme.onSurface

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BibleBottomSheetDragHandle() },
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 40.dp),
        ) {
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = OnboardingInter),
                color = onSurface.copy(alpha = 0.6f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
            )
            Spacer(modifier = Modifier.height(8.dp))

            items.forEachIndexed { index, item ->
                if (index > 0) {
                    Spacer(modifier = Modifier.height(20.dp))
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                        thickness = 0.8.dp,
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                }
                CalendarEventCard(item = item, onSurface = onSurface)
            }
        }
    }
}

@Composable
private fun CalendarEventCard(
    item: CalendarItemDto,
    onSurface: androidx.compose.ui.graphics.Color,
) {
    val primary = MaterialTheme.colorScheme.primary

    item.eventType?.takeIf { it.isNotBlank() }?.let { type ->
        Text(
            text = type.uppercase(Locale.getDefault()),
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = OnboardingInter),
            color = primary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp,
        )
        Spacer(modifier = Modifier.height(6.dp))
    }

    if (!item.title.isNullOrBlank()) {
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleLarge.copy(fontFamily = OnboardingInter),
            color = onSurface,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
        )
    }

    if (!item.description.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = item.description,
            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
            color = onSurface.copy(alpha = 0.8f),
            fontSize = 14.sp,
            lineHeight = 22.sp,
        )
    }

    if (!item.location.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "\uD83D\uDCCD ${item.location}",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
            color = onSurface.copy(alpha = 0.55f),
            fontSize = 13.sp,
        )
    }

    if (!item.organizer.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Organized by ${item.organizer}",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = OnboardingInter),
            color = onSurface.copy(alpha = 0.55f),
            fontSize = 13.sp,
        )
    }
}

/** Formats an ISO "yyyy-MM-dd" string to a human-readable label like "Feb 22". */
private fun formatIsoDateLabel(dateStr: String): String {
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val formatter = SimpleDateFormat("MMM d", Locale.getDefault())
        formatter.format(parser.parse(dateStr)!!)
    }.getOrDefault(dateStr)
}

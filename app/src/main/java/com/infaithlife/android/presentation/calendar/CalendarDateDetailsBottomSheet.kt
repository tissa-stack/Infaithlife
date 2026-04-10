package com.infaithlife.android.presentation.calendar

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.bible.modal.BibleBottomSheetDragHandle
import com.infaithlife.android.presentation.onboarding.OnboardingInter
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarDateDetailsBottomSheet(
    visible: Boolean,
    year: Int,
    month: Int,
    dayOfMonth: Int,
    titleRes: Int,
    descriptionRes: Int,
    onDismiss: () -> Unit
) {
    if (!visible) return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dateLabel = remember(year, month, dayOfMonth) {
        formatShortMonthDay(year, month, dayOfMonth)
    }
    val onSurface = MaterialTheme.colorScheme.onSurface

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = { BibleBottomSheetDragHandle() },
        shape = RoundedCornerShape(0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp)
        ) {
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = OnboardingInter),
                color = onSurface,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(titleRes),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = OnboardingInter),
                color = onSurface,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                lineHeight = 26.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(descriptionRes),
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = OnboardingInter),
                color = onSurface,
                fontSize = 14.sp,
                lineHeight = 22.sp
            )
        }
    }
}

private fun formatShortMonthDay(year: Int, month: Int, dayOfMonth: Int): String {
    val cal = Calendar.getInstance().apply {
        set(year, month, dayOfMonth, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }
    return SimpleDateFormat("MMM d", Locale.getDefault()).format(cal.time)
}

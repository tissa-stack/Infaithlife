package com.infaithlife.android.presentation.bible.modal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.infaithlife.android.R
import com.infaithlife.android.presentation.bible.components.VerseActionButton

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun BibleVerseActionsBottomSheet(
    visible: Boolean,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    if (visible) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            dragHandle = { BibleBottomSheetDragHandle() },
            shape = RoundedCornerShape(0.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                VerseActionButton(
                    text = stringResource(R.string.bible_action_save_prefixed),
                    iconRes = R.drawable.ic_save,
                    showBorder = !isDark,
                    onClick = onSave,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 0.dp)
                )
                VerseActionButton(
                    text = stringResource(R.string.bible_action_copy),
                    iconRes = R.drawable.ic_copy,
                    showBorder = !isDark,
                    onClick = onCopy,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 0.dp)
                )
                VerseActionButton(
                    text = stringResource(R.string.bible_action_share),
                    iconRes = R.drawable.ic_share,
                    showBorder = !isDark,
                    onClick = onShare,
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(min = 0.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

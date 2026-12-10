package com.barisdincer.circlekeep.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.barisdincer.circlekeep.data.LocalCalendarMath
import com.barisdincer.circlekeep.data.presentation.DashboardContactItem
import com.barisdincer.circlekeep.ui.components.DatePickerField
import com.barisdincer.circlekeep.ui.design.CircleOutlinedButton
import com.barisdincer.circlekeep.ui.design.CirclePrimaryButton
import com.barisdincer.circlekeep.ui.design.CircleRadius
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.CircleTonalButton
import java.util.TimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DashboardSnoozeSheet(
    item: DashboardContactItem,
    onDismiss: () -> Unit,
    onSelectDate: (Long) -> Unit,
) {
    val now = remember { System.currentTimeMillis() }
    val utcOffset = remember(now) { TimeZone.getDefault().getOffset(now).toLong() }
    var customDateMillis by remember(item) {
        mutableStateOf(
            item.snoozedUntilDate ?: LocalCalendarMath.snoozeDaysFromNowAtNine(now, 1, utcOffset)
        )
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = CircleRadius.sheet, topEnd = CircleRadius.sheet),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = CircleSpacing.md, vertical = CircleSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(CircleSpacing.md),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(CircleSpacing.xxs)) {
                Text(
                    text = "Hatırlatmayı ertele",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${item.personName} · ${item.contactTypeLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
            ) {
                CircleTonalButton(
                    text = "Yarın",
                    onClick = { onSelectDate(LocalCalendarMath.snoozeDaysFromNowAtNine(now, 1, utcOffset)) },
                    modifier = Modifier.weight(1f),
                )
                CircleTonalButton(
                    text = "3 gün",
                    onClick = { onSelectDate(LocalCalendarMath.snoozeDaysFromNowAtNine(now, 3, utcOffset)) },
                    modifier = Modifier.weight(1f),
                )
                CircleTonalButton(
                    text = "1 hafta",
                    onClick = { onSelectDate(LocalCalendarMath.snoozeDaysFromNowAtNine(now, 7, utcOffset)) },
                    modifier = Modifier.weight(1f),
                )
            }

            DatePickerField(
                label = "Özel tarih",
                selectedMillis = customDateMillis,
                onDateSelected = { picked ->
                    customDateMillis = LocalCalendarMath.atNineAmOnLocalDay(picked, utcOffset)
                },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
            ) {
                CircleOutlinedButton(
                    text = "Vazgeç",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                CirclePrimaryButton(
                    text = "Ertele",
                    onClick = { onSelectDate(customDateMillis) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

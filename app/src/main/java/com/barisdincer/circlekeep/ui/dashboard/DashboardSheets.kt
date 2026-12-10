package com.barisdincer.circlekeep.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.barisdincer.circlekeep.data.ContactType
import com.barisdincer.circlekeep.data.DefaultContactTypes
import com.barisdincer.circlekeep.data.presentation.DashboardContactItem
import com.barisdincer.circlekeep.ui.components.DatePickerField
import com.barisdincer.circlekeep.ui.design.CircleChip
import com.barisdincer.circlekeep.ui.design.CircleOutlinedButton
import com.barisdincer.circlekeep.ui.design.CirclePrimaryButton
import com.barisdincer.circlekeep.ui.design.CircleRadius
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.contactTypeIcon

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun DashboardContactLogSheet(
    item: DashboardContactItem,
    contactTypes: List<ContactType>,
    onDismiss: () -> Unit,
    onConfirm: (typeKey: String, note: String, timestamp: Long) -> Unit,
) {
    val availableTypes = remember(contactTypes) {
        contactTypes.ifEmpty { DefaultContactTypes.all }
    }
    var selectedTypeKey by remember(item) { mutableStateOf(item.contactTypeKey) }
    var selectedTimestamp by remember(item) { mutableLongStateOf(System.currentTimeMillis()) }
    var note by remember(item) { mutableStateOf("") }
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
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = CircleSpacing.md, vertical = CircleSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(CircleSpacing.md),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(CircleSpacing.xxs)) {
                Text(
                    text = item.personName,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Temas kaydı ekle",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs)) {
                Text(
                    text = "İletişim türü",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                ) {
                    availableTypes.forEach { type ->
                        CircleChip(
                            label = type.label,
                            selected = selectedTypeKey == type.key,
                            leadingIcon = contactTypeIcon(type.key),
                            onClick = { selectedTypeKey = type.key },
                        )
                    }
                }
            }

            DatePickerField(
                label = "Tarih",
                selectedMillis = selectedTimestamp,
                onDateSelected = { selectedTimestamp = it },
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Kısa not (opsiyonel)") },
                placeholder = { Text("Ne konuştunuz?") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(CircleRadius.control),
                modifier = Modifier.fillMaxWidth(),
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
                    text = "Kaydet",
                    onClick = { onConfirm(selectedTypeKey, note.trim(), selectedTimestamp) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

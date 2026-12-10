package com.barisdincer.circlekeep.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.barisdincer.circlekeep.data.ContactType
import com.barisdincer.circlekeep.data.DefaultContactTypes
import com.barisdincer.circlekeep.data.Person
import com.barisdincer.circlekeep.data.containsTurkishIgnoreCase
import com.barisdincer.circlekeep.data.sortedByTurkish
import com.barisdincer.circlekeep.ui.design.CircleAvatar
import com.barisdincer.circlekeep.ui.design.CircleChip
import com.barisdincer.circlekeep.ui.design.CircleOutlinedButton
import com.barisdincer.circlekeep.ui.design.CirclePrimaryButton
import com.barisdincer.circlekeep.ui.design.CircleRadius
import com.barisdincer.circlekeep.ui.design.CircleSearchField
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.CircleSubtleCard
import com.barisdincer.circlekeep.ui.design.contactTypeIcon

/**
 * Shared modal bottom sheet for creating or editing a multi-person interaction event.
 * Uses a single LazyColumn (no nested scroll conflicts) with searchable participants.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EventEditorSheet(
    title: String,
    confirmLabel: String,
    candidatePeople: List<Person>,
    initialSelectedPersonIds: List<Int>,
    initialTypeKey: String,
    initialTimestamp: Long,
    initialNote: String,
    contactTypes: List<ContactType>,
    onDismiss: () -> Unit,
    onConfirm: (personIds: List<Int>, typeKey: String, timestamp: Long, note: String) -> Unit,
) {
    val availableTypes = remember(contactTypes) { contactTypes.ifEmpty { DefaultContactTypes.all } }
    var selectedTypeKey by remember { mutableStateOf(initialTypeKey) }
    var selectedTimestamp by remember { mutableLongStateOf(initialTimestamp) }
    var note by remember { mutableStateOf(initialNote) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf(initialSelectedPersonIds.toSet()) }

    val filteredPeople = remember(candidatePeople, searchQuery) {
        candidatePeople
            .filter { it.name.containsTurkishIgnoreCase(searchQuery) || it.phoneNumber.containsTurkishIgnoreCase(searchQuery) }
            .sortedByTurkish { it.name }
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
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = CircleSpacing.md, vertical = CircleSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
            ) {
                item(key = "types") {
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

                item(key = "date") {
                    DatePickerField(
                        label = "Tarih",
                        selectedMillis = selectedTimestamp,
                        onDateSelected = { selectedTimestamp = it },
                    )
                }

                item(key = "note") {
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Kısa not (opsiyonel)") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(CircleRadius.control),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item(key = "participants_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs)) {
                        Text(
                            text = "Katılımcılar (${selectedIds.size})",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (candidatePeople.size > 6) {
                            CircleSearchField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = "Kişi ara...",
                            )
                        }
                    }
                }

                items(filteredPeople, key = { it.id }) { person ->
                    val isSelected = person.id in selectedIds
                    CircleSubtleCard(
                        onClick = {
                            selectedIds = if (isSelected) selectedIds - person.id else selectedIds + person.id
                        },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = CircleSpacing.sm, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
                        ) {
                            CircleAvatar(name = person.name, size = 34.dp)
                            Text(
                                text = person.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
            ) {
                CircleOutlinedButton(text = "Vazgeç", onClick = onDismiss, modifier = Modifier.weight(1f))
                CirclePrimaryButton(
                    text = confirmLabel,
                    enabled = selectedIds.isNotEmpty(),
                    onClick = {
                        onConfirm(selectedIds.toList(), selectedTypeKey, selectedTimestamp, note.trim())
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

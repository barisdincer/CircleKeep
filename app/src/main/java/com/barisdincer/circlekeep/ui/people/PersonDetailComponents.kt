package com.barisdincer.circlekeep.ui.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.barisdincer.circlekeep.data.ContactTypeLabelResolver
import com.barisdincer.circlekeep.data.DefaultContactTypes
import com.barisdincer.circlekeep.data.InteractionLog
import com.barisdincer.circlekeep.data.Person
import com.barisdincer.circlekeep.data.Wave
import com.barisdincer.circlekeep.ui.components.DatePickerField
import com.barisdincer.circlekeep.ui.design.CircleAvatar
import com.barisdincer.circlekeep.ui.design.CircleCard
import com.barisdincer.circlekeep.ui.design.CircleChip
import com.barisdincer.circlekeep.ui.design.CircleEmptyState
import com.barisdincer.circlekeep.ui.design.CircleOutlinedButton
import com.barisdincer.circlekeep.ui.design.CirclePrimaryButton
import com.barisdincer.circlekeep.ui.design.CircleRadius
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.CircleStatusPill
import com.barisdincer.circlekeep.ui.design.CircleSubtleCard
import com.barisdincer.circlekeep.ui.design.CircleTonalButton
import com.barisdincer.circlekeep.ui.design.contactTypeIcon
import com.barisdincer.circlekeep.ui.design.formatShortDate

@Composable
internal fun PersonSummaryHeader(
    person: Person,
    wave: Wave?,
    activeRhythmCount: Int,
    onCall: () -> Unit,
    onMessage: () -> Unit,
    onLogQuickTouch: () -> Unit,
) {
    val hasPhone = person.phoneNumber.isNotBlank()
    CircleCard {
        Column(
            modifier = Modifier.padding(CircleSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
            ) {
                CircleAvatar(name = person.name, size = 54.dp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = person.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (hasPhone) {
                        Text(
                            text = person.phoneNumber,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs)) {
                        CircleStatusPill(
                            label = wave?.name ?: "Grup yok",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        CircleStatusPill(
                            label = "$activeRhythmCount aktif ritim",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
            }

            CircleSubtleCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CircleSpacing.sm, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Son temas",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = formatShortDate(person.lastInteractionDate),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
            ) {
                if (hasPhone) {
                    CircleTonalButton(
                        text = "Ara",
                        icon = Icons.Outlined.Call,
                        onClick = onCall,
                        modifier = Modifier.weight(1f),
                    )
                    CircleTonalButton(
                        text = "Mesaj",
                        icon = Icons.Outlined.ChatBubbleOutline,
                        onClick = onMessage,
                        modifier = Modifier.weight(1f),
                    )
                }
                CirclePrimaryButton(
                    text = "Temas ekle",
                    onClick = onLogQuickTouch,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
internal fun PersonHistorySection(
    logs: List<InteractionLog>,
    contactTypes: List<ContactType>,
    onEditLog: (InteractionLog) -> Unit,
    onDeleteLog: (InteractionLog) -> Unit,
) {
    if (logs.isEmpty()) {
        CircleEmptyState(
            icon = Icons.Outlined.History,
            title = "Henüz temas kaydı yok",
            body = "Bu kişiyle yaptığın görüşme, mesaj veya buluşmalar burada listelenir.",
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs)) {
        logs.forEach { log ->
            val typeLabel = ContactTypeLabelResolver.labelFor(log.type, contactTypes)
            CircleCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = CircleSpacing.md, vertical = CircleSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
                ) {
                    Icon(
                        imageVector = contactTypeIcon(log.type),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "$typeLabel · ${formatShortDate(log.timestamp)}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        if (log.note.isNotBlank()) {
                            Text(
                                text = log.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = { onEditLog(log) }, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Düzenle",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = { onDeleteLog(log) }, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Sil",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun PersonLogEditorSheet(
    title: String,
    initialTypeKey: String,
    initialTimestamp: Long,
    initialNote: String,
    contactTypes: List<ContactType>,
    onDismiss: () -> Unit,
    onConfirm: (typeKey: String, timestamp: Long, note: String) -> Unit,
) {
    val availableTypes = remember(contactTypes) { contactTypes.ifEmpty { DefaultContactTypes.all } }
    var typeKey by remember { mutableStateOf(initialTypeKey) }
    var timestamp by remember { mutableLongStateOf(initialTimestamp) }
    var note by remember { mutableStateOf(initialNote) }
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
            Text(text = title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
            ) {
                availableTypes.forEach { type ->
                    CircleChip(
                        label = type.label,
                        selected = typeKey == type.key,
                        leadingIcon = contactTypeIcon(type.key),
                        onClick = { typeKey = type.key },
                    )
                }
            }
            DatePickerField(
                label = "Tarih",
                selectedMillis = timestamp,
                onDateSelected = { timestamp = it },
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Not (opsiyonel)") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(CircleRadius.control),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
            ) {
                CircleOutlinedButton(text = "Vazgeç", onClick = onDismiss, modifier = Modifier.weight(1f))
                CirclePrimaryButton(
                    text = "Kaydet",
                    onClick = { onConfirm(typeKey, timestamp, note.trim()) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

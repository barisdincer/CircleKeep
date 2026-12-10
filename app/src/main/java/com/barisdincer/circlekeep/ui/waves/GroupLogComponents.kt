package com.barisdincer.circlekeep.ui.waves

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.barisdincer.circlekeep.data.Person
import com.barisdincer.circlekeep.data.containsTurkishIgnoreCase
import com.barisdincer.circlekeep.data.presentation.InteractionLogEvent
import com.barisdincer.circlekeep.data.sortedByTurkish
import com.barisdincer.circlekeep.ui.design.CircleAvatar
import com.barisdincer.circlekeep.ui.design.CircleCard
import com.barisdincer.circlekeep.ui.design.CircleEmptyState
import com.barisdincer.circlekeep.ui.design.CircleOutlinedButton
import com.barisdincer.circlekeep.ui.design.CirclePrimaryButton
import com.barisdincer.circlekeep.ui.design.CircleRadius
import com.barisdincer.circlekeep.ui.design.CircleSearchField
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.CircleSubtleCard
import com.barisdincer.circlekeep.ui.design.contactTypeIcon
import com.barisdincer.circlekeep.ui.design.formatShortDate

@Composable
internal fun GroupEventCard(
    event: InteractionLogEvent,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    CircleCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = CircleSpacing.md, vertical = CircleSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
        ) {
            Icon(
                imageVector = contactTypeIcon(event.type),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "${event.typeLabel} · ${formatShortDate(event.timestamp)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                val participantsSummary = if (event.participantNames.size <= 3) {
                    event.participantNames.joinToString(", ")
                } else {
                    "${event.participantNames.take(3).joinToString(", ")} +${event.participantNames.size - 3}"
                }
                if (participantsSummary.isNotBlank()) {
                    Text(
                        text = participantsSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (event.note.isNotBlank()) {
                    Text(
                        text = event.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            IconButton(onClick = onEdit, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Düzenle",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AddExistingMembersSheet(
    availablePeople: List<Person>,
    onDismiss: () -> Unit,
    onAddSelected: (List<Int>) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf<Set<Int>>(emptySet()) }

    val filteredPeople = remember(availablePeople, searchQuery) {
        availablePeople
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
            Text(
                text = "Mevcut kişileri ekle",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )

            if (availablePeople.isEmpty()) {
                CircleEmptyState(
                    icon = Icons.Outlined.PersonAdd,
                    title = "Eklenecek kişi yok",
                    body = "Tüm kişiler zaten bu grupta yer alıyor.",
                )
            } else {
                CircleSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Kişi ara...",
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                ) {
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
                                    .padding(horizontal = CircleSpacing.sm, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
                            ) {
                                CircleAvatar(name = person.name, size = 36.dp)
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
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
            ) {
                CircleOutlinedButton(text = "Vazgeç", onClick = onDismiss, modifier = Modifier.weight(1f))
                CirclePrimaryButton(
                    text = if (selectedIds.isEmpty()) "Ekle" else "Ekle (${selectedIds.size})",
                    enabled = selectedIds.isNotEmpty(),
                    onClick = { onAddSelected(selectedIds.toList()) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

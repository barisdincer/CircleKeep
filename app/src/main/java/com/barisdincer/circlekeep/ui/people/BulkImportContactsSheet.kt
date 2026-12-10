package com.barisdincer.circlekeep.ui.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.barisdincer.circlekeep.data.Wave
import com.barisdincer.circlekeep.data.containsTurkishIgnoreCase
import com.barisdincer.circlekeep.data.sortedByTurkish
import com.barisdincer.circlekeep.device.PhonebookContact
import com.barisdincer.circlekeep.ui.design.CircleAvatar
import com.barisdincer.circlekeep.ui.design.CircleChip
import com.barisdincer.circlekeep.ui.design.CircleEmptyState
import com.barisdincer.circlekeep.ui.design.CircleOutlinedButton
import com.barisdincer.circlekeep.ui.design.CirclePrimaryButton
import com.barisdincer.circlekeep.ui.design.CircleRadius
import com.barisdincer.circlekeep.ui.design.CircleSearchField
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.CircleSubtleCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BulkImportContactsSheet(
    contacts: List<PhonebookContact>,
    isLoading: Boolean,
    waves: List<Wave>,
    onDismiss: () -> Unit,
    onImport: (selectedContacts: List<PhonebookContact>, waveId: Int?) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var selectedWaveId by remember { mutableStateOf<Int?>(null) }

    val filteredContacts = remember(contacts, searchQuery) {
        contacts.filter { contact ->
            contact.name.containsTurkishIgnoreCase(searchQuery) ||
                contact.phoneNumber.containsTurkishIgnoreCase(searchQuery)
        }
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Rehberden içe aktar",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (isLoading) "Rehber okunuyor..." else "${contacts.size} yeni kişi bulundu",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (!isLoading && filteredContacts.isNotEmpty()) {
                    val allVisibleSelected = filteredContacts.all { it.selectionKey in selectedKeys }
                    TextButton(
                        onClick = {
                            selectedKeys = if (allVisibleSelected) {
                                selectedKeys - filteredContacts.map { it.selectionKey }.toSet()
                            } else {
                                selectedKeys + filteredContacts.map { it.selectionKey }
                            }
                        }
                    ) {
                        Text(if (allVisibleSelected) "Temizle" else "Görünenleri seç")
                    }
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
            } else if (contacts.isEmpty()) {
                CircleEmptyState(
                    icon = Icons.Outlined.Contacts,
                    title = "İçe aktarılacak yeni kişi yok",
                    body = "Rehberindeki kişiler zaten CircleKeep listende bulunuyor.",
                )
            } else {
                CircleSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Rehberde isim veya numara ara...",
                )

                if (waves.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs)) {
                        item {
                            CircleChip(
                                label = "Grup yok",
                                selected = selectedWaveId == null,
                                onClick = { selectedWaveId = null },
                            )
                        }
                        items(waves.sortedByTurkish { it.name }, key = { it.id }) { wave ->
                            CircleChip(
                                label = wave.name,
                                selected = selectedWaveId == wave.id,
                                onClick = { selectedWaveId = wave.id },
                            )
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                ) {
                    items(filteredContacts, key = { it.selectionKey }) { contact ->
                        val isSelected = contact.selectionKey in selectedKeys
                        CircleSubtleCard(
                            onClick = {
                                selectedKeys = if (isSelected) {
                                    selectedKeys - contact.selectionKey
                                } else {
                                    selectedKeys + contact.selectionKey
                                }
                            },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = CircleSpacing.sm, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
                            ) {
                                CircleAvatar(name = contact.name, size = 36.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contact.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = contact.phoneNumber,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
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
                CircleOutlinedButton(
                    text = "Vazgeç",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                CirclePrimaryButton(
                    text = if (selectedKeys.isEmpty()) "İçe aktar" else "Aktar (${selectedKeys.size})",
                    enabled = selectedKeys.isNotEmpty() && !isLoading,
                    onClick = {
                        val chosen = contacts.filter { it.selectionKey in selectedKeys }
                        onImport(chosen, selectedWaveId)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

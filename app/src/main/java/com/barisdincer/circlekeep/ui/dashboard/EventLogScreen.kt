package com.barisdincer.circlekeep.ui.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.barisdincer.circlekeep.data.DefaultContactTypes
import com.barisdincer.circlekeep.data.containsTurkishIgnoreCase
import com.barisdincer.circlekeep.data.sortedByTurkish
import com.barisdincer.circlekeep.ui.NetworkViewModel
import com.barisdincer.circlekeep.ui.components.DatePickerField
import com.barisdincer.circlekeep.ui.design.CircleAvatar
import com.barisdincer.circlekeep.ui.design.CircleCard
import com.barisdincer.circlekeep.ui.design.CircleChip
import com.barisdincer.circlekeep.ui.design.CirclePrimaryButton
import com.barisdincer.circlekeep.ui.design.CircleRadius
import com.barisdincer.circlekeep.ui.design.CircleSearchField
import com.barisdincer.circlekeep.ui.design.CircleSectionHeader
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.CircleTopBar
import com.barisdincer.circlekeep.ui.design.contactTypeIcon

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventLogScreen(
    viewModel: NetworkViewModel,
    onNavigateBack: () -> Unit,
) {
    val people by viewModel.people.collectAsState()
    val waves by viewModel.waves.collectAsState()
    val activeContactTypes by viewModel.activeContactTypes.collectAsState()
    val availableTypes = remember(activeContactTypes) { activeContactTypes.ifEmpty { DefaultContactTypes.all } }
    val wavesById = remember(waves) { waves.associateBy { it.id } }

    var selectedTypeKey by rememberSaveable { mutableStateOf(DefaultContactTypes.MEETING) }
    var selectedTimestamp by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var note by rememberSaveable { mutableStateOf("") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    // Persist selection across people Flow emissions and config changes.
    var selectedIds by rememberSaveable { mutableStateOf(listOf<Int>()) }

    val selectedIdSet = remember(selectedIds) { selectedIds.toSet() }
    val sortedPeople = remember(people, searchQuery, wavesById) {
        people.filter { person ->
            val groupName = person.waveId?.let { wavesById[it]?.name }.orEmpty()
            person.name.containsTurkishIgnoreCase(searchQuery) ||
                person.phoneNumber.containsTurkishIgnoreCase(searchQuery) ||
                groupName.containsTurkishIgnoreCase(searchQuery)
        }.sortedByTurkish { it.name }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CircleTopBar(
                title = "Etkinlik ekle",
                subtitle = if (selectedIds.isEmpty()) "Tek kişi veya grup seç" else "${selectedIds.size} kişi seçili",
                onBack = onNavigateBack,
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.imePadding(),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = CircleSpacing.md, vertical = CircleSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedIds.size} kişi seçili",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = availableTypes.firstOrNull { it.key == selectedTypeKey }?.label ?: "Temas",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        CirclePrimaryButton(
                            text = "Kaydet",
                            enabled = selectedIds.isNotEmpty(),
                            onClick = {
                                viewModel.logInteractions(
                                    personIds = selectedIds,
                                    type = selectedTypeKey,
                                    note = note.trim(),
                                    timestamp = selectedTimestamp,
                                )
                                onNavigateBack()
                            },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = CircleSpacing.md,
                end = CircleSpacing.md,
                top = CircleSpacing.xs,
                bottom = CircleSpacing.lg,
            ),
            verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
        ) {
            item(key = "details_card") {
                CircleCard {
                    Column(
                        modifier = Modifier.padding(CircleSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
                    ) {
                        Text(
                            text = "Temas türü",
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

                        DatePickerField(
                            label = "Tarih",
                            selectedMillis = selectedTimestamp,
                            onDateSelected = { selectedTimestamp = it },
                        )

                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text("Kısa not (opsiyonel)") },
                            placeholder = { Text("Örn. Akşam kahvesi, haftalık arama...") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(CircleRadius.control),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            item(key = "participants_header") {
                CircleSectionHeader(
                    title = "Katılımcılar",
                    count = selectedIds.size,
                    modifier = Modifier.padding(top = CircleSpacing.xxs),
                )
            }

            if (waves.isNotEmpty()) {
                item(key = "group_shortcuts") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                    ) {
                        waves.sortedByTurkish { it.name }.forEach { wave ->
                            val memberIds = people.filter { it.waveId == wave.id }.map { it.id }
                            if (memberIds.isNotEmpty()) {
                                val allSelected = memberIds.all { it in selectedIdSet }
                                CircleChip(
                                    label = "${wave.name} (${memberIds.size})",
                                    selected = allSelected,
                                    onClick = {
                                        selectedIds = if (allSelected) {
                                            selectedIds.filterNot { it in memberIds }
                                        } else {
                                            (selectedIds + memberIds).distinct()
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

            item(key = "participant_search") {
                CircleSearchField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = "Kişi veya grup ara...",
                )
            }

            items(sortedPeople, key = { it.id }) { person ->
                val isSelected = person.id in selectedIdSet
                val groupName = person.waveId?.let { wavesById[it]?.name }
                CircleCard(
                    onClick = {
                        selectedIds = if (isSelected) {
                            selectedIds.filterNot { it == person.id }
                        } else {
                            selectedIds + person.id
                        }
                    },
                    borderColor = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = CircleSpacing.sm, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
                    ) {
                        CircleAvatar(name = person.name, size = 38.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = person.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (groupName != null) {
                                Text(
                                    text = groupName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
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
}

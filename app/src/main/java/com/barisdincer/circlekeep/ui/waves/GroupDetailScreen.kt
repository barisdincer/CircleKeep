package com.barisdincer.circlekeep.ui.waves

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.barisdincer.circlekeep.data.GroupMemberRhythm
import com.barisdincer.circlekeep.data.containsTurkishIgnoreCase
import com.barisdincer.circlekeep.data.groupMemberRhythm
import com.barisdincer.circlekeep.data.presentation.InteractionLogEvent
import com.barisdincer.circlekeep.data.presentation.groupLogsIntoEvents
import com.barisdincer.circlekeep.data.sortedByTurkish
import com.barisdincer.circlekeep.data.statusLabel
import com.barisdincer.circlekeep.ui.NetworkViewModel
import com.barisdincer.circlekeep.ui.components.EventEditorSheet
import com.barisdincer.circlekeep.ui.design.CircleAvatar
import com.barisdincer.circlekeep.ui.design.CircleCard
import com.barisdincer.circlekeep.ui.design.CircleChip
import com.barisdincer.circlekeep.ui.design.CircleDestructiveDialog
import com.barisdincer.circlekeep.ui.design.CircleEmptyState
import com.barisdincer.circlekeep.ui.design.CirclePrimaryButton
import com.barisdincer.circlekeep.ui.design.CircleSearchField
import com.barisdincer.circlekeep.ui.design.CircleSectionHeader
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.CircleStatusPill
import com.barisdincer.circlekeep.ui.design.CircleTonalButton
import com.barisdincer.circlekeep.ui.design.CircleTopBar
import com.barisdincer.circlekeep.ui.design.RhythmState
import com.barisdincer.circlekeep.ui.design.rhythmContainerColor
import com.barisdincer.circlekeep.ui.design.rhythmContentColor
import java.util.TimeZone

@Composable
fun GroupDetailScreen(
    waveId: Int,
    viewModel: NetworkViewModel,
    onNavigateBack: () -> Unit,
    onAddNewPerson: () -> Unit,
    onPersonClick: (Int) -> Unit,
) {
    val waves by viewModel.waves.collectAsState()
    val people by viewModel.people.collectAsState()
    val rhythms by viewModel.personContactRhythms.collectAsState()
    val allContactTypes by viewModel.contactTypes.collectAsState()
    val activeContactTypes by viewModel.activeContactTypes.collectAsState()
    val allInteractions by viewModel.allInteractions.collectAsState()
    val uiMessage by viewModel.uiMessage.collectAsState()
    val nowMillis by viewModel.currentTimeMillis.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val wave = remember(waves, waveId) { waves.firstOrNull { it.id == waveId } }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var onlyWaiting by rememberSaveable { mutableStateOf(false) }
    var showGroupLogSheet by remember { mutableStateOf(false) }
    var showAddExistingSheet by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<InteractionLogEvent?>(null) }
    var deletingEvent by remember { mutableStateOf<InteractionLogEvent?>(null) }

    LaunchedEffect(uiMessage) {
        val message = uiMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearUiMessage()
    }

    if (wave == null) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = { CircleTopBar(title = "Grup", onBack = onNavigateBack) },
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                CircleEmptyState(
                    icon = Icons.Outlined.Groups,
                    title = "Grup bulunamadı",
                    body = "Bu grup silinmiş olabilir.",
                    actionLabel = "Geri dön",
                    onAction = onNavigateBack,
                )
            }
        }
        return
    }

    val utcOffset = remember(nowMillis) { TimeZone.getDefault().getOffset(nowMillis).toLong() }
    val activeKeys = remember(activeContactTypes) {
        activeContactTypes.takeIf { it.isNotEmpty() }?.map { it.key }?.toSet()
    }
    val allGroupPeople = remember(people, waveId) {
        people.filter { it.waveId == waveId }.sortedByTurkish { it.name }
    }
    val memberRhythms = remember(allGroupPeople, wave, rhythms, activeKeys, nowMillis) {
        allGroupPeople.associate { person ->
            person.id to groupMemberRhythm(
                person = person,
                wave = wave,
                nowMillis = nowMillis,
                rhythms = rhythms,
                activeContactTypeKeys = activeKeys,
                utcOffsetMillis = utcOffset,
            )
        }
    }
    val filteredMembers = remember(allGroupPeople, memberRhythms, searchQuery, onlyWaiting) {
        allGroupPeople.filter { person ->
            val rhythm = memberRhythms[person.id]
            val matchesWait = !onlyWaiting || (rhythm?.needsAttention == true)
            val matchesSearch = person.name.containsTurkishIgnoreCase(searchQuery) ||
                person.phoneNumber.containsTurkishIgnoreCase(searchQuery)
            matchesWait && matchesSearch
        }
    }

    val groupPersonIds = remember(allGroupPeople) { allGroupPeople.map { it.id }.toSet() }
    val groupEvents = remember(allInteractions, groupPersonIds, people, waves, allContactTypes, utcOffset) {
        val groupLogs = allInteractions.filter { it.personId in groupPersonIds }
        groupLogsIntoEvents(
            logs = groupLogs,
            peopleById = people.associateBy { it.id },
            wavesById = waves.associateBy { it.id },
            contactTypes = allContactTypes.ifEmpty { DefaultContactTypes.all },
            utcOffsetMillis = utcOffset,
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CircleTopBar(
                title = wave.name,
                subtitle = "${allGroupPeople.size} kişi · ${wave.frequencyDays} günde bir",
                onBack = onNavigateBack,
            )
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
                bottom = CircleSpacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
        ) {
            item(key = "actions_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                ) {
                    CirclePrimaryButton(
                        text = "Toplu temas",
                        icon = Icons.Outlined.Add,
                        enabled = allGroupPeople.isNotEmpty(),
                        onClick = { showGroupLogSheet = true },
                        modifier = Modifier.weight(1f),
                    )
                    CircleTonalButton(
                        text = "Kişi ekle",
                        icon = Icons.Outlined.GroupAdd,
                        onClick = { showAddExistingSheet = true },
                        modifier = Modifier.weight(0.85f),
                    )
                }
            }

            if (allGroupPeople.isNotEmpty()) {
                item(key = "member_filter") {
                    Column(verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs)) {
                        CircleSearchField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = "Grup içinde ara...",
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs)) {
                            CircleChip(
                                label = "Tümü (${allGroupPeople.size})",
                                selected = !onlyWaiting,
                                onClick = { onlyWaiting = false },
                            )
                            val waitingCount = memberRhythms.values.count { it.needsAttention }
                            CircleChip(
                                label = "Bekleyen ($waitingCount)",
                                selected = onlyWaiting,
                                onClick = { onlyWaiting = true },
                            )
                        }
                    }
                }
            }

            item(key = "members_header") {
                CircleSectionHeader(title = "Üyeler", count = filteredMembers.size)
            }

            if (filteredMembers.isEmpty()) {
                item(key = "empty_members") {
                    if (allGroupPeople.isEmpty()) {
                        CircleEmptyState(
                            icon = Icons.Outlined.PersonAdd,
                            title = "Grupta henüz kimse yok",
                            body = "Mevcut kişilerinden ekle veya doğrudan bu gruba yeni kişi oluştur.",
                            actionLabel = "Yeni kişi ekle",
                            onAction = onAddNewPerson,
                        )
                    } else {
                        CircleEmptyState(
                            icon = Icons.Outlined.Groups,
                            title = "Eşleşen üye yok",
                            body = "Arama veya bekleme filtresini temizleyebilirsin.",
                            actionLabel = "Filtreyi temizle",
                            onAction = {
                                searchQuery = ""
                                onlyWaiting = false
                            },
                        )
                    }
                }
            } else {
                items(filteredMembers, key = { "member_${it.id}" }) { person ->
                    val rhythm = memberRhythms[person.id]
                    val state = rhythm.toRhythmState()
                    CircleCard(onClick = { onPersonClick(person.id) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = CircleSpacing.md, vertical = CircleSpacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
                        ) {
                            CircleAvatar(name = person.name, size = 40.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = person.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (rhythm != null) {
                                    Text(
                                        text = "${rhythm.effectiveFrequencyDays} günde bir · ${rhythm.daysSinceLastInteraction} gün önce",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (rhythm != null) {
                                CircleStatusPill(
                                    label = rhythm.statusLabel(),
                                    containerColor = rhythmContainerColor(state),
                                    contentColor = rhythmContentColor(state),
                                )
                            }
                        }
                    }
                }
            }

            if (groupEvents.isNotEmpty()) {
                item(key = "history_header") {
                    CircleSectionHeader(
                        title = "Temas geçmişi",
                        count = groupEvents.size,
                        modifier = Modifier.padding(top = CircleSpacing.xs),
                    )
                }
                items(groupEvents, key = { "event_${it.ids.joinToString("_")}" }) { event ->
                    GroupEventCard(
                        event = event,
                        onEdit = { editingEvent = event },
                        onDelete = { deletingEvent = event },
                    )
                }
            }
        }
    }

    if (showGroupLogSheet) {
        EventEditorSheet(
            title = "${wave.name} · Toplu temas",
            confirmLabel = "Kaydet",
            candidatePeople = allGroupPeople,
            initialSelectedPersonIds = allGroupPeople.map { it.id },
            initialTypeKey = DefaultContactTypes.MEETING,
            initialTimestamp = System.currentTimeMillis(),
            initialNote = "",
            contactTypes = activeContactTypes,
            onDismiss = { showGroupLogSheet = false },
            onConfirm = { personIds, typeKey, timestamp, note ->
                viewModel.logInteractions(personIds, typeKey, note, timestamp)
                showGroupLogSheet = false
            },
        )
    }

    if (showAddExistingSheet) {
        val candidates = remember(people, waveId) { people.filter { it.waveId != waveId } }
        AddExistingMembersSheet(
            availablePeople = candidates,
            onDismiss = { showAddExistingSheet = false },
            onAddSelected = { ids ->
                viewModel.movePeopleToWave(ids, waveId)
                showAddExistingSheet = false
            },
        )
    }

    editingEvent?.let { event ->
        // Always pass allGroupPeople (plus any non-group participants in the event) so active filters never hide members!
        val candidatePeople = remember(allGroupPeople, people, event) {
            val extra = people.filter { it.id in event.personIds && it.waveId != waveId }
            (allGroupPeople + extra).distinctBy { it.id }
        }
        EventEditorSheet(
            title = "Etkinliği düzenle",
            confirmLabel = "Güncelle",
            candidatePeople = candidatePeople,
            initialSelectedPersonIds = event.personIds,
            initialTypeKey = event.type,
            initialTimestamp = event.timestamp,
            initialNote = event.note,
            contactTypes = activeContactTypes,
            onDismiss = { editingEvent = null },
            onConfirm = { personIds, typeKey, timestamp, note ->
                viewModel.replaceInteractionEvent(event.ids, personIds, typeKey, note, timestamp)
                editingEvent = null
            },
        )
    }

    deletingEvent?.let { event ->
        CircleDestructiveDialog(
            title = "Etkinlik silinsin mi?",
            body = "${event.participantCount} kişiye ait bu temas kaydı silinir ve son temas tarihleri güncellenir.",
            confirmLabel = "Sil",
            onConfirm = {
                viewModel.deleteInteractionLogs(event.ids)
                deletingEvent = null
            },
            onDismiss = { deletingEvent = null },
        )
    }
}

private fun GroupMemberRhythm?.toRhythmState(): RhythmState = when {
    this == null -> RhythmState.ON_TRACK
    !isReminderEnabled || isSnoozed -> RhythmState.SNOOZED
    isOverdue -> RhythmState.OVERDUE
    isDueToday -> RhythmState.TODAY
    daysUntilDue in 1..7 -> RhythmState.UPCOMING
    else -> RhythmState.ON_TRACK
}

package com.barisdincer.circlekeep.ui.people

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PersonOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.barisdincer.circlekeep.data.DefaultContactTypes
import com.barisdincer.circlekeep.data.InteractionLog
import com.barisdincer.circlekeep.data.Person
import com.barisdincer.circlekeep.ui.NetworkViewModel
import com.barisdincer.circlekeep.ui.design.CircleDestructiveDialog
import com.barisdincer.circlekeep.ui.design.CircleEmptyState
import com.barisdincer.circlekeep.ui.design.CircleIconAction
import com.barisdincer.circlekeep.ui.design.CirclePrimaryButton
import com.barisdincer.circlekeep.ui.design.CircleSegmentedTabs
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.CircleTopBar
import kotlinx.coroutines.launch

@Composable
fun PersonDetailScreen(
    personId: Int,
    viewModel: NetworkViewModel,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val people by viewModel.people.collectAsState()
    val waves by viewModel.waves.collectAsState()
    val allContactTypes by viewModel.contactTypes.collectAsState()
    val activeContactTypes by viewModel.activeContactTypes.collectAsState()
    val allRhythms by viewModel.personContactRhythms.collectAsState()
    val allInteractions by viewModel.allInteractions.collectAsState()
    val uiMessage by viewModel.uiMessage.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val person = remember(people, personId) { people.firstOrNull { it.id == personId } }
    val personRhythms = remember(allRhythms, personId) { allRhythms.filter { it.personId == personId } }
    val personLogs = remember(allInteractions, personId) {
        allInteractions.filter { it.personId == personId }.sortedByDescending { it.timestamp }
    }
    val availableActiveTypes = remember(activeContactTypes) {
        activeContactTypes.ifEmpty { DefaultContactTypes.all }
    }
    val trackedTypeKeys = remember(person, personRhythms) {
        if (personRhythms.isNotEmpty()) {
            personRhythms.filter { it.isActive }.map { it.contactTypeKey }.toSet()
        } else {
            person?.preferredContactTypeKey?.let { setOf(it) }.orEmpty()
        }
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showDeletePersonDialog by remember { mutableStateOf(false) }
    var showQuickLogSheet by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<InteractionLog?>(null) }
    var deletingLog by remember { mutableStateOf<InteractionLog?>(null) }

    // Initialize draft ONCE per personId so toggling rhythms never wipes unsaved edits.
    var draftInitializedForId by remember { mutableStateOf<Int?>(null) }
    var draft by remember { mutableStateOf<PersonDraftState?>(null) }

    LaunchedEffect(person?.id, personRhythms.isNotEmpty()) {
        val current = person ?: return@LaunchedEffect
        if (draftInitializedForId != current.id) {
            draft = current.toDraftState(
                rhythmFrequencies = personRhythms.associate { it.contactTypeKey to (it.customFrequencyDays?.toString().orEmpty()) }
            )
            draftInitializedForId = current.id
        } else if (draft != null) {
            // Only populate frequencies for newly activated types without touching edited fields.
            val currentMap = draft!!.rhythmFrequencyTextByType.toMutableMap()
            var changed = false
            personRhythms.forEach { rhythm ->
                if (rhythm.contactTypeKey !in currentMap) {
                    currentMap[rhythm.contactTypeKey] = rhythm.customFrequencyDays?.toString().orEmpty()
                    changed = true
                }
            }
            if (changed) {
                draft = draft!!.copy(rhythmFrequencyTextByType = currentMap)
            }
        }
    }

    LaunchedEffect(uiMessage) {
        val message = uiMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearUiMessage()
    }

    if (person == null || draft == null) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = { CircleTopBar(title = "Kişi", onBack = onNavigateBack) },
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                CircleEmptyState(
                    icon = Icons.Outlined.PersonOff,
                    title = "Kişi bulunamadı",
                    body = "Bu kayıt silinmiş olabilir.",
                    actionLabel = "Geri dön",
                    onAction = onNavigateBack,
                )
            }
        }
        return
    }

    val currentDraft = draft!!
    val wave = remember(waves, currentDraft.waveId) { waves.firstOrNull { it.id == currentDraft.waveId } }

    fun saveAllChanges() {
        val trimmedName = currentDraft.name.trim()
        if (trimmedName.isBlank()) {
            scope.launch { snackbarHostState.showSnackbar("Kişi adı boş olamaz.") }
            return
        }
        val updatedPerson = person.copy(
            name = trimmedName,
            phoneNumber = currentDraft.phoneNumber.trim(),
            waveId = currentDraft.waveId,
            tags = currentDraft.tags.trim(),
            notes = currentDraft.notes.trim(),
            reminderEnabled = currentDraft.reminderEnabled,
            preferredContactTypeKey = currentDraft.preferredContactTypeKey,
            customFrequencyDays = currentDraft.customFrequencyText.toIntOrNull()?.takeIf { it > 0 },
            memoryNotes = currentDraft.memoryNotes.trim(),
            nextConversationHint = currentDraft.nextConversationHint.trim(),
            importantDateLabel = currentDraft.importantDateLabel.trim(),
            importantDateMillis = currentDraft.importantDateMillis,
        )
        val frequenciesByType = trackedTypeKeys.associateWith { key ->
            currentDraft.rhythmFrequencyTextByType[key]?.toIntOrNull()?.takeIf { it > 0 }
        }
        viewModel.updatePersonRhythmSettings(updatedPerson, frequenciesByType)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CircleTopBar(
                title = "Kişi detayı",
                onBack = onNavigateBack,
                actions = {
                    Box {
                        CircleIconAction(
                            icon = Icons.Outlined.MoreVert,
                            contentDescription = "Seçenekler",
                            onClick = { showOverflowMenu = true },
                        )
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("Kişiyi sil", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        Icons.Outlined.DeleteOutline,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                    )
                                },
                                onClick = {
                                    showOverflowMenu = false
                                    showDeletePersonDialog = true
                                },
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (selectedTab != 3) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.imePadding(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = CircleSpacing.md, vertical = CircleSpacing.sm),
                        ) {
                            CirclePrimaryButton(
                                text = "Değişiklikleri kaydet",
                                enabled = currentDraft.name.trim().isNotEmpty(),
                                onClick = ::saveAllChanges,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(
                start = CircleSpacing.md,
                end = CircleSpacing.md,
                top = CircleSpacing.xs,
                bottom = CircleSpacing.lg,
            ),
            verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
        ) {
            item(key = "header") {
                PersonSummaryHeader(
                    person = person,
                    wave = wave,
                    activeRhythmCount = trackedTypeKeys.size,
                    onCall = {
                        val safePhone = Uri.encode(person.phoneNumber)
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$safePhone")))
                        }.onFailure {
                            scope.launch { snackbarHostState.showSnackbar("Arama uygulaması açılamadı.") }
                        }
                    },
                    onMessage = {
                        val safePhone = Uri.encode(person.phoneNumber)
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$safePhone")))
                        }.onFailure {
                            scope.launch { snackbarHostState.showSnackbar("Mesaj uygulaması açılamadı.") }
                        }
                    },
                    onLogQuickTouch = { showQuickLogSheet = true },
                )
            }

            item(key = "tabs") {
                CircleSegmentedTabs(
                    tabs = listOf("Genel", "Ritim", "Hafıza", "Geçmiş"),
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it },
                )
            }

            item(key = "tab_content") {
                when (selectedTab) {
                    0 -> PersonGeneralTab(
                        draft = currentDraft,
                        waves = waves,
                        onDraftChange = { draft = it },
                    )
                    1 -> PersonRhythmTab(
                        draft = currentDraft,
                        activeContactTypes = availableActiveTypes,
                        trackedTypeKeys = trackedTypeKeys,
                        onToggleTrackedType = { key, active ->
                            viewModel.setPersonContactRhythmActive(person.id, key, active)
                        },
                        onDraftChange = { draft = it },
                    )
                    2 -> PersonMemoryTab(
                        draft = currentDraft,
                        onDraftChange = { draft = it },
                    )
                    else -> PersonHistorySection(
                        logs = personLogs,
                        contactTypes = allContactTypes.ifEmpty { availableActiveTypes },
                        onEditLog = { editingLog = it },
                        onDeleteLog = { deletingLog = it },
                    )
                }
            }
        }
    }

    if (showQuickLogSheet) {
        PersonLogEditorSheet(
            title = "Temas ekle",
            initialTypeKey = currentDraft.preferredContactTypeKey,
            initialTimestamp = System.currentTimeMillis(),
            initialNote = "",
            contactTypes = availableActiveTypes,
            onDismiss = { showQuickLogSheet = false },
            onConfirm = { typeKey, timestamp, note ->
                viewModel.logInteraction(person.id, typeKey, note, timestamp)
                showQuickLogSheet = false
            },
        )
    }

    editingLog?.let { log ->
        PersonLogEditorSheet(
            title = "Temas kaydını düzenle",
            initialTypeKey = log.type,
            initialTimestamp = log.timestamp,
            initialNote = log.note,
            contactTypes = availableActiveTypes,
            onDismiss = { editingLog = null },
            onConfirm = { typeKey, timestamp, note ->
                viewModel.updateInteractionLog(log.copy(type = typeKey, timestamp = timestamp, note = note))
                editingLog = null
            },
        )
    }

    deletingLog?.let { log ->
        CircleDestructiveDialog(
            title = "Temas kaydı silinsin mi?",
            body = "Bu temas kaydı kalıcı olarak kaldırılır ve son temas tarihi güncellenir.",
            confirmLabel = "Sil",
            onConfirm = {
                viewModel.deleteInteractionLog(log.id)
                deletingLog = null
            },
            onDismiss = { deletingLog = null },
        )
    }

    if (showDeletePersonDialog) {
        CircleDestructiveDialog(
            title = "${person.name} silinsin mi?",
            body = "Kişi, ritim ayarları ve tüm temas geçmişi cihazdan kalıcı olarak silinir.",
            confirmLabel = "Kişiyi sil",
            onConfirm = {
                showDeletePersonDialog = false
                viewModel.deletePerson(person.id)
                onNavigateBack()
            },
            onDismiss = { showDeletePersonDialog = false },
        )
    }
}

private fun Person.toDraftState(rhythmFrequencies: Map<String, String>): PersonDraftState = PersonDraftState(
    name = name,
    phoneNumber = phoneNumber,
    waveId = waveId,
    tags = tags,
    notes = notes,
    reminderEnabled = reminderEnabled,
    preferredContactTypeKey = preferredContactTypeKey,
    customFrequencyText = customFrequencyDays?.toString().orEmpty(),
    rhythmFrequencyTextByType = rhythmFrequencies,
    memoryNotes = memoryNotes,
    nextConversationHint = nextConversationHint,
    importantDateLabel = importantDateLabel,
    importantDateMillis = importantDateMillis,
)

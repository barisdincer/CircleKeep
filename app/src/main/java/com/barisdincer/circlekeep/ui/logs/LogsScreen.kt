package com.barisdincer.circlekeep.ui.logs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.barisdincer.circlekeep.data.DefaultContactTypes
import com.barisdincer.circlekeep.data.presentation.InteractionLogEvent
import com.barisdincer.circlekeep.data.presentation.InteractionLogQuery
import com.barisdincer.circlekeep.data.presentation.InteractionLogView
import com.barisdincer.circlekeep.data.presentation.buildInteractionLogPresentation
import com.barisdincer.circlekeep.ui.NetworkViewModel
import com.barisdincer.circlekeep.ui.components.EventEditorSheet
import com.barisdincer.circlekeep.ui.design.CircleChip
import com.barisdincer.circlekeep.ui.design.CircleDestructiveDialog
import com.barisdincer.circlekeep.ui.design.CircleEmptyState
import com.barisdincer.circlekeep.ui.design.CircleSearchField
import com.barisdincer.circlekeep.ui.design.CircleSectionHeader
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.CircleTopBar
import com.barisdincer.circlekeep.ui.waves.GroupEventCard
import java.util.TimeZone

@Composable
fun LogsScreen(
    viewModel: NetworkViewModel,
    onNavigateBack: () -> Unit,
) {
    val logs by viewModel.allInteractions.collectAsState()
    val people by viewModel.people.collectAsState()
    val waves by viewModel.waves.collectAsState()
    val allContactTypes by viewModel.contactTypes.collectAsState()
    val activeContactTypes by viewModel.activeContactTypes.collectAsState()
    val uiMessage by viewModel.uiMessage.collectAsState()
    val nowMillis by viewModel.currentTimeMillis.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var searchTerm by rememberSaveable { mutableStateOf("") }
    var selectedView by rememberSaveable { mutableStateOf(InteractionLogView.ALL) }
    var editingEvent by remember { mutableStateOf<InteractionLogEvent?>(null) }
    var deletingEvent by remember { mutableStateOf<InteractionLogEvent?>(null) }

    LaunchedEffect(uiMessage) {
        val message = uiMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearUiMessage()
    }

    val utcOffset = remember(nowMillis) { TimeZone.getDefault().getOffset(nowMillis).toLong() }
    val presentation = remember(logs, people, waves, allContactTypes, searchTerm, selectedView, nowMillis, utcOffset) {
        buildInteractionLogPresentation(
            logs = logs,
            people = people,
            waves = waves,
            contactTypes = allContactTypes.ifEmpty { DefaultContactTypes.all },
            query = InteractionLogQuery(searchTerm = searchTerm, view = selectedView),
            currentTimeMillis = nowMillis,
            utcOffsetMillis = utcOffset,
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CircleTopBar(
                title = "Temas geçmişi",
                subtitle = "${presentation.eventCount} etkinlik · ${presentation.totalRecordCount} kayıt",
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
            item(key = "search") {
                CircleSearchField(
                    value = searchTerm,
                    onValueChange = { searchTerm = it },
                    placeholder = "Kişi, not, grup veya tür ara",
                )
            }

            item(key = "view_chips") {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs)) {
                    item {
                        CircleChip(
                            label = "Tümü",
                            selected = selectedView == InteractionLogView.ALL,
                            onClick = { selectedView = InteractionLogView.ALL },
                        )
                    }
                    item {
                        CircleChip(
                            label = "Son 30 gün",
                            selected = selectedView == InteractionLogView.LAST_30_DAYS,
                            onClick = { selectedView = InteractionLogView.LAST_30_DAYS },
                        )
                    }
                    item {
                        CircleChip(
                            label = "Arama",
                            selected = selectedView == InteractionLogView.CALLS,
                            onClick = { selectedView = InteractionLogView.CALLS },
                        )
                    }
                    item {
                        CircleChip(
                            label = "Mesaj",
                            selected = selectedView == InteractionLogView.MESSAGES,
                            onClick = { selectedView = InteractionLogView.MESSAGES },
                        )
                    }
                    item {
                        CircleChip(
                            label = "Buluşma",
                            selected = selectedView == InteractionLogView.MEETINGS,
                            onClick = { selectedView = InteractionLogView.MEETINGS },
                        )
                    }
                }
            }

            if (presentation.events.isEmpty()) {
                item(key = "empty_logs") {
                    val hasFilter = searchTerm.isNotBlank() || selectedView != InteractionLogView.ALL
                    CircleEmptyState(
                        icon = Icons.Outlined.History,
                        title = if (hasFilter) "Eşleşen kayıt bulunamadı" else "Henüz temas kaydı yok",
                        body = if (hasFilter) {
                            "Arama metnini veya filtreyi değiştirip tekrar dene."
                        } else {
                            "Bugün ekranından veya kişi detayından kaydettiğin tüm temaslar burada listelenir."
                        },
                        actionLabel = if (hasFilter) "Filtreyi temizle" else null,
                        onAction = if (hasFilter) {
                            {
                                searchTerm = ""
                                selectedView = InteractionLogView.ALL
                            }
                        } else {
                            null
                        },
                    )
                }
            } else {
                item(key = "events_header") {
                    CircleSectionHeader(title = "Etkinlikler", count = presentation.eventCount)
                }
                items(presentation.events, key = { it.ids.joinToString("_") }) { event ->
                    GroupEventCard(
                        event = event,
                        onEdit = { editingEvent = event },
                        onDelete = { deletingEvent = event },
                    )
                }
            }
        }
    }

    editingEvent?.let { event ->
        EventEditorSheet(
            title = "Etkinliği düzenle",
            confirmLabel = "Güncelle",
            candidatePeople = people,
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
            body = "${event.participantCount} kişiye ait bu temas kaydı kalıcı olarak silinir ve son temas tarihleri güncellenir.",
            confirmLabel = "Sil",
            onConfirm = {
                viewModel.deleteInteractionLogs(event.ids)
                deletingEvent = null
            },
            onDismiss = { deletingEvent = null },
        )
    }
}

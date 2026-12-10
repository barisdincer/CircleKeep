package com.barisdincer.circlekeep.ui.dashboard

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.barisdincer.circlekeep.data.ContactType
import com.barisdincer.circlekeep.data.presentation.DashboardContactItem
import com.barisdincer.circlekeep.data.presentation.DashboardPresentation
import com.barisdincer.circlekeep.ui.NetworkViewModel
import com.barisdincer.circlekeep.ui.SyncUiState
import com.barisdincer.circlekeep.ui.design.CircleCalloutBanner
import com.barisdincer.circlekeep.ui.design.CircleEmptyState
import com.barisdincer.circlekeep.ui.design.CircleIconAction
import com.barisdincer.circlekeep.ui.design.CircleMetricStrip
import com.barisdincer.circlekeep.ui.design.CircleSectionHeader
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.CircleTonalButton
import com.barisdincer.circlekeep.ui.design.CircleTopBar
import com.barisdincer.circlekeep.ui.design.MetricStripItem
import com.barisdincer.circlekeep.ui.design.formatTodayHeaderDate
import com.barisdincer.circlekeep.ui.theme.CircleTheme

@Composable
fun DashboardScreen(
    viewModel: NetworkViewModel,
    onQuickSearch: (() -> Unit)?,
    onAddEventClick: () -> Unit,
    onAddPersonClick: () -> Unit,
    onPersonClick: (Int) -> Unit,
) {
    val context = LocalContext.current
    val presentation by viewModel.dashboardPresentation.collectAsState()
    val syncState by viewModel.syncState.collectAsState()
    val uiMessage by viewModel.uiMessage.collectAsState()
    val activeContactTypes by viewModel.activeContactTypes.collectAsState()
    val nowMillis by viewModel.currentTimeMillis.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var notificationGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationGranted = granted
    }

    val callLogPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.syncCallLog(context)
        } else {
            viewModel.syncCallLog(context)
        }
    }

    LaunchedEffect(uiMessage) {
        val message = uiMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearUiMessage()
    }

    LaunchedEffect(syncState.message, syncState.isSyncing) {
        val message = syncState.message
        if (!syncState.isSyncing && !message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
        }
    }

    DashboardScreenContent(
        presentation = presentation,
        syncState = syncState,
        activeContactTypes = activeContactTypes,
        todayLabel = formatTodayHeaderDate(nowMillis),
        showNotificationPrompt = !notificationGranted,
        snackbarHostState = snackbarHostState,
        onQuickSearch = onQuickSearch,
        onAddEventClick = onAddEventClick,
        onAddPersonClick = onAddPersonClick,
        onPersonClick = onPersonClick,
        onRequestNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onSyncCallLog = {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CALL_LOG,
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                viewModel.syncCallLog(context)
            } else {
                callLogPermissionLauncher.launch(Manifest.permission.READ_CALL_LOG)
            }
        },
        onLogContact = { personId, typeKey, note, timestamp ->
            viewModel.logInteraction(personId, typeKey, note, timestamp)
        },
        onSnoozeContact = { personId, typeKey, untilDate ->
            viewModel.snoozeContactTypeUntil(personId, typeKey, untilDate)
        },
    )
}

@Composable
internal fun DashboardScreenContent(
    presentation: DashboardPresentation,
    syncState: SyncUiState,
    activeContactTypes: List<ContactType>,
    todayLabel: String,
    showNotificationPrompt: Boolean,
    snackbarHostState: SnackbarHostState,
    onQuickSearch: (() -> Unit)?,
    onAddEventClick: () -> Unit,
    onAddPersonClick: () -> Unit,
    onPersonClick: (Int) -> Unit,
    onRequestNotifications: () -> Unit,
    onSyncCallLog: () -> Unit,
    onLogContact: (personId: Int, typeKey: String, note: String, timestamp: Long) -> Unit,
    onSnoozeContact: (personId: Int, typeKey: String, untilDate: Long) -> Unit,
) {
    var upcomingExpanded by rememberSaveable { mutableStateOf(false) }
    var logSheetTarget by remember { mutableStateOf<DashboardContactItem?>(null) }
    var snoozeSheetTarget by remember { mutableStateOf<DashboardContactItem?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CircleTopBar(
                title = "Bugün",
                subtitle = todayLabel,
                actions = {
                    if (onQuickSearch != null) {
                        CircleIconAction(
                            icon = Icons.Outlined.Search,
                            contentDescription = "Hızlı ara",
                            onClick = onQuickSearch,
                        )
                    }
                    DashboardSyncIconButton(
                        isSyncing = syncState.isSyncing,
                        onClick = onSyncCallLog,
                    )
                    CircleIconAction(
                        icon = Icons.Outlined.Add,
                        contentDescription = "Etkinlik ekle",
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = onAddEventClick,
                    )
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = CircleSpacing.md,
                    end = CircleSpacing.md,
                    top = CircleSpacing.xs,
                    bottom = CircleSpacing.xl,
                ),
                verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
            ) {
                item(key = "metric_strip") {
                    CircleMetricStrip(
                        items = listOf(
                            MetricStripItem(
                                value = presentation.overdueCount,
                                label = "Geciken",
                                accentColor = if (presentation.overdueCount > 0) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            ),
                            MetricStripItem(
                                value = presentation.todayCount,
                                label = "Bugün",
                                accentColor = MaterialTheme.colorScheme.primary,
                            ),
                            MetricStripItem(
                                value = presentation.upcomingCount,
                                label = "Yakında",
                                accentColor = CircleTheme.extras.warning,
                                onClick = if (presentation.upcomingContacts.isNotEmpty()) {
                                    { upcomingExpanded = !upcomingExpanded }
                                } else {
                                    null
                                },
                            ),
                        ),
                    )
                }

                if (showNotificationPrompt) {
                    item(key = "notif_prompt") {
                        CircleCalloutBanner(
                            title = "Günlük hatırlatmaları aç",
                            body = "Sadece zamanı gelen yerel ritimler için bildirim alırsın.",
                            icon = Icons.Outlined.NotificationsActive,
                            containerColor = CircleTheme.extras.warningContainer,
                            contentColor = CircleTheme.extras.onWarningContainer,
                            action = {
                                CircleTonalButton(
                                    text = "Aç",
                                    onClick = onRequestNotifications,
                                )
                            },
                        )
                    }
                }

                item(key = "focus_header") {
                    CircleSectionHeader(
                        title = "Öncelik listesi",
                        count = presentation.waitingCount,
                        modifier = Modifier.padding(top = CircleSpacing.xxs),
                        trailing = {
                            TextButton(onClick = onAddEventClick) {
                                Text("Etkinlik ekle")
                            }
                        },
                    )
                }

                if (presentation.focusContacts.isEmpty()) {
                    item(key = "calm_empty") {
                        if (presentation.totalPeopleCount == 0) {
                            CircleEmptyState(
                                icon = Icons.Outlined.PersonAdd,
                                title = "Çevreni oluşturmaya başla",
                                body = "İlk kişini ekleyip hatırlatma ritmini belirle. Her şey yalnızca cihazında kalır.",
                                actionLabel = "Kişi ekle",
                                onAction = onAddPersonClick,
                            )
                        } else {
                            val nextHint = presentation.nextContact?.let {
                                "Sıradaki temas: ${it.personName} (${(-it.daysOverdue).coerceAtLeast(1)} gün sonra)."
                            } ?: "Yaklaşan tüm ritimler takvimde."
                            CircleEmptyState(
                                icon = Icons.Outlined.CheckCircle,
                                title = "Bugün bekleyen temas yok",
                                body = nextHint,
                                actionLabel = "Etkinlik ekle",
                                onAction = onAddEventClick,
                            )
                        }
                    }
                } else {
                    items(
                        items = presentation.focusContacts,
                        key = { "focus_${it.personId}_${it.contactTypeKey}" },
                    ) { item ->
                        DashboardReminderCard(
                            item = item,
                            onOpenPerson = { onPersonClick(item.personId) },
                            onLog = { logSheetTarget = item },
                            onSnooze = { snoozeSheetTarget = item },
                        )
                    }
                }

                if (presentation.snoozedContacts.isNotEmpty()) {
                    item(key = "snoozed_header") {
                        CircleSectionHeader(
                            title = "Ertelenenler",
                            count = presentation.snoozedCount,
                            modifier = Modifier.padding(top = CircleSpacing.xs),
                        )
                    }
                    items(
                        items = presentation.snoozedContacts,
                        key = { "snoozed_${it.personId}_${it.contactTypeKey}" },
                    ) { item ->
                        DashboardReminderCard(
                            item = item,
                            onOpenPerson = { onPersonClick(item.personId) },
                            onLog = { logSheetTarget = item },
                            onSnooze = { snoozeSheetTarget = item },
                        )
                    }
                }

                if (presentation.upcomingContacts.isNotEmpty()) {
                    item(key = "upcoming_section") {
                        DashboardUpcomingSection(
                            contacts = presentation.upcomingContacts,
                            totalUpcomingCount = presentation.upcomingCount,
                            expanded = upcomingExpanded,
                            onToggle = { upcomingExpanded = !upcomingExpanded },
                            onOpenPerson = onPersonClick,
                            onLog = { logSheetTarget = it },
                            onSnooze = { snoozeSheetTarget = it },
                        )
                    }
                }
            }
        }
    }

    logSheetTarget?.let { target ->
        DashboardContactLogSheet(
            item = target,
            contactTypes = activeContactTypes,
            onDismiss = { logSheetTarget = null },
            onConfirm = { typeKey, note, timestamp ->
                onLogContact(target.personId, typeKey, note, timestamp)
                logSheetTarget = null
            },
        )
    }

    snoozeSheetTarget?.let { target ->
        DashboardSnoozeSheet(
            item = target,
            onDismiss = { snoozeSheetTarget = null },
            onSelectDate = { untilMillis ->
                onSnoozeContact(target.personId, target.contactTypeKey, untilMillis)
                snoozeSheetTarget = null
            },
        )
    }
}

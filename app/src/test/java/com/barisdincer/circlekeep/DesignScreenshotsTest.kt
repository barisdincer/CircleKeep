package com.barisdincer.circlekeep

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.barisdincer.circlekeep.data.DAY_MILLIS
import com.barisdincer.circlekeep.data.DefaultContactTypes
import com.barisdincer.circlekeep.data.InteractionLog
import com.barisdincer.circlekeep.data.Person
import com.barisdincer.circlekeep.data.ThemeMode
import com.barisdincer.circlekeep.data.ThemePalette
import com.barisdincer.circlekeep.data.UserPreferences
import com.barisdincer.circlekeep.data.Wave
import com.barisdincer.circlekeep.data.presentation.PeopleListQuery
import com.barisdincer.circlekeep.data.presentation.PeopleListSort
import com.barisdincer.circlekeep.data.presentation.PeopleListView
import com.barisdincer.circlekeep.data.presentation.buildDashboardPresentation
import com.barisdincer.circlekeep.data.presentation.buildPeopleListItems
import com.barisdincer.circlekeep.data.presentation.buildReportsSummary
import com.barisdincer.circlekeep.ui.AppBottomBar
import com.barisdincer.circlekeep.ui.BackupUiState
import com.barisdincer.circlekeep.ui.SyncUiState
import com.barisdincer.circlekeep.ui.dashboard.DashboardScreenContent
import com.barisdincer.circlekeep.ui.design.CircleIconAction
import com.barisdincer.circlekeep.ui.design.CirclePrimaryButton
import com.barisdincer.circlekeep.ui.design.CircleSegmentedTabs
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.CircleTopBar
import com.barisdincer.circlekeep.ui.people.PeopleScreenContent
import com.barisdincer.circlekeep.ui.people.PersonDraftState
import com.barisdincer.circlekeep.ui.people.PersonGeneralTab
import com.barisdincer.circlekeep.ui.people.PersonSummaryHeader
import com.barisdincer.circlekeep.ui.profile.ProfileScreenContent
import com.barisdincer.circlekeep.ui.reports.ReportsScreenContent
import com.barisdincer.circlekeep.ui.theme.CircleKeepTheme
import com.barisdincer.circlekeep.ui.waves.WavesScreenContent
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [35])
class DesignScreenshotsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val now = 1_781_520_000_000L // 15 Haziran 2026
    private val waves = listOf(
        Wave(id = 1, name = "Yakınlar", frequencyDays = 7),
        Wave(id = 2, name = "Arkadaşlar", frequencyDays = 21),
        Wave(id = 3, name = "Tanıdıklar", frequencyDays = 60),
    )
    private val people = listOf(
        Person(
            id = 1,
            name = "Deniz Çelik",
            phoneNumber = "+90 535 333 44 55",
            waveId = 3,
            tags = "iş, tasarım",
            nextConversationHint = "Yeni ofis taşınmasını sor",
            preferredContactTypeKey = DefaultContactTypes.CALL,
            lastInteractionDate = now - 70L * DAY_MILLIS,
        ),
        Person(
            id = 2,
            name = "Selin Arslan",
            phoneNumber = "+90 533 222 33 44",
            waveId = 2,
            tags = "tiyatro",
            nextConversationHint = "Hafta sonu sergi önerisi paylaş",
            preferredContactTypeKey = DefaultContactTypes.MEETING,
            lastInteractionDate = now - 30L * DAY_MILLIS,
        ),
        Person(
            id = 3,
            name = "Elif Yıldız",
            phoneNumber = "+90 532 111 22 33",
            waveId = 1,
            tags = "üniversite, kanka",
            preferredContactTypeKey = DefaultContactTypes.MESSAGE,
            lastInteractionDate = now - 12L * DAY_MILLIS,
        ),
        Person(
            id = 4,
            name = "Zeynep Şahin",
            phoneNumber = "+90 534 444 55 66",
            waveId = 1,
            tags = "aile",
            preferredContactTypeKey = DefaultContactTypes.CALL,
            lastInteractionDate = now - 7L * DAY_MILLIS,
        ),
        Person(
            id = 5,
            name = "Kaan Demir",
            phoneNumber = "+90 536 555 66 77",
            waveId = 2,
            tags = "futbol",
            preferredContactTypeKey = DefaultContactTypes.MEETING,
            lastInteractionDate = now - 5L * DAY_MILLIS,
        ),
        Person(
            id = 6,
            name = "Merve Aydın",
            phoneNumber = "+90 537 666 77 88",
            waveId = 1,
            tags = "aile",
            preferredContactTypeKey = DefaultContactTypes.CALL,
            lastInteractionDate = now - 3L * DAY_MILLIS,
        ),
    )
    private val logs = listOf(
        InteractionLog(id = 1, personId = 6, timestamp = now - 3L * DAY_MILLIS, type = DefaultContactTypes.CALL, note = "Akşam sohbeti"),
        InteractionLog(id = 2, personId = 5, timestamp = now - 5L * DAY_MILLIS, type = DefaultContactTypes.MEETING, note = "Kahve içtik"),
        InteractionLog(id = 3, personId = 4, timestamp = now - 7L * DAY_MILLIS, type = DefaultContactTypes.CALL),
        InteractionLog(id = 4, personId = 3, timestamp = now - 12L * DAY_MILLIS, type = DefaultContactTypes.MESSAGE),
        InteractionLog(id = 5, personId = 2, timestamp = now - 30L * DAY_MILLIS, type = DefaultContactTypes.MEETING),
        InteractionLog(id = 6, personId = 1, timestamp = now - 70L * DAY_MILLIS, type = DefaultContactTypes.CALL),
    )

    private fun outputPath(name: String): String {
        val updateDocs = System.getenv("CIRCLEKEEP_UPDATE_SCREENSHOTS") == "true" ||
            System.getProperty("circlekeep.updateScreenshots") == "true"
        return if (updateDocs) "../docs/screenshots/$name.png" else "build/outputs/screenshots/$name.png"
    }

    @Test
    fun render_dashboard_light_and_dark() {
        val presentation = buildDashboardPresentation(
            people = people,
            waves = waves,
            rhythms = emptyList(),
            contactTypes = DefaultContactTypes.all,
            interactions = logs,
            currentTimeMillis = now,
        )
        captureBothThemes("dashboard", route = "dashboard") {
            DashboardScreenContent(
                presentation = presentation,
                syncState = SyncUiState(),
                activeContactTypes = DefaultContactTypes.all,
                todayLabel = "15 Haziran, Pazartesi",
                showNotificationPrompt = false,
                snackbarHostState = remember { SnackbarHostState() },
                onQuickSearch = {},
                onAddEventClick = {},
                onAddPersonClick = {},
                onPersonClick = {},
                onRequestNotifications = {},
                onSyncCallLog = {},
                onLogContact = { _, _, _, _ -> },
                onSnoozeContact = { _, _, _ -> },
            )
        }
    }

    @Test
    fun render_people_light_and_dark() {
        val items = buildPeopleListItems(
            people = people,
            waves = waves,
            rhythms = emptyList(),
            query = PeopleListQuery(sort = PeopleListSort.STATUS),
            currentTimeMillis = now,
        )
        captureBothThemes("people", route = "people") {
            PeopleScreenContent(
                items = items,
                totalPeopleCount = people.size,
                waves = waves,
                uniqueTags = listOf("aile", "futbol", "iş", "tiyatro"),
                searchTerm = "",
                selectedView = PeopleListView.ALL,
                selectedSort = PeopleListSort.STATUS,
                selectedWaveId = null,
                selectedTag = null,
                snackbarHostState = remember { SnackbarHostState() },
                onSearchTermChange = {},
                onSelectView = {},
                onClearWave = {},
                onClearTag = {},
                onClearAllFilters = {},
                onOpenFilterSheet = {},
                onQuickSearch = {},
                onBulkImportClick = {},
                onAddPersonClick = {},
                onPersonClick = {},
            )
        }
    }

    @Test
    fun render_person_detail_light_and_dark() {
        val person = people.first()
        val wave = waves.first { it.id == person.waveId }
        val draft = PersonDraftState(
            name = person.name,
            phoneNumber = person.phoneNumber,
            waveId = person.waveId,
            tags = person.tags,
            notes = person.notes,
            reminderEnabled = person.reminderEnabled,
            preferredContactTypeKey = person.preferredContactTypeKey,
            customFrequencyText = "",
            rhythmFrequencyTextByType = emptyMap(),
            memoryNotes = "Kahveyi sade sever",
            nextConversationHint = person.nextConversationHint,
            importantDateLabel = "",
            importantDateMillis = null,
        )
        captureBothThemes("person", route = null) {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    CircleTopBar(
                        title = "Kişi detayı",
                        onBack = {},
                        actions = {
                            CircleIconAction(Icons.Outlined.MoreVert, "Seçenekler", onClick = {})
                        },
                    )
                },
                bottomBar = {
                    Surface(color = MaterialTheme.colorScheme.surface) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = CircleSpacing.md, vertical = CircleSpacing.sm),
                            ) {
                                CirclePrimaryButton(
                                    text = "Değişiklikleri kaydet",
                                    onClick = {},
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentPadding = PaddingValues(horizontal = CircleSpacing.md, vertical = CircleSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
                ) {
                    item {
                        PersonSummaryHeader(
                            person = person,
                            wave = wave,
                            activeRhythmCount = 1,
                            onCall = {},
                            onMessage = {},
                            onLogQuickTouch = {},
                        )
                    }
                    item {
                        CircleSegmentedTabs(
                            tabs = listOf("Genel", "Ritim", "Hafıza", "Geçmiş"),
                            selectedIndex = 0,
                            onSelect = {},
                        )
                    }
                    item {
                        PersonGeneralTab(draft = draft, waves = waves, onDraftChange = {})
                    }
                }
            }
        }
    }

    @Test
    fun render_groups_light_and_dark() {
        captureBothThemes("groups", route = "waves") {
            WavesScreenContent(
                selectedTab = 0,
                waves = waves,
                totalWavesCount = waves.size,
                memberCountByWave = mapOf(1 to 3, 2 to 2, 3 to 1),
                contactTypes = DefaultContactTypes.all,
                totalTypesCount = DefaultContactTypes.all.size,
                usageCountByType = mapOf("CALL" to 3, "MESSAGE" to 1, "MEETING" to 2),
                waveSearch = "",
                typeSearch = "",
                snackbarHostState = remember { SnackbarHostState() },
                onSelectTab = {},
                onWaveSearchChange = {},
                onTypeSearchChange = {},
                onQuickSearch = {},
                onAddClick = {},
                onGroupClick = {},
                onEditWave = {},
                onDeleteWave = {},
                onEditType = {},
                onToggleTypeActive = {},
                onDeleteType = {},
            )
        }
    }

    @Test
    fun render_reports_light_and_dark() {
        val summary = buildReportsSummary(
            people = people,
            waves = waves,
            rhythms = emptyList(),
            contactTypes = DefaultContactTypes.all,
            interactions = logs,
            currentTimeMillis = now,
        )
        captureBothThemes("reports", route = "reports") {
            ReportsScreenContent(
                summary = summary,
                onQuickSearch = {},
                onOpenPeople = {},
                onOpenGroup = {},
                onOpenLogs = {},
            )
        }
    }

    @Test
    fun render_profile_light_and_dark() {
        val prefs = UserPreferences(
            displayName = "Barış Dinçer",
            initials = "",
            avatarColorKey = "sage",
            themeMode = ThemeMode.SYSTEM,
            themePalette = ThemePalette.SAGE,
            searchButtonEnabled = true,
        )
        captureBothThemes("profile", route = "profile") {
            ProfileScreenContent(
                userPreferences = prefs,
                backupState = BackupUiState(),
                snackbarHostState = remember { SnackbarHostState() },
                onSaveProfile = { _, _, _ -> },
                onSelectThemeMode = {},
                onSelectThemePalette = {},
                onToggleSearchButton = {},
                onOpenLogs = {},
                onExportBackup = {},
                onRestoreBackup = {},
            )
        }
    }

    private fun captureBothThemes(
        screenName: String,
        route: String?,
        content: @Composable () -> Unit,
    ) {
        val themeState = androidx.compose.runtime.mutableStateOf(ThemeMode.LIGHT)
        composeTestRule.setContent {
            CircleKeepTheme(themeMode = themeState.value, themePalette = ThemePalette.SAGE) {
                PreviewShell(route = route, content = content)
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(filePath = outputPath("$screenName-light"))

        themeState.value = ThemeMode.DARK
        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage(filePath = outputPath("$screenName-dark"))
    }

    @Composable
    private fun PreviewShell(
        route: String?,
        content: @Composable () -> Unit,
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp),
            bottomBar = {
                if (route != null) {
                    AppBottomBar(currentRoute = route, onSelectRoute = {})
                }
            },
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                content()
            }
        }
    }
}

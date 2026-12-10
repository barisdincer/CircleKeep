package com.barisdincer.circlekeep.ui.people

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.barisdincer.circlekeep.data.Person
import com.barisdincer.circlekeep.data.Wave
import com.barisdincer.circlekeep.data.presentation.PeopleListItem
import com.barisdincer.circlekeep.data.presentation.PeopleListQuery
import com.barisdincer.circlekeep.data.presentation.PeopleListSort
import com.barisdincer.circlekeep.data.presentation.PeopleListView
import com.barisdincer.circlekeep.data.presentation.buildPeopleListItems
import com.barisdincer.circlekeep.device.PhonebookContact
import com.barisdincer.circlekeep.device.PhonebookReader
import com.barisdincer.circlekeep.ui.NetworkViewModel
import com.barisdincer.circlekeep.ui.design.CircleChip
import com.barisdincer.circlekeep.ui.design.CircleEmptyState
import com.barisdincer.circlekeep.ui.design.CircleFab
import com.barisdincer.circlekeep.ui.design.CircleIconAction
import com.barisdincer.circlekeep.ui.design.CircleSearchField
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.CircleTopBar
import java.util.TimeZone
import kotlinx.coroutines.launch

@Composable
fun PeopleScreen(
    viewModel: NetworkViewModel,
    onQuickSearch: (() -> Unit)?,
    onAddPersonClick: () -> Unit,
    onPersonClick: (Int) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val people by viewModel.people.collectAsState()
    val waves by viewModel.waves.collectAsState()
    val rhythms by viewModel.personContactRhythms.collectAsState()
    val activeContactTypes by viewModel.activeContactTypes.collectAsState()
    val uniqueTags by viewModel.uniqueTags.collectAsState()
    val uiMessage by viewModel.uiMessage.collectAsState()
    val nowMillis by viewModel.currentTimeMillis.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var searchTerm by rememberSaveable { mutableStateOf("") }
    var selectedView by rememberSaveable { mutableStateOf(PeopleListView.ALL) }
    var selectedSort by rememberSaveable { mutableStateOf(PeopleListSort.STATUS) }
    var selectedWaveId by rememberSaveable { mutableStateOf<Int?>(null) }
    var selectedTag by rememberSaveable { mutableStateOf<String?>(null) }

    var showFilterSheet by remember { mutableStateOf(false) }
    var showBulkImportSheet by remember { mutableStateOf(false) }
    var isLoadingContacts by remember { mutableStateOf(false) }
    var phonebookContacts by remember { mutableStateOf<List<PhonebookContact>>(emptyList()) }

    // Clear stale wave/tag selections if the underlying wave or tag was deleted.
    LaunchedEffect(waves, selectedWaveId) {
        if (selectedWaveId != null && waves.none { it.id == selectedWaveId }) {
            selectedWaveId = null
        }
    }
    LaunchedEffect(uniqueTags, selectedTag) {
        if (selectedTag != null && selectedTag !in uniqueTags) {
            selectedTag = null
        }
    }

    LaunchedEffect(uiMessage) {
        val message = uiMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearUiMessage()
    }

    fun loadPhonebookContacts() {
        showBulkImportSheet = true
        isLoadingContacts = true
        scope.launch {
            phonebookContacts = PhonebookReader.readContactsAsync(context, people)
            isLoadingContacts = false
        }
    }

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            loadPhonebookContacts()
        } else {
            scope.launch { snackbarHostState.showSnackbar("Rehber izni verilmedi.") }
        }
    }

    val activeTypeKeys = remember(activeContactTypes) {
        activeContactTypes.takeIf { it.isNotEmpty() }?.map { it.key }?.toSet()
    }
    val utcOffset = remember(nowMillis) { TimeZone.getDefault().getOffset(nowMillis).toLong() }

    val items = remember(people, waves, rhythms, searchTerm, selectedView, selectedSort, selectedWaveId, selectedTag, activeTypeKeys, nowMillis) {
        buildPeopleListItems(
            people = people,
            waves = waves,
            rhythms = rhythms,
            query = PeopleListQuery(
                searchTerm = searchTerm,
                view = selectedView,
                tag = selectedTag,
                waveId = selectedWaveId,
                sort = selectedSort,
            ),
            activeContactTypeKeys = activeTypeKeys,
            currentTimeMillis = nowMillis,
            utcOffsetMillis = utcOffset,
        )
    }

    PeopleScreenContent(
        items = items,
        totalPeopleCount = people.size,
        waves = waves,
        uniqueTags = uniqueTags,
        searchTerm = searchTerm,
        selectedView = selectedView,
        selectedSort = selectedSort,
        selectedWaveId = selectedWaveId,
        selectedTag = selectedTag,
        snackbarHostState = snackbarHostState,
        onSearchTermChange = { searchTerm = it },
        onSelectView = { selectedView = it },
        onClearWave = { selectedWaveId = null },
        onClearTag = { selectedTag = null },
        onClearAllFilters = {
            searchTerm = ""
            selectedView = PeopleListView.ALL
            selectedSort = PeopleListSort.STATUS
            selectedWaveId = null
            selectedTag = null
        },
        onOpenFilterSheet = { showFilterSheet = true },
        onQuickSearch = onQuickSearch,
        onBulkImportClick = {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CONTACTS,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                loadPhonebookContacts()
            } else {
                contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
            }
        },
        onAddPersonClick = onAddPersonClick,
        onPersonClick = onPersonClick,
    )

    if (showFilterSheet) {
        PeopleFilterSheet(
            selectedView = selectedView,
            selectedSort = selectedSort,
            selectedWaveId = selectedWaveId,
            selectedTag = selectedTag,
            waves = waves,
            uniqueTags = uniqueTags,
            onSelectView = { selectedView = it },
            onSelectSort = { selectedSort = it },
            onSelectWave = { selectedWaveId = it },
            onSelectTag = { selectedTag = it },
            onReset = {
                selectedView = PeopleListView.ALL
                selectedSort = PeopleListSort.STATUS
                selectedWaveId = null
                selectedTag = null
            },
            onDismiss = { showFilterSheet = false },
        )
    }

    if (showBulkImportSheet) {
        BulkImportContactsSheet(
            contacts = phonebookContacts,
            isLoading = isLoadingContacts,
            waves = waves,
            onDismiss = { showBulkImportSheet = false },
            onImport = { selectedContacts, waveId ->
                val now = System.currentTimeMillis()
                viewModel.addPeople(
                    selectedContacts.map { contact ->
                        Person(
                            name = contact.name,
                            phoneNumber = contact.phoneNumber,
                            normalizedPhoneNumber = contact.normalizedPhoneNumber,
                            contactLookupKey = contact.lookupKey,
                            waveId = waveId,
                            addedDate = now,
                            lastInteractionDate = now,
                        )
                    }
                )
                showBulkImportSheet = false
            },
        )
    }
}

@Composable
internal fun PeopleScreenContent(
    items: List<PeopleListItem>,
    totalPeopleCount: Int,
    waves: List<Wave>,
    uniqueTags: List<String>,
    searchTerm: String,
    selectedView: PeopleListView,
    selectedSort: PeopleListSort,
    selectedWaveId: Int?,
    selectedTag: String?,
    snackbarHostState: SnackbarHostState,
    onSearchTermChange: (String) -> Unit,
    onSelectView: (PeopleListView) -> Unit,
    onClearWave: () -> Unit,
    onClearTag: () -> Unit,
    onClearAllFilters: () -> Unit,
    onOpenFilterSheet: () -> Unit,
    onQuickSearch: (() -> Unit)?,
    onBulkImportClick: () -> Unit,
    onAddPersonClick: () -> Unit,
    onPersonClick: (Int) -> Unit,
) {
    val activeFilterCount = listOfNotNull(
        selectedWaveId,
        selectedTag,
        selectedView.takeIf { it == PeopleListView.UNTAGGED },
        selectedSort.takeIf { it != PeopleListSort.STATUS },
    ).size
    val hasActiveFilters = searchTerm.isNotBlank() ||
        selectedView != PeopleListView.ALL ||
        selectedWaveId != null ||
        selectedTag != null

    val selectedWaveName = remember(waves, selectedWaveId) {
        waves.firstOrNull { it.id == selectedWaveId }?.name
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CircleTopBar(
                title = "Kişiler",
                subtitle = "$totalPeopleCount kişi",
                actions = {
                    if (onQuickSearch != null) {
                        CircleIconAction(
                            icon = Icons.Outlined.Search,
                            contentDescription = "Hızlı ara",
                            onClick = onQuickSearch,
                        )
                    }
                    CircleIconAction(
                        icon = Icons.Outlined.Contacts,
                        contentDescription = "Rehberden içe aktar",
                        onClick = onBulkImportClick,
                    )
                },
            )
        },
        floatingActionButton = {
            CircleFab(
                icon = Icons.Outlined.Add,
                contentDescription = "Kişi ekle",
                onClick = onAddPersonClick,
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
                bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
        ) {
            item(key = "search_bar") {
                CircleSearchField(
                    value = searchTerm,
                    onValueChange = onSearchTermChange,
                    placeholder = "İsim, telefon, not veya etiket ara",
                )
            }

            item(key = "single_filter_row") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                ) {
                    LazyRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                    ) {
                        item {
                            CircleChip(
                                label = "Tümü",
                                selected = selectedView == PeopleListView.ALL,
                                onClick = { onSelectView(PeopleListView.ALL) },
                            )
                        }
                        item {
                            CircleChip(
                                label = "Bekleyen",
                                selected = selectedView == PeopleListView.OVERDUE,
                                onClick = { onSelectView(PeopleListView.OVERDUE) },
                            )
                        }
                        item {
                            CircleChip(
                                label = "Yakında",
                                selected = selectedView == PeopleListView.UPCOMING,
                                onClick = { onSelectView(PeopleListView.UPCOMING) },
                            )
                        }
                    }
                    CircleChip(
                        label = if (activeFilterCount > 0) "Filtre ($activeFilterCount)" else "Filtre",
                        selected = activeFilterCount > 0,
                        leadingIcon = Icons.Outlined.FilterList,
                        onClick = onOpenFilterSheet,
                    )
                }
            }

            if (selectedWaveName != null || selectedTag != null || selectedView == PeopleListView.UNTAGGED) {
                item(key = "active_filter_pills") {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs)) {
                        if (selectedWaveName != null) {
                            item {
                                CircleChip(
                                    label = selectedWaveName,
                                    selected = true,
                                    trailingIcon = Icons.Outlined.Close,
                                    onClick = onClearWave,
                                )
                            }
                        }
                        if (selectedTag != null) {
                            item {
                                CircleChip(
                                    label = "#$selectedTag",
                                    selected = true,
                                    trailingIcon = Icons.Outlined.Close,
                                    onClick = onClearTag,
                                )
                            }
                        }
                        if (selectedView == PeopleListView.UNTAGGED) {
                            item {
                                CircleChip(
                                    label = "Etiketsiz",
                                    selected = true,
                                    trailingIcon = Icons.Outlined.Close,
                                    onClick = { onSelectView(PeopleListView.ALL) },
                                )
                            }
                        }
                    }
                }
            }

            if (items.isEmpty()) {
                item(key = "empty_people") {
                    if (totalPeopleCount == 0) {
                        CircleEmptyState(
                            icon = Icons.Outlined.PersonAdd,
                            title = "Henüz kimse eklenmemiş",
                            body = "Yeni bir kişi ekle veya rehberinden seçerek başla.",
                            actionLabel = "Kişi ekle",
                            onAction = onAddPersonClick,
                        )
                    } else {
                        CircleEmptyState(
                            icon = Icons.Outlined.Search,
                            title = "Eşleşen kişi bulunamadı",
                            body = "Arama veya filtre seçimlerini değiştirerek tekrar dene.",
                            actionLabel = if (hasActiveFilters) "Filtreleri temizle" else null,
                            onAction = if (hasActiveFilters) onClearAllFilters else null,
                        )
                    }
                }
            } else {
                items(items, key = { it.person.id }) { item ->
                    PersonListCard(
                        item = item,
                        onClick = { onPersonClick(item.person.id) },
                    )
                }
            }
        }
    }
}

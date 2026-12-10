package com.barisdincer.circlekeep.ui.waves

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.barisdincer.circlekeep.data.ContactType
import com.barisdincer.circlekeep.data.Wave
import com.barisdincer.circlekeep.data.containsTurkishIgnoreCase
import com.barisdincer.circlekeep.data.sortedByTurkish
import com.barisdincer.circlekeep.ui.NetworkViewModel
import com.barisdincer.circlekeep.ui.design.CircleCard
import com.barisdincer.circlekeep.ui.design.CircleDestructiveDialog
import com.barisdincer.circlekeep.ui.design.CircleEmptyState
import com.barisdincer.circlekeep.ui.design.CircleFab
import com.barisdincer.circlekeep.ui.design.CircleIconAction
import com.barisdincer.circlekeep.ui.design.CircleRadius
import com.barisdincer.circlekeep.ui.design.CircleSearchField
import com.barisdincer.circlekeep.ui.design.CircleSegmentedTabs
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.CircleTopBar
import com.barisdincer.circlekeep.ui.design.contactTypeIcon

@Composable
fun WavesScreen(
    viewModel: NetworkViewModel,
    onQuickSearch: (() -> Unit)?,
    onGroupClick: (Int) -> Unit,
) {
    val waves by viewModel.waves.collectAsState()
    val people by viewModel.people.collectAsState()
    val contactTypes by viewModel.contactTypes.collectAsState()
    val allInteractions by viewModel.allInteractions.collectAsState()
    val managementMessage by viewModel.managementMessage.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var waveSearch by rememberSaveable { mutableStateOf("") }
    var typeSearch by rememberSaveable { mutableStateOf("") }

    var showNewWaveSheet by remember { mutableStateOf(false) }
    var editingWave by remember { mutableStateOf<Wave?>(null) }
    var deletingWave by remember { mutableStateOf<Wave?>(null) }
    var showNewTypeSheet by remember { mutableStateOf(false) }
    var editingType by remember { mutableStateOf<ContactType?>(null) }
    var deletingType by remember { mutableStateOf<ContactType?>(null) }

    LaunchedEffect(managementMessage) {
        val message = managementMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearManagementMessage()
    }

    val memberCountByWave = remember(people) { people.groupingBy { it.waveId }.eachCount() }
    val usageCountByType = remember(allInteractions) { allInteractions.groupingBy { it.type }.eachCount() }

    val filteredWaves = remember(waves, waveSearch) {
        waves.filter { it.name.containsTurkishIgnoreCase(waveSearch) }
            .sortedWith(compareBy<Wave> { it.frequencyDays }.thenBy { it.name })
    }
    val filteredTypes = remember(contactTypes, typeSearch) {
        contactTypes.filter { it.label.containsTurkishIgnoreCase(typeSearch) }
            .sortedWith(compareBy<ContactType> { !it.isActive }.thenBy { it.sortOrder }.thenBy { it.label })
    }

    WavesScreenContent(
        selectedTab = selectedTab,
        waves = filteredWaves,
        totalWavesCount = waves.size,
        memberCountByWave = memberCountByWave,
        contactTypes = filteredTypes,
        totalTypesCount = contactTypes.size,
        usageCountByType = usageCountByType,
        waveSearch = waveSearch,
        typeSearch = typeSearch,
        snackbarHostState = snackbarHostState,
        onSelectTab = { selectedTab = it },
        onWaveSearchChange = { waveSearch = it },
        onTypeSearchChange = { typeSearch = it },
        onQuickSearch = onQuickSearch,
        onAddClick = {
            if (selectedTab == 0) showNewWaveSheet = true else showNewTypeSheet = true
        },
        onGroupClick = onGroupClick,
        onEditWave = { editingWave = it },
        onDeleteWave = { deletingWave = it },
        onEditType = { editingType = it },
        onToggleTypeActive = { viewModel.setContactTypeActive(it.key, !it.isActive) },
        onDeleteType = { deletingType = it },
    )

    if (showNewWaveSheet) {
        WaveEditorSheet(
            wave = null,
            onDismiss = { showNewWaveSheet = false },
            onSave = { name, days ->
                viewModel.addWave(name, days)
                showNewWaveSheet = false
            },
        )
    }

    editingWave?.let { wave ->
        WaveEditorSheet(
            wave = wave,
            onDismiss = { editingWave = null },
            onSave = { name, days ->
                viewModel.updateWave(wave.copy(name = name, frequencyDays = days))
                editingWave = null
            },
        )
    }

    deletingWave?.let { wave ->
        CircleDestructiveDialog(
            title = "${wave.name} silinsin mi?",
            body = "Grupta kişi yoksa kalıcı olarak kaldırılır.",
            confirmLabel = "Sil",
            onConfirm = {
                viewModel.deleteWave(wave.id)
                deletingWave = null
            },
            onDismiss = { deletingWave = null },
        )
    }

    if (showNewTypeSheet) {
        ContactTypeEditorSheet(
            contactType = null,
            onDismiss = { showNewTypeSheet = false },
            onSave = { label ->
                viewModel.addContactType(label)
                showNewTypeSheet = false
            },
        )
    }

    editingType?.let { type ->
        ContactTypeEditorSheet(
            contactType = type,
            onDismiss = { editingType = null },
            onSave = { label ->
                viewModel.renameContactType(type.key, label)
                editingType = null
            },
        )
    }

    deletingType?.let { type ->
        CircleDestructiveDialog(
            title = "${type.label} kaldırılsın mı?",
            body = if (type.isDefault) {
                "Varsayılan tür gizlenir; mevcut temas geçmişin korunur."
            } else {
                "Bu iletişim türü kullanılmıyorsa kalıcı olarak silinir."
            },
            confirmLabel = "Kaldır",
            onConfirm = {
                viewModel.deleteContactType(type.key)
                deletingType = null
            },
            onDismiss = { deletingType = null },
        )
    }
}

@Composable
internal fun WavesScreenContent(
    selectedTab: Int,
    waves: List<Wave>,
    totalWavesCount: Int,
    memberCountByWave: Map<Int?, Int>,
    contactTypes: List<ContactType>,
    totalTypesCount: Int,
    usageCountByType: Map<String, Int>,
    waveSearch: String,
    typeSearch: String,
    snackbarHostState: SnackbarHostState,
    onSelectTab: (Int) -> Unit,
    onWaveSearchChange: (String) -> Unit,
    onTypeSearchChange: (String) -> Unit,
    onQuickSearch: (() -> Unit)?,
    onAddClick: () -> Unit,
    onGroupClick: (Int) -> Unit,
    onEditWave: (Wave) -> Unit,
    onDeleteWave: (Wave) -> Unit,
    onEditType: (ContactType) -> Unit,
    onToggleTypeActive: (ContactType) -> Unit,
    onDeleteType: (ContactType) -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CircleTopBar(
                title = "Gruplar",
                subtitle = "$totalWavesCount grup · $totalTypesCount iletişim türü",
                actions = {
                    if (onQuickSearch != null) {
                        CircleIconAction(
                            icon = Icons.Outlined.Search,
                            contentDescription = "Hızlı ara",
                            onClick = onQuickSearch,
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            CircleFab(
                icon = Icons.Outlined.Add,
                contentDescription = if (selectedTab == 0) "Yeni grup" else "Yeni iletişim türü",
                onClick = onAddClick,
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
            item(key = "tabs") {
                CircleSegmentedTabs(
                    tabs = listOf("Gruplar", "İletişim türleri"),
                    selectedIndex = selectedTab,
                    onSelect = onSelectTab,
                )
            }

            item(key = "search") {
                CircleSearchField(
                    value = if (selectedTab == 0) waveSearch else typeSearch,
                    onValueChange = { if (selectedTab == 0) onWaveSearchChange(it) else onTypeSearchChange(it) },
                    placeholder = if (selectedTab == 0) "Grup ara" else "İletişim türü ara",
                )
            }

            if (selectedTab == 0) {
                if (waves.isEmpty()) {
                    item(key = "empty_waves") {
                        CircleEmptyState(
                            icon = Icons.Outlined.Groups,
                            title = "Grup bulunamadı",
                            body = "Yeni bir hatırlatma grubu oluşturup kişilerini ekleyebilirsin.",
                            actionLabel = "Grup ekle",
                            onAction = onAddClick,
                        )
                    }
                } else {
                    items(waves, key = { "wave_${it.id}" }) { wave ->
                        val count = memberCountByWave[wave.id] ?: 0
                        CircleCard(onClick = { onGroupClick(wave.id) }) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = CircleSpacing.md, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(CircleRadius.control),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(42.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.Groups,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = wave.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${wave.frequencyDays} günde bir · $count kişi",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onEditWave(wave) }, modifier = Modifier.size(40.dp)) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = "Düzenle",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(onClick = { onDeleteWave(wave) }, modifier = Modifier.size(40.dp)) {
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
            } else {
                items(contactTypes, key = { "type_${it.key}" }) { type ->
                    val usageCount = usageCountByType[type.key] ?: 0
                    CircleCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = CircleSpacing.md, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(CircleRadius.control),
                                color = if (type.isActive) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier.size(42.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = contactTypeIcon(type.key),
                                        contentDescription = null,
                                        tint = if (type.isActive) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = type.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = buildString {
                                        append("$usageCount temas")
                                        if (!type.isActive) append(" · Gizli")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onToggleTypeActive(type) }, modifier = Modifier.size(40.dp)) {
                                Icon(
                                    imageVector = if (type.isActive) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                    contentDescription = if (type.isActive) "Gizle" else "Göster",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(onClick = { onEditType(type) }, modifier = Modifier.size(40.dp)) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Düzenle",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(onClick = { onDeleteType(type) }, modifier = Modifier.size(40.dp)) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Kaldır",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.barisdincer.circlekeep.ui.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.barisdincer.circlekeep.data.ThemeMode
import com.barisdincer.circlekeep.data.ThemePalette
import com.barisdincer.circlekeep.data.UserPreferences
import com.barisdincer.circlekeep.data.toTurkishUppercase
import com.barisdincer.circlekeep.preferences.UserPreferencesStore
import com.barisdincer.circlekeep.ui.BackupUiState
import com.barisdincer.circlekeep.ui.NetworkViewModel
import com.barisdincer.circlekeep.ui.design.CircleCard
import com.barisdincer.circlekeep.ui.design.CircleDestructiveDialog
import com.barisdincer.circlekeep.ui.design.CircleDivider
import com.barisdincer.circlekeep.ui.design.CircleOutlinedButton
import com.barisdincer.circlekeep.ui.design.CirclePrimaryButton
import com.barisdincer.circlekeep.ui.design.CircleRadius
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.CircleSubtleCard
import com.barisdincer.circlekeep.ui.design.CircleTonalButton
import com.barisdincer.circlekeep.ui.design.CircleTopBar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class ProfileAvatarChoice(
    val key: String,
    val container: Color,
    val content: Color,
)

private val profileAvatarChoices = listOf(
    ProfileAvatarChoice("sage", Color(0xFF2D6A4F), Color(0xFFFFFFFF)),
    ProfileAvatarChoice("ink", Color(0xFF234B7A), Color(0xFFFFFFFF)),
    ProfileAvatarChoice("olive", Color(0xFF4F642B), Color(0xFFFFFFFF)),
    ProfileAvatarChoice("plum", Color(0xFF7A2E4B), Color(0xFFFFFFFF)),
    ProfileAvatarChoice("slate", Color(0xFF475569), Color(0xFFFFFFFF)),
)

@Composable
fun ProfileScreen(
    viewModel: NetworkViewModel,
    userPreferences: UserPreferences,
    preferencesStore: UserPreferencesStore,
    onOpenLogs: () -> Unit,
) {
    val context = LocalContext.current
    val backupState by viewModel.backupState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(context, uri)
        }
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.previewBackupFromUri(context, uri)
        }
    }

    LaunchedEffect(backupState.message, backupState.isBusy) {
        val message = backupState.message
        if (!backupState.isBusy && !message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
        }
    }

    ProfileScreenContent(
        userPreferences = userPreferences,
        backupState = backupState,
        snackbarHostState = snackbarHostState,
        onSaveProfile = { name, initials, colorKey ->
            preferencesStore.updateProfile(name, initials, colorKey)
        },
        onSelectThemeMode = { preferencesStore.updateThemeMode(it) },
        onSelectThemePalette = { preferencesStore.updateThemePalette(it) },
        onToggleSearchButton = { preferencesStore.updateSearchButtonEnabled(it) },
        onOpenLogs = onOpenLogs,
        onExportBackup = {
            val dateStamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            exportLauncher.launch("circlekeep-backup-$dateStamp.json")
        },
        onRestoreBackup = {
            restoreLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
        },
    )

    backupState.pendingRestore?.let { pending ->
        CircleDestructiveDialog(
            title = "Yedek geri yüklensin mi?",
            body = "Seçilen yedekte ${pending.people.size} kişi, ${pending.waves.size} grup ve ${pending.logs.size} temas kaydı var. Bu işlem mevcut yerel verilerinin tamamının yerine yazılır.",
            confirmLabel = "Geri yükle",
            onConfirm = { viewModel.confirmRestoreBackup() },
            onDismiss = { viewModel.dismissPendingRestore() },
        )
    }
}

@Composable
internal fun ProfileScreenContent(
    userPreferences: UserPreferences,
    backupState: BackupUiState,
    snackbarHostState: SnackbarHostState,
    onSaveProfile: (displayName: String, initials: String, avatarColorKey: String) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectThemePalette: (ThemePalette) -> Unit,
    onToggleSearchButton: (Boolean) -> Unit,
    onOpenLogs: () -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
) {
    var editingProfile by remember { mutableStateOf(false) }
    var editName by remember(userPreferences.displayName) { mutableStateOf(userPreferences.displayName) }
    var editInitials by remember(userPreferences.initials) { mutableStateOf(userPreferences.initials) }
    var editColorKey by remember(userPreferences.avatarColorKey) { mutableStateOf(userPreferences.avatarColorKey) }

    val activeChoice = remember(userPreferences.avatarColorKey) {
        profileAvatarChoices.firstOrNull { it.key == userPreferences.avatarColorKey }
            ?: profileAvatarChoices.first()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CircleTopBar(
                title = "Profil",
                subtitle = "Yerel ayarlar ve yedekleme",
            )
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
                bottom = CircleSpacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
        ) {
            item(key = "profile_card") {
                CircleCard {
                    Column(
                        modifier = Modifier.padding(CircleSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(activeChoice.container),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = userPreferences.displayInitials,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = activeChoice.content,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userPreferences.displayName.ifBlank { "CircleKeep profili" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Yerel profil · hesap gerekmez",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = { editingProfile = !editingProfile },
                                modifier = Modifier.size(44.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = "Profili düzenle",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        AnimatedVisibility(visible = editingProfile) {
                            Column(verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm)) {
                                CircleDivider()
                                OutlinedTextField(
                                    value = editName,
                                    onValueChange = { editName = it },
                                    label = { Text("Görünen ad") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(CircleRadius.control),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                OutlinedTextField(
                                    value = editInitials,
                                    onValueChange = { editInitials = it.toTurkishUppercase().take(3) },
                                    label = { Text("Baş harfler (boş bırakılırsa addan türetilir)") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(CircleRadius.control),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(CircleSpacing.sm)) {
                                    profileAvatarChoices.forEach { choice ->
                                        val selected = editColorKey == choice.key
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(choice.container)
                                                .border(
                                                    width = if (selected) 2.dp else 0.dp,
                                                    color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                                    shape = CircleShape,
                                                )
                                                .clickable { editColorKey = choice.key },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = null,
                                                    tint = choice.content,
                                                    modifier = Modifier.size(16.dp),
                                                )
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
                                        onClick = { editingProfile = false },
                                        modifier = Modifier.weight(1f),
                                    )
                                    CirclePrimaryButton(
                                        text = "Kaydet",
                                        onClick = {
                                            onSaveProfile(editName, editInitials, editColorKey)
                                            editingProfile = false
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "logs_card") {
                CircleCard(onClick = onOpenLogs) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(CircleSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(CircleRadius.control),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.History,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Temas geçmişi",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Tüm etkinlik ve temas kayıtlarını incele veya düzenle",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "appearance_card") {
                ProfileAppearanceSection(
                    themeMode = userPreferences.themeMode,
                    themePalette = userPreferences.themePalette,
                    searchButtonEnabled = userPreferences.searchButtonEnabled,
                    onSelectThemeMode = onSelectThemeMode,
                    onSelectThemePalette = onSelectThemePalette,
                    onToggleSearchButton = onToggleSearchButton,
                )
            }

            item(key = "backup_card") {
                CircleCard {
                    Column(
                        modifier = Modifier.padding(CircleSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Description,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Yerel JSON yedeği",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Text(
                            text = "Kişilerini, gruplarını ve temas geçmişini tek bir dosya olarak dışa aktarabilir veya geri yükleyebilirsin.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                        ) {
                            CirclePrimaryButton(
                                text = "Dışa aktar",
                                icon = Icons.Outlined.Upload,
                                enabled = !backupState.isBusy,
                                onClick = onExportBackup,
                                modifier = Modifier.weight(1f),
                            )
                            CircleTonalButton(
                                text = "Geri yükle",
                                icon = Icons.Outlined.Download,
                                enabled = !backupState.isBusy,
                                onClick = onRestoreBackup,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            item(key = "privacy_note") {
                CircleSubtleCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(CircleSpacing.md),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Tüm verilerin yalnızca bu cihazda saklanır. İnternet izni, bulut senkronizasyonu veya takip kodu bulunmaz.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

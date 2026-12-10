package com.barisdincer.circlekeep.ui.people

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.core.content.ContextCompat
import com.barisdincer.circlekeep.data.DefaultContactTypes
import com.barisdincer.circlekeep.data.sortedByTurkish
import com.barisdincer.circlekeep.ui.NetworkViewModel
import com.barisdincer.circlekeep.ui.components.DatePickerField
import com.barisdincer.circlekeep.ui.design.CircleCard
import com.barisdincer.circlekeep.ui.design.CircleChip
import com.barisdincer.circlekeep.ui.design.CirclePrimaryButton
import com.barisdincer.circlekeep.ui.design.CircleRadius
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.CircleTonalButton
import com.barisdincer.circlekeep.ui.design.CircleTopBar
import com.barisdincer.circlekeep.ui.design.contactTypeIcon
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddPersonScreen(
    viewModel: NetworkViewModel,
    initialWaveId: Int? = null,
    onNavigateBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val waves by viewModel.waves.collectAsState()
    val activeContactTypes by viewModel.activeContactTypes.collectAsState()
    val availableTypes = remember(activeContactTypes) { activeContactTypes.ifEmpty { DefaultContactTypes.all } }
    val snackbarHostState = remember { SnackbarHostState() }

    var name by rememberSaveable { mutableStateOf("") }
    var phoneNumber by rememberSaveable { mutableStateOf("") }
    var contactLookupKey by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedWaveId by rememberSaveable { mutableStateOf(initialWaveId) }
    var customFrequencyText by rememberSaveable { mutableStateOf("") }
    var selectedTypeKey by rememberSaveable { mutableStateOf(DefaultContactTypes.CALL) }
    var recordInitialContact by rememberSaveable { mutableStateOf(false) }
    var initialTimestamp by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    var initialNote by rememberSaveable { mutableStateOf("") }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickContact()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val picked = withContext(Dispatchers.IO) { readPickedContact(context.applicationContext, uri) }
                if (picked != null) {
                    name = picked.name
                    phoneNumber = picked.phoneNumber
                    contactLookupKey = picked.lookupKey
                }
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            contactPickerLauncher.launch(null)
        } else {
            scope.launch { snackbarHostState.showSnackbar("Rehber izni verilmedi.") }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CircleTopBar(
                title = "Yeni kişi",
                onBack = onNavigateBack,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = CircleSpacing.md, vertical = CircleSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
        ) {
            CircleTonalButton(
                text = "Rehberden kişi seç",
                icon = Icons.Outlined.Contacts,
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.READ_CONTACTS,
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        contactPickerLauncher.launch(null)
                    } else {
                        permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )

            CircleCard {
                Column(
                    modifier = Modifier.padding(CircleSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
                ) {
                    Text("Kimlik", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Ad soyad") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = RoundedCornerShape(CircleRadius.control),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = phoneNumber,
                        onValueChange = { phoneNumber = it },
                        label = { Text("Telefon (opsiyonel)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(CircleRadius.control),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            CircleCard {
                Column(
                    modifier = Modifier.padding(CircleSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
                ) {
                    Text("Ritim ve grup", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                    ) {
                        CircleChip(
                            label = "Grup yok",
                            selected = selectedWaveId == null,
                            onClick = { selectedWaveId = null },
                        )
                        waves.sortedByTurkish { it.name }.forEach { wave ->
                            CircleChip(
                                label = "${wave.name} (${wave.frequencyDays}g)",
                                selected = selectedWaveId == wave.id,
                                onClick = { selectedWaveId = wave.id },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customFrequencyText,
                        onValueChange = { value -> customFrequencyText = value.filter { it.isDigit() } },
                        label = { Text("Özel sıklık (gün, opsiyonel)") },
                        placeholder = { Text("Boş bırakılırsa grup ritmi kullanılır") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(CircleRadius.control),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            CircleCard {
                Column(
                    modifier = Modifier.padding(CircleSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
                ) {
                    Text("Tercih edilen temas", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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

                    Row(horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs)) {
                        CircleChip(
                            label = "Sadece kişi ekle",
                            selected = !recordInitialContact,
                            onClick = { recordInitialContact = false },
                        )
                        CircleChip(
                            label = "Son teması da kaydet",
                            selected = recordInitialContact,
                            onClick = { recordInitialContact = true },
                        )
                    }

                    if (recordInitialContact) {
                        DatePickerField(
                            label = "Son temas tarihi",
                            selectedMillis = initialTimestamp,
                            onDateSelected = { initialTimestamp = it },
                        )
                        OutlinedTextField(
                            value = initialNote,
                            onValueChange = { initialNote = it },
                            label = { Text("Kısa not (opsiyonel)") },
                            minLines = 2,
                            maxLines = 3,
                            shape = RoundedCornerShape(CircleRadius.control),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            CirclePrimaryButton(
                text = "Kişiyi kaydet",
                enabled = name.trim().isNotEmpty(),
                onClick = {
                    val customDays = customFrequencyText.toIntOrNull()?.takeIf { it > 0 }
                    viewModel.addPerson(
                        name = name.trim(),
                        phoneNumber = phoneNumber.trim(),
                        waveId = selectedWaveId,
                        contactLookupKey = contactLookupKey,
                        initialInteractionType = if (recordInitialContact) selectedTypeKey else selectedTypeKey,
                        initialInteractionTimestamp = if (recordInitialContact) initialTimestamp else null,
                        initialInteractionNote = if (recordInitialContact) initialNote.trim() else "",
                        customFrequencyDays = customDays,
                    )
                    onNavigateBack()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = CircleSpacing.xs),
            )
        }
    }
}

private data class PickedContact(
    val name: String,
    val phoneNumber: String,
    val lookupKey: String?,
)

private fun readPickedContact(context: Context, contactUri: Uri): PickedContact? {
    var contactId: String? = null
    var name = ""
    var lookupKey: String? = null

    context.contentResolver.query(
        contactUri,
        arrayOf(
            ContactsContract.Contacts._ID,
            ContactsContract.Contacts.DISPLAY_NAME,
            ContactsContract.Contacts.LOOKUP_KEY,
        ),
        null,
        null,
        null,
    )?.use { cursor ->
        if (cursor.moveToFirst()) {
            contactId = cursor.getString(0)
            name = cursor.getString(1).orEmpty().trim()
            lookupKey = cursor.getString(2)
        }
    }

    var phone = ""
    if (!contactId.isNullOrBlank()) {
        context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER),
            "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
            arrayOf(contactId),
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                phone = cursor.getString(0).orEmpty().trim()
            }
        }
    }

    return if (name.isBlank()) null else PickedContact(name, phone, lookupKey)
}

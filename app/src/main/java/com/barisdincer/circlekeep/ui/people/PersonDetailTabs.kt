package com.barisdincer.circlekeep.ui.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.barisdincer.circlekeep.data.ContactType
import com.barisdincer.circlekeep.data.Wave
import com.barisdincer.circlekeep.data.sortedByTurkish
import com.barisdincer.circlekeep.ui.components.DatePickerField
import com.barisdincer.circlekeep.ui.design.CircleCard
import com.barisdincer.circlekeep.ui.design.CircleChip
import com.barisdincer.circlekeep.ui.design.CircleDivider
import com.barisdincer.circlekeep.ui.design.CircleRadius
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.contactTypeIcon

internal data class PersonDraftState(
    val name: String,
    val phoneNumber: String,
    val waveId: Int?,
    val tags: String,
    val notes: String,
    val reminderEnabled: Boolean,
    val preferredContactTypeKey: String,
    val customFrequencyText: String,
    val rhythmFrequencyTextByType: Map<String, String>,
    val memoryNotes: String,
    val nextConversationHint: String,
    val importantDateLabel: String,
    val importantDateMillis: Long?,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonGeneralTab(
    draft: PersonDraftState,
    waves: List<Wave>,
    onDraftChange: (PersonDraftState) -> Unit,
) {
    CircleCard {
        Column(
            modifier = Modifier.padding(CircleSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
        ) {
            Text("Temel bilgiler", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = draft.name,
                onValueChange = { onDraftChange(draft.copy(name = it)) },
                label = { Text("Ad soyad") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(CircleRadius.control),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = draft.phoneNumber,
                onValueChange = { onDraftChange(draft.copy(phoneNumber = it)) },
                label = { Text("Telefon") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(CircleRadius.control),
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "Grup",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
            ) {
                CircleChip(
                    label = "Grup yok",
                    selected = draft.waveId == null,
                    onClick = { onDraftChange(draft.copy(waveId = null)) },
                )
                waves.sortedByTurkish { it.name }.forEach { wave ->
                    CircleChip(
                        label = "${wave.name} (${wave.frequencyDays}g)",
                        selected = draft.waveId == wave.id,
                        onClick = { onDraftChange(draft.copy(waveId = wave.id)) },
                    )
                }
            }
            OutlinedTextField(
                value = draft.tags,
                onValueChange = { onDraftChange(draft.copy(tags = it)) },
                label = { Text("Etiketler (virgülle ayır)") },
                placeholder = { Text("aile, okul, iş") },
                singleLine = true,
                shape = RoundedCornerShape(CircleRadius.control),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PersonRhythmTab(
    draft: PersonDraftState,
    activeContactTypes: List<ContactType>,
    trackedTypeKeys: Set<String>,
    onToggleTrackedType: (String, Boolean) -> Unit,
    onDraftChange: (PersonDraftState) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm)) {
        CircleCard {
            Column(
                modifier = Modifier.padding(CircleSpacing.md),
                verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Hatırlatmalar",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = if (draft.reminderEnabled) "Zamanı gelince Bugün listesinde görünür" else "Hatırlatmalar duraklatıldı",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = draft.reminderEnabled,
                        onCheckedChange = { onDraftChange(draft.copy(reminderEnabled = it)) },
                    )
                }

                CircleDivider()

                Text(
                    text = "Varsayılan iletişim türü",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                ) {
                    activeContactTypes.forEach { type ->
                        CircleChip(
                            label = type.label,
                            selected = draft.preferredContactTypeKey == type.key,
                            leadingIcon = contactTypeIcon(type.key),
                            onClick = { onDraftChange(draft.copy(preferredContactTypeKey = type.key)) },
                        )
                    }
                }

                OutlinedTextField(
                    value = draft.customFrequencyText,
                    onValueChange = { value ->
                        onDraftChange(draft.copy(customFrequencyText = value.filter { it.isDigit() }))
                    },
                    label = { Text("Kişiye özel genel sıklık (gün)") },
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
                Text(
                    text = "Tür bazlı ritimler",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                ) {
                    activeContactTypes.forEach { type ->
                        val isTracked = type.key in trackedTypeKeys
                        CircleChip(
                            label = type.label,
                            selected = isTracked,
                            leadingIcon = contactTypeIcon(type.key),
                            onClick = { onToggleTrackedType(type.key, !isTracked) },
                        )
                    }
                }

                activeContactTypes.filter { it.key in trackedTypeKeys }.forEach { type ->
                    val currentValue = draft.rhythmFrequencyTextByType[type.key].orEmpty()
                    OutlinedTextField(
                        value = currentValue,
                        onValueChange = { value ->
                            val filtered = value.filter { it.isDigit() }
                            val updated = draft.rhythmFrequencyTextByType.toMutableMap().apply {
                                put(type.key, filtered)
                            }
                            onDraftChange(draft.copy(rhythmFrequencyTextByType = updated))
                        },
                        label = { Text("${type.label} sıklığı (gün, opsiyonel)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(CircleRadius.control),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
internal fun PersonMemoryTab(
    draft: PersonDraftState,
    onDraftChange: (PersonDraftState) -> Unit,
) {
    CircleCard {
        Column(
            modifier = Modifier.padding(CircleSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
        ) {
            Text("Hafıza ve notlar", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = draft.nextConversationHint,
                onValueChange = { onDraftChange(draft.copy(nextConversationHint = it)) },
                label = { Text("Bir sonraki konuşmada sor") },
                placeholder = { Text("Örn. Yeni işi nasıl gidiyor?") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(CircleRadius.control),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = draft.memoryNotes,
                onValueChange = { onDraftChange(draft.copy(memoryNotes = it)) },
                label = { Text("Hatırlanacak detaylar") },
                placeholder = { Text("İlgi alanları, sevdiği kahve, aile notları...") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(CircleRadius.control),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = draft.notes,
                onValueChange = { onDraftChange(draft.copy(notes = it)) },
                label = { Text("Genel notlar") },
                minLines = 2,
                maxLines = 5,
                shape = RoundedCornerShape(CircleRadius.control),
                modifier = Modifier.fillMaxWidth(),
            )
            CircleDivider()
            OutlinedTextField(
                value = draft.importantDateLabel,
                onValueChange = { onDraftChange(draft.copy(importantDateLabel = it)) },
                label = { Text("Önemli gün başlığı") },
                placeholder = { Text("Doğum günü, yıldönümü...") },
                singleLine = true,
                shape = RoundedCornerShape(CircleRadius.control),
                modifier = Modifier.fillMaxWidth(),
            )
            DatePickerField(
                label = "Önemli tarih",
                selectedMillis = draft.importantDateMillis,
                onDateSelected = { onDraftChange(draft.copy(importantDateMillis = it)) },
                clearLabel = "Tarihi temizle",
                onClear = { onDraftChange(draft.copy(importantDateMillis = null)) },
            )
        }
    }
}

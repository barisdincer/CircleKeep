package com.barisdincer.circlekeep.ui.waves

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.barisdincer.circlekeep.data.ContactType
import com.barisdincer.circlekeep.data.Wave
import com.barisdincer.circlekeep.ui.design.CircleOutlinedButton
import com.barisdincer.circlekeep.ui.design.CirclePrimaryButton
import com.barisdincer.circlekeep.ui.design.CircleRadius
import com.barisdincer.circlekeep.ui.design.CircleSpacing

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WaveEditorSheet(
    wave: Wave?,
    onDismiss: () -> Unit,
    onSave: (name: String, frequencyDays: Int) -> Unit,
) {
    var name by remember(wave) { mutableStateOf(wave?.name.orEmpty()) }
    var daysText by remember(wave) { mutableStateOf(wave?.frequencyDays?.toString() ?: "14") }
    val days = daysText.toIntOrNull()
    val valid = name.trim().isNotEmpty() && days != null && days > 0

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = CircleRadius.sheet, topEnd = CircleRadius.sheet),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = CircleSpacing.md, vertical = CircleSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(CircleSpacing.md),
        ) {
            Text(
                text = if (wave == null) "Yeni grup" else "Grubu düzenle",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Grup adı") },
                placeholder = { Text("Örn. Yakınlar, Üniversite") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(CircleRadius.control),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = daysText,
                onValueChange = { value -> daysText = value.filter { it.isDigit() } },
                label = { Text("Hatırlatma sıklığı (gün)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(CircleRadius.control),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
            ) {
                CircleOutlinedButton(text = "Vazgeç", onClick = onDismiss, modifier = Modifier.weight(1f))
                CirclePrimaryButton(
                    text = "Kaydet",
                    enabled = valid,
                    onClick = { if (days != null) onSave(name.trim(), days) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ContactTypeEditorSheet(
    contactType: ContactType?,
    onDismiss: () -> Unit,
    onSave: (label: String) -> Unit,
) {
    var label by remember(contactType) { mutableStateOf(contactType?.label.orEmpty()) }
    val valid = label.trim().isNotEmpty()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = CircleRadius.sheet, topEnd = CircleRadius.sheet),
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = CircleSpacing.md, vertical = CircleSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(CircleSpacing.md),
        ) {
            Text(
                text = if (contactType == null) "Yeni iletişim türü" else "İletişim türünü düzenle",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Tür adı") },
                placeholder = { Text("Örn. Kahve, Yürüyüş, Görüntülü arama") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(CircleRadius.control),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
            ) {
                CircleOutlinedButton(text = "Vazgeç", onClick = onDismiss, modifier = Modifier.weight(1f))
                CirclePrimaryButton(
                    text = "Kaydet",
                    enabled = valid,
                    onClick = { onSave(label.trim()) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

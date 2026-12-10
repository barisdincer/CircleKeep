package com.barisdincer.circlekeep.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.barisdincer.circlekeep.data.Person
import com.barisdincer.circlekeep.data.Wave
import com.barisdincer.circlekeep.data.containsTurkishIgnoreCase
import com.barisdincer.circlekeep.data.sortedByTurkish
import com.barisdincer.circlekeep.ui.design.CircleAvatar
import com.barisdincer.circlekeep.ui.design.CircleEmptyState
import com.barisdincer.circlekeep.ui.design.CircleSearchField
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.CircleSubtleCard

@Composable
internal fun QuickSearchDialog(
    people: List<Person>,
    waves: List<Wave>,
    onDismiss: () -> Unit,
    onPersonClick: (Int) -> Unit,
    onWaveClick: (Int) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val wavesById = remember(waves) { waves.associateBy { it.id } }

    val matchingPeople = remember(people, wavesById, query) {
        people.filter { person ->
            val waveName = person.waveId?.let { wavesById[it]?.name }.orEmpty()
            person.name.containsTurkishIgnoreCase(query) ||
                person.phoneNumber.containsTurkishIgnoreCase(query) ||
                person.tags.containsTurkishIgnoreCase(query) ||
                person.notes.containsTurkishIgnoreCase(query) ||
                waveName.containsTurkishIgnoreCase(query)
        }.sortedByTurkish { it.name }.take(8)
    }

    val matchingWaves = remember(waves, query) {
        waves.filter { it.name.containsTurkishIgnoreCase(query) }
            .sortedByTurkish { it.name }
            .take(5)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hızlı ara", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm)) {
                CircleSearchField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Kişi, grup veya etiket...",
                )
                if (matchingPeople.isEmpty() && matchingWaves.isEmpty()) {
                    CircleEmptyState(
                        icon = Icons.Outlined.Search,
                        title = "Sonuç bulunamadı",
                        body = "Farklı bir isim, telefon veya etiket deneyebilirsin.",
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                    ) {
                        if (matchingPeople.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Kişiler",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            items(matchingPeople, key = { "p_${it.id}" }) { person ->
                                val groupName = person.waveId?.let { wavesById[it]?.name }
                                CircleSubtleCard(onClick = { onPersonClick(person.id) }) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        CircleAvatar(name = person.name, size = 34.dp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = person.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            val meta = listOfNotNull(groupName, person.phoneNumber.ifBlank { null })
                                                .joinToString(" · ")
                                            if (meta.isNotBlank()) {
                                                Text(
                                                    text = meta,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (matchingWaves.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Gruplar",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = CircleSpacing.xxs),
                                )
                            }
                            items(matchingWaves, key = { "w_${it.id}" }) { wave ->
                                CircleSubtleCard(onClick = { onWaveClick(wave.id) }) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Groups,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = wave.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                text = "${wave.frequencyDays} günde bir",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Kapat")
            }
        },
    )
}

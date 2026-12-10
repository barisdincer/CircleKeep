package com.barisdincer.circlekeep.ui.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import com.barisdincer.circlekeep.data.Wave
import com.barisdincer.circlekeep.data.presentation.PeopleListSort
import com.barisdincer.circlekeep.data.presentation.PeopleListView
import com.barisdincer.circlekeep.data.sortedByTurkish
import com.barisdincer.circlekeep.ui.design.CircleChip
import com.barisdincer.circlekeep.ui.design.CirclePrimaryButton
import com.barisdincer.circlekeep.ui.design.CircleRadius
import com.barisdincer.circlekeep.ui.design.CircleSpacing

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun PeopleFilterSheet(
    selectedView: PeopleListView,
    selectedSort: PeopleListSort,
    selectedWaveId: Int?,
    selectedTag: String?,
    waves: List<Wave>,
    uniqueTags: List<String>,
    onSelectView: (PeopleListView) -> Unit,
    onSelectSort: (PeopleListSort) -> Unit,
    onSelectWave: (Int?) -> Unit,
    onSelectTag: (String?) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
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
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = CircleSpacing.md, vertical = CircleSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(CircleSpacing.md),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Filtrele ve sırala",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                TextButton(onClick = onReset) {
                    Text("Sıfırla")
                }
            }

            FilterGroupSection(title = "Sıralama") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                ) {
                    CircleChip(
                        label = "Öncelik",
                        selected = selectedSort == PeopleListSort.STATUS,
                        onClick = { onSelectSort(PeopleListSort.STATUS) },
                    )
                    CircleChip(
                        label = "A–Z",
                        selected = selectedSort == PeopleListSort.NAME,
                        onClick = { onSelectSort(PeopleListSort.NAME) },
                    )
                    CircleChip(
                        label = "Son temas",
                        selected = selectedSort == PeopleListSort.LAST_CONTACT,
                        onClick = { onSelectSort(PeopleListSort.LAST_CONTACT) },
                    )
                }
            }

            FilterGroupSection(title = "Durum") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                    verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                ) {
                    CircleChip(
                        label = "Tümü",
                        selected = selectedView == PeopleListView.ALL,
                        onClick = { onSelectView(PeopleListView.ALL) },
                    )
                    CircleChip(
                        label = "Bekleyen",
                        selected = selectedView == PeopleListView.OVERDUE,
                        onClick = { onSelectView(PeopleListView.OVERDUE) },
                    )
                    CircleChip(
                        label = "Yakında",
                        selected = selectedView == PeopleListView.UPCOMING,
                        onClick = { onSelectView(PeopleListView.UPCOMING) },
                    )
                    CircleChip(
                        label = "Etiketsiz",
                        selected = selectedView == PeopleListView.UNTAGGED,
                        onClick = { onSelectView(PeopleListView.UNTAGGED) },
                    )
                }
            }

            if (waves.isNotEmpty()) {
                FilterGroupSection(title = "Grup") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                    ) {
                        CircleChip(
                            label = "Tüm gruplar",
                            selected = selectedWaveId == null,
                            onClick = { onSelectWave(null) },
                        )
                        waves.sortedByTurkish { it.name }.forEach { wave ->
                            CircleChip(
                                label = wave.name,
                                selected = selectedWaveId == wave.id,
                                onClick = {
                                    onSelectWave(if (selectedWaveId == wave.id) null else wave.id)
                                },
                            )
                        }
                    }
                }
            }

            if (uniqueTags.isNotEmpty()) {
                FilterGroupSection(title = "Etiket") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                    ) {
                        CircleChip(
                            label = "Tümü",
                            selected = selectedTag == null,
                            onClick = { onSelectTag(null) },
                        )
                        uniqueTags.forEach { tag ->
                            CircleChip(
                                label = "#$tag",
                                selected = selectedTag == tag,
                                onClick = { onSelectTag(if (selectedTag == tag) null else tag) },
                            )
                        }
                    }
                }
            }

            CirclePrimaryButton(
                text = "Uygula",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun FilterGroupSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}

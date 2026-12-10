package com.barisdincer.circlekeep.ui.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.barisdincer.circlekeep.data.presentation.ReportMetricRow
import com.barisdincer.circlekeep.data.presentation.ReportsSummary
import com.barisdincer.circlekeep.ui.NetworkViewModel
import com.barisdincer.circlekeep.ui.design.CircleCard
import com.barisdincer.circlekeep.ui.design.CircleDistributionRow
import com.barisdincer.circlekeep.ui.design.CircleEmptyState
import com.barisdincer.circlekeep.ui.design.CircleIconAction
import com.barisdincer.circlekeep.ui.design.CircleMetricStrip
import com.barisdincer.circlekeep.ui.design.CircleRadius
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.CircleTopBar
import com.barisdincer.circlekeep.ui.design.MetricStripItem
import com.barisdincer.circlekeep.ui.theme.CircleTheme

@Composable
fun ReportsScreen(
    viewModel: NetworkViewModel,
    onQuickSearch: (() -> Unit)?,
    onOpenPeople: () -> Unit,
    onOpenGroup: (Int) -> Unit,
    onOpenLogs: () -> Unit,
) {
    val summary by viewModel.reportsSummary.collectAsState()

    ReportsScreenContent(
        summary = summary,
        onQuickSearch = onQuickSearch,
        onOpenPeople = onOpenPeople,
        onOpenGroup = onOpenGroup,
        onOpenLogs = onOpenLogs,
    )
}

@Composable
internal fun ReportsScreenContent(
    summary: ReportsSummary,
    onQuickSearch: (() -> Unit)?,
    onOpenPeople: () -> Unit,
    onOpenGroup: (Int) -> Unit,
    onOpenLogs: () -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CircleTopBar(
                title = "Özet",
                subtitle = "Son 30 gün ve ritim dağılımı",
                actions = {
                    if (onQuickSearch != null) {
                        CircleIconAction(
                            icon = Icons.Outlined.Search,
                            contentDescription = "Hızlı ara",
                            onClick = onQuickSearch,
                        )
                    }
                    CircleIconAction(
                        icon = Icons.Outlined.History,
                        contentDescription = "Temas geçmişi",
                        onClick = onOpenLogs,
                    )
                },
            )
        },
    ) { innerPadding ->
        if (summary.peopleCount == 0 && summary.totalInteractionCount == 0) {
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                CircleEmptyState(
                    icon = Icons.Outlined.BarChart,
                    title = "Henüz özet verisi yok",
                    body = "Kişiler ekleyip temas kaydettikçe ilişki ritminin dağılımı burada oluşur.",
                    actionLabel = "Kişilere git",
                    onAction = onOpenPeople,
                )
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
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
                            value = summary.peopleCount,
                            label = "Kişi",
                            accentColor = MaterialTheme.colorScheme.onSurface,
                            onClick = onOpenPeople,
                        ),
                        MetricStripItem(
                            value = summary.recentInteractionCount,
                            label = "Son 30 gün",
                            accentColor = MaterialTheme.colorScheme.primary,
                            onClick = onOpenLogs,
                        ),
                        MetricStripItem(
                            value = summary.totalInteractionCount,
                            label = "Toplam temas",
                            accentColor = MaterialTheme.colorScheme.secondary,
                            onClick = onOpenLogs,
                        ),
                    ),
                )
            }

            item(key = "coverage_card") {
                val coveragePercent = (summary.recentCoverage * 100).toInt()
                CircleCard {
                    Column(
                        modifier = Modifier.padding(CircleSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "30 günlük erişim",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "${summary.reachedPeopleCount} / ${summary.peopleCount} kişi · %$coveragePercent",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(CircleRadius.pill))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                        ) {
                            if (summary.recentCoverage > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(summary.recentCoverage.coerceAtLeast(0.04f))
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(CircleRadius.pill))
                                        .background(MaterialTheme.colorScheme.primary),
                                )
                            }
                        }
                    }
                }
            }

            item(key = "rhythm_card") {
                DistributionCard(
                    title = "Ritim durumu",
                    rows = summary.rhythmRows,
                    colorForRow = { row -> rhythmRowColor(row.key) },
                    onRowClick = { onOpenPeople() },
                )
            }

            item(key = "freshness_card") {
                DistributionCard(
                    title = "Son temas tazeliği",
                    rows = summary.freshnessRows,
                    colorForRow = { row -> freshnessRowColor(row.key) },
                    onRowClick = { onOpenPeople() },
                )
            }

            if (summary.contactTypeRows.isNotEmpty()) {
                item(key = "types_card") {
                    DistributionCard(
                        title = "Temas türleri",
                        rows = summary.contactTypeRows,
                        colorForRow = { MaterialTheme.colorScheme.primary },
                        onRowClick = { onOpenLogs() },
                    )
                }
            }

            if (summary.groupRows.isNotEmpty()) {
                item(key = "groups_card") {
                    DistributionCard(
                        title = "Gruplar",
                        rows = summary.groupRows,
                        colorForRow = { MaterialTheme.colorScheme.primary },
                        onRowClick = { row ->
                            val id = row.waveId
                            if (id != null) onOpenGroup(id) else onOpenPeople()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DistributionCard(
    title: String,
    rows: List<ReportMetricRow>,
    colorForRow: @Composable (ReportMetricRow) -> Color,
    onRowClick: (ReportMetricRow) -> Unit,
) {
    CircleCard {
        Column(
            modifier = Modifier.padding(CircleSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            rows.forEach { row ->
                CircleDistributionRow(
                    label = row.label,
                    count = row.count,
                    progress = row.progress,
                    color = colorForRow(row),
                    onClick = { onRowClick(row) },
                )
            }
        }
    }
}

@Composable
private fun rhythmRowColor(key: String): Color = when (key) {
    "overdue" -> MaterialTheme.colorScheme.error
    "today" -> MaterialTheme.colorScheme.primary
    "upcoming" -> CircleTheme.extras.warning
    else -> MaterialTheme.colorScheme.secondary
}

@Composable
private fun freshnessRowColor(key: String): Color = when (key) {
    "fresh_14" -> CircleTheme.extras.success
    "fresh_30" -> MaterialTheme.colorScheme.primary
    "fresh_60" -> CircleTheme.extras.warning
    else -> MaterialTheme.colorScheme.error
}

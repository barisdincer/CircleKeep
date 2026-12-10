package com.barisdincer.circlekeep.ui.people

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.barisdincer.circlekeep.data.presentation.PeopleListItem
import com.barisdincer.circlekeep.data.presentation.splitTags
import com.barisdincer.circlekeep.ui.design.CircleAvatar
import com.barisdincer.circlekeep.ui.design.CircleCard
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.CircleStatusPill
import com.barisdincer.circlekeep.ui.design.RhythmState
import com.barisdincer.circlekeep.ui.design.formatShortDate
import com.barisdincer.circlekeep.ui.design.rhythmContainerColor
import com.barisdincer.circlekeep.ui.design.rhythmContentColor

@Composable
internal fun PersonListCard(
    item: PeopleListItem,
    onClick: () -> Unit,
) {
    val status = item.rhythmBadge()
    val tags = item.person.tags.splitTags()

    CircleCard(onClick = onClick) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(CircleSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
        ) {
            CircleAvatar(name = item.person.name, size = 44.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                ) {
                    Text(
                        text = item.person.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (status != null) {
                        CircleStatusPill(
                            label = status.first,
                            containerColor = rhythmContainerColor(status.second),
                            contentColor = rhythmContentColor(status.second),
                        )
                    }
                }

                Text(
                    text = "Son temas: ${formatShortDate(item.person.lastInteractionDate)} · ${item.daysSinceLastInteraction} gün önce",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                val metaParts = buildList {
                    item.wave?.name?.let { add(it) }
                    if (tags.isNotEmpty()) {
                        add(tags.take(3).joinToString(" · ") { "#$it" })
                    }
                }
                if (metaParts.isNotEmpty()) {
                    Text(
                        text = metaParts.joinToString(" · "),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun PeopleListItem.rhythmBadge(): Pair<String, RhythmState>? = when {
    !person.reminderEnabled -> "Kapalı" to RhythmState.SNOOZED
    isOverdue -> "${daysOverdue}g gecikti" to RhythmState.OVERDUE
    isDueToday -> "Bugün" to RhythmState.TODAY
    isSnoozed -> "Ertelendi" to RhythmState.SNOOZED
    isUpcoming -> "${daysUntilDue}g sonra" to RhythmState.UPCOMING
    else -> null
}

package com.barisdincer.circlekeep.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.barisdincer.circlekeep.data.contactActionLabel
import com.barisdincer.circlekeep.data.presentation.DashboardContactItem
import com.barisdincer.circlekeep.ui.design.CircleAvatar
import com.barisdincer.circlekeep.ui.design.CircleCard
import com.barisdincer.circlekeep.ui.design.CirclePrimaryButton
import com.barisdincer.circlekeep.ui.design.CircleSectionHeader
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.CircleStatusPill
import com.barisdincer.circlekeep.ui.design.CircleSubtleCard
import com.barisdincer.circlekeep.ui.design.CircleTonalButton
import com.barisdincer.circlekeep.ui.design.RhythmState
import com.barisdincer.circlekeep.ui.design.contactTypeIcon
import com.barisdincer.circlekeep.ui.design.formatShortDate
import com.barisdincer.circlekeep.ui.design.rhythmContainerColor
import com.barisdincer.circlekeep.ui.design.rhythmContentColor

/** Sync top-bar button that animates rotation ONLY while actively syncing (zero idle drain). */
@Composable
internal fun DashboardSyncIconButton(
    isSyncing: Boolean,
    onClick: () -> Unit,
) {
    val rotation = if (isSyncing) {
        val transition = rememberInfiniteTransition(label = "callSync")
        val angle by transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
            label = "callSyncAngle",
        )
        angle
    } else {
        0f
    }

    IconButton(
        onClick = onClick,
        enabled = !isSyncing,
        modifier = Modifier.size(48.dp),
    ) {
        Icon(
            imageVector = Icons.Outlined.Sync,
            contentDescription = "Arama kayıtlarını eşle",
            tint = if (isSyncing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .size(22.dp)
                .rotate(rotation),
        )
    }
}

/** Tappable, scannable reminder card — opens Person Detail on tap, with 1-tap log and snooze. */
@Composable
internal fun DashboardReminderCard(
    item: DashboardContactItem,
    onOpenPerson: () -> Unit,
    onLog: () -> Unit,
    onSnooze: () -> Unit,
) {
    val state = item.rhythmState()
    CircleCard(onClick = onOpenPerson) {
        Column(
            modifier = Modifier.padding(CircleSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
            ) {
                CircleAvatar(name = item.personName, size = 42.dp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = item.personName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = contactTypeIcon(item.contactTypeKey),
                            contentDescription = null,
                            modifier = Modifier.size(13.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${item.contactTypeLabel} · ${item.waveName ?: "Özel ritim"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                CircleStatusPill(
                    label = item.statusPillText(),
                    containerColor = rhythmContainerColor(state),
                    contentColor = rhythmContentColor(state),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = "Son temas: ${formatShortDate(item.lastInteractionDate)} · ${item.daysSinceLastInteraction} gün önce",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (item.nextConversationHint.isNotBlank()) {
                    Text(
                        text = item.nextConversationHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
            ) {
                CirclePrimaryButton(
                    text = contactActionLabel(item.contactTypeKey, item.contactTypeLabel),
                    icon = contactTypeIcon(item.contactTypeKey),
                    onClick = onLog,
                    modifier = Modifier.weight(1f),
                )
                CircleTonalButton(
                    text = if (item.snoozedUntilDate != null) "Tarih" else "Ertele",
                    icon = Icons.Outlined.Schedule,
                    onClick = onSnooze,
                    modifier = Modifier.weight(0.75f),
                )
            }
        }
    }
}

/** Collapsible upcoming section without card-in-card borders. */
@Composable
internal fun DashboardUpcomingSection(
    contacts: List<DashboardContactItem>,
    totalUpcomingCount: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpenPerson: (Int) -> Unit,
    onLog: (DashboardContactItem) -> Unit,
    onSnooze: (DashboardContactItem) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = CircleSpacing.xs),
        verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
    ) {
        CircleSectionHeader(
            title = "Yaklaşanlar",
            count = totalUpcomingCount,
            trailing = {
                IconButton(onClick = onToggle, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = if (expanded) "Daralt" else "Genişlet",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        )
        AnimatedVisibility(visible = expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs)) {
                contacts.forEach { item ->
                    CircleSubtleCard(onClick = { onOpenPerson(item.personId) }) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = CircleSpacing.sm, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
                        ) {
                            CircleAvatar(name = item.personName, size = 36.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.personName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${item.contactTypeLabel} · ${item.waveName ?: "Özel ritim"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            CircleStatusPill(
                                label = "${(-item.daysOverdue).coerceAtLeast(1)} gün sonra",
                                containerColor = rhythmContainerColor(RhythmState.UPCOMING),
                                contentColor = rhythmContentColor(RhythmState.UPCOMING),
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun DashboardContactItem.rhythmState(): RhythmState = when {
    snoozedUntilDate != null -> RhythmState.SNOOZED
    daysOverdue > 0 -> RhythmState.OVERDUE
    daysOverdue == 0L && isDue -> RhythmState.TODAY
    else -> RhythmState.UPCOMING
}

private fun DashboardContactItem.statusPillText(): String = when {
    snoozedUntilDate != null -> formatShortDate(snoozedUntilDate)
    daysOverdue > 0 -> "$daysOverdue gün gecikti"
    daysOverdue == 0L && isDue -> "Bugün"
    else -> "${(-daysOverdue).coerceAtLeast(1)} gün sonra"
}

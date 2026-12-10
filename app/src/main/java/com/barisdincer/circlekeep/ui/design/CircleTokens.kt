package com.barisdincer.circlekeep.ui.design

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.barisdincer.circlekeep.ui.theme.CircleTheme

object CircleSpacing {
    val xxs = 4.dp
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 24.dp
    val xl = 32.dp
}

/** Calm, structured radius scale — no oversized pill-everything bloat. */
object CircleRadius {
    val chip = 8.dp
    val control = 12.dp
    val card = 16.dp
    val sheet = 24.dp
    val pill = 999.dp
}

/** Single source of truth for motion across screens. */
object CircleMotion {
    fun <T> gentle(): SpringSpec<T> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)

    fun <T> snappy(): SpringSpec<T> =
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
}

/** Deterministic avatar tones calibrated separately for Light and Dark modes. */
data class CircleAvatarTone(val container: Color, val content: Color)

private val lightAvatarTones = listOf(
    CircleAvatarTone(Color(0xFFDCECE2), Color(0xFF1F543B)), // sage
    CircleAvatarTone(Color(0xFFDCE6F2), Color(0xFF1F4269)), // slate blue
    CircleAvatarTone(Color(0xFFECE6D8), Color(0xFF5D4C29)), // stone ochre
    CircleAvatarTone(Color(0xFFE7E2EC), Color(0xFF4F3B63)), // muted plum
    CircleAvatarTone(Color(0xFFDDEBE9), Color(0xFF1E5752)), // eucalyptus teal
    CircleAvatarTone(Color(0xFFECE2E0), Color(0xFF6B3E35)), // warm clay
)

private val darkAvatarTones = listOf(
    CircleAvatarTone(Color(0xFF1E372B), Color(0xFF9AD4B4)), // sage
    CircleAvatarTone(Color(0xFF1E2F44), Color(0xFF9CC0EA)), // slate blue
    CircleAvatarTone(Color(0xFF332E20), Color(0xFFD4BE88)), // stone ochre
    CircleAvatarTone(Color(0xFF31273A), Color(0xFFCBB5DF)), // muted plum
    CircleAvatarTone(Color(0xFF1C3533), Color(0xFF94D1CB)), // eucalyptus teal
    CircleAvatarTone(Color(0xFF382623), Color(0xFFDFB0A7)), // warm clay
)

fun avatarToneFor(seed: String, isDark: Boolean = false): CircleAvatarTone {
    val tones = if (isDark) darkAvatarTones else lightAvatarTones
    if (seed.isBlank()) return tones.first()
    val index = (seed.hashCode() % tones.size + tones.size) % tones.size
    return tones[index]
}

/** Rhythm states share one semantic color language across dashboard, people, detail, and reports. */
enum class RhythmState { OVERDUE, TODAY, UPCOMING, SNOOZED, ON_TRACK }

@Composable
fun rhythmContainerColor(state: RhythmState): Color = when (state) {
    RhythmState.OVERDUE -> MaterialTheme.colorScheme.errorContainer
    RhythmState.TODAY -> MaterialTheme.colorScheme.primaryContainer
    RhythmState.UPCOMING -> MaterialTheme.colorScheme.tertiaryContainer
    RhythmState.SNOOZED -> MaterialTheme.colorScheme.secondaryContainer
    RhythmState.ON_TRACK -> CircleTheme.extras.successContainer
}

@Composable
fun rhythmContentColor(state: RhythmState): Color = when (state) {
    RhythmState.OVERDUE -> MaterialTheme.colorScheme.onErrorContainer
    RhythmState.TODAY -> MaterialTheme.colorScheme.onPrimaryContainer
    RhythmState.UPCOMING -> MaterialTheme.colorScheme.onTertiaryContainer
    RhythmState.SNOOZED -> MaterialTheme.colorScheme.onSecondaryContainer
    RhythmState.ON_TRACK -> CircleTheme.extras.onSuccessContainer
}

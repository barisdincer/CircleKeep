package com.barisdincer.circlekeep.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.barisdincer.circlekeep.data.ThemeMode
import com.barisdincer.circlekeep.data.ThemePalette
import com.barisdincer.circlekeep.ui.design.CircleCard
import com.barisdincer.circlekeep.ui.design.CircleChip
import com.barisdincer.circlekeep.ui.design.CircleDivider
import com.barisdincer.circlekeep.ui.design.CircleRadius
import com.barisdincer.circlekeep.ui.design.CircleSpacing
import com.barisdincer.circlekeep.ui.design.circlePressable
import com.barisdincer.circlekeep.ui.theme.CircleTheme
import com.barisdincer.circlekeep.ui.theme.CircleThemePreviews
import com.barisdincer.circlekeep.ui.theme.ThemePalettePreview

@Composable
internal fun ProfileAppearanceSection(
    themeMode: ThemeMode,
    themePalette: ThemePalette,
    searchButtonEnabled: Boolean,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectThemePalette: (ThemePalette) -> Unit,
    onToggleSearchButton: (Boolean) -> Unit,
) {
    val isDark = CircleTheme.extras.isDark

    CircleCard {
        Column(
            modifier = Modifier.padding(CircleSpacing.md),
            verticalArrangement = Arrangement.spacedBy(CircleSpacing.md),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Görünüm",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            // 4-theme curated palette selector (2x2 grid)
            Column(verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs)) {
                Text(
                    text = "Renk teması",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CircleThemePreviews.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                    ) {
                        rowItems.forEach { preview ->
                            ThemePaletteOptionCard(
                                preview = preview,
                                selected = preview.palette == themePalette,
                                isDark = isDark,
                                onClick = { onSelectThemePalette(preview.palette) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Light / Dark / System selector
            Column(verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs)) {
                Text(
                    text = "Mod",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
                ) {
                    CircleChip(
                        label = "Sistem",
                        selected = themeMode == ThemeMode.SYSTEM,
                        leadingIcon = Icons.Outlined.Contrast,
                        onClick = { onSelectThemeMode(ThemeMode.SYSTEM) },
                        modifier = Modifier.weight(1f),
                    )
                    CircleChip(
                        label = "Açık",
                        selected = themeMode == ThemeMode.LIGHT,
                        leadingIcon = Icons.Outlined.LightMode,
                        onClick = { onSelectThemeMode(ThemeMode.LIGHT) },
                        modifier = Modifier.weight(1f),
                    )
                    CircleChip(
                        label = "Koyu",
                        selected = themeMode == ThemeMode.DARK,
                        leadingIcon = Icons.Outlined.DarkMode,
                        onClick = { onSelectThemeMode(ThemeMode.DARK) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            CircleDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CircleSpacing.sm),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Hızlı arama düğmesi",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "Ana ekranların üst çubuğunda hızlı aramayı gösterir.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = searchButtonEnabled,
                    onCheckedChange = onToggleSearchButton,
                )
            }
        }
    }
}

@Composable
private fun ThemePaletteOptionCard(
    preview: ThemePalettePreview,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primarySwatch = if (isDark) preview.darkPrimary else preview.lightPrimary
    val surfaceSwatch = if (isDark) preview.darkSurface else preview.lightSurface
    val borderColor = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    val shape = RoundedCornerShape(CircleRadius.control)

    Surface(
        modifier = modifier
            .clip(shape)
            .circlePressable(onClick = onClick),
        shape = shape,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        },
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(CircleSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(CircleSpacing.xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(primarySwatch),
                    )
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(surfaceSwatch)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Outlined.Check,
                        contentDescription = "Seçili",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = preview.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = preview.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

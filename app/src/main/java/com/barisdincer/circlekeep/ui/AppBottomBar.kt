package com.barisdincer.circlekeep.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import com.barisdincer.circlekeep.ui.design.CircleRadius

internal data class TopLevelDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

internal val topLevelDestinations = listOf(
    TopLevelDestination("dashboard", "Bugün", Icons.Outlined.Today, Icons.Filled.Today),
    TopLevelDestination("people", "Kişiler", Icons.Outlined.PeopleOutline, Icons.Filled.People),
    TopLevelDestination("waves", "Gruplar", Icons.Outlined.Groups, Icons.Filled.Groups),
    TopLevelDestination("reports", "Özet", Icons.Outlined.BarChart, Icons.Filled.BarChart),
    TopLevelDestination("profile", "Profil", Icons.Outlined.PersonOutline, Icons.Filled.Person),
)

internal fun isTopLevelRoute(route: String?): Boolean {
    if (route == null) return true
    val base = route.substringBefore("?")
    return topLevelDestinations.any { it.route == base }
}

internal fun navigateTopLevel(navController: NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

/** Crisp anchored bottom bar — shown only on top-level tabs, with 48dp+ touch targets. */
@Composable
internal fun AppBottomBar(
    currentRoute: String?,
    onSelectRoute: (String) -> Unit,
) {
    val activeBase = currentRoute?.substringBefore("?") ?: "dashboard"
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                topLevelDestinations.forEach { destination ->
                    val selected = activeBase == destination.route
                    val tint = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 52.dp)
                            .clip(RoundedCornerShape(CircleRadius.control))
                            .clickable { onSelectRoute(destination.route) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .height(28.dp)
                                .clip(RoundedCornerShape(CircleRadius.pill))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                                )
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (selected) destination.selectedIcon else destination.icon,
                                contentDescription = destination.label,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else tint,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            text = destination.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = tint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AppNavigationRail(
    currentRoute: String?,
    searchEnabled: Boolean,
    onQuickSearch: () -> Unit,
    onSelectRoute: (String) -> Unit,
) {
    val activeBase = currentRoute?.substringBefore("?") ?: "dashboard"
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface,
        header = if (searchEnabled) {
            {
                NavigationRailItem(
                    selected = false,
                    onClick = onQuickSearch,
                    icon = { Icon(Icons.Outlined.Search, contentDescription = "Hızlı ara") },
                    label = { Text("Ara") },
                )
            }
        } else {
            null
        },
    ) {
        topLevelDestinations.forEach { destination ->
            val selected = activeBase == destination.route
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectRoute(destination.route) },
                icon = {
                    Icon(
                        imageVector = if (selected) destination.selectedIcon else destination.icon,
                        contentDescription = destination.label,
                    )
                },
                label = { Text(destination.label) },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
            )
        }
    }
}

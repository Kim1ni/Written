package com.kmp.written.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.kmp.written.ui.navigation.Collections
import com.kmp.written.ui.navigation.Favorites
import com.kmp.written.ui.navigation.Home
import com.kmp.written.ui.navigation.Search
import com.kmp.written.ui.navigation.TopLevelRoute
import com.kmp.written.ui.theme.AppTheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import written.shared.generated.resources.Res
import written.shared.generated.resources.ic_favorite_filled
import written.shared.generated.resources.ic_favorite_outlined
import written.shared.generated.resources.ic_home_filled
import written.shared.generated.resources.ic_home_outlined
import written.shared.generated.resources.ic_list
import written.shared.generated.resources.ic_menu
import written.shared.generated.resources.ic_menu_open
import written.shared.generated.resources.ic_search

enum class AppNavDestination(
    val title: String,
    val route: TopLevelRoute,
    val selectedIcon: DrawableResource,
    val unselectedIcon: DrawableResource
) {
    HOME(
        title = "Home",
        route = Home,
        selectedIcon = Res.drawable.ic_home_filled,
        unselectedIcon = Res.drawable.ic_home_outlined
    ),
    SEARCH(
        title = "Search",
        route = Search,
        selectedIcon = Res.drawable.ic_search,
        unselectedIcon = Res.drawable.ic_search
    ),
    COLLECTIONS(
        title = "Collections",
        route = Collections,
        selectedIcon = Res.drawable.ic_list,
        unselectedIcon = Res.drawable.ic_list
    ),
    FAVORITES(
        title = "Favorites",
        route = Favorites,
        selectedIcon = Res.drawable.ic_favorite_filled,
        unselectedIcon = Res.drawable.ic_favorite_outlined
    )
}

@Composable
fun AppBottomNavigationBar(
    currentDestination: AppNavDestination,
    onNavigateTo: (AppNavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        AppNavDestination.entries.forEach { destination ->
            val isSelected = destination == currentDestination
            NavigationBarItem(
                selected = isSelected,
                onClick = { onNavigateTo(destination) },
                icon = {
                    Icon(
                        painter = painterResource(
                            if (isSelected) destination.selectedIcon else destination.unselectedIcon
                        ),
                        contentDescription = destination.title
                    )
                },
                label = {
                    Text(
                        text = destination.title,
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.secondary,
                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )
        }
    }
}

@Composable
fun AppNavigationRail(
    currentDestination: AppNavDestination,
    onNavigateTo: (AppNavDestination) -> Unit,
    modifier: Modifier = Modifier,
    railIsExpanded: Boolean = false,
    onToggleRailExpanded: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val railState = rememberWideNavigationRailState(
        initialValue = if (railIsExpanded) WideNavigationRailValue.Expanded else WideNavigationRailValue.Collapsed
    )

    LaunchedEffect(railIsExpanded) {
        if (railIsExpanded && railState.targetValue != WideNavigationRailValue.Expanded) {
            railState.expand()
        } else if (!railIsExpanded && railState.targetValue != WideNavigationRailValue.Collapsed) {
            railState.collapse()
        }
    }

    WideNavigationRail(
        state = railState,
        header = {
            IconButton(
                onClick = {
                    onToggleRailExpanded()
                    scope.launch {
                        if (railState.targetValue == WideNavigationRailValue.Expanded) {
                            railState.collapse()
                        } else {
                            railState.expand()
                        }
                    }
                },
                modifier = Modifier.padding(horizontal = 20.dp)
            ) {
                Icon(
                    painter = painterResource(if (railIsExpanded) Res.drawable.ic_menu_open else Res.drawable.ic_menu),
                    contentDescription = if (railIsExpanded) "Collapse Rail" else "Expand Rail",

                )
            }
        },
        colors = WideNavigationRailDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        arrangement = Arrangement.Center,
        modifier = modifier
    ) {
        AppNavDestination.entries.forEach { destination ->
            val isSelected = destination == currentDestination
            WideNavigationRailItem(
                railExpanded = railState.targetValue == WideNavigationRailValue.Expanded,
                selected = isSelected,
                onClick = { onNavigateTo(destination) },
                icon = {
                    Icon(
                        painter = painterResource(
                            if (isSelected) destination.selectedIcon else destination.unselectedIcon
                        ),
                        contentDescription = destination.title
                    )
                },
                label = {
                    Text(
                        text = destination.title,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            )
        }
    }
}

@Preview
@Composable
private fun AppBottomNavigationBarPreview() {
    AppTheme {
        Surface {
            AppBottomNavigationBar(
                currentDestination = AppNavDestination.HOME,
                onNavigateTo = {}
            )

            AppNavigationRail(
                currentDestination = AppNavDestination.HOME,
                onNavigateTo = {}
            )
        }
    }
}

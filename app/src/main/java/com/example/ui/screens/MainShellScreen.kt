package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.UserAccount
import com.example.ui.theme.ZyvoraViolet
import com.example.viewmodel.ProfileViewModel
import kotlinx.coroutines.launch

enum class ZyvoraTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    EXPLORE(R.string.nav_explore, Icons.Filled.Explore, Icons.Outlined.Explore, "nav_explore"),
    CREATE(R.string.nav_create, Icons.Filled.AddBox, Icons.Outlined.AddBox, "nav_create"),
    REELS(R.string.nav_reels, Icons.Filled.Movie, Icons.Outlined.Movie, "nav_reels"),
    PROFILE(R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
}

private enum class SubDestination {
    NONE,
    EDIT_PROFILE,
    SETTINGS
}

@Composable
fun MainShellScreen(
    account: UserAccount,
    viewModel: ProfileViewModel,
    isDarkMode: Boolean,
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(ZyvoraTab.HOME) }
    var subDestination by rememberSaveable { mutableStateOf(SubDestination.NONE) }

    LaunchedEffect(actionMessage) {
        actionMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    when (subDestination) {
        SubDestination.EDIT_PROFILE -> {
            EditProfileScreen(
                account = account,
                viewModel = viewModel,
                onNavigateBack = { subDestination = SubDestination.NONE }
            )
            return
        }
        SubDestination.SETTINGS -> {
            SettingsScreen(
                account = account,
                isDarkMode = isDarkMode,
                onToggleTheme = onToggleTheme,
                onTogglePrivateAccount = { viewModel.togglePrivateAccount(it) },
                onEditProfile = { subDestination = SubDestination.EDIT_PROFILE },
                onSignOut = onSignOut,
                onNavigateBack = { subDestination = SubDestination.NONE }
            )
            return
        }
        SubDestination.NONE -> Unit
    }

    if (currentTab != ZyvoraTab.HOME) {
        BackHandler { currentTab = ZyvoraTab.HOME }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        ZyvoraTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(id = tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(id = tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ZyvoraViolet,
                                    selectedTextColor = ZyvoraViolet,
                                    indicatorColor = ZyvoraViolet.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        ZyvoraTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(id = tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(id = tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ZyvoraViolet,
                                    selectedTextColor = ZyvoraViolet,
                                    indicatorColor = ZyvoraViolet.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    Crossfade(
                        targetState = currentTab,
                        animationSpec = tween(220),
                        label = "zyvoraTabCrossfade"
                    ) { tab ->
                        when (tab) {
                            ZyvoraTab.HOME -> HomeTabScreen(
                                account = account,
                                isDarkMode = isDarkMode,
                                onToggleTheme = onToggleTheme,
                                onNotificationsClick = {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.preview_notifications_msg)
                                        )
                                    }
                                },
                                onSearchClick = { currentTab = ZyvoraTab.EXPLORE },
                                onViewProfile = { currentTab = ZyvoraTab.PROFILE },
                                onEditProfile = { subDestination = SubDestination.EDIT_PROFILE }
                            )
                            ZyvoraTab.EXPLORE -> PhasePreviewScreen(
                                phaseLabel = "COMING IN PHASE 4",
                                icon = Icons.Outlined.Explore,
                                title = stringResource(id = R.string.preview_explore_title),
                                body = stringResource(id = R.string.preview_explore_body),
                                onBackHome = { currentTab = ZyvoraTab.HOME }
                            )
                            ZyvoraTab.CREATE -> PhasePreviewScreen(
                                phaseLabel = "COMING IN PHASE 3 & 4",
                                icon = Icons.Outlined.AddBox,
                                title = stringResource(id = R.string.preview_create_title),
                                body = stringResource(id = R.string.preview_create_body),
                                onBackHome = { currentTab = ZyvoraTab.HOME }
                            )
                            ZyvoraTab.REELS -> PhasePreviewScreen(
                                phaseLabel = "COMING IN PHASE 5",
                                icon = Icons.Outlined.Movie,
                                title = stringResource(id = R.string.preview_reels_title),
                                body = stringResource(id = R.string.preview_reels_body),
                                onBackHome = { currentTab = ZyvoraTab.HOME }
                            )
                            ZyvoraTab.PROFILE -> ProfileTabScreen(
                                account = account,
                                onEditProfile = { subDestination = SubDestination.EDIT_PROFILE },
                                onOpenSettings = { subDestination = SubDestination.SETTINGS }
                            )
                        }
                    }
                }
            }
        }
    }
}

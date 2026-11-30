package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ui.freeai.FreeAiToolsScreen
import com.example.ui.home.HomeScreen
import com.example.ui.photo.PhotoEditorScreen
import com.example.ui.photo.PhotoToolTab
import com.example.ui.shorts.ShortsCreatorScreen
import com.example.ui.theme.CyanSpark
import com.example.ui.theme.DeepVioletContainer
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.SapphireBlue
import com.example.ui.theme.StudioBackground
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.video.VideoEditorScreen
import com.example.ui.video.VideoToolTab

object StudioRoutes {
    const val HOME = "home"
    const val SHORTS_CREATOR = "shorts_creator"
    const val VIDEO_EDITOR = "video_editor"
    const val PHOTO_EDITOR = "photo_editor"
    const val FREE_AI_TOOLS = "free_ai_tools"
}

private data class StudioDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val studioDestinations = listOf(
    StudioDestination(
        route = StudioRoutes.HOME,
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    StudioDestination(
        route = StudioRoutes.SHORTS_CREATOR,
        labelRes = R.string.nav_shorts,
        selectedIcon = Icons.Rounded.VideoLibrary,
        unselectedIcon = Icons.Outlined.VideoLibrary,
        testTag = "nav_shorts"
    ),
    StudioDestination(
        route = StudioRoutes.VIDEO_EDITOR,
        labelRes = R.string.nav_video,
        selectedIcon = Icons.Rounded.Movie,
        unselectedIcon = Icons.Outlined.Movie,
        testTag = "nav_video"
    ),
    StudioDestination(
        route = StudioRoutes.PHOTO_EDITOR,
        labelRes = R.string.nav_photo,
        selectedIcon = Icons.Rounded.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_photo"
    ),
    StudioDestination(
        route = StudioRoutes.FREE_AI_TOOLS,
        labelRes = R.string.nav_free_ai,
        selectedIcon = Icons.Rounded.AutoFixHigh,
        unselectedIcon = Icons.Outlined.AutoFixHigh,
        testTag = "nav_free_ai"
    )
)

@Composable
fun ProEditAppNavigation(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    var requestedVideoTab by remember { mutableStateOf<VideoToolTab?>(null) }
    var requestedPhotoTab by remember { mutableStateOf<PhotoToolTab?>(null) }

    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = ObsidianVoid,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = StudioSurface,
                        tonalElevation = 0.dp
                    ) {
                        studioDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = when (dest.route) {
                                        StudioRoutes.VIDEO_EDITOR -> SapphireBlue
                                        StudioRoutes.SHORTS_CREATOR -> CyanSpark
                                        else -> ElectricViolet
                                    },
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = DeepVioletContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(dest.testTag)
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
                        containerColor = StudioBackground
                    ) {
                        studioDestinations.forEach { dest ->
                            val selected = currentDestination?.hierarchy?.any { it.route == dest.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTopLevel(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = when (dest.route) {
                                        StudioRoutes.VIDEO_EDITOR -> SapphireBlue
                                        StudioRoutes.SHORTS_CREATOR -> CyanSpark
                                        else -> ElectricViolet
                                    },
                                    selectedTextColor = TextPrimary,
                                    indicatorColor = DeepVioletContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = StudioRoutes.HOME,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(StudioRoutes.HOME) {
                        HomeScreen(
                            onOpenVideoEditor = {
                                requestedVideoTab = null
                                navigateToTopLevel(StudioRoutes.VIDEO_EDITOR)
                            },
                            onOpenPhotoEditor = {
                                requestedPhotoTab = null
                                navigateToTopLevel(StudioRoutes.PHOTO_EDITOR)
                            },
                            onOpenShortsCreator = {
                                navigateToTopLevel(StudioRoutes.SHORTS_CREATOR)
                            },
                            onOpenVideoWithTab = { tab ->
                                requestedVideoTab = tab
                                navigateToTopLevel(StudioRoutes.VIDEO_EDITOR)
                            },
                            onOpenPhotoWithTab = { tab ->
                                requestedPhotoTab = tab
                                navigateToTopLevel(StudioRoutes.PHOTO_EDITOR)
                            },
                            onOpenFreeAiTools = {
                                navigateToTopLevel(StudioRoutes.FREE_AI_TOOLS)
                            }
                        )
                    }
                    composable(StudioRoutes.SHORTS_CREATOR) {
                        ShortsCreatorScreen(
                            onNavigateBack = { navigateToTopLevel(StudioRoutes.HOME) }
                        )
                    }
                    composable(StudioRoutes.VIDEO_EDITOR) {
                        VideoEditorScreen(
                            initialTab = requestedVideoTab,
                            onNavigateBack = { navigateToTopLevel(StudioRoutes.HOME) }
                        )
                    }
                    composable(StudioRoutes.PHOTO_EDITOR) {
                        PhotoEditorScreen(
                            initialTab = requestedPhotoTab,
                            onNavigateBack = { navigateToTopLevel(StudioRoutes.HOME) }
                        )
                    }
                    composable(StudioRoutes.FREE_AI_TOOLS) {
                        FreeAiToolsScreen(
                            onNavigateBack = { navigateToTopLevel(StudioRoutes.HOME) },
                            onOpenPhotoStudio = { tab ->
                                requestedPhotoTab = tab
                                navigateToTopLevel(StudioRoutes.PHOTO_EDITOR)
                            },
                            onOpenVideoStudio = { tab ->
                                requestedVideoTab = tab
                                navigateToTopLevel(StudioRoutes.VIDEO_EDITOR)
                            },
                            onOpenShortsStudio = {
                                navigateToTopLevel(StudioRoutes.SHORTS_CREATOR)
                            }
                        )
                    }
                }
            }
        }
    }
}

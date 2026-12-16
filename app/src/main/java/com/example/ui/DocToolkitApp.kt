package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.model.ToolCatalog
import com.example.model.ToolId
import com.example.ui.components.DocToolkitBottomBar
import com.example.ui.components.DocToolkitNavigationRail
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.WorkspaceScreen
import kotlinx.serialization.Serializable

@Serializable
data object DashboardRoute

@Serializable
data class WorkspaceRoute(val toolIdName: String)

@Composable
fun DocToolkitApp(
    viewModel: ToolkitViewModel
) {
    val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val favoriteToolIds by viewModel.favoriteToolIds.collectAsStateWithLifecycle()
    val recentToolIds by viewModel.recentToolIds.collectAsStateWithLifecycle()
    val formState by viewModel.formState.collectAsStateWithLifecycle()
    val processingState by viewModel.processingState.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val onDashboard = backStackEntry?.destination?.hasRoute<WorkspaceRoute>() != true
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavigationRail && onDashboard) {
                    DocToolkitBottomBar(
                        selectedCategory = selectedCategory,
                        onSelectCategory = { category ->
                            viewModel.selectCategory(category)
                            navController.popBackStack(DashboardRoute, inclusive = false)
                        }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail && onDashboard) {
                    DocToolkitNavigationRail(
                        selectedCategory = selectedCategory,
                        onSelectCategory = { category ->
                            viewModel.selectCategory(category)
                            navController.popBackStack(DashboardRoute, inclusive = false)
                        }
                    )
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = DashboardRoute
                    ) {
                        composable<DashboardRoute> {
                            DashboardScreen(
                                selectedCategory = selectedCategory,
                                searchQuery = searchQuery,
                                favoriteToolIds = favoriteToolIds,
                                recentToolIds = recentToolIds,
                                isDarkMode = isDarkMode,
                                onToggleTheme = viewModel::toggleTheme,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onToolClick = { toolId ->
                                    viewModel.openToolWorkspace(toolId)
                                    navController.navigate(WorkspaceRoute(toolId.name))
                                },
                                onToggleFavorite = viewModel::toggleFavorite
                            )
                        }

                        composable<WorkspaceRoute> { backStackEntry ->
                            val route = backStackEntry.toRoute<WorkspaceRoute>()
                            val toolId = ToolId.entries.firstOrNull { it.name == route.toolIdName }
                                ?: ToolId.BG_REMOVE
                            val tool = ToolCatalog.findById(toolId)

                            WorkspaceScreen(
                                tool = tool,
                                formState = formState,
                                processingState = processingState,
                                isFavorite = tool.id.name in favoriteToolIds,
                                onBack = { navController.popBackStack() },
                                onToggleFavorite = { viewModel.toggleFavorite(tool.id) },
                                onPickPrimaryImage = viewModel::setPrimaryImage,
                                onPickSecondaryImage = viewModel::setSecondaryImage,
                                onPickPrimaryPdf = viewModel::setPrimaryPdf,
                                onAddMultiFiles = { uris -> viewModel.addMultiFiles(uris) },
                                onMoveMultiFile = viewModel::moveMultiFile,
                                onRemoveMultiFile = viewModel::removeMultiFile,
                                onUpdateForm = viewModel::updateForm,
                                onUpdateResizeWidth = viewModel::updateResizeWidth,
                                onUpdateResizeHeight = viewModel::updateResizeHeight,
                                onRunTool = { viewModel.runTool(tool.id) },
                                onSaveOutput = viewModel::saveOutputToUri,
                                onCreateShareIntent = viewModel::createShareIntent
                            )
                        }
                    }
                }
            }
        }
    }
}

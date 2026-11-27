package com.sitecheck.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.sitecheck.app.SiteCheckApplication
import com.sitecheck.app.ui.dashboard.DashboardScreen
import com.sitecheck.app.ui.detail.InspectionDetailScreen
import com.sitecheck.app.ui.detail.InspectionDetailViewModel
import com.sitecheck.app.ui.inspection.InspectionViewModel
import com.sitecheck.app.ui.inspection.NewInspectionScreen

@Composable
fun SiteCheckNavHost(
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val application = context.applicationContext as SiteCheckApplication
    val inspectionViewModel: InspectionViewModel = viewModel(
        factory = InspectionViewModel.provideFactory(application.repository)
    )
    val uiState by inspectionViewModel.uiState.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = Screen.Dashboard.route
    ) {
        composable(Screen.Dashboard.route) {
            DashboardScreen(
                uiState = uiState,
                onCreateNewInspection = {
                    navController.navigate(Screen.NewInspection.route)
                },
                onInspectionClick = { inspectionId ->
                    navController.navigate(Screen.InspectionDetail.createRoute(inspectionId))
                },
                onToggleSyncStatus = { inspection ->
                    inspectionViewModel.toggleSyncStatus(inspection)
                },
                onDeleteInspection = { inspectionId ->
                    inspectionViewModel.deleteInspection(inspectionId)
                }
            )
        }

        composable(Screen.NewInspection.route) {
            NewInspectionScreen(
                formState = uiState.formState,
                onSiteNameChange = inspectionViewModel::onSiteNameChange,
                onSiteAddressChange = inspectionViewModel::onSiteAddressChange,
                onInspectorNameChange = inspectionViewModel::onInspectorNameChange,
                onSaveClick = {
                    inspectionViewModel.saveInspection {
                        navController.popBackStack()
                    }
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.InspectionDetail.route,
            arguments = listOf(navArgument("inspectionId") { type = NavType.LongType })
        ) { backStackEntry ->
            val inspectionId = backStackEntry.arguments?.getLong("inspectionId") ?: -1L
            val detailViewModel: InspectionDetailViewModel = viewModel(
                key = "detail_$inspectionId",
                factory = InspectionDetailViewModel.provideFactory(
                    inspectionId = inspectionId,
                    repository = application.repository
                )
            )
            val detail by detailViewModel.inspectionDetail.collectAsStateWithLifecycle()

            InspectionDetailScreen(
                detail = detail,
                onNavigateBack = { navController.popBackStack() },
                onItemStatusChange = detailViewModel::setItemStatus,
                onItemNotesChange = detailViewModel::updateItemNotes,
                onSignatureSaved = detailViewModel::saveSignaturePath,
                onClearSignature = detailViewModel::clearSignaturePath
            )
        }
    }
}
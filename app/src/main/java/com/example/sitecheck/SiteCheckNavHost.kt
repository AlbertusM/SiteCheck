package com.sitecheck.app.ui.navigation

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.sitecheck.app.data.location.LocationProvider
import com.sitecheck.app.data.pdf.InspectionPdfGenerator
import com.sitecheck.app.ui.camera.CameraCaptureScreen
import com.sitecheck.app.ui.dashboard.DashboardScreen
import com.sitecheck.app.ui.detail.InspectionDetailScreen
import com.sitecheck.app.ui.detail.InspectionDetailViewModel
import com.sitecheck.app.ui.inspection.InspectionViewModel
import com.sitecheck.app.ui.inspection.NewInspectionScreen

private const val CAPTURED_PHOTO_PATH_KEY = "captured_photo_path"

@Composable
fun SiteCheckNavHost(
    navController: NavHostController = rememberNavController()
) {
    val context = LocalContext.current
    val application = context.applicationContext as SiteCheckApplication
    val inspectionViewModel: InspectionViewModel = viewModel(
        factory = InspectionViewModel.provideFactory(
            appContext = application,
            repository = application.repository
        )
    )
    val uiState by inspectionViewModel.uiState.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = Screen.Dashboard.route
    ) {
        composable(Screen.Dashboard.route) {
            DashboardScreen(
                uiState = uiState,
                onSearchQueryChange = inspectionViewModel::onSearchQueryChange,
                onFilterSelected = inspectionViewModel::onFilterSelected,
                onCreateNewInspection = {
                    navController.navigate(Screen.NewInspection.route)
                },
                onInspectionClick = { inspectionId ->
                    navController.navigate(Screen.InspectionDetail.createRoute(inspectionId))
                },
                onTriggerSync = {
                    inspectionViewModel.triggerBackgroundSync()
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
                onSiteManagerNameChange = inspectionViewModel::onSiteManagerNameChange,
                onSiteManagerContactChange = inspectionViewModel::onSiteManagerContactChange,
                onTemplateSelected = inspectionViewModel::onTemplateSelected,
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
            val pdfGenerator = remember(context) {
                InspectionPdfGenerator(context.applicationContext)
            }
            val locationProvider = remember(context) {
                LocationProvider(context.applicationContext)
            }
            val detailViewModel: InspectionDetailViewModel = viewModel(
                key = "detail_$inspectionId",
                factory = InspectionDetailViewModel.provideFactory(
                    inspectionId = inspectionId,
                    repository = application.repository,
                    pdfGenerator = pdfGenerator
                )
            )
            val detail by detailViewModel.inspectionDetail.collectAsStateWithLifecycle()
            val pdfExportState by detailViewModel.pdfExportState.collectAsStateWithLifecycle()

            val locationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { permissions ->
                val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                        permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
                if (granted) {
                    detailViewModel.captureGpsLocation(locationProvider)
                }
            }

            val savedPhotoState by backStackEntry.savedStateHandle
                .getStateFlow<String?>(CAPTURED_PHOTO_PATH_KEY, null)
                .collectAsStateWithLifecycle()

            LaunchedEffect(savedPhotoState) {
                val payload = savedPhotoState ?: return@LaunchedEffect
                val separatorIndex = payload.indexOf("::")
                if (separatorIndex > 0) {
                    val targetItemId = payload.substring(0, separatorIndex).toLongOrNull()
                    val filePath = payload.substring(separatorIndex + 2)
                    if (targetItemId != null && filePath.isNotBlank()) {
                        detailViewModel.attachItemPhoto(targetItemId, filePath)
                    }
                }
                backStackEntry.savedStateHandle[CAPTURED_PHOTO_PATH_KEY] = null
            }

            InspectionDetailScreen(
                detail = detail,
                pdfExportState = pdfExportState,
                onNavigateBack = { navController.popBackStack() },
                onAddCustomItem = detailViewModel::addCustomItem,
                onDeleteChecklistItem = detailViewModel::deleteChecklistItem,
                onItemStatusChange = detailViewModel::setItemStatus,
                onItemSeverityChange = detailViewModel::setItemSeverity,
                onItemRemediationWindowChange = detailViewModel::setItemRemediationWindow,
                onItemAssigneeChange = detailViewModel::updateItemAssignee,
                onItemNotesChange = detailViewModel::updateItemNotes,
                onCapturePhotoClick = { item ->
                    navController.navigate(
                        Screen.CameraCapture.createRoute(
                            inspectionId = inspectionId,
                            itemId = item.id
                        )
                    )
                },
                onRemovePhotoClick = detailViewModel::removeItemPhoto,
                onSignatureSaved = detailViewModel::saveSignaturePath,
                onClearSignature = detailViewModel::clearSignaturePath,
                onManagerSignatureSaved = detailViewModel::saveManagerSignaturePath,
                onClearManagerSignature = detailViewModel::clearManagerSignaturePath,
                onManagerRemarksChange = detailViewModel::updateManagerRemarks,
                onStampGpsClick = {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                },
                onReInspectClick = {
                    detailViewModel.reInspectCurrent(locationProvider) { newId ->
                        navController.navigate(Screen.InspectionDetail.createRoute(newId)) {
                            popUpTo(Screen.InspectionDetail.route) { inclusive = true }
                        }
                    }
                },
                onExportPdfClick = detailViewModel::generatePdfReport,
                onConsumeExportedPdf = detailViewModel::consumeExportedPdfUri
            )
        }

        composable(
            route = Screen.CameraCapture.route,
            arguments = listOf(
                navArgument("inspectionId") { type = NavType.LongType },
                navArgument("itemId") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val inspectionId = backStackEntry.arguments?.getLong("inspectionId") ?: -1L
            val itemId = backStackEntry.arguments?.getLong("itemId") ?: -1L

            CameraCaptureScreen(
                inspectionId = inspectionId,
                itemId = itemId,
                onPhotoSaved = { filePath ->
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set(CAPTURED_PHOTO_PATH_KEY, "$itemId::$filePath")
                    navController.popBackStack()
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
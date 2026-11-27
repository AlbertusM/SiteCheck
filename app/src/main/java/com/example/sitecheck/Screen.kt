package com.sitecheck.app.ui.navigation

sealed class Screen(val route: String) {
    data object Dashboard : Screen("dashboard")
    data object NewInspection : Screen("new_inspection")
    data object InspectionDetail : Screen("inspection_detail/{inspectionId}") {
        fun createRoute(inspectionId: Long): String = "inspection_detail/$inspectionId"
    }
    data object CameraCapture : Screen("camera_capture/{inspectionId}/{itemId}") {
        fun createRoute(inspectionId: Long, itemId: Long): String =
            "camera_capture/$inspectionId/$itemId"
    }
}
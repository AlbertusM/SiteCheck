package com.sitecheck.app

import android.app.Application
import com.sitecheck.app.data.local.SiteCheckDatabase
import com.sitecheck.app.data.repository.InspectionRepository

class SiteCheckApplication : Application() {

    val database: SiteCheckDatabase by lazy {
        SiteCheckDatabase.getInstance(this)
    }

    val repository: InspectionRepository by lazy {
        InspectionRepository(
            inspectionDao = database.inspectionDao(),
            customTemplateDao = database.customTemplateDao(),
            appContext = this
        )
    }
}
package com.example.report

import android.app.Application
import com.example.report.data.db.AppDatabase
import com.example.report.data.repository.MaintenanceRepository
import com.example.report.data.service.LocalBackupManager
import com.example.report.data.service.PdfService

class AppContainer(app: Application) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(app) }
    val repository: MaintenanceRepository by lazy { MaintenanceRepository(app, database) }
    val pdfService: PdfService by lazy { PdfService(app) }
    val backupManager: LocalBackupManager by lazy { LocalBackupManager(app) }
}

class ReportApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

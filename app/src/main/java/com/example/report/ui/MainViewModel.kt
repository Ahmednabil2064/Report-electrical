package com.example.report.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.report.data.model.Employee
import com.example.report.data.model.EquipmentItem
import com.example.report.data.repository.MaintenanceRepository
import com.example.report.data.service.LocalBackupManager
import com.example.report.data.service.PdfService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppUiState(
    val initializing: Boolean = true,
    val initError: String? = null,
    val equipment: List<EquipmentItem> = emptyList(),
    val employees: List<Employee> = emptyList(),
    val refreshToken: Int = 0,
    val selectedTab: Int = 0,
)

class MainViewModel(
    val repository: MaintenanceRepository,
    val pdfService: PdfService,
    val backupManager: LocalBackupManager? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AppUiState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()
    private var autoBackupJob: Job? = null

    init {
        initialize()
    }

    fun initialize() {
        viewModelScope.launch {
            _uiState.update { it.copy(initializing = true, initError = null) }
            try {
                repository.seedIfNeeded()
                val eq = repository.getAllEquipment()
                val emp = repository.getAllEmployees()
                _uiState.update {
                    it.copy(
                        initializing = false,
                        initError = null,
                        equipment = eq,
                        employees = emp,
                        refreshToken = it.refreshToken + 1,
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(initializing = false, initError = e.message ?: e.toString())
                }
            }
        }
    }

    fun refreshMasterData() {
        viewModelScope.launch {
            val eq = repository.getAllEquipment()
            val emp = repository.getAllEmployees()
            _uiState.update {
                it.copy(
                    equipment = eq,
                    employees = emp,
                    refreshToken = it.refreshToken + 1,
                )
            }
            scheduleAutoBackup()
        }
    }

    fun notifyReportsChanged() {
        _uiState.update { it.copy(refreshToken = it.refreshToken + 1) }
        scheduleAutoBackup()
    }

    fun scheduleAutoBackup() {
        val mgr = backupManager ?: return
        if (!mgr.getStatus().autoEnabled) return
        autoBackupJob?.cancel()
        autoBackupJob = viewModelScope.launch {
            delay(1500)
            runCatching {
                val json = repository.exportBackupJson()
                mgr.writeBackupToDevice(json)
            }
        }
    }

    fun selectTab(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    companion object {
        fun factory(
            repository: MaintenanceRepository,
            pdfService: PdfService,
            backupManager: LocalBackupManager? = null,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(repository, pdfService, backupManager) as T
                }
            }
    }
}

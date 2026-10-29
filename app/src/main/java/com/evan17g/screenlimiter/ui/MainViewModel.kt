package com.evan17g.screenlimiter.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.evan17g.screenlimiter.data.AppLimitRepository
import com.evan17g.screenlimiter.data.InstalledAppInfo
import com.evan17g.screenlimiter.data.InstalledAppsRepository
import com.evan17g.screenlimiter.model.AppLimitConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appLimitRepository = AppLimitRepository(application)
    private val installedAppsRepository = InstalledAppsRepository(application)

    val isServiceEnabled: StateFlow<Boolean> = appLimitRepository.isServiceEnabledFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = true
    )

    val limitedApps: StateFlow<List<AppLimitConfig>> = appLimitRepository.limitedAppsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _installedApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = _installedApps.asStateFlow()

    private val _isLoadingInstalledApps = MutableStateFlow(false)
    val isLoadingInstalledApps: StateFlow<Boolean> = _isLoadingInstalledApps.asStateFlow()

    init {
        loadInstalledApps()
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _isLoadingInstalledApps.value = true
            try {
                _installedApps.value = installedAppsRepository.getLaunchableInstalledApps()
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isLoadingInstalledApps.value = false
            }
        }
    }

    fun toggleServiceEnabled() {
        viewModelScope.launch {
            appLimitRepository.setServiceEnabled(!isServiceEnabled.value)
        }
    }

    fun toggleAppLimitEnabled(packageName: String) {
        viewModelScope.launch {
            val currentList = limitedApps.value
            val updatedList = currentList.map { config ->
                if (config.packageName == packageName) {
                    config.copy(isEnabled = !config.isEnabled)
                } else {
                    config
                }
            }
            appLimitRepository.saveLimitedApps(updatedList)
        }
    }

    fun updateAppConfig(updatedConfig: AppLimitConfig) {
        viewModelScope.launch {
            val currentList = limitedApps.value
            val updatedList = currentList.map { config ->
                if (config.packageName == updatedConfig.packageName) {
                    updatedConfig
                } else {
                    config
                }
            }
            appLimitRepository.saveLimitedApps(updatedList)
        }
    }

    fun addAppLimit(config: AppLimitConfig) {
        viewModelScope.launch {
            val currentList = limitedApps.value
            if (currentList.none { it.packageName == config.packageName }) {
                val updatedList = currentList + config
                appLimitRepository.saveLimitedApps(updatedList)
            }
        }
    }

    fun removeAppLimit(packageName: String) {
        viewModelScope.launch {
            val currentList = limitedApps.value
            val updatedList = currentList.filterNot { it.packageName == packageName }
            appLimitRepository.saveLimitedApps(updatedList)
        }
    }
}

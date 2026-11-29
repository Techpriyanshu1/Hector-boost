package com.hector.devicemanager.ui.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.hector.devicemanager.HectorContainer
import com.hector.devicemanager.models.AppCategoryFilter
import com.hector.devicemanager.models.AppEntry
import com.hector.devicemanager.models.AppSortOption
import com.hector.devicemanager.models.InspectionOutcome
import com.hector.devicemanager.models.TerminalLevel
import com.hector.devicemanager.security.PermissionCatalog
import com.hector.devicemanager.security.PrivacyGroup
import com.hector.devicemanager.utilities.HectorEventBus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AppsUiState(
    val isLoading: Boolean = true,
    val searchQuery: String = "",
    val categoryFilter: AppCategoryFilter = AppCategoryFilter.ALL,
    val sortOption: AppSortOption = AppSortOption.NAME_ASC,
    val totalCount: Int = 0,
    val userCount: Int = 0,
    val systemCount: Int = 0,
    val riskyCount: Int = 0,
    val filteredApps: List<AppEntry> = emptyList(),
    val selectedApp: AppEntry? = null,
    val privacyGroupsSummary: Map<PrivacyGroup, List<AppEntry>> = emptyMap()
)

class AppsViewModel(private val container: HectorContainer) : ViewModel() {

    private val allApps = MutableStateFlow<List<AppEntry>>(emptyList())
    private val isLoading = MutableStateFlow(true)
    private val searchQuery = MutableStateFlow("")
    private val categoryFilter = MutableStateFlow(AppCategoryFilter.ALL)
    private val sortOption = MutableStateFlow(AppSortOption.NAME_ASC)
    private val selectedApp = MutableStateFlow<AppEntry?>(null)

    val uiState: StateFlow<AppsUiState> = combine(
        allApps,
        isLoading,
        searchQuery,
        categoryFilter,
        sortOption,
        selectedApp
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val apps = values[0] as List<AppEntry>
        val loading = values[1] as Boolean
        val query = values[2] as String
        val filter = values[3] as AppCategoryFilter
        val sort = values[4] as AppSortOption
        val selected = values[5] as AppEntry?

        val userCount = apps.count { !it.isSystemApp }
        val systemCount = apps.count { it.isSystemApp }
        val riskyCount = apps.count { it.riskOutcome != InspectionOutcome.NO_SUSPICIOUS_INDICATORS }

        val filtered = apps
            .asSequence()
            .filter { app ->
                when (filter) {
                    AppCategoryFilter.ALL -> true
                    AppCategoryFilter.USER -> !app.isSystemApp
                    AppCategoryFilter.SYSTEM -> app.isSystemApp
                    AppCategoryFilter.RISKY -> app.riskOutcome != InspectionOutcome.NO_SUSPICIOUS_INDICATORS
                }
            }
            .filter { app ->
                query.isBlank() ||
                    app.appName.contains(query, ignoreCase = true) ||
                    app.packageName.contains(query, ignoreCase = true)
            }
            .let { seq ->
                when (sort) {
                    AppSortOption.NAME_ASC -> seq.sortedBy { it.appName.lowercase() }
                    AppSortOption.RISK_DESC -> seq.sortedByDescending { it.riskScore }
                    AppSortOption.SIZE_DESC -> seq.sortedByDescending { it.apkSizeBytes }
                    AppSortOption.UPDATED_DESC -> seq.sortedByDescending { it.lastUpdateTime }
                }
            }
            .toList()

        val privacyMap = PrivacyGroup.entries.associateWith { group ->
            apps.filter { app ->
                !app.isSystemApp && app.permissions.any { perm ->
                    PermissionCatalog.groupForPermission(perm.name) == group
                }
            }
        }

        AppsUiState(
            isLoading = loading,
            searchQuery = query,
            categoryFilter = filter,
            sortOption = sort,
            totalCount = apps.size,
            userCount = userCount,
            systemCount = systemCount,
            riskyCount = riskyCount,
            filteredApps = filtered,
            selectedApp = selected,
            privacyGroupsSummary = privacyMap
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppsUiState())

    init {
        refreshApps()
    }

    fun refreshApps() {
        viewModelScope.launch {
            isLoading.value = true
            val loaded = container.appInventoryRepository.loadInstalledApps(includeCertificates = false)
            allApps.value = loaded
            isLoading.value = false
            HectorEventBus.log("APPS", TerminalLevel.INFO, "Indexed ${loaded.size} visible installed packages.")
        }
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setCategoryFilter(filter: AppCategoryFilter) {
        categoryFilter.value = filter
    }

    fun setSortOption(option: AppSortOption) {
        sortOption.value = option
    }

    fun selectApp(app: AppEntry?) {
        selectedApp.value = app
        if (app != null && app.certSha256 == null) {
            viewModelScope.launch {
                val enriched = container.appInventoryRepository.loadSingleApp(app.packageName, includeCertificates = true)
                if (enriched != null && selectedApp.value?.packageName == app.packageName) {
                    selectedApp.value = enriched
                }
            }
        }
    }

    fun openApp(packageName: String): Boolean = container.permissionManager.launchApplication(packageName)

    fun openAppSettings(packageName: String): Boolean = container.permissionManager.openAppDetailsSettings(packageName)

    fun requestUninstall(packageName: String): Boolean =
        container.permissionManager.launchUninstallConfirmation(packageName)

    class Factory(private val container: HectorContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AppsViewModel(container) as T
        }
    }
}

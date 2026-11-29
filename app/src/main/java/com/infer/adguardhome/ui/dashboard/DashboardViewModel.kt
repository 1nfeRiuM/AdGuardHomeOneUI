package com.infer.adguardhome.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infer.adguardhome.data.local.AppPreferences
import com.infer.adguardhome.data.local.ServerConfig
import com.infer.adguardhome.data.repository.AdGuardRepository
import com.infer.adguardhome.data.repository.DashboardBundle
import com.infer.adguardhome.data.repository.ServerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val activeServer: ServerConfig? = null,
    val bundle: DashboardBundle? = null,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val snackbarMessage: String? = null,
    val isUpdatingServer: Boolean = false,
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: AdGuardRepository,
    private val serverRepository: ServerRepository,
    private val appPreferences: AppPreferences,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DashboardUiState())
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private var versionCheckedForServerId: Long? = null

    init {
        viewModelScope.launch {
            serverRepository.ensureDefaultDemoIfEmpty()
            serverRepository.activeServer.collectLatest { server ->
                val serverChanged = _uiState.value.activeServer?.id != server?.id
                _uiState.update {
                    it.copy(
                        activeServer = server,
                        bundle = if (serverChanged) null else it.bundle,
                    )
                }
                refresh(silent = false, recheckVersion = false)
                if (server != null && versionCheckedForServerId != server.id) {
                    versionCheckedForServerId = server.id
                    checkVersionInBackground(recheckNow = false)
                }
            }
        }
        viewModelScope.launch {
            appPreferences.settings.collectLatest { settings ->
                if (settings.autoRefreshSeconds > 0) {
                    while (isActive) {
                        delay(settings.autoRefreshSeconds * 1000L)
                        refresh(silent = true)
                    }
                }
            }
        }
    }

    private fun checkVersionInBackground(recheckNow: Boolean) {
        viewModelScope.launch {
            val ver = repository.getVersionInfo(recheckNow).getOrNull() ?: return@launch
            _uiState.update { state ->
                val b = state.bundle ?: return@update state
                state.copy(bundle = b.copy(versionInfo = ver))
            }
        }
    }

    fun refresh(silent: Boolean = false, recheckVersion: Boolean = false) {
        viewModelScope.launch {
            if (!silent) {
                _uiState.update {
                    it.copy(
                        isRefreshing = it.bundle != null,
                        isLoading = it.bundle == null,
                        error = null,
                    )
                }
            }
            val result = repository.getDashboardBundle(recheckVersion = false)
            _uiState.update { state ->
                if (result.isSuccess) {
                    val fresh = result.getOrNull()
                    state.copy(
                        bundle = fresh?.copy(versionInfo = state.bundle?.versionInfo ?: fresh.versionInfo),
                        isLoading = false,
                        isRefreshing = false,
                        error = null,
                    )
                } else {
                    state.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = result.exceptionOrNull()?.localizedMessage ?: "Не удалось подключиться к серверу",
                    )
                }
            }
            if (recheckVersion) {
                checkVersionInBackground(recheckNow = true)
            }
        }
    }

    fun setProtection(enabled: Boolean, durationMs: Long? = null) {
        viewModelScope.launch {
            val res = repository.setProtection(enabled, durationMs)
            if (res.isSuccess) {
                val msg = when {
                    enabled -> "Защита включена"
                    durationMs != null && durationMs > 0 -> "Защита приостановлена"
                    else -> "Защита отключена"
                }
                _uiState.update { it.copy(snackbarMessage = msg) }
                refresh(silent = true)
            } else {
                _uiState.update { it.copy(snackbarMessage = res.exceptionOrNull()?.localizedMessage ?: "Ошибка") }
            }
        }
    }

    fun toggleFiltering(enabled: Boolean) {
        val interval = _uiState.value.bundle?.filtering?.interval ?: 24
        viewModelScope.launch {
            repository.setFilteringConfig(enabled, interval).onFailure { err ->
                _uiState.update { it.copy(snackbarMessage = err.localizedMessage) }
            }
            refresh(silent = true)
        }
    }

    fun toggleSafeBrowsing(enabled: Boolean) {
        viewModelScope.launch {
            repository.setSafeBrowsing(enabled).onFailure { err ->
                _uiState.update { it.copy(snackbarMessage = err.localizedMessage) }
            }
            refresh(silent = true)
        }
    }

    fun toggleParental(enabled: Boolean) {
        viewModelScope.launch {
            repository.setParental(enabled).onFailure { err ->
                _uiState.update { it.copy(snackbarMessage = err.localizedMessage) }
            }
            refresh(silent = true)
        }
    }

    fun toggleSafeSearch(enabled: Boolean) {
        val current = _uiState.value.bundle?.safeSearch ?: return
        viewModelScope.launch {
            repository.setSafeSearch(current.copy(enabled = enabled)).onFailure { err ->
                _uiState.update { it.copy(snackbarMessage = err.localizedMessage) }
            }
            refresh(silent = true)
        }
    }

    fun triggerServerUpdate() {
        viewModelScope.launch {
            _uiState.update { it.copy(isUpdatingServer = true) }
            val res = repository.triggerUpdate()
            _uiState.update {
                it.copy(
                    isUpdatingServer = false,
                    snackbarMessage = if (res.isSuccess) "Обновление AdGuard Home запущено" else res.exceptionOrNull()?.localizedMessage,
                )
            }
            refresh(silent = true)
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}

package com.infer.adguardhome.ui.updater

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infer.adguardhome.core.updater.AppUpdateInfo
import com.infer.adguardhome.core.updater.AppUpdater
import com.infer.adguardhome.core.updater.UpdateDownloadState
import com.infer.adguardhome.data.local.AppPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AppUpdateUiState(
    val isChecking: Boolean = false,
    val availableUpdate: AppUpdateInfo? = null,
    val statusText: String? = null,
    val showSheet: Boolean = false,
    val downloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    val needsInstallPermission: Boolean = false,
)

@HiltViewModel
class AppUpdateViewModel @Inject constructor(
    private val updater: AppUpdater,
    private val appPreferences: AppPreferences,
) : ViewModel() {

    private val _state = MutableStateFlow(AppUpdateUiState())
    val state: StateFlow<AppUpdateUiState> = _state.asStateFlow()

    val repoWebUrl: String get() = updater.repoWebUrl()

    fun autoCheckIfEnabled() {
        viewModelScope.launch {
            val prefs = appPreferences.settings.first()
            if (prefs.autoCheckUpdates) {
                checkForUpdates(force = false, openSheetOnAvailable = false)
            }
        }
    }

    fun checkForUpdates(force: Boolean = true, openSheetOnAvailable: Boolean = true) {
        if (_state.value.isChecking) return
        viewModelScope.launch {
            _state.update { it.copy(isChecking = true, statusText = if (force) "Проверка обновлений..." else it.statusText) }
            val result = updater.checkForUpdate(force = force)
            _state.update { cur ->
                if (result.isSuccess) {
                    val info = result.getOrNull()
                    if (info != null) {
                        cur.copy(
                            isChecking = false,
                            availableUpdate = info,
                            statusText = "Доступна версия v${info.versionName}",
                            showSheet = cur.showSheet || openSheetOnAvailable,
                        )
                    } else {
                        cur.copy(
                            isChecking = false,
                            availableUpdate = null,
                            statusText = if (force) "Установлена последняя версия" else cur.statusText,
                        )
                    }
                } else {
                    cur.copy(
                        isChecking = false,
                        statusText = if (force) {
                            "Ошибка проверки: ${result.exceptionOrNull()?.localizedMessage ?: "нет сети"}"
                        } else cur.statusText,
                    )
                }
            }
        }
    }

    fun openSheet() {
        _state.update { it.copy(showSheet = true) }
    }

    fun dismissSheet() {
        _state.update { it.copy(showSheet = false, needsInstallPermission = false) }
    }

    fun startDownloadAndInstall(context: Context) {
        val info = _state.value.availableUpdate ?: return
        if (_state.value.downloadState is UpdateDownloadState.Downloading) return

        // If already downloaded, try installing right away
        val ready = _state.value.downloadState as? UpdateDownloadState.ReadyToInstall
        if (ready != null && ready.apkFile.exists()) {
            triggerInstall(context, ready.apkFile)
            return
        }

        viewModelScope.launch {
            _state.update {
                it.copy(
                    downloadState = UpdateDownloadState.Downloading(0f, 0L, info.apkSizeBytes),
                    needsInstallPermission = false,
                )
            }
            val res = updater.downloadApk(context, info) { progress, downloaded, total ->
                _state.update {
                    it.copy(downloadState = UpdateDownloadState.Downloading(progress, downloaded, total))
                }
            }
            if (res.isSuccess) {
                val apkFile = res.getOrThrow()
                _state.update { it.copy(downloadState = UpdateDownloadState.ReadyToInstall(apkFile)) }
                triggerInstall(context, apkFile)
            } else {
                _state.update {
                    it.copy(
                        downloadState = UpdateDownloadState.Error(
                            res.exceptionOrNull()?.localizedMessage ?: "Не удалось скачать APK"
                        )
                    )
                }
            }
        }
    }

    fun triggerInstall(context: Context, apkFile: java.io.File) {
        if (!updater.canInstallPackages(context)) {
            _state.update { it.copy(needsInstallPermission = true) }
            updater.openInstallPermissionSettings(context)
        } else {
            _state.update { it.copy(needsInstallPermission = false) }
            updater.launchApkInstaller(context, apkFile)
        }
    }
}

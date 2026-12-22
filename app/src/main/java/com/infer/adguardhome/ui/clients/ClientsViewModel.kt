package com.infer.adguardhome.ui.clients

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infer.adguardhome.data.api.*
import com.infer.adguardhome.data.repository.AdGuardRepository
import com.infer.adguardhome.data.repository.ServerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive
import javax.inject.Inject

data class ClientsUiState(
    val supportsPolicy: Boolean = false,
    val dotServer: String = "",
    val saving: Boolean = false,
    val saveError: String? = null,
    val generation: Int = 0,
    val persistentClients: List<ClientDto> = emptyList(),
    val autoClients: List<AutoClientDto> = emptyList(),
    val supportedTags: List<String> = emptyList(),
    val allServices: List<BlockedServiceDto> = emptyList(),
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val message: String? = null,
)

@HiltViewModel
class ClientsViewModel @Inject constructor(
    private val repository: AdGuardRepository,
    private val serverRepository: ServerRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClientsUiState())
    val uiState: StateFlow<ClientsUiState> = _uiState.asStateFlow()

    private var refreshJob: kotlinx.coroutines.Job? = null

    init {
        viewModelScope.launch {
            serverRepository.activeServer.collectLatest {
                _uiState.update { ClientsUiState(generation = it.generation + 1) }
                refresh()
            }
        }
    }

    fun refresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = !it.isLoading, error = null) }
            coroutineScope {
                val resDef = async { repository.getClients() }
                val svcsDef = async { repository.getAllBlockedServices() }
                val status = async { repository.getStatus().getOrNull() }
                val res = resDef.await()
                val supported = res.getOrNull()?.clients?.any { it.policy != null || it.usage != null } == true ||
                    Regex("""v?\d+\.\d+\.\d+-perclient\.\d+""").matches(status.await()?.version.orEmpty())
                val dot = if (supported) repository.getTlsStatus().getOrNull()
                    ?.takeIf { it.enabled && it.portDnsOverTls > 0 }?.serverName.orEmpty() else ""
                val svcs = svcsDef.await()
                if (!coroutineContext.isActive) return@coroutineScope
                _uiState.update { state ->
                    val c = res.getOrNull()
                    state.copy(
                        supportsPolicy = supported,
                        dotServer = dot.trimEnd('.'),
                        persistentClients = c?.clients ?: state.persistentClients,
                        autoClients = c?.autoClients ?: state.autoClients,
                        supportedTags = c?.supportedTags ?: state.supportedTags,
                        allServices = svcs.getOrNull()?.blockedServices ?: state.allServices,
                        isLoading = false,
                        isRefreshing = false,
                        error = res.exceptionOrNull()?.localizedMessage,
                    )
                }
            }
        }
    }

    fun saveClient(originalName: String?, client: ClientDto, onSaved: () -> Unit) {
        val generation = _uiState.value.generation
        if (_uiState.value.saving) return
        _uiState.update { it.copy(saving = true, saveError = null) }
        viewModelScope.launch {
            val res = if (originalName == null) {
                repository.addClient(client)
            } else {
                repository.updateClient(originalName, client)
            }
            if (generation != _uiState.value.generation) return@launch
            _uiState.update {
                it.copy(saving = false, saveError = if (res.isFailure)
                    "Сохранить не удалось. Проверьте настройки и подключение к серверу." else null,
                    message = if (res.isSuccess) "Клиент «${client.name}» сохранён" else null)
            }
            if (res.isSuccess) {
                onSaved()
                refresh()
            }
        }
    }

    fun clearSaveError() { _uiState.update { it.copy(saveError = null) } }

    fun deleteClient(name: String) {
        viewModelScope.launch {
            val res = repository.deleteClient(name)
            _uiState.update {
                it.copy(
                    message = if (res.isSuccess) "Клиент «$name» удалён"
                    else res.exceptionOrNull()?.localizedMessage
                )
            }
            refresh()
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }
}

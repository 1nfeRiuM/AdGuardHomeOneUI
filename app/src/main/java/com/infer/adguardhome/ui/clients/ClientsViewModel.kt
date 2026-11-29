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
import javax.inject.Inject

data class ClientsUiState(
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

    init {
        viewModelScope.launch {
            serverRepository.activeServer.collectLatest { refresh() }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = !it.isLoading, error = null) }
            coroutineScope {
                val resDef = async { repository.getClients() }
                val svcsDef = async { repository.getAllBlockedServices() }
                val res = resDef.await()
                val svcs = svcsDef.await()
                _uiState.update { state ->
                    val c = res.getOrNull()
                    state.copy(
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

    fun saveClient(originalName: String?, client: ClientDto) {
        viewModelScope.launch {
            val res = if (originalName == null) {
                repository.addClient(client)
            } else {
                repository.updateClient(originalName, client)
            }
            _uiState.update {
                it.copy(
                    message = if (res.isSuccess) "Клиент «${client.name}» сохранён"
                    else res.exceptionOrNull()?.localizedMessage
                )
            }
            refresh()
        }
    }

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

package com.infer.adguardhome.ui.servers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infer.adguardhome.data.local.ServerConfig
import com.infer.adguardhome.data.repository.ServerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ServerFormState(
    val editingId: Long = 0,
    val name: String = "",
    val protocol: String = "http",
    val host: String = "",
    val port: String = "3000",
    val basePath: String = "",
    val username: String = "",
    val password: String = "",
    val trustSelfSigned: Boolean = false,
    val isTesting: Boolean = false,
    val testResult: String? = null,
    val testSuccess: Boolean? = null,
)

@HiltViewModel
class ServersViewModel @Inject constructor(
    private val serverRepository: ServerRepository,
) : ViewModel() {

    val servers: StateFlow<List<ServerConfig>> = serverRepository.servers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _form = MutableStateFlow(ServerFormState())
    val form: StateFlow<ServerFormState> = _form.asStateFlow()

    init {
        viewModelScope.launch { serverRepository.ensureDefaultDemoIfEmpty() }
    }

    fun startAdd() {
        _form.value = ServerFormState()
    }

    fun startEdit(server: ServerConfig) {
        _form.value = ServerFormState(
            editingId = server.id,
            name = server.name,
            protocol = server.protocol,
            host = server.host,
            port = server.port.toString(),
            basePath = server.basePath,
            username = server.username,
            password = server.password,
            trustSelfSigned = server.trustSelfSigned,
        )
    }

    fun updateForm(transform: (ServerFormState) -> ServerFormState) {
        _form.update { transform(it).copy(testResult = null, testSuccess = null) }
    }

    fun testConnection() {
        val current = _form.value
        val cfg = current.toConfig() ?: return
        viewModelScope.launch {
            _form.update { it.copy(isTesting = true, testResult = null, testSuccess = null) }
            val result = serverRepository.testConnection(cfg)
            _form.update {
                if (result.isSuccess) {
                    it.copy(
                        isTesting = false,
                        testSuccess = true,
                        testResult = "Подключение успешно (${result.getOrNull()})",
                    )
                } else {
                    it.copy(
                        isTesting = false,
                        testSuccess = false,
                        testResult = result.exceptionOrNull()?.localizedMessage ?: "Ошибка подключения",
                    )
                }
            }
        }
    }

    fun saveForm(onSaved: () -> Unit) {
        val cfg = _form.value.toConfig() ?: return
        viewModelScope.launch {
            serverRepository.saveServer(cfg, makeActive = true)
            onSaved()
        }
    }

    fun selectServer(id: Long, onSelected: () -> Unit = {}) {
        viewModelScope.launch {
            serverRepository.setActiveServer(id)
            onSelected()
        }
    }

    fun deleteServer(config: ServerConfig) {
        viewModelScope.launch {
            serverRepository.deleteServer(config)
        }
    }

    fun addDemoServer() {
        viewModelScope.launch {
            serverRepository.saveServer(
                ServerConfig(
                    name = "Demo AdGuard Home",
                    protocol = "http",
                    host = "demo.local",
                    port = 3000,
                    isDemo = true,
                    lastKnownVersion = "v0.107.56",
                ),
                makeActive = true,
            )
        }
    }

    private fun ServerFormState.toConfig(): ServerConfig? {
        val h = host.trim()
        if (h.isEmpty()) return null
        val p = port.trim().toIntOrNull() ?: if (protocol == "https") 443 else 3000
        return ServerConfig(
            id = editingId,
            name = name.trim().ifBlank { h },
            protocol = protocol,
            host = h,
            port = p,
            basePath = basePath.trim(),
            username = username.trim(),
            password = password,
            trustSelfSigned = trustSelfSigned,
            isDemo = false,
        )
    }
}

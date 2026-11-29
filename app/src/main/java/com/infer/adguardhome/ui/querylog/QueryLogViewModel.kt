package com.infer.adguardhome.ui.querylog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.infer.adguardhome.data.api.QueryLogItemDto
import com.infer.adguardhome.data.api.RewriteEntryDto
import com.infer.adguardhome.data.repository.AdGuardRepository
import com.infer.adguardhome.data.repository.ServerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

data class QueryLogUiState(
    val items: List<QueryLogItemDto> = emptyList(),
    val oldest: String = "",
    val search: String = "",
    val statusFilter: String = "all",
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val liveMode: Boolean = false,
    val error: String? = null,
    val message: String? = null,
)

@HiltViewModel
class QueryLogViewModel @Inject constructor(
    private val repository: AdGuardRepository,
    private val serverRepository: ServerRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(QueryLogUiState())
    val uiState: StateFlow<QueryLogUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var liveJob: Job? = null

    init {
        viewModelScope.launch {
            serverRepository.activeServer.collectLatest {
                refresh()
            }
        }
    }

    fun applyInitialSearch(query: String) {
        if (query.isNotBlank() && query != _uiState.value.search) {
            _uiState.update { it.copy(search = query) }
            refresh()
        }
    }

    fun onSearchChanged(query: String) {
        _uiState.update { it.copy(search = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(350)
            refresh()
        }
    }

    fun onStatusFilterSelected(status: String) {
        _uiState.update { it.copy(statusFilter = status) }
        refresh()
    }

    fun toggleLiveMode() {
        val next = !_uiState.value.liveMode
        _uiState.update { it.copy(liveMode = next) }
        liveJob?.cancel()
        if (next) {
            liveJob = viewModelScope.launch {
                while (isActive) {
                    delay(4_000)
                    refresh(silent = true)
                }
            }
        }
    }

    fun refresh(silent: Boolean = false) {
        val current = _uiState.value
        viewModelScope.launch {
            if (!silent) {
                _uiState.update {
                    it.copy(
                        isLoading = it.items.isEmpty(),
                        isRefreshing = it.items.isNotEmpty(),
                        error = null,
                    )
                }
            }
            val res = repository.getQueryLog(
                olderThan = null,
                limit = 50,
                search = current.search,
                responseStatus = current.statusFilter,
            )
            _uiState.update { state ->
                if (res.isSuccess) {
                    val data = res.getOrNull()
                    val list = data?.data.orEmpty()
                    state.copy(
                        items = list,
                        oldest = data?.oldest.orEmpty(),
                        hasMore = list.size >= 50 && !data?.oldest.isNullOrBlank(),
                        isLoading = false,
                        isRefreshing = false,
                        error = null,
                    )
                } else {
                    state.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = res.exceptionOrNull()?.localizedMessage ?: "Ошибка загрузки журнала",
                    )
                }
            }
        }
    }

    fun loadMore() {
        val state = _uiState.value
        if (state.isLoadingMore || !state.hasMore || state.oldest.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMore = true) }
            val res = repository.getQueryLog(
                olderThan = state.oldest,
                limit = 50,
                search = state.search,
                responseStatus = state.statusFilter,
            )
            _uiState.update { cur ->
                if (res.isSuccess) {
                    val data = res.getOrNull()
                    val more = data?.data.orEmpty()
                    val nextOldest = data?.oldest.orEmpty()
                    cur.copy(
                        items = cur.items + more,
                        oldest = nextOldest,
                        hasMore = more.isNotEmpty() && nextOldest.isNotBlank() && nextOldest != state.oldest,
                        isLoadingMore = false,
                    )
                } else {
                    cur.copy(isLoadingMore = false)
                }
            }
        }
    }

    fun toggleDomainBlock(domain: String, block: Boolean) {
        viewModelScope.launch {
            val res = repository.toggleDomainRule(domain, block)
            _uiState.update {
                it.copy(
                    message = if (res.isSuccess) {
                        if (block) "Домен $domain заблокирован" else "Домен $domain добавлен в исключения"
                    } else {
                        res.exceptionOrNull()?.localizedMessage ?: "Ошибка изменения правила"
                    }
                )
            }
        }
    }

    fun addRewrite(domain: String, answer: String) {
        viewModelScope.launch {
            val res = repository.addRewrite(RewriteEntryDto(domain.trim(), answer.trim()))
            _uiState.update {
                it.copy(
                    message = if (res.isSuccess) "DNS-перезапись добавлена" else res.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun clearLog() {
        viewModelScope.launch {
            val res = repository.clearQueryLog()
            if (res.isSuccess) {
                _uiState.update { it.copy(items = emptyList(), oldest = "", message = "Журнал очищен") }
            } else {
                _uiState.update { it.copy(message = res.exceptionOrNull()?.localizedMessage) }
            }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }
}

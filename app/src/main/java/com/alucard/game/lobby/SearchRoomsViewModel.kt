package com.alucard.game.lobby

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.alucard.game.AlucardApp
import com.alucard.game.domain.rooms.RoomError
import com.alucard.game.domain.rooms.RoomInvite
import com.alucard.game.domain.rooms.RoomListing
import com.alucard.game.domain.rooms.RoomRepository
import com.alucard.game.domain.rooms.RoomResult
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SearchRoomsUiState(
    val isSearching: Boolean = false,
    /** null hasta que termina la primera búsqueda. */
    val rooms: List<RoomListing>? = null,
    val isJoining: Boolean = false,
)

sealed interface SearchRoomsEvent {
    data class OpenRoom(val roomId: Long) : SearchRoomsEvent
    data class Error(val error: RoomError) : SearchRoomsEvent
}

/**
 * Buscar partida: mientras la búsqueda está activa se revisan las salas abiertas
 * cada pocos segundos, hasta que el jugador la cancela o entra en una.
 */
class SearchRoomsViewModel(
    private val roomRepository: RoomRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SearchRoomsUiState())
    val uiState: StateFlow<SearchRoomsUiState> = _uiState.asStateFlow()

    val invites: StateFlow<List<RoomInvite>> = roomRepository.observeInvites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _events = Channel<SearchRoomsEvent>(Channel.BUFFERED)
    val events: Flow<SearchRoomsEvent> = _events.receiveAsFlow()

    private var searchJob: Job? = null

    init {
        startSearch()
    }

    fun startSearch() {
        if (searchJob?.isActive == true) return
        _uiState.update { it.copy(isSearching = true) }
        searchJob = viewModelScope.launch {
            while (isActive) {
                val rooms = roomRepository.findOpenRooms()
                _uiState.update { it.copy(rooms = rooms) }
                delay(REFRESH_MS)
            }
        }
    }

    fun cancelSearch() {
        searchJob?.cancel()
        searchJob = null
        _uiState.update { it.copy(isSearching = false) }
    }

    fun joinRoom(roomId: Long) = join { roomRepository.joinById(roomId) }

    fun joinByCode(code: String) {
        if (code.isBlank()) {
            _events.trySend(SearchRoomsEvent.Error(RoomError.NOT_FOUND))
            return
        }
        join { roomRepository.joinByCode(code) }
    }

    fun declineInvite(inviteId: Long) {
        viewModelScope.launch { roomRepository.declineInvite(inviteId) }
    }

    private fun join(block: suspend () -> RoomResult<Long>) {
        if (_uiState.value.isJoining) return
        _uiState.update { it.copy(isJoining = true) }
        viewModelScope.launch {
            when (val result = block()) {
                is RoomResult.Success -> {
                    cancelSearch()
                    _events.send(SearchRoomsEvent.OpenRoom(result.value))
                }
                is RoomResult.Failure -> _events.send(SearchRoomsEvent.Error(result.error))
            }
            _uiState.update { it.copy(isJoining = false) }
        }
    }

    companion object {
        private const val REFRESH_MS = 3_000L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AlucardApp
                SearchRoomsViewModel(app.container.roomRepository)
            }
        }
    }
}

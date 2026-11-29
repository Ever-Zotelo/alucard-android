package com.alucard.game.lobby

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.alucard.game.AlucardApp
import com.alucard.game.domain.rooms.Room
import com.alucard.game.domain.rooms.RoomError
import com.alucard.game.domain.rooms.RoomRepository
import com.alucard.game.domain.rooms.RoomResult
import com.alucard.game.domain.rooms.RoomStatus
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface RoomEvent {
    /** La sala ya no existe para este jugador (cerrada o ha salido). */
    data object Closed : RoomEvent
    data object Left : RoomEvent
    data object StartPending : RoomEvent
    data class Error(val error: RoomError) : RoomEvent
}

class RoomViewModel(
    savedStateHandle: SavedStateHandle,
    private val roomRepository: RoomRepository,
) : ViewModel() {

    val roomId: Long = checkNotNull(savedStateHandle[RoomFragment.ARG_ROOM_ID]) { "Falta roomId" }

    private val _events = Channel<RoomEvent>(Channel.BUFFERED)
    val events: Flow<RoomEvent> = _events.receiveAsFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    /** Sala actual; si deja de contener al jugador, la pantalla se cierra. */
    val room: StateFlow<Room?> = roomRepository.observeRoom(roomId)
        .onEach { room ->
            val stillInside = room != null && room.status != RoomStatus.CLOSED && room.players.any { it.isYou }
            if (!stillInside && !_isBusy.value) _events.send(RoomEvent.Closed)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun onLeaveConfirmed() {
        if (_isBusy.value) return
        _isBusy.value = true
        viewModelScope.launch {
            roomRepository.leave(roomId)
            _events.send(RoomEvent.Left)
        }
    }

    fun onStartClicked() {
        if (_isBusy.value) return
        viewModelScope.launch {
            when (val result = roomRepository.checkCanStart(roomId)) {
                // La partida 2D (y el reparto de roles) llega en las Fases 5 y 6.
                is RoomResult.Success -> _events.send(RoomEvent.StartPending)
                is RoomResult.Failure -> _events.send(RoomEvent.Error(result.error))
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AlucardApp
                RoomViewModel(createSavedStateHandle(), app.container.roomRepository)
            }
        }
    }
}

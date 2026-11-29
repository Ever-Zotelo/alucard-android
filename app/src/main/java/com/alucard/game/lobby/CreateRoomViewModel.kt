package com.alucard.game.lobby

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.alucard.game.AlucardApp
import com.alucard.game.domain.rooms.RoomError
import com.alucard.game.domain.rooms.RoomRepository
import com.alucard.game.domain.rooms.RoomResult
import com.alucard.game.domain.rooms.RoomVisibility
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

sealed interface CreateRoomEvent {
    data class OpenRoom(val roomId: Long) : CreateRoomEvent
    data class Error(val error: RoomError) : CreateRoomEvent
}

class CreateRoomViewModel(
    private val roomRepository: RoomRepository,
) : ViewModel() {

    private val _isCreating = MutableStateFlow(false)
    val isCreating: StateFlow<Boolean> = _isCreating.asStateFlow()

    private val _events = Channel<CreateRoomEvent>(Channel.BUFFERED)
    val events: Flow<CreateRoomEvent> = _events.receiveAsFlow()

    fun onCreate(maxPlayers: Int, visibility: RoomVisibility) {
        if (_isCreating.value) return
        _isCreating.value = true
        viewModelScope.launch {
            val event = when (val result = roomRepository.createRoom(maxPlayers, visibility)) {
                is RoomResult.Success -> CreateRoomEvent.OpenRoom(result.value)
                is RoomResult.Failure -> CreateRoomEvent.Error(result.error)
            }
            _isCreating.value = false
            _events.send(event)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AlucardApp
                CreateRoomViewModel(app.container.roomRepository)
            }
        }
    }
}

package com.alucard.game.lobby

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.alucard.game.AlucardApp
import com.alucard.game.domain.rooms.RoomRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Menú de juego: sabe si el jugador ya está en una sala y cuántas invitaciones tiene. */
class GameMenuViewModel(
    private val roomRepository: RoomRepository,
) : ViewModel() {

    private val _currentRoomId = MutableStateFlow<Long?>(null)
    val currentRoomId: StateFlow<Long?> = _currentRoomId.asStateFlow()

    val inviteCount: StateFlow<Int> = roomRepository.observeInvites()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    /** Se llama al mostrar la pantalla, por si se ha salido de una sala en otra pantalla. */
    fun refresh() {
        viewModelScope.launch { _currentRoomId.value = roomRepository.currentRoomId() }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AlucardApp
                GameMenuViewModel(app.container.roomRepository)
            }
        }
    }
}

package com.alucard.game.friends

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.alucard.game.AlucardApp
import com.alucard.game.domain.friends.FriendError
import com.alucard.game.domain.friends.FriendResult
import com.alucard.game.domain.friends.FriendsOverview
import com.alucard.game.domain.friends.FriendsRepository
import com.alucard.game.domain.profile.ProfileRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class FriendsTab { FRIENDS, INCOMING, OUTGOING }

sealed interface FriendsEvent {
    data object RequestSent : FriendsEvent
    data object BecameFriends : FriendsEvent
    data object Removed : FriendsEvent
    data class Error(val error: FriendError) : FriendsEvent
}

class FriendsViewModel(
    private val repository: FriendsRepository,
    profileRepository: ProfileRepository,
) : ViewModel() {

    val overview: StateFlow<FriendsOverview> =
        repository.observeOverview().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FriendsOverview())

    /** Player ID propio, para compartirlo. */
    val myPlayerId: String? = profileRepository.currentProfile.value?.playerId

    private val _tab = MutableStateFlow(FriendsTab.FRIENDS)
    val tab: StateFlow<FriendsTab> = _tab.asStateFlow()

    private val _isSending = MutableStateFlow(false)
    val isSending: StateFlow<Boolean> = _isSending.asStateFlow()

    private val _events = Channel<FriendsEvent>(Channel.BUFFERED)
    val events: Flow<FriendsEvent> = _events.receiveAsFlow()

    fun onTabSelected(tab: FriendsTab) {
        _tab.value = tab
    }

    fun onSendRequest(playerId: String) {
        if (_isSending.value) return
        if (playerId.isBlank()) {
            _events.trySend(FriendsEvent.Error(FriendError.INVALID_ID))
            return
        }
        _isSending.value = true
        viewModelScope.launch {
            val event = when (val result = repository.sendRequest(playerId)) {
                FriendResult.RequestSent -> FriendsEvent.RequestSent.also { _tab.value = FriendsTab.OUTGOING }
                FriendResult.BecameFriends -> FriendsEvent.BecameFriends.also { _tab.value = FriendsTab.FRIENDS }
                FriendResult.Done -> FriendsEvent.RequestSent
                is FriendResult.Failure -> FriendsEvent.Error(result.error)
            }
            _isSending.value = false
            _events.send(event)
        }
    }

    fun onAccept(requestId: Long) = act { repository.accept(requestId) }

    fun onDecline(requestId: Long) = act { repository.decline(requestId) }

    fun onRemoveConfirmed(playerId: String) = act(FriendsEvent.Removed) { repository.remove(playerId) }

    private fun act(successEvent: FriendsEvent? = null, block: suspend () -> FriendResult) {
        viewModelScope.launch {
            when (val result = block()) {
                is FriendResult.Failure -> _events.send(FriendsEvent.Error(result.error))
                else -> successEvent?.let { _events.send(it) }
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AlucardApp
                FriendsViewModel(app.container.friendsRepository, app.container.profileRepository)
            }
        }
    }
}

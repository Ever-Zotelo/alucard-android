package com.alucard.game.characters

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.alucard.game.AlucardApp
import com.alucard.game.domain.characters.CharacterRoster
import com.alucard.game.domain.characters.GameCharacter
import com.alucard.game.domain.profile.ProfileRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CharacterCard(
    val character: GameCharacter,
    val isSelected: Boolean,
    val isUnlocked: Boolean,
)

sealed interface CharacterSelectEvent {
    data class Selected(val character: GameCharacter) : CharacterSelectEvent
    data object Failed : CharacterSelectEvent
}

/** Catálogo de personajes; la elección se guarda en el perfil (base de datos). */
class CharacterSelectViewModel(
    private val profileRepository: ProfileRepository,
) : ViewModel() {

    val cards: StateFlow<List<CharacterCard>> = profileRepository.currentProfile
        .map { profile ->
            CharacterRoster.all.map { character ->
                CharacterCard(
                    character = character,
                    isSelected = character.id == profile?.characterId,
                    isUnlocked = character.isUnlockedFor(profile?.gamesWon ?: 0),
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _events = Channel<CharacterSelectEvent>(Channel.BUFFERED)
    val events: Flow<CharacterSelectEvent> = _events.receiveAsFlow()

    fun onCharacterClicked(card: CharacterCard) {
        if (card.isSelected || !card.isUnlocked) return
        viewModelScope.launch {
            val saved = profileRepository.selectCharacter(card.character.id)
            _events.send(if (saved) CharacterSelectEvent.Selected(card.character) else CharacterSelectEvent.Failed)
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as AlucardApp
                CharacterSelectViewModel(app.container.profileRepository)
            }
        }
    }
}

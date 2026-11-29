package com.alucard.game.lobby

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import com.alucard.game.R
import com.alucard.game.core.feedback.setOnGameClickListener
import com.alucard.game.core.ui.BindingFragment
import com.alucard.game.core.ui.applySafeAreaPadding
import com.alucard.game.core.ui.collectWhileStarted
import com.alucard.game.core.ui.navigateBackFrom
import com.alucard.game.core.ui.navigateFrom
import com.alucard.game.databinding.FragmentGameMenuBinding

/** Submenú de «Jugar»: buscar o crear partida, amigos, personaje y opciones. */
class GameMenuFragment : BindingFragment<FragmentGameMenuBinding>(FragmentGameMenuBinding::inflate) {

    private val viewModel: GameMenuViewModel by viewModels { GameMenuViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.gameMenuContent.applySafeAreaPadding()

        with(binding) {
            searchButton.setOnGameClickListener { go(R.id.action_game_menu_to_search) }
            createButton.setOnGameClickListener { go(R.id.action_game_menu_to_create) }
            friendsButton.setOnGameClickListener { go(R.id.action_game_menu_to_friends) }
            charactersButton.setOnGameClickListener { go(R.id.action_game_menu_to_characters) }
            optionsButton.setOnGameClickListener { go(R.id.action_game_menu_to_settings) }
            backButton.setOnGameClickListener { navigateBackFrom(R.id.gameMenuFragment) }
            resumeRoomButton.setOnGameClickListener(confirm = true) {
                viewModel.currentRoomId.value?.let { id ->
                    navigateFrom(R.id.gameMenuFragment, R.id.action_game_menu_to_room, RoomFragment.arguments(id))
                }
            }
        }

        collectWhileStarted(viewModel.currentRoomId) { roomId ->
            binding.resumeRoomButton.isVisible = roomId != null
        }
        collectWhileStarted(viewModel.inviteCount) { count ->
            binding.invitesText.isVisible = count > 0
            binding.invitesText.text = resources.getQuantityString(R.plurals.game_menu_invites, count, count)
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.refresh()
    }

    private fun go(action: Int) = navigateFrom(R.id.gameMenuFragment, action)
}

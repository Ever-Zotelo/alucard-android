package com.alucard.game.home

import android.os.Bundle
import android.view.View
import androidx.fragment.app.viewModels
import com.alucard.game.R
import com.alucard.game.characters.CharacterResources
import com.alucard.game.core.feedback.setOnGameClickListener
import com.alucard.game.core.ui.BindingFragment
import com.alucard.game.core.ui.applySafeAreaPadding
import com.alucard.game.core.ui.collectWhileStarted
import com.alucard.game.core.ui.navigateFrom
import com.alucard.game.databinding.FragmentHomeBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/** Menú principal: Jugar, Opciones, Cerrar sesión y avatar que abre el perfil. */
class HomeFragment : BindingFragment<FragmentHomeBinding>(FragmentHomeBinding::inflate) {

    private val viewModel: HomeViewModel by viewModels { HomeViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.homeContent.applySafeAreaPadding()

        with(binding) {
            playButton.setOnGameClickListener(confirm = true) {
                navigateFrom(R.id.homeFragment, R.id.action_home_to_game_menu)
            }
            optionsButton.setOnGameClickListener {
                navigateFrom(R.id.homeFragment, R.id.action_home_to_settings)
            }
            avatarButton.setOnGameClickListener {
                navigateFrom(R.id.homeFragment, R.id.action_home_to_profile)
            }
            signOutButton.setOnGameClickListener { confirmSignOut() }
        }

        collectWhileStarted(viewModel.uiState, ::render)
        collectWhileStarted(viewModel.events) { event ->
            when (event) {
                HomeEvent.NavigateToLogin -> navigateFrom(R.id.homeFragment, R.id.action_home_to_login)
            }
        }
    }

    private fun render(state: HomeUiState) = with(binding) {
        playerNameText.text = state.profile?.displayName.orEmpty()
        avatarImage.setImageResource(CharacterResources.portraitOrPlaceholder(state.profile?.characterId))

        val enabled = !state.isSigningOut
        playButton.isEnabled = enabled
        optionsButton.isEnabled = enabled
        signOutButton.isEnabled = enabled
        avatarButton.isEnabled = enabled
    }

    private fun confirmSignOut() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.home_sign_out_title)
            .setMessage(R.string.home_sign_out_message)
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.home_sign_out_confirm) { _, _ -> viewModel.onSignOutConfirmed() }
            .show()
    }
}

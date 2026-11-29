package com.alucard.game.profile

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.content.getSystemService
import androidx.fragment.app.viewModels
import com.alucard.game.R
import com.alucard.game.characters.CharacterResources
import com.alucard.game.core.feedback.setOnGameClickListener
import com.alucard.game.core.ui.BindingFragment
import com.alucard.game.core.ui.applySafeAreaPadding
import com.alucard.game.core.ui.collectWhileStarted
import com.alucard.game.core.ui.navigateBackFrom
import com.alucard.game.databinding.FragmentProfileBinding
import com.alucard.game.domain.profile.PlayerProfile
import java.text.DateFormat
import java.util.Date

/** Perfil: avatar, nombre, Player ID, estadísticas y personaje elegido. */
class ProfileFragment : BindingFragment<FragmentProfileBinding>(FragmentProfileBinding::inflate) {

    private val viewModel: ProfileViewModel by viewModels { ProfileViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.profileContent.applySafeAreaPadding()

        binding.backButton.setOnGameClickListener { navigateBackFrom(R.id.profileFragment) }
        binding.copyPlayerIdButton.setOnGameClickListener { copyPlayerId() }

        collectWhileStarted(viewModel.profile) { profile -> profile?.let(::render) }
    }

    private fun render(profile: PlayerProfile) = with(binding) {
        playerNameText.text = profile.displayName
        playerIdText.text = profile.playerId
        memberSinceText.text = getString(
            R.string.profile_member_since,
            DateFormat.getDateInstance(DateFormat.LONG).format(Date(profile.createdAtMillis)),
        )
        gamesPlayedValue.text = profile.gamesPlayed.toString()
        gamesWonValue.text = profile.gamesWon.toString()
        winRateValue.text = profile.winRatePercent
            ?.let { getString(R.string.profile_win_rate_value, it) }
            ?: getString(R.string.profile_no_games)
        avatarImage.setImageResource(CharacterResources.portraitOrPlaceholder(profile.characterId))
        characterValue.text = CharacterResources.nameOf(profile.characterId)?.let { getString(it) }
            ?: getString(R.string.profile_no_character)
    }

    private fun copyPlayerId() {
        val id = binding.playerIdText.text?.toString().orEmpty()
        if (id.isEmpty()) return
        val clipboard = requireContext().getSystemService<ClipboardManager>() ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.profile_player_id), id))
        // Android 13+ ya muestra su propio aviso al copiar.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(requireContext(), R.string.profile_player_id_copied, Toast.LENGTH_SHORT).show()
        }
    }
}

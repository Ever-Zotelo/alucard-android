package com.alucard.game.lobby

import android.os.Bundle
import android.view.View
import androidx.fragment.app.viewModels
import com.alucard.game.R
import com.alucard.game.core.feedback.setOnGameClickListener
import com.alucard.game.core.ui.BindingFragment
import com.alucard.game.core.ui.applySafeAreaPadding
import com.alucard.game.core.ui.collectWhileStarted
import com.alucard.game.core.ui.navigateBackFrom
import com.alucard.game.core.ui.navigateFrom
import com.alucard.game.databinding.FragmentCreateRoomBinding
import com.alucard.game.domain.rooms.RoomVisibility
import com.google.android.material.snackbar.Snackbar

/** Crear partida: capacidad y visibilidad de la sala. Quien la crea es el anfitrión. */
class CreateRoomFragment : BindingFragment<FragmentCreateRoomBinding>(FragmentCreateRoomBinding::inflate) {

    private val viewModel: CreateRoomViewModel by viewModels { CreateRoomViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.createRoomContent.applySafeAreaPadding()

        val minPlayers = resources.getInteger(R.integer.room_min_players)
        val maxPlayers = resources.getInteger(R.integer.room_max_players)
        with(binding) {
            capacitySlider.valueFrom = minPlayers.toFloat()
            capacitySlider.valueTo = maxPlayers.toFloat()
            if (savedInstanceState == null) capacitySlider.value = DEFAULT_CAPACITY.coerceIn(minPlayers, maxPlayers).toFloat()
            capacitySlider.addOnChangeListener { _, value, _ -> showCapacity(value.toInt()) }
            showCapacity(capacitySlider.value.toInt())
            minPlayersText.text = getString(R.string.create_room_min_players, minPlayers)
            if (savedInstanceState == null) visibilityGroup.check(R.id.visibility_public)

            createButton.setOnGameClickListener(confirm = true) {
                val visibility =
                    if (visibilityGroup.checkedButtonId == R.id.visibility_private) RoomVisibility.PRIVATE else RoomVisibility.PUBLIC
                viewModel.onCreate(capacitySlider.value.toInt(), visibility)
            }
            backButton.setOnGameClickListener { navigateBackFrom(R.id.createRoomFragment) }
        }

        collectWhileStarted(viewModel.isCreating) { creating -> binding.createButton.isEnabled = !creating }
        collectWhileStarted(viewModel.events) { event ->
            when (event) {
                is CreateRoomEvent.OpenRoom -> navigateFrom(
                    R.id.createRoomFragment,
                    R.id.action_create_to_room,
                    RoomFragment.arguments(event.roomId),
                )
                is CreateRoomEvent.Error ->
                    Snackbar.make(binding.root, event.error.messageRes(), Snackbar.LENGTH_LONG).show()
            }
        }
    }

    private fun showCapacity(value: Int) {
        binding.capacityValue.text = getString(R.string.create_room_capacity_value, value)
    }

    private companion object {
        const val DEFAULT_CAPACITY = 6
    }
}

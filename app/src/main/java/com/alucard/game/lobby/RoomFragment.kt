package com.alucard.game.lobby

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.content.getSystemService
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.GridLayoutManager
import com.alucard.game.R
import com.alucard.game.core.feedback.setOnGameClickListener
import com.alucard.game.core.ui.BindingFragment
import com.alucard.game.core.ui.applySafeAreaPadding
import com.alucard.game.core.ui.collectWhileStarted
import com.alucard.game.databinding.FragmentRoomBinding
import com.alucard.game.domain.rooms.Room
import com.alucard.game.domain.rooms.RoomVisibility
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar

/**
 * Sala de espera: código, anfitrión, jugadores, capacidad y estado.
 * «Atrás» vuelve al menú de juego sin salir de la sala; «Abandonar sala» sí sale.
 */
class RoomFragment : BindingFragment<FragmentRoomBinding>(FragmentRoomBinding::inflate) {

    private val viewModel: RoomViewModel by viewModels { RoomViewModel.Factory }
    private val playersAdapter = RoomPlayersAdapter()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.roomContent.applySafeAreaPadding()

        binding.playersList.layoutManager =
            GridLayoutManager(requireContext(), resources.getInteger(R.integer.room_player_columns))
        binding.playersList.adapter = playersAdapter

        with(binding) {
            copyCodeButton.setOnGameClickListener { copyCode() }
            inviteButton.setOnGameClickListener {
                if (childFragmentManager.findFragmentByTag(InviteFriendsDialogFragment.TAG) == null) {
                    InviteFriendsDialogFragment.newInstance(viewModel.roomId)
                        .show(childFragmentManager, InviteFriendsDialogFragment.TAG)
                }
            }
            leaveButton.setOnGameClickListener { confirmLeave() }
            startButton.setOnGameClickListener(confirm = true) { viewModel.onStartClicked() }
            backButton.setOnGameClickListener { backToGameMenu() }
        }

        collectWhileStarted(viewModel.room) { room -> room?.let(::render) }
        collectWhileStarted(viewModel.events) { event ->
            when (event) {
                RoomEvent.Closed -> {
                    Toast.makeText(requireContext(), R.string.room_closed_message, Toast.LENGTH_SHORT).show()
                    backToGameMenu()
                }
                RoomEvent.Left -> backToGameMenu()
                RoomEvent.StartPending -> showMessage(getString(R.string.room_start_pending))
                is RoomEvent.Error -> showMessage(getString(event.error.messageRes()))
            }
        }
    }

    private fun render(room: Room) = with(binding) {
        roomCodeText.text = room.code
        hostText.text = getString(R.string.room_host, room.host?.displayName.orEmpty())
        visibilityText.setText(
            if (room.visibility == RoomVisibility.PUBLIC) R.string.room_visibility_public else R.string.room_visibility_private,
        )
        playerCountText.text = getString(R.string.room_player_count, room.players.size, room.maxPlayers)
        val missing = (room.minPlayers - room.players.size).coerceAtLeast(0)
        statusText.text = when {
            missing > 0 -> resources.getQuantityString(R.plurals.room_status_missing, missing, missing)
            room.youAreHost -> getString(R.string.room_status_ready_host)
            else -> getString(R.string.room_status_ready_guest)
        }
        playersAdapter.submitList(room.players)

        startButton.isVisible = room.youAreHost
        startButton.isEnabled = room.canStart
        waitingHostText.isVisible = !room.youAreHost
        inviteButton.isEnabled = room.players.size < room.maxPlayers
    }

    private fun confirmLeave() {
        val room = viewModel.room.value
        val message = if (room?.youAreHost == true && (room.players.size > 1)) {
            R.string.room_leave_message_host
        } else {
            R.string.room_leave_message
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.room_leave_title)
            .setMessage(message)
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.room_leave) { _, _ -> viewModel.onLeaveConfirmed() }
            .show()
    }

    private fun copyCode() {
        val code = viewModel.room.value?.code ?: return
        val clipboard = requireContext().getSystemService<ClipboardManager>() ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.room_code_label), code))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(requireContext(), R.string.room_code_copied, Toast.LENGTH_SHORT).show()
        }
    }

    /** Vuelve al menú de juego, que siempre está debajo de la sala en la pila. */
    private fun backToGameMenu() {
        val navController = findNavController()
        if (navController.currentDestination?.id == R.id.roomFragment) {
            if (!navController.popBackStack(R.id.gameMenuFragment, false)) navController.popBackStack()
        }
    }

    private fun showMessage(message: String) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
    }

    companion object {
        /** Nombre del argumento declarado en nav_main.xml. */
        const val ARG_ROOM_ID = "roomId"

        fun arguments(roomId: Long): Bundle = bundleOf(ARG_ROOM_ID to roomId)
    }
}

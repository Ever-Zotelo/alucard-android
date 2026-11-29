package com.alucard.game.lobby

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.alucard.game.R
import com.alucard.game.core.feedback.setOnGameClickListener
import com.alucard.game.core.ui.BindingFragment
import com.alucard.game.core.ui.applySafeAreaPadding
import com.alucard.game.core.ui.collectWhileStarted
import com.alucard.game.core.ui.navigateBackFrom
import com.alucard.game.core.ui.navigateFrom
import com.alucard.game.databinding.FragmentSearchRoomsBinding
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.flow.combine

/** Buscar partida: invitaciones, salas públicas abiertas y unirse con código. */
class SearchRoomsFragment : BindingFragment<FragmentSearchRoomsBinding>(FragmentSearchRoomsBinding::inflate) {

    private val viewModel: SearchRoomsViewModel by viewModels { SearchRoomsViewModel.Factory }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.searchContent.applySafeAreaPadding()

        val adapter = RoomListAdapter(onJoin = viewModel::joinRoom, onDecline = viewModel::declineInvite)
        binding.roomsList.layoutManager = LinearLayoutManager(requireContext())
        binding.roomsList.adapter = adapter

        with(binding) {
            joinCodeButton.setOnGameClickListener(confirm = true) { joinByCode() }
            codeInput.setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_GO) {
                    joinByCode()
                    true
                } else {
                    false
                }
            }
            searchToggleButton.setOnGameClickListener {
                if (viewModel.uiState.value.isSearching) viewModel.cancelSearch() else viewModel.startSearch()
            }
            backButton.setOnGameClickListener { navigateBackFrom(R.id.searchRoomsFragment) }
        }

        collectWhileStarted(combine(viewModel.uiState, viewModel.invites, ::Pair)) { (state, invites) ->
            val rows = invites.map { LobbyRow.Invite(it) } + state.rooms.orEmpty().map { LobbyRow.Open(it) }
            adapter.submitList(rows)
            with(binding) {
                searchProgress.isVisible = state.isSearching
                searchStatusText.setText(
                    when {
                        state.isSearching -> R.string.search_status_searching
                        else -> R.string.search_status_stopped
                    },
                )
                searchToggleButton.setText(if (state.isSearching) R.string.search_cancel else R.string.search_again)
                emptyText.isVisible = rows.isEmpty() && state.rooms != null
                joinCodeButton.isEnabled = !state.isJoining
            }
        }
        collectWhileStarted(viewModel.events) { event ->
            when (event) {
                is SearchRoomsEvent.OpenRoom -> navigateFrom(
                    R.id.searchRoomsFragment,
                    R.id.action_search_to_room,
                    RoomFragment.arguments(event.roomId),
                )
                is SearchRoomsEvent.Error ->
                    Snackbar.make(binding.root, event.error.messageRes(), Snackbar.LENGTH_LONG).show()
            }
        }
    }

    private fun joinByCode() = viewModel.joinByCode(binding.codeInput.text?.toString().orEmpty())
}

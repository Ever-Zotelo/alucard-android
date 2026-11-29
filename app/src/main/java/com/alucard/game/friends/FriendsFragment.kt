package com.alucard.game.friends

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.core.content.getSystemService
import androidx.core.view.isVisible
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.alucard.game.R
import com.alucard.game.core.feedback.setOnGameClickListener
import com.alucard.game.core.ui.BindingFragment
import com.alucard.game.core.ui.applySafeAreaPadding
import com.alucard.game.core.ui.collectWhileStarted
import com.alucard.game.core.ui.navigateBackFrom
import com.alucard.game.databinding.FragmentFriendsBinding
import com.alucard.game.domain.friends.FriendError
import com.alucard.game.domain.friends.FriendsOverview
import com.alucard.game.domain.friends.PlayerSummary
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.tabs.TabLayout
import kotlinx.coroutines.flow.combine

/** Amigos: buscar por Player ID, solicitudes recibidas y enviadas, y lista de amigos. */
class FriendsFragment : BindingFragment<FragmentFriendsBinding>(FragmentFriendsBinding::inflate) {

    private val viewModel: FriendsViewModel by viewModels { FriendsViewModel.Factory }

    private val adapter = FriendsAdapter(
        onAccept = { viewModel.onAccept(it) },
        onDecline = { viewModel.onDecline(it) },
        onRemove = ::confirmRemove,
    )

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.friendsContent.applySafeAreaPadding()

        binding.friendsList.layoutManager = LinearLayoutManager(requireContext())
        binding.friendsList.adapter = adapter

        binding.myPlayerIdText.text = viewModel.myPlayerId.orEmpty()
        binding.copyMyIdButton.setOnGameClickListener { copyMyPlayerId() }
        binding.sendRequestButton.setOnGameClickListener(confirm = true) { sendRequest() }
        binding.playerIdInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendRequest()
                true
            } else {
                false
            }
        }
        binding.backButton.setOnGameClickListener { navigateBackFrom(R.id.friendsFragment) }

        FriendsTab.entries.forEach { binding.tabs.addTab(binding.tabs.newTab()) }
        binding.tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) = viewModel.onTabSelected(FriendsTab.entries[tab.position])
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })

        collectWhileStarted(combine(viewModel.overview, viewModel.tab, ::Pair)) { (overview, tab) ->
            render(overview, tab)
        }
        collectWhileStarted(viewModel.isSending) { sending ->
            binding.sendRequestButton.isEnabled = !sending
            binding.playerIdLayout.isEnabled = !sending
        }
        collectWhileStarted(viewModel.events, ::handleEvent)
    }

    private fun render(overview: FriendsOverview, tab: FriendsTab) = with(binding) {
        tabs.getTabAt(0)?.text = getString(R.string.friends_tab_friends, overview.friends.size)
        tabs.getTabAt(1)?.text = getString(R.string.friends_tab_incoming, overview.incoming.size)
        tabs.getTabAt(2)?.text = getString(R.string.friends_tab_outgoing, overview.outgoing.size)
        if (tabs.selectedTabPosition != tab.ordinal) tabs.getTabAt(tab.ordinal)?.select()

        val rows: List<FriendRow> = when (tab) {
            FriendsTab.FRIENDS -> overview.friends.map { FriendRow.Friend(it) }
            FriendsTab.INCOMING -> overview.incoming.map { FriendRow.Incoming(it.id, it.player) }
            FriendsTab.OUTGOING -> overview.outgoing.map { FriendRow.Outgoing(it.id, it.player) }
        }
        adapter.submitList(rows)
        emptyText.isVisible = rows.isEmpty()
        emptyText.setText(
            when (tab) {
                FriendsTab.FRIENDS -> R.string.friends_empty_friends
                FriendsTab.INCOMING -> R.string.friends_empty_incoming
                FriendsTab.OUTGOING -> R.string.friends_empty_outgoing
            },
        )
    }

    private fun sendRequest() {
        viewModel.onSendRequest(binding.playerIdInput.text?.toString().orEmpty())
    }

    private fun handleEvent(event: FriendsEvent) {
        when (event) {
            FriendsEvent.RequestSent -> {
                binding.playerIdInput.text = null
                showMessage(R.string.friends_request_sent)
            }
            FriendsEvent.BecameFriends -> {
                binding.playerIdInput.text = null
                showMessage(R.string.friends_became_friends)
            }
            FriendsEvent.Removed -> showMessage(R.string.friends_removed)
            is FriendsEvent.Error -> showMessage(event.error.messageRes())
        }
    }

    private fun confirmRemove(player: PlayerSummary) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.friends_remove_title, player.displayName))
            .setMessage(R.string.friends_remove_message)
            .setNegativeButton(R.string.dialog_cancel, null)
            .setPositiveButton(R.string.friends_remove) { _, _ -> viewModel.onRemoveConfirmed(player.playerId) }
            .show()
    }

    private fun copyMyPlayerId() {
        val id = viewModel.myPlayerId ?: return
        val clipboard = requireContext().getSystemService<ClipboardManager>() ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.profile_player_id), id))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(requireContext(), R.string.profile_player_id_copied, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showMessage(@StringRes message: Int) {
        Snackbar.make(binding.root, message, Snackbar.LENGTH_SHORT).show()
    }

    @StringRes
    private fun FriendError.messageRes(): Int = when (this) {
        FriendError.INVALID_ID -> R.string.friends_error_invalid_id
        FriendError.NOT_FOUND -> R.string.friends_error_not_found
        FriendError.SELF -> R.string.friends_error_self
        FriendError.ALREADY_FRIENDS -> R.string.friends_error_already_friends
        FriendError.ALREADY_SENT -> R.string.friends_error_already_sent
        FriendError.NOT_SIGNED_IN -> R.string.error_unknown
    }
}

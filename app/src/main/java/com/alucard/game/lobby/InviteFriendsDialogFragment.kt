package com.alucard.game.lobby

import android.app.Dialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.alucard.game.AlucardApp
import com.alucard.game.R
import com.alucard.game.characters.CharacterResources
import com.alucard.game.core.feedback.setOnGameClickListener
import com.alucard.game.databinding.DialogInviteFriendsBinding
import com.alucard.game.databinding.ItemInviteFriendBinding
import com.alucard.game.domain.friends.PlayerSummary
import com.alucard.game.domain.rooms.RoomResult
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

/** Lista de amigos con un botón «Invitar» para cada uno. */
class InviteFriendsDialogFragment : DialogFragment() {

    private val container get() = (requireActivity().application as AlucardApp).container
    private val roomId: Long get() = requireArguments().getLong(ARG_ROOM_ID)
    private val invited = mutableSetOf<String>()
    private lateinit var adapter: Adapter

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        savedInstanceState?.getStringArrayList(STATE_INVITED)?.let(invited::addAll)
        val binding = DialogInviteFriendsBinding.inflate(layoutInflater)
        adapter = Adapter(::invite)
        binding.friendsList.layoutManager = LinearLayoutManager(requireContext())
        binding.friendsList.adapter = adapter
        binding.closeButton.setOnGameClickListener { dismiss() }

        // El diálogo no tiene vista propia: se recoge mientras el diálogo exista.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                container.friendsRepository.observeOverview().collect { overview ->
                    adapter.submitList(overview.friends.map { it to (it.playerId in invited) })
                    binding.emptyText.isVisible = overview.friends.isEmpty()
                }
            }
        }

        return MaterialAlertDialogBuilder(requireContext())
            .setView(binding.root)
            .create()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(STATE_INVITED, ArrayList(invited))
    }

    private fun invite(friend: PlayerSummary) {
        lifecycleScope.launch {
            val message = when (val result = container.roomRepository.invite(roomId, friend.playerId)) {
                is RoomResult.Success -> {
                    invited += friend.playerId
                    adapter.submitList(adapter.currentList.map { (p, _) -> p to (p.playerId in invited) })
                    getString(R.string.invite_sent, friend.displayName)
                }
                is RoomResult.Failure -> getString(result.error.messageRes())
            }
            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
        }
    }

    private class Adapter(
        private val onInvite: (PlayerSummary) -> Unit,
    ) : ListAdapter<Pair<PlayerSummary, Boolean>, Adapter.Holder>(Diff) {

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            Holder(ItemInviteFriendBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

        inner class Holder(private val binding: ItemInviteFriendBinding) : RecyclerView.ViewHolder(binding.root) {
            fun bind(item: Pair<PlayerSummary, Boolean>) = with(binding) {
                val (friend, alreadyInvited) = item
                avatarImage.setImageResource(CharacterResources.portraitOrPlaceholder(friend.characterId))
                nameText.text = friend.displayName
                playerIdText.text = friend.playerId
                inviteButton.isEnabled = !alreadyInvited
                inviteButton.setText(if (alreadyInvited) R.string.invite_done else R.string.invite_action)
                inviteButton.setOnGameClickListener(confirm = true) { onInvite(friend) }
            }
        }

        private object Diff : DiffUtil.ItemCallback<Pair<PlayerSummary, Boolean>>() {
            override fun areItemsTheSame(a: Pair<PlayerSummary, Boolean>, b: Pair<PlayerSummary, Boolean>) =
                a.first.playerId == b.first.playerId

            override fun areContentsTheSame(a: Pair<PlayerSummary, Boolean>, b: Pair<PlayerSummary, Boolean>) = a == b
        }
    }

    companion object {
        const val TAG = "invite_friends_dialog"
        private const val ARG_ROOM_ID = "roomId"
        private const val STATE_INVITED = "invited"

        fun newInstance(roomId: Long) = InviteFriendsDialogFragment().apply {
            arguments = bundleOf(ARG_ROOM_ID to roomId)
        }
    }
}

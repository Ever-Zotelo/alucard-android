package com.alucard.game.friends

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.alucard.game.R
import com.alucard.game.characters.CharacterResources
import com.alucard.game.core.feedback.setOnGameClickListener
import com.alucard.game.databinding.ItemFriendBinding
import com.alucard.game.domain.friends.PlayerSummary

/** Fila de la lista de amigos o solicitudes. Las acciones dependen de la pestaña. */
sealed interface FriendRow {
    val player: PlayerSummary
    val key: String

    data class Friend(override val player: PlayerSummary) : FriendRow {
        override val key get() = "f-${player.playerId}"
    }

    data class Incoming(val requestId: Long, override val player: PlayerSummary) : FriendRow {
        override val key get() = "i-$requestId"
    }

    data class Outgoing(val requestId: Long, override val player: PlayerSummary) : FriendRow {
        override val key get() = "o-$requestId"
    }
}

class FriendsAdapter(
    private val onAccept: (Long) -> Unit,
    private val onDecline: (Long) -> Unit,
    private val onRemove: (PlayerSummary) -> Unit,
) : ListAdapter<FriendRow, FriendsAdapter.Holder>(Diff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(ItemFriendBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(private val binding: ItemFriendBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(row: FriendRow) = with(binding) {
            val context = root.context
            val player = row.player
            avatarImage.setImageResource(CharacterResources.portraitOrPlaceholder(player.characterId))
            nameText.text = player.displayName
            playerIdText.text = player.playerId

            statusText.text = when (row) {
                is FriendRow.Friend -> player.lastSeenAtMillis?.let {
                    context.getString(
                        R.string.friends_last_seen,
                        DateUtils.getRelativeTimeSpanString(it, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS),
                    )
                } ?: context.getString(R.string.friends_never_seen)
                is FriendRow.Incoming -> context.getString(R.string.friends_incoming_status)
                is FriendRow.Outgoing -> context.getString(R.string.friends_outgoing_status)
            }

            when (row) {
                is FriendRow.Friend -> {
                    primaryButton.isVisible = false
                    secondaryButton.isVisible = true
                    secondaryButton.setText(R.string.friends_remove)
                    secondaryButton.setOnGameClickListener { onRemove(player) }
                }
                is FriendRow.Incoming -> {
                    primaryButton.isVisible = true
                    primaryButton.setText(R.string.friends_accept)
                    primaryButton.setOnGameClickListener(confirm = true) { onAccept(row.requestId) }
                    secondaryButton.isVisible = true
                    secondaryButton.setText(R.string.friends_decline)
                    secondaryButton.setOnGameClickListener { onDecline(row.requestId) }
                }
                is FriendRow.Outgoing -> {
                    primaryButton.isVisible = false
                    secondaryButton.isVisible = true
                    secondaryButton.setText(R.string.friends_cancel_request)
                    secondaryButton.setOnGameClickListener { onDecline(row.requestId) }
                }
            }
        }
    }

    private object Diff : DiffUtil.ItemCallback<FriendRow>() {
        override fun areItemsTheSame(oldItem: FriendRow, newItem: FriendRow) = oldItem.key == newItem.key
        override fun areContentsTheSame(oldItem: FriendRow, newItem: FriendRow) = oldItem == newItem
    }
}

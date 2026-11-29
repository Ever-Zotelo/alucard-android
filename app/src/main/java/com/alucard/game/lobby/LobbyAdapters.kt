package com.alucard.game.lobby

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.alucard.game.R
import com.alucard.game.characters.CharacterResources
import com.alucard.game.core.feedback.setOnGameClickListener
import com.alucard.game.databinding.ItemRoomBinding
import com.alucard.game.databinding.ItemRoomPlayerBinding
import com.alucard.game.domain.rooms.RoomInvite
import com.alucard.game.domain.rooms.RoomListing
import com.alucard.game.domain.rooms.RoomPlayer

/** Salas encontradas o invitaciones, con el mismo diseño de fila. */
sealed interface LobbyRow {
    val key: String

    data class Open(val room: RoomListing) : LobbyRow {
        override val key get() = "r-${room.id}"
    }

    data class Invite(val invite: RoomInvite) : LobbyRow {
        override val key get() = "i-${invite.id}"
    }
}

class RoomListAdapter(
    private val onJoin: (roomId: Long) -> Unit,
    private val onDecline: (inviteId: Long) -> Unit,
) : ListAdapter<LobbyRow, RoomListAdapter.Holder>(RowDiff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemRoomBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    inner class Holder(private val binding: ItemRoomBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(row: LobbyRow) = with(binding) {
            val context = root.context
            when (row) {
                is LobbyRow.Open -> {
                    titleText.text = context.getString(R.string.search_room_title, row.room.hostName)
                    detailText.text = context.getString(
                        R.string.search_room_detail, row.room.code, row.room.playerCount, row.room.maxPlayers,
                    )
                    inviteTag.isVisible = false
                    declineButton.isVisible = false
                    joinButton.setOnGameClickListener(confirm = true) { onJoin(row.room.id) }
                }
                is LobbyRow.Invite -> {
                    titleText.text = context.getString(R.string.search_invite_title, row.invite.fromName)
                    detailText.text = context.getString(
                        R.string.search_room_detail, row.invite.roomCode, row.invite.playerCount, row.invite.maxPlayers,
                    )
                    inviteTag.isVisible = true
                    declineButton.isVisible = true
                    declineButton.setOnGameClickListener { onDecline(row.invite.id) }
                    joinButton.setOnGameClickListener(confirm = true) { onJoin(row.invite.roomId) }
                }
            }
        }
    }

    private object RowDiff : DiffUtil.ItemCallback<LobbyRow>() {
        override fun areItemsTheSame(oldItem: LobbyRow, newItem: LobbyRow) = oldItem.key == newItem.key
        override fun areContentsTheSame(oldItem: LobbyRow, newItem: LobbyRow) = oldItem == newItem
    }
}

/** Jugadores dentro de la sala. */
class RoomPlayersAdapter : ListAdapter<RoomPlayer, RoomPlayersAdapter.Holder>(PlayerDiff) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemRoomPlayerBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(getItem(position))

    class Holder(private val binding: ItemRoomPlayerBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(player: RoomPlayer) = with(binding) {
            val context = root.context
            avatarImage.setImageResource(CharacterResources.portraitOrPlaceholder(player.characterId))
            nameText.text = player.displayName
            hostTag.isVisible = player.isHost
            youTag.isVisible = player.isYou
            root.isSelected = player.isYou
            val roles = buildList {
                if (player.isHost) add(context.getString(R.string.room_tag_host))
                if (player.isYou) add(context.getString(R.string.room_tag_you))
            }
            root.contentDescription = (listOf(player.displayName) + roles).joinToString(", ")
        }
    }

    private object PlayerDiff : DiffUtil.ItemCallback<RoomPlayer>() {
        override fun areItemsTheSame(oldItem: RoomPlayer, newItem: RoomPlayer) = oldItem.playerId == newItem.playerId
        override fun areContentsTheSame(oldItem: RoomPlayer, newItem: RoomPlayer) = oldItem == newItem
    }
}

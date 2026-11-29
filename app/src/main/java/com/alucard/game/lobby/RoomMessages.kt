package com.alucard.game.lobby

import androidx.annotation.StringRes
import com.alucard.game.R
import com.alucard.game.domain.rooms.RoomError

/** Texto de cada error de sala. */
@StringRes
fun RoomError.messageRes(): Int = when (this) {
    RoomError.NOT_SIGNED_IN -> R.string.error_unknown
    RoomError.NOT_FOUND -> R.string.room_error_not_found
    RoomError.CLOSED -> R.string.room_error_closed
    RoomError.ALREADY_STARTED -> R.string.room_error_started
    RoomError.FULL -> R.string.room_error_full
    RoomError.ALREADY_IN_ANOTHER_ROOM -> R.string.room_error_in_another
    RoomError.NOT_HOST -> R.string.room_error_not_host
    RoomError.NOT_ENOUGH_PLAYERS -> R.string.room_error_not_enough
    RoomError.NOT_A_FRIEND -> R.string.room_error_not_friend
    RoomError.ALREADY_INVITED -> R.string.room_error_already_invited
    RoomError.ALREADY_IN_ROOM -> R.string.room_error_already_in_room
}

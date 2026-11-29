package com.alucard.game.domain

import com.alucard.game.domain.characters.CharacterRoster
import com.alucard.game.domain.characters.CharacterType
import com.alucard.game.domain.characters.GameCharacter
import com.alucard.game.domain.characters.UnlockRule
import com.alucard.game.domain.friends.ExistingRelation
import com.alucard.game.domain.friends.FriendError
import com.alucard.game.domain.friends.FriendRules
import com.alucard.game.domain.friends.RequestDecision
import com.alucard.game.domain.rooms.RoomError
import com.alucard.game.domain.rooms.RoomRules
import com.alucard.game.domain.rooms.RoomStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LobbyRulesTest {

    @Test
    fun catalogoDePersonajes() {
        val all = CharacterRoster.all
        assertTrue(all.size >= 8)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals(3, all.count { it.type == CharacterType.VAMPIRE })
        assertEquals(3, all.count { it.type == CharacterType.HUNTER })
        assertEquals(2, all.count { it.type == CharacterType.HUMAN })
        assertTrue(all.all { it.isUnlockedFor(0) })
        assertNull(CharacterRoster.find("no_existe"))
        val locked = GameCharacter("futuro", CharacterType.HUMAN, UnlockRule.WinGames(5))
        assertFalse(locked.isUnlockedFor(4))
        assertTrue(locked.isUnlockedFor(5))
    }

    @Test
    fun reglasDeAmistad() {
        assertEquals(RequestDecision.Reject(FriendError.NOT_FOUND), FriendRules.decide(1, null, ExistingRelation.NONE))
        assertEquals(RequestDecision.Reject(FriendError.SELF), FriendRules.decide(1, 1, ExistingRelation.NONE))
        assertEquals(RequestDecision.Reject(FriendError.ALREADY_FRIENDS), FriendRules.decide(1, 2, ExistingRelation.FRIENDS))
        assertEquals(RequestDecision.Reject(FriendError.ALREADY_SENT), FriendRules.decide(1, 2, ExistingRelation.I_SENT_PENDING))
        assertEquals(RequestDecision.AcceptTheirs, FriendRules.decide(1, 2, ExistingRelation.THEY_SENT_PENDING))
        assertEquals(RequestDecision.CreateRequest, FriendRules.decide(1, 2, ExistingRelation.NONE))
        assertEquals("ALU-7KQ3MX", FriendRules.normalizePlayerId("  alu-7kq3mx "))
    }

    @Test
    fun reglasDeSalas() {
        assertTrue(Regex("^[A-Z2-9]{6}$").matches(RoomRules.newCode()))
        assertEquals("K7QM3X", RoomRules.normalizeCode(" k7q-m3x "))
        assertEquals(4, RoomRules.clampCapacity(2, minPlayers = 4))
        assertEquals(10, RoomRules.clampCapacity(50, minPlayers = 4))

        assertFalse(RoomRules.canStart(RoomStatus.WAITING, playerCount = 3, minPlayers = 4))
        assertTrue(RoomRules.canStart(RoomStatus.WAITING, playerCount = 4, minPlayers = 4))
        assertFalse(RoomRules.canStart(RoomStatus.CLOSED, playerCount = 6, minPlayers = 4))

        assertEquals(RoomError.FULL, RoomRules.joinError(RoomStatus.WAITING, 6, 6, alreadyInThisRoom = false, inAnotherRoom = false))
        assertEquals(RoomError.CLOSED, RoomRules.joinError(RoomStatus.CLOSED, 1, 6, alreadyInThisRoom = false, inAnotherRoom = false))
        assertEquals(RoomError.ALREADY_STARTED, RoomRules.joinError(RoomStatus.IN_GAME, 1, 6, alreadyInThisRoom = false, inAnotherRoom = false))
        assertEquals(RoomError.ALREADY_IN_ANOTHER_ROOM, RoomRules.joinError(RoomStatus.WAITING, 1, 6, alreadyInThisRoom = false, inAnotherRoom = true))
        // Volver a entrar en tu propia sala llena no es un error.
        assertNull(RoomRules.joinError(RoomStatus.WAITING, 6, 6, alreadyInThisRoom = true, inAnotherRoom = false))
        assertNull(RoomRules.joinError(RoomStatus.WAITING, 3, 6, alreadyInThisRoom = false, inAnotherRoom = false))

        assertEquals(7L, RoomRules.nextHost(listOf(7L, 3L, 9L)))
        assertNull(RoomRules.nextHost(emptyList()))
    }
}

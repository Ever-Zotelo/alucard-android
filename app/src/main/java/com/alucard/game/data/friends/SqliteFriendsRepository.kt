package com.alucard.game.data.friends

import android.content.ContentValues
import com.alucard.game.data.account.SessionAccount
import com.alucard.game.data.local.AlucardDatabase
import com.alucard.game.data.local.AlucardDatabase.Friendships
import com.alucard.game.data.local.AlucardDatabase.Users
import com.alucard.game.data.local.DataChanges
import com.alucard.game.data.local.inTransaction
import com.alucard.game.data.local.longOrNull
import com.alucard.game.data.local.stringOrNull
import com.alucard.game.domain.friends.ExistingRelation
import com.alucard.game.domain.friends.FriendError
import com.alucard.game.domain.friends.FriendRequest
import com.alucard.game.domain.friends.FriendResult
import com.alucard.game.domain.friends.FriendRules
import com.alucard.game.domain.friends.FriendsOverview
import com.alucard.game.domain.friends.FriendsRepository
import com.alucard.game.domain.friends.PlayerSummary
import com.alucard.game.domain.friends.RequestDecision
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Amigos y solicitudes guardados en SQLite. Todas las comprobaciones se hacen aquí,
 * dentro de una transacción: no hay duplicados, ni solicitudes a uno mismo, y solo
 * el destinatario puede aceptar.
 */
class SqliteFriendsRepository(
    private val database: AlucardDatabase,
    private val session: SessionAccount,
    private val changes: DataChanges,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis,
) : FriendsRepository {

    private val mutex = Mutex()
    private val db get() = database.writableDatabase

    override fun observeOverview(): Flow<FriendsOverview> =
        changes.version.map { loadOverview() }.flowOn(ioDispatcher)

    override suspend fun sendRequest(playerId: String): FriendResult = write { me ->
        val targetId = findUserId(FriendRules.normalizePlayerId(playerId))
        val existing = targetId?.let { findPair(me, it) }
        val relation = when {
            existing == null -> ExistingRelation.NONE
            existing.status == Friendships.ACCEPTED -> ExistingRelation.FRIENDS
            existing.requesterId == me -> ExistingRelation.I_SENT_PENDING
            else -> ExistingRelation.THEY_SENT_PENDING
        }
        when (val decision = FriendRules.decide(me, targetId, relation)) {
            is RequestDecision.Reject -> FriendResult.Failure(decision.error)
            RequestDecision.AcceptTheirs -> {
                markAccepted(requireNotNull(existing).id)
                FriendResult.BecameFriends
            }
            RequestDecision.CreateRequest -> {
                val other = requireNotNull(targetId)
                db.insertOrThrow(
                    Friendships.TABLE,
                    null,
                    ContentValues().apply {
                        put(Friendships.REQUESTER_ID, me)
                        put(Friendships.ADDRESSEE_ID, other)
                        put(Friendships.USER_LOW, minOf(me, other))
                        put(Friendships.USER_HIGH, maxOf(me, other))
                        put(Friendships.STATUS, Friendships.PENDING)
                        put(Friendships.CREATED_AT, clock())
                    },
                )
                FriendResult.RequestSent
            }
        }
    }

    override suspend fun accept(requestId: Long): FriendResult = write { me ->
        val updated = db.update(
            Friendships.TABLE,
            ContentValues().apply {
                put(Friendships.STATUS, Friendships.ACCEPTED)
                put(Friendships.RESPONDED_AT, clock())
            },
            "${Friendships.ID} = ? AND ${Friendships.ADDRESSEE_ID} = ? AND ${Friendships.STATUS} = ?",
            arrayOf(requestId.toString(), me.toString(), Friendships.PENDING),
        )
        if (updated == 1) FriendResult.Done else FriendResult.Failure(FriendError.NOT_FOUND)
    }

    override suspend fun decline(requestId: Long): FriendResult = write { me ->
        val deleted = db.delete(
            Friendships.TABLE,
            "${Friendships.ID} = ? AND ${Friendships.STATUS} = ? AND " +
                "(${Friendships.ADDRESSEE_ID} = ? OR ${Friendships.REQUESTER_ID} = ?)",
            arrayOf(requestId.toString(), Friendships.PENDING, me.toString(), me.toString()),
        )
        if (deleted == 1) FriendResult.Done else FriendResult.Failure(FriendError.NOT_FOUND)
    }

    override suspend fun remove(playerId: String): FriendResult = write { me ->
        val other = findUserId(FriendRules.normalizePlayerId(playerId))
            ?: return@write FriendResult.Failure(FriendError.NOT_FOUND)
        val deleted = db.delete(
            Friendships.TABLE,
            "${Friendships.USER_LOW} = ? AND ${Friendships.USER_HIGH} = ? AND ${Friendships.STATUS} = ?",
            arrayOf(minOf(me, other).toString(), maxOf(me, other).toString(), Friendships.ACCEPTED),
        )
        if (deleted == 1) FriendResult.Done else FriendResult.Failure(FriendError.NOT_FOUND)
    }

    /** Ejecuta una escritura en transacción con el usuario actual y avisa del cambio. */
    private suspend fun write(block: (me: Long) -> FriendResult): FriendResult = withContext(ioDispatcher) {
        mutex.withLock {
            val me = session.currentAccountId() ?: return@withLock FriendResult.Failure(FriendError.NOT_SIGNED_IN)
            val result = db.inTransaction { block(me) }
            if (result !is FriendResult.Failure) changes.notifyChanged()
            result
        }
    }

    private suspend fun loadOverview(): FriendsOverview {
        val me = session.currentAccountId() ?: return FriendsOverview()
        val friends = mutableListOf<PlayerSummary>()
        val incoming = mutableListOf<FriendRequest>()
        val outgoing = mutableListOf<FriendRequest>()
        db.rawQuery(
            """
            SELECT f.${Friendships.ID}, f.${Friendships.STATUS}, f.${Friendships.REQUESTER_ID}, f.${Friendships.CREATED_AT},
                   u.${Users.PLAYER_ID}, u.${Users.DISPLAY_NAME}, u.${Users.CHARACTER_ID}, u.${Users.LAST_SEEN_AT}
            FROM ${Friendships.TABLE} f
            JOIN ${Users.TABLE} u ON u.${Users.ID} = CASE
                WHEN f.${Friendships.REQUESTER_ID} = ? THEN f.${Friendships.ADDRESSEE_ID}
                ELSE f.${Friendships.REQUESTER_ID} END
            WHERE f.${Friendships.REQUESTER_ID} = ? OR f.${Friendships.ADDRESSEE_ID} = ?
            ORDER BY u.${Users.DISPLAY_NAME} COLLATE NOCASE
            """.trimIndent(),
            arrayOf(me.toString(), me.toString(), me.toString()),
        ).use { c ->
            while (c.moveToNext()) {
                val player = PlayerSummary(
                    playerId = c.getString(4),
                    displayName = c.getString(5),
                    characterId = c.stringOrNull(6),
                    lastSeenAtMillis = c.longOrNull(7),
                )
                val request = FriendRequest(id = c.getLong(0), player = player, createdAtMillis = c.getLong(3))
                when {
                    c.getString(1) == Friendships.ACCEPTED -> friends += player
                    c.getLong(2) == me -> outgoing += request
                    else -> incoming += request
                }
            }
        }
        return FriendsOverview(friends, incoming, outgoing)
    }

    private fun findUserId(playerId: String): Long? =
        db.query(Users.TABLE, arrayOf(Users.ID), "${Users.PLAYER_ID} = ?", arrayOf(playerId), null, null, null, "1")
            .use { if (it.moveToFirst()) it.getLong(0) else null }

    private class Pair(val id: Long, val requesterId: Long, val status: String)

    private fun findPair(a: Long, b: Long): Pair? =
        db.query(
            Friendships.TABLE,
            arrayOf(Friendships.ID, Friendships.REQUESTER_ID, Friendships.STATUS),
            "${Friendships.USER_LOW} = ? AND ${Friendships.USER_HIGH} = ?",
            arrayOf(minOf(a, b).toString(), maxOf(a, b).toString()),
            null,
            null,
            null,
        ).use { if (it.moveToFirst()) Pair(it.getLong(0), it.getLong(1), it.getString(2)) else null }

    private fun markAccepted(id: Long) {
        db.update(
            Friendships.TABLE,
            ContentValues().apply {
                put(Friendships.STATUS, Friendships.ACCEPTED)
                put(Friendships.RESPONDED_AT, clock())
            },
            "${Friendships.ID} = ?",
            arrayOf(id.toString()),
        )
    }
}

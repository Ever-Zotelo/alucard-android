package com.alucard.game.data.rooms

import android.content.ContentValues
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import com.alucard.game.data.account.SessionAccount
import com.alucard.game.data.local.AlucardDatabase
import com.alucard.game.data.local.AlucardDatabase.Friendships
import com.alucard.game.data.local.AlucardDatabase.RoomInvites
import com.alucard.game.data.local.AlucardDatabase.RoomPlayers
import com.alucard.game.data.local.AlucardDatabase.Rooms
import com.alucard.game.data.local.AlucardDatabase.Users
import com.alucard.game.data.local.DataChanges
import com.alucard.game.data.local.inTransaction
import com.alucard.game.data.local.stringOrNull
import com.alucard.game.domain.friends.FriendRules
import com.alucard.game.domain.rooms.Room
import com.alucard.game.domain.rooms.RoomError
import com.alucard.game.domain.rooms.RoomInvite
import com.alucard.game.domain.rooms.RoomListing
import com.alucard.game.domain.rooms.RoomPlayer
import com.alucard.game.domain.rooms.RoomRepository
import com.alucard.game.domain.rooms.RoomResult
import com.alucard.game.domain.rooms.RoomRules
import com.alucard.game.domain.rooms.RoomStatus
import com.alucard.game.domain.rooms.RoomVisibility
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Salas guardadas en SQLite.
 *
 * Cada operación es una transacción con todas sus comprobaciones, así que no puede
 * haber dos anfitriones, salas por encima de su capacidad ni un jugador en dos salas
 * (además, la tabla room_players lo impide con UNIQUE(user_id)).
 *
 * Limitación actual: la base de datos es del dispositivo, así que solo pueden entrar
 * cuentas de este mismo móvil. El multijugador entre dispositivos llega en la Fase 6;
 * entonces se sustituirá esta clase sin cambiar las pantallas (usan RoomRepository).
 */
class SqliteRoomRepository(
    private val database: AlucardDatabase,
    private val session: SessionAccount,
    private val changes: DataChanges,
    private val minPlayers: Int,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = System::currentTimeMillis,
) : RoomRepository {

    private val mutex = Mutex()
    private val db: SQLiteDatabase get() = database.writableDatabase

    override suspend fun currentRoomId(): Long? = withContext(ioDispatcher) {
        session.currentAccountId()?.let(::roomOf)
    }

    override fun observeRoom(roomId: Long): Flow<Room?> =
        changes.version
            .map { session.currentAccountId()?.let { me -> loadRoom(roomId, me) } }
            .distinctUntilChanged()
            .flowOn(ioDispatcher)

    override suspend fun findOpenRooms(): List<RoomListing> = withContext(ioDispatcher) {
        db.rawQuery(
            """
            SELECT r.${Rooms.ID}, r.${Rooms.CODE}, h.${Users.DISPLAY_NAME}, COUNT(p.${RoomPlayers.USER_ID}), r.${Rooms.MAX_PLAYERS}
            FROM ${Rooms.TABLE} r
            JOIN ${Users.TABLE} h ON h.${Users.ID} = r.${Rooms.HOST_ID}
            LEFT JOIN ${RoomPlayers.TABLE} p ON p.${RoomPlayers.ROOM_ID} = r.${Rooms.ID}
            WHERE r.${Rooms.STATUS} = ? AND r.${Rooms.VISIBILITY} = ?
            GROUP BY r.${Rooms.ID}
            HAVING COUNT(p.${RoomPlayers.USER_ID}) < r.${Rooms.MAX_PLAYERS}
            ORDER BY r.${Rooms.CREATED_AT} DESC
            LIMIT 50
            """.trimIndent(),
            arrayOf(RoomStatus.WAITING.name, RoomVisibility.PUBLIC.name),
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(RoomListing(c.getLong(0), c.getString(1), c.getString(2), c.getInt(3), c.getInt(4)))
                }
            }
        }
    }

    override fun observeInvites(): Flow<List<RoomInvite>> =
        changes.version
            .map { session.currentAccountId()?.let(::loadInvites).orEmpty() }
            .distinctUntilChanged()
            .flowOn(ioDispatcher)

    override suspend fun createRoom(maxPlayers: Int, visibility: RoomVisibility): RoomResult<Long> = write { me ->
        if (roomOf(me) != null) return@write RoomResult.Failure(RoomError.ALREADY_IN_ANOTHER_ROOM)
        val now = clock()
        repeat(MAX_CODE_TRIES) {
            try {
                val roomId = db.insertOrThrow(
                    Rooms.TABLE,
                    null,
                    ContentValues().apply {
                        put(Rooms.CODE, RoomRules.newCode())
                        put(Rooms.HOST_ID, me)
                        put(Rooms.STATUS, RoomStatus.WAITING.name)
                        put(Rooms.VISIBILITY, visibility.name)
                        put(Rooms.MIN_PLAYERS, minPlayers)
                        put(Rooms.MAX_PLAYERS, RoomRules.clampCapacity(maxPlayers, minPlayers))
                        put(Rooms.CREATED_AT, now)
                    },
                )
                addPlayer(roomId, me, now)
                return@write RoomResult.Success(roomId)
            } catch (e: SQLiteConstraintException) {
                // Código repetido por coincidencia: se prueba otro.
            }
        }
        RoomResult.Failure(RoomError.NOT_FOUND)
    }

    override suspend fun joinById(roomId: Long): RoomResult<Long> = write { me -> join(roomId, me) }

    override suspend fun joinByCode(code: String): RoomResult<Long> = write { me ->
        val roomId = db.query(
            Rooms.TABLE, arrayOf(Rooms.ID), "${Rooms.CODE} = ?", arrayOf(RoomRules.normalizeCode(code)),
            null, null, null, "1",
        ).use { if (it.moveToFirst()) it.getLong(0) else null }
            ?: return@write RoomResult.Failure(RoomError.NOT_FOUND)
        join(roomId, me)
    }

    override suspend fun leave(roomId: Long) {
        write { me ->
            val removed = db.delete(
                RoomPlayers.TABLE,
                "${RoomPlayers.ROOM_ID} = ? AND ${RoomPlayers.USER_ID} = ?",
                arrayOf(roomId.toString(), me.toString()),
            )
            if (removed == 0) return@write RoomResult.Success(Unit)
            val room = roomRow(roomId) ?: return@write RoomResult.Success(Unit)
            if (room.hostId == me) {
                val nextHost = RoomRules.nextHost(playerIdsByArrival(roomId))
                val values = ContentValues()
                if (nextHost == null) {
                    values.put(Rooms.STATUS, RoomStatus.CLOSED.name)
                    db.delete(RoomInvites.TABLE, "${RoomInvites.ROOM_ID} = ?", arrayOf(roomId.toString()))
                } else {
                    values.put(Rooms.HOST_ID, nextHost)
                }
                db.update(Rooms.TABLE, values, "${Rooms.ID} = ?", arrayOf(roomId.toString()))
            }
            RoomResult.Success(Unit)
        }
    }

    override suspend fun invite(roomId: Long, friendPlayerId: String): RoomResult<Unit> = write { me ->
        val room = roomRow(roomId) ?: return@write RoomResult.Failure(RoomError.NOT_FOUND)
        if (room.status != RoomStatus.WAITING) return@write RoomResult.Failure(RoomError.CLOSED)
        if (roomOf(me) != roomId) return@write RoomResult.Failure(RoomError.NOT_FOUND)
        val friendId = db.query(
            Users.TABLE, arrayOf(Users.ID), "${Users.PLAYER_ID} = ?",
            arrayOf(FriendRules.normalizePlayerId(friendPlayerId)), null, null, null, "1",
        ).use { if (it.moveToFirst()) it.getLong(0) else null }
            ?: return@write RoomResult.Failure(RoomError.NOT_A_FRIEND)
        if (!areFriends(me, friendId)) return@write RoomResult.Failure(RoomError.NOT_A_FRIEND)
        if (roomOf(friendId) == roomId) return@write RoomResult.Failure(RoomError.ALREADY_IN_ROOM)
        try {
            db.insertOrThrow(
                RoomInvites.TABLE,
                null,
                ContentValues().apply {
                    put(RoomInvites.ROOM_ID, roomId)
                    put(RoomInvites.FROM_ID, me)
                    put(RoomInvites.TO_ID, friendId)
                    put(RoomInvites.CREATED_AT, clock())
                },
            )
        } catch (e: SQLiteConstraintException) {
            return@write RoomResult.Failure(RoomError.ALREADY_INVITED)
        }
        RoomResult.Success(Unit)
    }

    override suspend fun declineInvite(inviteId: Long) {
        write { me ->
            db.delete(
                RoomInvites.TABLE,
                "${RoomInvites.ID} = ? AND ${RoomInvites.TO_ID} = ?",
                arrayOf(inviteId.toString(), me.toString()),
            )
            RoomResult.Success(Unit)
        }
    }

    override suspend fun checkCanStart(roomId: Long): RoomResult<Unit> = withContext(ioDispatcher) {
        mutex.withLock {
            val me = session.currentAccountId() ?: return@withLock RoomResult.Failure(RoomError.NOT_SIGNED_IN)
            val room = roomRow(roomId) ?: return@withLock RoomResult.Failure(RoomError.NOT_FOUND)
            when {
                room.hostId != me -> RoomResult.Failure(RoomError.NOT_HOST)
                !RoomRules.canStart(room.status, playerIdsByArrival(roomId).size, room.minPlayers) ->
                    RoomResult.Failure(RoomError.NOT_ENOUGH_PLAYERS)
                else -> RoomResult.Success(Unit)
            }
        }
    }

    // ---------- Internos (siempre dentro de una transacción o en el hilo de E/S) ----------

    private fun join(roomId: Long, me: Long): RoomResult<Long> {
        val room = roomRow(roomId) ?: return RoomResult.Failure(RoomError.NOT_FOUND)
        val currentRoom = roomOf(me)
        val error = RoomRules.joinError(
            status = room.status,
            playerCount = playerIdsByArrival(roomId).size,
            maxPlayers = room.maxPlayers,
            alreadyInThisRoom = currentRoom == roomId,
            inAnotherRoom = currentRoom != null && currentRoom != roomId,
        )
        if (error != null) return RoomResult.Failure(error)
        if (currentRoom != roomId) addPlayer(roomId, me, clock())
        db.delete(
            RoomInvites.TABLE,
            "${RoomInvites.ROOM_ID} = ? AND ${RoomInvites.TO_ID} = ?",
            arrayOf(roomId.toString(), me.toString()),
        )
        return RoomResult.Success(roomId)
    }

    private fun addPlayer(roomId: Long, userId: Long, at: Long) {
        db.insertOrThrow(
            RoomPlayers.TABLE,
            null,
            ContentValues().apply {
                put(RoomPlayers.ROOM_ID, roomId)
                put(RoomPlayers.USER_ID, userId)
                put(RoomPlayers.JOINED_AT, at)
            },
        )
    }

    private class RoomRow(
        val id: Long,
        val code: String,
        val hostId: Long,
        val status: RoomStatus,
        val visibility: RoomVisibility,
        val minPlayers: Int,
        val maxPlayers: Int,
        val createdAt: Long,
    )

    private fun roomRow(roomId: Long): RoomRow? = db.query(
        Rooms.TABLE,
        arrayOf(
            Rooms.ID, Rooms.CODE, Rooms.HOST_ID, Rooms.STATUS, Rooms.VISIBILITY,
            Rooms.MIN_PLAYERS, Rooms.MAX_PLAYERS, Rooms.CREATED_AT,
        ),
        "${Rooms.ID} = ?",
        arrayOf(roomId.toString()),
        null,
        null,
        null,
    ).use { c ->
        if (!c.moveToFirst()) return@use null
        RoomRow(
            id = c.getLong(0),
            code = c.getString(1),
            hostId = c.getLong(2),
            status = RoomStatus.valueOf(c.getString(3)),
            visibility = RoomVisibility.valueOf(c.getString(4)),
            minPlayers = c.getInt(5),
            maxPlayers = c.getInt(6),
            createdAt = c.getLong(7),
        )
    }

    private fun roomOf(userId: Long): Long? = db.query(
        RoomPlayers.TABLE, arrayOf(RoomPlayers.ROOM_ID), "${RoomPlayers.USER_ID} = ?",
        arrayOf(userId.toString()), null, null, null, "1",
    ).use { if (it.moveToFirst()) it.getLong(0) else null }

    private fun playerIdsByArrival(roomId: Long): List<Long> = db.query(
        RoomPlayers.TABLE, arrayOf(RoomPlayers.USER_ID), "${RoomPlayers.ROOM_ID} = ?",
        arrayOf(roomId.toString()), null, null, "${RoomPlayers.JOINED_AT} ASC, rowid ASC",
    ).use { c -> buildList { while (c.moveToNext()) add(c.getLong(0)) } }

    private fun areFriends(a: Long, b: Long): Boolean = db.query(
        Friendships.TABLE, arrayOf(Friendships.ID),
        "${Friendships.USER_LOW} = ? AND ${Friendships.USER_HIGH} = ? AND ${Friendships.STATUS} = ?",
        arrayOf(minOf(a, b).toString(), maxOf(a, b).toString(), Friendships.ACCEPTED),
        null, null, null, "1",
    ).use { it.moveToFirst() }

    private fun loadRoom(roomId: Long, me: Long): Room? {
        val row = roomRow(roomId) ?: return null
        val players = db.rawQuery(
            """
            SELECT u.${Users.ID}, u.${Users.PLAYER_ID}, u.${Users.DISPLAY_NAME}, u.${Users.CHARACTER_ID}
            FROM ${RoomPlayers.TABLE} p JOIN ${Users.TABLE} u ON u.${Users.ID} = p.${RoomPlayers.USER_ID}
            WHERE p.${RoomPlayers.ROOM_ID} = ?
            ORDER BY p.${RoomPlayers.JOINED_AT} ASC, p.rowid ASC
            """.trimIndent(),
            arrayOf(roomId.toString()),
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    add(
                        RoomPlayer(
                            playerId = c.getString(1),
                            displayName = c.getString(2),
                            characterId = c.stringOrNull(3),
                            isHost = id == row.hostId,
                            isYou = id == me,
                        ),
                    )
                }
            }
        }
        return Room(
            id = row.id,
            code = row.code,
            status = row.status,
            visibility = row.visibility,
            minPlayers = row.minPlayers,
            maxPlayers = row.maxPlayers,
            players = players,
            createdAtMillis = row.createdAt,
        )
    }

    private fun loadInvites(me: Long): List<RoomInvite> = db.rawQuery(
        """
        SELECT i.${RoomInvites.ID}, r.${Rooms.ID}, r.${Rooms.CODE}, f.${Users.DISPLAY_NAME},
               (SELECT COUNT(*) FROM ${RoomPlayers.TABLE} p WHERE p.${RoomPlayers.ROOM_ID} = r.${Rooms.ID}),
               r.${Rooms.MAX_PLAYERS}
        FROM ${RoomInvites.TABLE} i
        JOIN ${Rooms.TABLE} r ON r.${Rooms.ID} = i.${RoomInvites.ROOM_ID}
        JOIN ${Users.TABLE} f ON f.${Users.ID} = i.${RoomInvites.FROM_ID}
        WHERE i.${RoomInvites.TO_ID} = ? AND r.${Rooms.STATUS} = ?
        ORDER BY i.${RoomInvites.CREATED_AT} DESC
        """.trimIndent(),
        arrayOf(me.toString(), RoomStatus.WAITING.name),
    ).use { c ->
        buildList {
            while (c.moveToNext()) {
                add(RoomInvite(c.getLong(0), c.getLong(1), c.getString(2), c.getString(3), c.getInt(4), c.getInt(5)))
            }
        }
    }

    /** Escritura en transacción con el usuario actual; avisa a las pantallas si ha ido bien. */
    private suspend fun <T> write(block: (me: Long) -> RoomResult<T>): RoomResult<T> = withContext(ioDispatcher) {
        mutex.withLock {
            val me = session.currentAccountId() ?: return@withLock RoomResult.Failure(RoomError.NOT_SIGNED_IN)
            val result = db.inTransaction { block(me) }
            if (result is RoomResult.Success) changes.notifyChanged()
            result
        }
    }

    private companion object {
        const val MAX_CODE_TRIES = 10
    }
}

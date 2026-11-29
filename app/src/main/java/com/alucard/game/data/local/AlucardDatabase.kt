package com.alucard.game.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Base de datos SQLite local de ALUCARD (archivo alucard.db en el almacenamiento
 * privado de la app; otras apps no pueden leerlo).
 *
 * Versiones:
 *  1. Cuentas y sesión (Fase 2).
 *  2. Última conexión, amistades, salas, jugadores de sala e invitaciones (Fase 4).
 *
 * Para cambiar el esquema: sube DATABASE_VERSION y añade un paso migrateToN
 * que no borre datos de los jugadores.
 */
class AlucardDatabase(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        createVersion1(db)
        migrateTo2(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) migrateTo2(db)
    }

    private fun createVersion1(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE ${Users.TABLE} (
                ${Users.ID} INTEGER PRIMARY KEY AUTOINCREMENT,
                ${Users.PLAYER_ID} TEXT NOT NULL UNIQUE,
                ${Users.EMAIL} TEXT NOT NULL UNIQUE,
                ${Users.DISPLAY_NAME} TEXT NOT NULL,
                ${Users.PASSWORD_HASH} BLOB NOT NULL,
                ${Users.PASSWORD_SALT} BLOB NOT NULL,
                ${Users.PASSWORD_ITERATIONS} INTEGER NOT NULL,
                ${Users.RECOVERY_HASH} BLOB NOT NULL,
                ${Users.RECOVERY_SALT} BLOB NOT NULL,
                ${Users.RECOVERY_ITERATIONS} INTEGER NOT NULL,
                ${Users.CHARACTER_ID} TEXT,
                ${Users.GAMES_PLAYED} INTEGER NOT NULL DEFAULT 0 CHECK (${Users.GAMES_PLAYED} >= 0),
                ${Users.GAMES_WON} INTEGER NOT NULL DEFAULT 0
                    CHECK (${Users.GAMES_WON} >= 0 AND ${Users.GAMES_WON} <= ${Users.GAMES_PLAYED}),
                ${Users.TERMS_VERSION} INTEGER,
                ${Users.TERMS_ACCEPTED_AT} INTEGER,
                ${Users.FAILED_ATTEMPTS} INTEGER NOT NULL DEFAULT 0,
                ${Users.LOCKED_UNTIL} INTEGER NOT NULL DEFAULT 0,
                ${Users.CREATED_AT} INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        // Una sola fila (id = 1) con la cuenta que tiene la sesión iniciada.
        db.execSQL(
            """
            CREATE TABLE ${Session.TABLE} (
                ${Session.ID} INTEGER PRIMARY KEY CHECK (${Session.ID} = 1),
                ${Session.USER_ID} INTEGER REFERENCES ${Users.TABLE}(${Users.ID}) ON DELETE CASCADE,
                ${Session.SIGNED_IN_AT} INTEGER
            )
            """.trimIndent(),
        )
    }

    private fun migrateTo2(db: SQLiteDatabase) {
        db.execSQL("ALTER TABLE ${Users.TABLE} ADD COLUMN ${Users.LAST_SEEN_AT} INTEGER")

        // Una fila por pareja de jugadores (user_low < user_high), sea solicitud o amistad.
        db.execSQL(
            """
            CREATE TABLE ${Friendships.TABLE} (
                ${Friendships.ID} INTEGER PRIMARY KEY AUTOINCREMENT,
                ${Friendships.REQUESTER_ID} INTEGER NOT NULL REFERENCES ${Users.TABLE}(${Users.ID}) ON DELETE CASCADE,
                ${Friendships.ADDRESSEE_ID} INTEGER NOT NULL REFERENCES ${Users.TABLE}(${Users.ID}) ON DELETE CASCADE,
                ${Friendships.USER_LOW} INTEGER NOT NULL,
                ${Friendships.USER_HIGH} INTEGER NOT NULL,
                ${Friendships.STATUS} TEXT NOT NULL CHECK (${Friendships.STATUS} IN ('PENDING', 'ACCEPTED')),
                ${Friendships.CREATED_AT} INTEGER NOT NULL,
                ${Friendships.RESPONDED_AT} INTEGER,
                UNIQUE (${Friendships.USER_LOW}, ${Friendships.USER_HIGH}),
                CHECK (${Friendships.REQUESTER_ID} <> ${Friendships.ADDRESSEE_ID}),
                CHECK (${Friendships.USER_LOW} < ${Friendships.USER_HIGH})
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE ${Rooms.TABLE} (
                ${Rooms.ID} INTEGER PRIMARY KEY AUTOINCREMENT,
                ${Rooms.CODE} TEXT NOT NULL UNIQUE,
                ${Rooms.HOST_ID} INTEGER NOT NULL REFERENCES ${Users.TABLE}(${Users.ID}),
                ${Rooms.STATUS} TEXT NOT NULL CHECK (${Rooms.STATUS} IN ('WAITING', 'IN_GAME', 'CLOSED')),
                ${Rooms.VISIBILITY} TEXT NOT NULL CHECK (${Rooms.VISIBILITY} IN ('PUBLIC', 'PRIVATE')),
                ${Rooms.MIN_PLAYERS} INTEGER NOT NULL CHECK (${Rooms.MIN_PLAYERS} >= 2),
                ${Rooms.MAX_PLAYERS} INTEGER NOT NULL CHECK (${Rooms.MAX_PLAYERS} >= ${Rooms.MIN_PLAYERS}),
                ${Rooms.CREATED_AT} INTEGER NOT NULL
            )
            """.trimIndent(),
        )
        // UNIQUE(user_id): un jugador solo puede estar en una sala a la vez.
        db.execSQL(
            """
            CREATE TABLE ${RoomPlayers.TABLE} (
                ${RoomPlayers.ROOM_ID} INTEGER NOT NULL REFERENCES ${Rooms.TABLE}(${Rooms.ID}) ON DELETE CASCADE,
                ${RoomPlayers.USER_ID} INTEGER NOT NULL UNIQUE REFERENCES ${Users.TABLE}(${Users.ID}) ON DELETE CASCADE,
                ${RoomPlayers.JOINED_AT} INTEGER NOT NULL,
                PRIMARY KEY (${RoomPlayers.ROOM_ID}, ${RoomPlayers.USER_ID})
            )
            """.trimIndent(),
        )
        db.execSQL(
            """
            CREATE TABLE ${RoomInvites.TABLE} (
                ${RoomInvites.ID} INTEGER PRIMARY KEY AUTOINCREMENT,
                ${RoomInvites.ROOM_ID} INTEGER NOT NULL REFERENCES ${Rooms.TABLE}(${Rooms.ID}) ON DELETE CASCADE,
                ${RoomInvites.FROM_ID} INTEGER NOT NULL REFERENCES ${Users.TABLE}(${Users.ID}) ON DELETE CASCADE,
                ${RoomInvites.TO_ID} INTEGER NOT NULL REFERENCES ${Users.TABLE}(${Users.ID}) ON DELETE CASCADE,
                ${RoomInvites.CREATED_AT} INTEGER NOT NULL,
                UNIQUE (${RoomInvites.ROOM_ID}, ${RoomInvites.TO_ID})
            )
            """.trimIndent(),
        )
        db.execSQL("CREATE INDEX idx_rooms_status ON ${Rooms.TABLE}(${Rooms.STATUS})")
        db.execSQL("CREATE INDEX idx_invites_to ON ${RoomInvites.TABLE}(${RoomInvites.TO_ID})")
    }

    object Users {
        const val TABLE = "users"
        const val ID = "id"
        const val PLAYER_ID = "player_id"
        const val EMAIL = "email"
        const val DISPLAY_NAME = "display_name"
        const val PASSWORD_HASH = "password_hash"
        const val PASSWORD_SALT = "password_salt"
        const val PASSWORD_ITERATIONS = "password_iterations"
        const val RECOVERY_HASH = "recovery_hash"
        const val RECOVERY_SALT = "recovery_salt"
        const val RECOVERY_ITERATIONS = "recovery_iterations"
        const val CHARACTER_ID = "character_id"
        const val GAMES_PLAYED = "games_played"
        const val GAMES_WON = "games_won"
        const val TERMS_VERSION = "terms_version"
        const val TERMS_ACCEPTED_AT = "terms_accepted_at"
        const val FAILED_ATTEMPTS = "failed_attempts"
        const val LOCKED_UNTIL = "locked_until"
        const val CREATED_AT = "created_at"
        const val LAST_SEEN_AT = "last_seen_at"
    }

    object Session {
        const val TABLE = "session"
        const val ID = "id"
        const val USER_ID = "user_id"
        const val SIGNED_IN_AT = "signed_in_at"
        const val SINGLE_ROW_ID = 1L
    }

    object Friendships {
        const val TABLE = "friendships"
        const val ID = "id"
        const val REQUESTER_ID = "requester_id"
        const val ADDRESSEE_ID = "addressee_id"
        const val USER_LOW = "user_low"
        const val USER_HIGH = "user_high"
        const val STATUS = "status"
        const val CREATED_AT = "created_at"
        const val RESPONDED_AT = "responded_at"
        const val PENDING = "PENDING"
        const val ACCEPTED = "ACCEPTED"
    }

    object Rooms {
        const val TABLE = "rooms"
        const val ID = "id"
        const val CODE = "code"
        const val HOST_ID = "host_id"
        const val STATUS = "status"
        const val VISIBILITY = "visibility"
        const val MIN_PLAYERS = "min_players"
        const val MAX_PLAYERS = "max_players"
        const val CREATED_AT = "created_at"
    }

    object RoomPlayers {
        const val TABLE = "room_players"
        const val ROOM_ID = "room_id"
        const val USER_ID = "user_id"
        const val JOINED_AT = "joined_at"
    }

    object RoomInvites {
        const val TABLE = "room_invites"
        const val ID = "id"
        const val ROOM_ID = "room_id"
        const val FROM_ID = "from_id"
        const val TO_ID = "to_id"
        const val CREATED_AT = "created_at"
    }

    companion object {
        const val DATABASE_NAME = "alucard.db"
        const val DATABASE_VERSION = 2
    }
}

package com.alucard.game.data.local

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteDatabase
import com.alucard.game.data.account.AccountStore
import com.alucard.game.data.account.DuplicateAccountException
import com.alucard.game.data.account.HashedSecret
import com.alucard.game.data.account.NewAccount
import com.alucard.game.data.account.StoredAccount
import com.alucard.game.data.local.AlucardDatabase.Session
import com.alucard.game.data.local.AlucardDatabase.Users

/** Implementación de [AccountStore] sobre SQLite. Todas las consultas usan parámetros (?). */
class SqliteAccountStore(
    private val database: AlucardDatabase,
) : AccountStore {

    private val db: SQLiteDatabase get() = database.writableDatabase

    override fun findByEmail(email: String): StoredAccount? =
        querySingle("${Users.EMAIL} = ?", arrayOf(email))

    override fun findById(id: Long): StoredAccount? =
        querySingle("${Users.ID} = ?", arrayOf(id.toString()))

    override fun playerIdExists(playerId: String): Boolean =
        db.query(Users.TABLE, arrayOf(Users.ID), "${Users.PLAYER_ID} = ?", arrayOf(playerId), null, null, null, "1")
            .use { it.moveToFirst() }

    override fun insert(account: NewAccount): Long {
        val values = ContentValues().apply {
            put(Users.PLAYER_ID, account.playerId)
            put(Users.EMAIL, account.email)
            put(Users.DISPLAY_NAME, account.displayName)
            putSecret(this, Users.PASSWORD_HASH, Users.PASSWORD_SALT, Users.PASSWORD_ITERATIONS, account.password)
            putSecret(this, Users.RECOVERY_HASH, Users.RECOVERY_SALT, Users.RECOVERY_ITERATIONS, account.recoveryCode)
            put(Users.CREATED_AT, account.createdAtMillis)
        }
        try {
            return db.insertOrThrow(Users.TABLE, null, values)
        } catch (e: SQLiteConstraintException) {
            // SQLite indica en el mensaje qué columna UNIQUE ha fallado.
            val field = if (e.message.orEmpty().contains(Users.PLAYER_ID)) {
                DuplicateAccountException.Field.PLAYER_ID
            } else {
                DuplicateAccountException.Field.EMAIL
            }
            throw DuplicateAccountException(field)
        }
    }

    override fun updatePassword(id: Long, password: HashedSecret) {
        val values = ContentValues().apply {
            putSecret(this, Users.PASSWORD_HASH, Users.PASSWORD_SALT, Users.PASSWORD_ITERATIONS, password)
        }
        updateUser(id, values)
    }

    override fun updateLoginAttempts(id: Long, failedAttempts: Int, lockedUntilMillis: Long) {
        updateUser(
            id,
            ContentValues().apply {
                put(Users.FAILED_ATTEMPTS, failedAttempts)
                put(Users.LOCKED_UNTIL, lockedUntilMillis)
            },
        )
    }

    override fun updateTermsAccepted(id: Long, version: Int, acceptedAtMillis: Long) {
        updateUser(
            id,
            ContentValues().apply {
                put(Users.TERMS_VERSION, version)
                put(Users.TERMS_ACCEPTED_AT, acceptedAtMillis)
            },
        )
    }

    override fun updateCharacter(id: Long, characterId: String) {
        updateUser(id, ContentValues().apply { put(Users.CHARACTER_ID, characterId) })
    }

    override fun updateLastSeen(id: Long, atMillis: Long) {
        updateUser(id, ContentValues().apply { put(Users.LAST_SEEN_AT, atMillis) })
    }

    override fun getSessionAccountId(): Long? =
        db.query(
            Session.TABLE,
            arrayOf(Session.USER_ID),
            "${Session.ID} = ?",
            arrayOf(Session.SINGLE_ROW_ID.toString()),
            null,
            null,
            null,
        ).use { cursor ->
            if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else null
        }

    override fun setSessionAccountId(id: Long?, atMillis: Long) {
        val values = ContentValues().apply {
            put(Session.ID, Session.SINGLE_ROW_ID)
            if (id == null) {
                putNull(Session.USER_ID)
                putNull(Session.SIGNED_IN_AT)
            } else {
                put(Session.USER_ID, id)
                put(Session.SIGNED_IN_AT, atMillis)
            }
        }
        db.insertWithOnConflict(Session.TABLE, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun updateUser(id: Long, values: ContentValues) {
        db.update(Users.TABLE, values, "${Users.ID} = ?", arrayOf(id.toString()))
    }

    private fun querySingle(selection: String, args: Array<String>): StoredAccount? =
        db.query(Users.TABLE, null, selection, args, null, null, null, "1").use { cursor ->
            if (cursor.moveToFirst()) cursor.toAccount() else null
        }

    private fun putSecret(values: ContentValues, hashCol: String, saltCol: String, iterCol: String, secret: HashedSecret) {
        values.put(hashCol, secret.hash)
        values.put(saltCol, secret.salt)
        values.put(iterCol, secret.iterations)
    }

    private fun Cursor.toAccount(): StoredAccount = StoredAccount(
        id = getLong(getColumnIndexOrThrow(Users.ID)),
        playerId = getString(getColumnIndexOrThrow(Users.PLAYER_ID)),
        email = getString(getColumnIndexOrThrow(Users.EMAIL)),
        displayName = getString(getColumnIndexOrThrow(Users.DISPLAY_NAME)),
        password = HashedSecret(
            hash = getBlob(getColumnIndexOrThrow(Users.PASSWORD_HASH)),
            salt = getBlob(getColumnIndexOrThrow(Users.PASSWORD_SALT)),
            iterations = getInt(getColumnIndexOrThrow(Users.PASSWORD_ITERATIONS)),
        ),
        recoveryCode = HashedSecret(
            hash = getBlob(getColumnIndexOrThrow(Users.RECOVERY_HASH)),
            salt = getBlob(getColumnIndexOrThrow(Users.RECOVERY_SALT)),
            iterations = getInt(getColumnIndexOrThrow(Users.RECOVERY_ITERATIONS)),
        ),
        characterId = getColumnIndexOrThrow(Users.CHARACTER_ID).let { if (isNull(it)) null else getString(it) },
        gamesPlayed = getInt(getColumnIndexOrThrow(Users.GAMES_PLAYED)),
        gamesWon = getInt(getColumnIndexOrThrow(Users.GAMES_WON)),
        termsVersion = getColumnIndexOrThrow(Users.TERMS_VERSION).let { if (isNull(it)) null else getInt(it) },
        createdAtMillis = getLong(getColumnIndexOrThrow(Users.CREATED_AT)),
        failedAttempts = getInt(getColumnIndexOrThrow(Users.FAILED_ATTEMPTS)),
        lockedUntilMillis = getLong(getColumnIndexOrThrow(Users.LOCKED_UNTIL)),
    )
}

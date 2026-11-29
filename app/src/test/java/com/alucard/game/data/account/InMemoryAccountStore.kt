package com.alucard.game.data.account

/** Versión en memoria de AccountStore para las pruebas: mismas reglas de unicidad que SQLite. */
class InMemoryAccountStore : AccountStore {

    val accounts = linkedMapOf<Long, StoredAccount>()
    private var nextId = 1L
    private var sessionId: Long? = null

    /** Player IDs que se devolverán como ya existentes, para probar los reintentos. */
    val takenPlayerIds = mutableSetOf<String>()

    override fun findByEmail(email: String) = accounts.values.firstOrNull { it.email == email }

    override fun findById(id: Long) = accounts[id]

    override fun playerIdExists(playerId: String) =
        playerId in takenPlayerIds || accounts.values.any { it.playerId == playerId }

    override fun insert(account: NewAccount): Long {
        if (accounts.values.any { it.email == account.email }) {
            throw DuplicateAccountException(DuplicateAccountException.Field.EMAIL)
        }
        if (accounts.values.any { it.playerId == account.playerId }) {
            throw DuplicateAccountException(DuplicateAccountException.Field.PLAYER_ID)
        }
        val id = nextId++
        accounts[id] = StoredAccount(
            id = id,
            playerId = account.playerId,
            email = account.email,
            displayName = account.displayName,
            password = account.password,
            recoveryCode = account.recoveryCode,
            characterId = null,
            gamesPlayed = 0,
            gamesWon = 0,
            termsVersion = null,
            createdAtMillis = account.createdAtMillis,
            failedAttempts = 0,
            lockedUntilMillis = 0,
        )
        return id
    }

    override fun updatePassword(id: Long, password: HashedSecret) {
        accounts[id] = accounts.getValue(id).copy(password = password)
    }

    override fun updateLoginAttempts(id: Long, failedAttempts: Int, lockedUntilMillis: Long) {
        accounts[id] = accounts.getValue(id).copy(failedAttempts = failedAttempts, lockedUntilMillis = lockedUntilMillis)
    }

    override fun updateTermsAccepted(id: Long, version: Int, acceptedAtMillis: Long) {
        accounts[id] = accounts.getValue(id).copy(termsVersion = version)
    }

    val lastSeen = mutableMapOf<Long, Long>()

    override fun updateCharacter(id: Long, characterId: String) {
        accounts[id] = accounts.getValue(id).copy(characterId = characterId)
    }

    override fun updateLastSeen(id: Long, atMillis: Long) {
        lastSeen[id] = atMillis
    }

    override fun getSessionAccountId() = sessionId

    override fun setSessionAccountId(id: Long?, atMillis: Long) {
        sessionId = id
    }
}

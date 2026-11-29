package com.alucard.game.data.account

/** Da el id interno de la cuenta con la sesión iniciada a los repositorios de amigos y salas. */
interface SessionAccount {
    suspend fun currentAccountId(): Long?
}

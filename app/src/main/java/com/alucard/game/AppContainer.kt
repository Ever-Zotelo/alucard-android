package com.alucard.game

import android.content.Context
import com.alucard.game.core.audio.AudioController
import com.alucard.game.core.feedback.HapticController
import com.alucard.game.data.account.LocalAccountRepository
import com.alucard.game.data.account.Pbkdf2SecretHasher
import com.alucard.game.data.account.PlayerIdGenerator
import com.alucard.game.data.friends.SqliteFriendsRepository
import com.alucard.game.data.local.AlucardDatabase
import com.alucard.game.data.local.DataChanges
import com.alucard.game.data.local.SqliteAccountStore
import com.alucard.game.data.rooms.SqliteRoomRepository
import com.alucard.game.data.settings.LocalSettingsRepository
import com.alucard.game.domain.auth.AuthRepository
import com.alucard.game.domain.auth.CredentialValidator
import com.alucard.game.domain.friends.FriendsRepository
import com.alucard.game.domain.profile.ProfileRepository
import com.alucard.game.domain.rooms.RoomRepository
import com.alucard.game.domain.settings.SettingsRepository

/**
 * Crea y comparte las dependencias de la app (inyección manual).
 * Es el único sitio que sabe qué implementación se usa de cada contrato.
 */
class AppContainer(private val appContext: Context) {

    val credentialValidator: CredentialValidator by lazy { CredentialValidator() }

    private val database: AlucardDatabase by lazy { AlucardDatabase(appContext) }

    private val dataChanges: DataChanges by lazy { DataChanges() }

    private val accountRepository: LocalAccountRepository by lazy {
        LocalAccountRepository(
            store = SqliteAccountStore(database),
            hasher = Pbkdf2SecretHasher(),
            playerIds = PlayerIdGenerator(),
        )
    }

    val authRepository: AuthRepository get() = accountRepository

    val profileRepository: ProfileRepository get() = accountRepository

    val friendsRepository: FriendsRepository by lazy {
        SqliteFriendsRepository(database, accountRepository, dataChanges)
    }

    val roomRepository: RoomRepository by lazy {
        SqliteRoomRepository(
            database = database,
            session = accountRepository,
            changes = dataChanges,
            // 4 en la app normal; 2 en las compilaciones de depuración (src/debug), para probar con menos cuentas.
            minPlayers = appContext.resources.getInteger(R.integer.room_min_players),
        )
    }

    val settingsRepository: SettingsRepository by lazy { LocalSettingsRepository(appContext) }

    val audio: AudioController by lazy { AudioController(appContext, settingsRepository) }

    val haptics: HapticController by lazy { HapticController(appContext, settingsRepository) }
}

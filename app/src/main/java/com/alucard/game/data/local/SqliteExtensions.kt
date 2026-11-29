package com.alucard.game.data.local

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase

/**
 * Ejecuta [block] en una transacción: o se aplican todos los cambios o ninguno.
 * Así, dos acciones sobre la misma sala o solicitud no pueden quedar a medias.
 */
inline fun <T> SQLiteDatabase.inTransaction(block: SQLiteDatabase.() -> T): T {
    beginTransaction()
    try {
        val result = block()
        setTransactionSuccessful()
        return result
    } finally {
        endTransaction()
    }
}

fun Cursor.stringOrNull(index: Int): String? = if (isNull(index)) null else getString(index)

fun Cursor.longOrNull(index: Int): Long? = if (isNull(index)) null else getLong(index)

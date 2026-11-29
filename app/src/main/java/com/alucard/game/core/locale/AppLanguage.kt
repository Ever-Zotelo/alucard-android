package com.alucard.game.core.locale

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * Idioma de la app, independiente del idioma del móvil.
 *
 * Lo guarda AndroidX AppCompat: en Android 13+ lo gestiona el sistema y en versiones
 * anteriores el servicio AppLocalesMetadataHolderService del manifiesto (autoStoreLocales).
 */
enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    SPANISH("es"),
    ENGLISH("en");

    companion object {
        fun current(): AppLanguage {
            val locales = AppCompatDelegate.getApplicationLocales()
            if (locales.isEmpty) return SYSTEM
            val language = locales[0]?.language
            return entries.firstOrNull { it.tag != null && it.tag == language } ?: SYSTEM
        }

        /** Cambia el idioma; Android vuelve a crear la pantalla con los textos nuevos. */
        fun apply(language: AppLanguage) {
            if (language == current()) return
            val locales = language.tag?.let(LocaleListCompat::forLanguageTags)
                ?: LocaleListCompat.getEmptyLocaleList()
            AppCompatDelegate.setApplicationLocales(locales)
        }
    }
}

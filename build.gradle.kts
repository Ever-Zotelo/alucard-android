// Archivo de nivel superior: declara los plugins que usan los módulos del proyecto.
// Con AGP 9 el soporte de Kotlin va integrado, así que ya no se declara
// el plugin org.jetbrains.kotlin.android.
plugins {
    alias(libs.plugins.android.application) apply false
}

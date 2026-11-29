// Módulo de la app ALUCARD.
// AGP 9 compila Kotlin de forma integrada: no hace falta el plugin kotlin-android
// y jvmTarget toma por defecto el valor de compileOptions.targetCompatibility.
plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.alucard.game"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.alucard.game"
        minSdk = 26
        // 36 cumple el requisito actual de Google Play; subiremos a 37 cuando
        // revisemos los cambios de comportamiento de Android 17.
        targetSdk = 36
        versionCode = 4
        versionName = "0.4.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.fragment)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.navigation.fragment)
    implementation(libs.androidx.navigation.ui)
    implementation(libs.material)

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}

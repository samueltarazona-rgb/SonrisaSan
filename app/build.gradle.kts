plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.sonrisasana.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.sonrisasana.app"
        minSdk = 21
        targetSdk = 35
        versionCode = 4
        versionName = "1.1.2"
    }

    // Firma fija: el APK sale con la misma firma en cualquier computador,
    // así una versión nueva siempre puede reemplazar a la anterior en el teléfono.
    signingConfigs {
        create("sonrisa") {
            storeFile = file("sonrisasana.jks")
            storePassword = "sonrisa2026"
            keyAlias = "sonrisasana"
            keyPassword = "sonrisa2026"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("sonrisa")
        }
        release {
            signingConfig = signingConfigs.getByName("sonrisa")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        isCoreLibraryDesugaringEnabled = true
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    // permite usar java.time (fechas) en Android 5 a 7
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.4")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.activity:activity-compose:1.9.3")

    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.navigation:navigation-compose:2.8.5")
}
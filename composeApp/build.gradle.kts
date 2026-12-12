import java.util.Properties
import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.application")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val localProperties = Properties().apply {
    val localFile = rootProject.file("local.properties")
    if (localFile.exists()) {
        localFile.inputStream().use { load(it) }
    }
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    jvm("desktop")

    sourceSets {
        val desktopMain by getting

        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.foundation)
            implementation(compose.material3)
            implementation(compose.ui)
            implementation(compose.components.resources)
            implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
        }
        androidMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.ui)
            implementation("androidx.activity:activity-compose:1.9.3")
            implementation("androidx.core:core-ktx:1.13.1")
            implementation("com.tom-roush:pdfbox-android:2.0.27.0")
        }

        desktopMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation("org.apache.pdfbox:pdfbox:2.0.31")
            implementation("net.java.dev.jna:jna:5.15.0")
        }
    }
}

android {
    namespace = "it.dnd.scheda"
    compileSdk = 34

    defaultConfig {
        applicationId = "it.dnd.scheda"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = System.getenv("APP_VERSION") ?: "1.0.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    signingConfigs {
        create("release") {
            storeFile = rootProject.file("dnd-sheet.jks")
            storePassword = localProperties.getProperty("STORE_PASSWORD") ?: System.getenv("STORE_PASSWORD")
            keyAlias = "release"
            keyPassword = localProperties.getProperty("KEY_PASSWORD") ?: System.getenv("KEY_PASSWORD")
        }
    }

    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }
}

compose.resources {
    packageOfResClass = "it.dnd.scheda.resources"
}

compose.desktop {
    application {
        mainClass = "it.dnd.scheda.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Exe)
            packageName = "Adventure-5eCharacterSheet"
            packageVersion = System.getenv("APP_VERSION") ?: "1.0.0"
            windows {
                iconFile.set(project.file("icons/icon.ico"))
                shortcut = true
                menu = true
                menuGroup = "Adventure - 5e Character Sheet"
                dirChooser = true
                upgradeUuid = "b8c4e7f2-6d1a-4b9c-8e3f-5a2d1c9e4b7a"
            }
            linux {
                iconFile.set(project.file("icons/icon.png"))
            }
        }
    }
}
import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
}

// Firebase switches on by itself once you add androidApp/google-services.json. Until then the game runs offline.
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
}

/** Your upload key, kept out of git. See README.md. */
val signing = Properties().apply {
    rootProject.file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

fun setting(name: String): String = providers.gradleProperty(name).get()

android {
    namespace = "com.shyakdas.powercut.android"
    // AndroidX Compose 1.13 needs Android API 37.1 to compile.
    compileSdk {
        version = release(libs.versions.android.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
        }
    }

    defaultConfig {
        applicationId = "com.shyakdas.powercut"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "1.0.0"
        manifestPlaceholders["admobAppId"] = setting("powercut.admob.appId")
        // The leading \u0020 keeps Android from reading the id as a number.
        manifestPlaceholders["playGamesId"] = "\\u0020" + setting("powercut.playGames.projectId")
        buildConfigField("String", "REWARD_AD_UNIT", "\"${setting("powercut.admob.rewardUnitId")}\"")
        buildConfigField("boolean", "HAS_PLAY_GAMES", (setting("powercut.playGames.projectId") != "0").toString())
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }

    signingConfigs {
        if (signing.isNotEmpty()) {
            create("release") {
                storeFile = rootProject.file(signing.getProperty("storeFile"))
                storePassword = signing.getProperty("storePassword")
                keyAlias = signing.getProperty("keyAlias")
                keyPassword = signing.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

dependencies {
    implementation(project(":shared"))
    implementation(libs.activity.compose)
    implementation(libs.coroutines.android)
    implementation(libs.coroutines.playServices)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.play.games)
    implementation(libs.ads)
    implementation(libs.ump)
}

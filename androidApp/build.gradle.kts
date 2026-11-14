import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.aboutLibrariesAndroid)
}

// The release signing key stays out of git: secret/keystore.properties names the keystore file and holds
// storePassword, keyAlias and keyPassword. Without it (e.g. on another machine) the release build is unsigned.
val keystorePropertiesFile = rootProject.file("secret/keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) keystorePropertiesFile.inputStream().use { load(it) }
}

// The built files are named mashmate-release.apk, mashmate-debug.apk, mashmate-release.aab.
base {
    archivesName = "mashmate"
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
dependencies {
    implementation(project(":shared"))

    implementation(libs.androidx.activity.compose)
    implementation(libs.koin.android)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)

    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.kotlin.test)
    // Does FastExcel work on Android? The reader needs the StAX API, which Android lacks.
    androidTestImplementation(libs.fastexcel)
    androidTestImplementation(libs.fastexcel.reader)
    androidTestImplementation(libs.stax.api)
}

android {
    namespace = "org.kszm.mashmate"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "org.kszm.mashmate"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            // R8 removes unused code and resources; the keep rules for what is only reached by name are in proguard-rules.pro.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

// Collects the licenses of every library in the app into res/raw/aboutlibraries.json, shown by the licenses screen.
// aboutlibraries/ adds what Gradle cannot see (fonts, icons) and corrects licenses (stax-api is used under CDDL).
aboutLibraries {
    // No network during the build: no GitHub or SPDX lookups.
    offlineMode = true
    collect {
        configPath = file("aboutlibraries")
    }
}

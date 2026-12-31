import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Release signing (storeFile, storePassword, keyAlias, keyPassword) comes from the properties file named by the
// TOUCHLATCH_SIGNING environment variable, or an untracked signing.properties beside this project's settings file.
// Without either, a release build is left unsigned.
val releaseSigning = Properties().apply {
    val file = System.getenv("TOUCHLATCH_SIGNING")?.let(::File) ?: rootProject.file("signing.properties")
    if (file.isFile) file.inputStream().use(::load)
}

android {
    namespace = "net.alanc.touchlatch"
    compileSdk = 36

    defaultConfig {
        applicationId = "net.alanc.touchlatch"
        minSdk = 34
        targetSdk = 36
        versionCode = 3
        versionName = "0.2.1"
    }
    signingConfigs {
        if (releaseSigning.isNotEmpty()) create("release") {
            storeFile = file(releaseSigning.getProperty("storeFile"))
            storePassword = releaseSigning.getProperty("storePassword")
            keyAlias = releaseSigning.getProperty("keyAlias")
            keyPassword = releaseSigning.getProperty("keyPassword")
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
    kotlinOptions { jvmTarget = "17" }
    // The dependency list Google Play reads is an opaque, encrypted block nobody else can check.
    dependenciesInfo { includeInApk = false }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}

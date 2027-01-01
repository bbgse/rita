plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "se.anwi.rita"
    compileSdk = 36
    defaultConfig {
        applicationId = "se.anwi.rita"
        minSdk = 26
        targetSdk = 36
        versionCode = 6
        versionName = "0.6"
    }
    // The key lives outside the repo; see the README. Without it, builds use the local debug key.
    val keystore = providers.gradleProperty("ritaKeystore").orNull
    if (keystore != null) signingConfigs.create("release") {
        storeFile = file(keystore)
        storePassword = providers.gradleProperty("ritaKeystorePassword").get()
        keyAlias = "rita"
        keyPassword = storePassword
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName(if (keystore != null) "release" else "debug")
        }
    }
    buildFeatures { compose = true }
    testOptions.unitTests {
        isIncludeAndroidResources = true
        all { it.setForkEvery(1) } // a fresh process per test class, see ClearButtonTest
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.12.01"))
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.12.0")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16")
}

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.tanu.ai"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.tanu.ai"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    signingConfigs {
        // CI creates a throwaway keystore at build time. No key or password is stored in Git.
        val ciRelease by creating {
            val storePath = System.getenv("TANU_CI_KEYSTORE")
            val storePass = System.getenv("TANU_CI_STORE_PASSWORD")
            val keyAliasValue = System.getenv("TANU_CI_KEY_ALIAS")
            val keyPass = System.getenv("TANU_CI_KEY_PASSWORD")
            if (!storePath.isNullOrBlank() && !storePass.isNullOrBlank() &&
                !keyAliasValue.isNullOrBlank() && !keyPass.isNullOrBlank()
            ) {
                storeFile = file(storePath)
                storeType = "JKS"
                storePassword = storePass
                keyAlias = keyAliasValue
                keyPassword = keyPass
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        getByName("debug") {
            // Standard Android debug signing is used for installable development APKs.
        }
        getByName("release") {
            // Uses the ephemeral CI key only when the workflow supplies it.
            // Local builds without CI variables remain unsigned and can be signed later.
            val ciKeyPresent = !System.getenv("TANU_CI_KEYSTORE").isNullOrBlank()
            if (ciKeyPresent) signingConfig = signingConfigs.getByName("ciRelease")
            isMinifyEnabled = false
        }
    }

    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("androidx.security:security-crypto:1.1.0-alpha06")
    debugImplementation("androidx.compose.ui:ui-tooling")
}

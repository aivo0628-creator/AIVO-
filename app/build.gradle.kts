plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val aivoApiBaseUrl = providers.gradleProperty("AIVO_API_BASE_URL")
    .orElse(providers.environmentVariable("AIVO_API_BASE_URL"))
    .getOrElse("")
val escapedAivoApiBaseUrl = aivoApiBaseUrl
    .replace("\\", "\\\\")
    .replace("\"", "\\\"")

val aivoVersionCode = providers.gradleProperty("AIVO_VERSION_CODE")
    .orElse(providers.environmentVariable("AIVO_VERSION_CODE"))
    .map { it.toInt() }
    .getOrElse(1)
val aivoVersionName = providers.gradleProperty("AIVO_VERSION_NAME")
    .orElse(providers.environmentVariable("AIVO_VERSION_NAME"))
    .getOrElse("0.1.0")

val aivoKeystorePath = providers.environmentVariable("AIVO_KEYSTORE_PATH").orNull
val aivoStorePassword = providers.environmentVariable("STORE_PASSWORD").orNull
val aivoKeyAlias = providers.environmentVariable("KEY_ALIAS").orNull
val aivoKeyPassword = providers.environmentVariable("KEY_PASSWORD").orNull
val aivoReleaseSigningConfigured = listOf(
    aivoKeystorePath,
    aivoStorePassword,
    aivoKeyAlias,
    aivoKeyPassword
).all { !it.isNullOrBlank() }

android {
    namespace = "com.aivo.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.aivo.app"
        minSdk = 26
        targetSdk = 35
        versionCode = aivoVersionCode
        versionName = aivoVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "AIVO_API_BASE_URL", "\"$escapedAivoApiBaseUrl\"")
    }

    signingConfigs {
        if (aivoReleaseSigningConfigured) {
            create("release") {
                storeFile = file(aivoKeystorePath!!)
                storePassword = aivoStorePassword
                keyAlias = aivoKeyAlias
                keyPassword = aivoKeyPassword
            }
        }
    }

    buildTypes {
        getByName("release") {
            signingConfig = if (aivoReleaseSigningConfigured) signingConfigs.getByName("release") else null
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(project(":shared"))
    implementation(platform("androidx.compose:compose-bom:2025.02.00"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.1")
    implementation("com.google.code.gson:gson:2.12.1")
    implementation("androidx.health.connect:connect-client:1.1.0")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("androidx.camera:camera-core:1.4.2")
    implementation("androidx.camera:camera-camera2:1.4.2")
    implementation("androidx.camera:camera-lifecycle:1.4.2")
    implementation("androidx.camera:camera-view:1.4.2")
    // CameraX exposes Guava ListenableFuture in its public API; the 1.0 artifact is an empty compatibility stub.
    implementation("com.google.guava:guava:33.4.0-android")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    debugImplementation("androidx.compose.ui:ui-tooling")

    testImplementation("junit:junit:4.13.2")

    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:core:1.6.1")
}



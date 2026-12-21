plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "com.example.mistri"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.mistri.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 11
        versionName = "4.7"
    }
    val store = providers.gradleProperty("MISTRI_STORE").orNull
    signingConfigs {
        if (store != null) create("mistri") {
            storeFile = file(store)
            storePassword = providers.gradleProperty("MISTRI_STORE_PASSWORD").get()
            keyAlias = providers.gradleProperty("MISTRI_KEY_ALIAS").get()
            keyPassword = providers.gradleProperty("MISTRI_KEY_PASSWORD").get()
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // Your own key when MISTRI_STORE is set in ~/.gradle/gradle.properties, else the debug key.
            signingConfig = signingConfigs.findByName("mistri") ?: signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    packaging { jniLibs.useLegacyPackaging = false }
}
dependencies {
    val bom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(bom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    testImplementation("junit:junit:4.13.2")
}

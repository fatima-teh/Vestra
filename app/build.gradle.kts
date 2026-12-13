plugins {
    alias(libs.plugins.android.application)
    id("com.google.gms.google-services")
}

android {

    namespace = "com.example.vestra"

    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.vestra"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {

    // Android UI Dependencies
    implementation(libs.activity.ktx)
    implementation(libs.appcompat)
    implementation(libs.constraintlayout)
    implementation(libs.material)

    // Vestra Splash Screen
    implementation("androidx.core:core-splashscreen:1.2.0")

    // AndroidX WebKit for WebViewAssetLoader
    implementation("androidx.webkit:webkit:1.12.0")

    // Rounded Cards
    implementation("androidx.cardview:cardview:1.0.0")

    // Firebase Dependencies
    implementation(platform("com.google.firebase:firebase-bom:35.2.0"))

    // Firebase Authentication
    implementation("com.google.firebase:firebase-auth")
    implementation("com.google.android.gms:play-services-auth:21.2.0")
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")

    // Firebase Firestore Database
    implementation("com.google.firebase:firebase-firestore")

    // Google Filament 3D Rendering & gltfio
    implementation("com.google.android.filament:filament-android:1.81.0")
    implementation("com.google.android.filament:gltfio-android:1.81.0")
    implementation("com.google.android.filament:filament-utils-android:1.81.0")

    // Testing Dependencies
    testImplementation(libs.junit)
    androidTestImplementation(libs.espresso.core)
    androidTestImplementation(libs.ext.junit)
}
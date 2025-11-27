import com.android.build.gradle.internal.cxx.configure.gradleLocalProperties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    id("com.google.gms.google-services") version "4.4.4" apply false // Add this line
}

val localProperties = gradleLocalProperties(rootDir)
val razorpayKeyId = localProperties.getProperty("razorpay.key_id") ?: "rzp_test_1234567890"
val mapsApiKey = localProperties.getProperty("maps.api.key") ?: "AIzaSyDummyKeyForTesting123456789"

fun sanitizeForBuildConfig(value: String) = value.replace("\"", "\\\"")

val sanitizedRazorpayKey = sanitizeForBuildConfig(razorpayKeyId)
val sanitizedMapsKey = sanitizeForBuildConfig(mapsApiKey)

android {
    namespace = "com.example.roadrescue"
    compileSdk = 34  // Updated to 34 (latest stable)

    defaultConfig {
        applicationId = "com.example.roadrescue"
        minSdk = 24
        targetSdk = 34  // Updated to 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "RAZORPAY_KEY_ID", "\"$sanitizedRazorpayKey\"")
        buildConfigField("String", "GOOGLE_MAPS_KEY", "\"$sanitizedMapsKey\"")
        resValue("string", "google_maps_key", mapsApiKey)
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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

    kotlinOptions {
        jvmTarget = "11"
    }

    buildFeatures {
        buildConfig = true  // Enable BuildConfig generation
    }
}

dependencies {
    // Android Core
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity)
    implementation(libs.androidx.constraintlayout)

    // Firebase Platform (Bill of Materials)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.database)
    implementation(libs.firebase.storage)
    implementation(libs.firebase.messaging)

    // Google Play Services
    implementation(libs.play.services.auth)
    implementation(libs.play.services.maps)
    implementation(libs.play.services.location)

    // Third-party Libraries
    implementation(libs.circleimageview)
    implementation(libs.glide)
    implementation(libs.razorpay)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.7.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.6.2")
    implementation("androidx.lifecycle:lifecycle-livedata-ktx:2.6.2")
    implementation("androidx.lifecycle:lifecycle-service:2.6.2")
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.11.0")
    implementation("com.google.maps.android:maps-ktx:3.4.0")
    implementation("com.google.maps.android:maps-utils-ktx:3.4.0")
    implementation("com.cloudinary:cloudinary-android:2.5.0")


    // Test
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
}
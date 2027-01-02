plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.chaquopy)
    id("com.google.gms.google-services")
    id("com.google.firebase.crashlytics")
}

android {
    namespace = "com.belaku.homey"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.belaku.homey"
        minSdk = 30
        //noinspection OldTargetApi
        targetSdk = 36
        versionCode = 225
        versionName = "225.0"

        renderscriptTargetApi = 18
        renderscriptSupportModeEnabled = true

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            abiFilters += listOf("arm64-v8a", "x86_64")
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            isDebuggable = true
        }
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
    }
}

chaquopy {
    defaultConfig {
        version = "3.13"
     //   buildPython("python3")

        pip {
            install("ntscraper")
        }
    }
}

dependencies {

    // Add dependency for App Check Play Integrity provider
    implementation("com.google.firebase:firebase-appcheck-playintegrity")
    implementation(libs.androidthings)

    // Add dependency for App Check Debug provider (for local testing)
    // Changed to implementation because it is referenced in src/main code (NHApp.kt)
    // which is compiled for both debug and release variants.
    implementation("com.google.firebase:firebase-appcheck-debug")
    implementation(libs.androidx.activity.ktx)

    implementation(libs.androidx.media)
    implementation(libs.androidx.viewpager2)
    implementation(libs.material.v1130) // Use 1.13.0 exclusively
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.crashlytics.ndk)
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.ai)
    implementation(libs.android.maps.utils)
    implementation(libs.android.gif.drawable)
    implementation(libs.picasso)
    implementation(libs.gson.v288)
    implementation(libs.gms.play.services.location)
    implementation(libs.retrofit)
    implementation(libs.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.picasso.v28)
    implementation(libs.gson)
    implementation(libs.glide)
    implementation(libs.androidx.media3.exoplayer)

    annotationProcessor(libs.compiler)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)
    implementation(libs.androidx.activity)
    implementation(libs.volley)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.play.services.maps)
    implementation(libs.androidx.material3.android)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    implementation(libs.play.services.ads)

    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("io.finnhub:kotlin-client:2.0.27")


    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
  //  implementation("com.razorpay:checkout:1.6.41")

    // Google ML Kit Barcode Scanning
    implementation(libs.gms.play.services.code.scanner)

    implementation(libs.core)


    // CameraX
    implementation("androidx.camera:camera-core:1.4.1")
    implementation("androidx.camera:camera-camera2:1.4.1")
    implementation("androidx.camera:camera-lifecycle:1.4.1")
    implementation("androidx.camera:camera-view:1.4.1")
}
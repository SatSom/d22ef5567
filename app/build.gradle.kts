plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.pec.cubes"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.pec.cubes"
        minSdk = 29
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
//            abiFilters.add("armeabi-v7a")
            abiFilters.add("arm64-v8a")
            // abiFilters.addAll(listOf("armeabi", "armeabi-v7a", "arm64-v8a", "x86", "mips", "x86_64"))
        }

        externalNativeBuild {
            cmake {
                cppFlags.add("-frtti -fexceptions")
            }
        }
    }

    buildFeatures {
        viewBinding = true
    }
    dataBinding {
        enable = true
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
}

dependencies {
    implementation(libs.timber)
    implementation(libs.navigation.fragment)
    implementation(libs.androidx.navigation.ui)
    implementation(libs.dialogx)
    implementation(libs.cookiebar2)
    implementation(libs.easypops)
    implementation(libs.gson)
    implementation(libs.android.sweetalert2)
    implementation(libs.batteryview)
    implementation(libs.shimmer)
    implementation(libs.fastble)
    implementation(libs.lottie)
    implementation(libs.guava)
    implementation(libs.mpandroidchart)
    implementation(libs.easypermissions)
    implementation(libs.glide)
    implementation(libs.sdp.android)
    implementation(libs.ssp.android)
    implementation(libs.rangeseekbar)
    implementation(libs.appcompat)
    implementation(libs.material)
    implementation(libs.activity)
    implementation(libs.constraintlayout)
    testImplementation(libs.junit)
    androidTestImplementation(libs.ext.junit)
    androidTestImplementation(libs.espresso.core)

//    testImplementation(libs.lint.tests)


    implementation(project(":seekarclibrary"))
    implementation(project(":SD"))
    implementation(project(":SoundDesigner.Bridge"))
}
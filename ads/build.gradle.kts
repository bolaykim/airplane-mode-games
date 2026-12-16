plugins {
    alias(libs.plugins.android.library)
}

android {
    namespace = "com.airplanemodegames.ads"
    compileSdk = 36

    defaultConfig {
        minSdk = 26
    }

    buildTypes {
        debug {
            buildConfigField("boolean", "IS_TEST_ADS", "true")
            buildConfigField("String", "INTERSTITIAL_AD_UNIT_ID", "\"ca-app-pub-3940256099942544/1033173712\"")
            buildConfigField("String", "REWARDED_AD_UNIT_ID", "\"ca-app-pub-3940256099942544/5224354917\"")
        }
        release {
            buildConfigField("boolean", "IS_TEST_ADS", "false")
            buildConfigField("String", "INTERSTITIAL_AD_UNIT_ID", "\"ca-app-pub-1286851843699262/9429349482\"")
            buildConfigField("String", "REWARDED_AD_UNIT_ID", "\"ca-app-pub-1286851843699262/9704681657\"")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        aidl = false
        buildConfig = true
        shaders = false
    }
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.kotlinx.coroutines.android)
    api(libs.google.play.services.ads)

    testImplementation(libs.junit)
}

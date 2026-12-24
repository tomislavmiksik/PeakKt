plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "dev.coralforge.peak.seeder"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "dev.coralforge.peak.seeder"
        minSdk = 30
        targetSdk = 36
        versionCode = 1
        versionName = "1"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.health.connect.client)
    implementation(libs.kotlinx.coroutines.android)
}

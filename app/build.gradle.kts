import com.mikepenz.aboutlibraries.plugin.StrictMode
import java.io.FileInputStream
import java.util.Properties
import java.util.regex.Pattern

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.hilt.android)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.parcelize)
    alias(libs.plugins.detekt)
    alias(libs.plugins.dokka)
    alias(libs.plugins.aboutlibraries.android)
}

// The version users see lives in version.properties, the one place the release workflow
// raises it (kit D38). The build number (versionCode) must go up with every upload; CI
// passes it as BUILD_NUMBER, and local builds use 1.
val appVersionName: String =
    providers.fileContents(rootProject.layout.projectDirectory.file("version.properties"))
        .asText.get().lineSequence()
        .map { it.trim() }
        .first { it.startsWith("VERSION_NAME=") }
        .substringAfter("=").trim()
val appVersionCode: Int =
    providers.environmentVariable("BUILD_NUMBER").map(String::toInt).getOrElse(1)

/** A signing value that must be there once PEAK_KEYSTORE_FILE is set. */
fun requiredEnv(name: String): String =
    providers.environmentVariable(name).orNull?.takeIf { it.isNotBlank() }
        ?: error("PEAK_KEYSTORE_FILE is set, but $name is missing")

fun getPropertiesFile(flavor: String): File {
    return file("env/$flavor/application.properties")
}

fun loadProperties(file: File): Properties {
    val properties = Properties()
    if (file.exists()) {
        FileInputStream(file).use { properties.load(it) }
    }
    return properties
}

// Where Peak checks for a newer food list at start (TOM-116, F1): `food.catalog.url` in the
// flavour's application.properties, for example https://peak.coralforge.dev/foods. Empty turns
// the check off; the location isn't decided yet.
fun Properties.foodCatalogUrl(): String = getProperty("food.catalog.url").orEmpty().trim().trimEnd('/')

/** Contact for Open Food Facts' User-Agent (change 0019); empty leaves it out. */
fun Properties.offContact(): String = getProperty("off.contact").orEmpty().trim().replace("\"", "")

android {
    namespace = "dev.tomislavmiksik.peak"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "dev.coralforge.peak"
        minSdk = 30
        targetSdk = 36
        versionCode = appVersionCode
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions += "environment"
    productFlavors {
        create("dev") {
            val devProperties = loadProperties(getPropertiesFile("dev"))

            dimension = "environment"
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
            resValue("string", "app_name", "Peak Dev")

            val apiUrl = devProperties.getProperty("api.base.url")
                ?: "https://dev-api.example.com/"

            buildConfigField("String", "API_BASE_URL", "\"$apiUrl\"")

            val apiKey = devProperties.getProperty("api.key")
                ?: devProperties.getProperty("api.key")
                ?: ""

            buildConfigField("String", "API_KEY", "\"$apiKey\"")

            val debugMode = devProperties.getProperty("debug.mode")
                ?: devProperties.getProperty("debug.mode")
                ?: false

            buildConfigField("Boolean", "DEBUG_MODE", "$debugMode")

            val networkTimeout = devProperties.getProperty("network.timeout")
                ?: devProperties.getProperty("network.timeout")
                ?: 30

            buildConfigField("Integer", "NETWORK_TIMEOUT", "$networkTimeout")

            buildConfigField("String", "FOOD_CATALOG_URL", "\"${devProperties.foodCatalogUrl()}\"")
            buildConfigField("String", "OFF_CONTACT", "\"${devProperties.offContact()}\"")
        }
        create("staging") {
            val stagingProperties = loadProperties(getPropertiesFile("staging"))
            buildConfigField("String", "FOOD_CATALOG_URL", "\"${stagingProperties.foodCatalogUrl()}\"")
            buildConfigField("String", "OFF_CONTACT", "\"${stagingProperties.offContact()}\"")
            dimension = "environment"
            applicationIdSuffix = ".staging"
            versionNameSuffix = "-staging"
            resValue("string", "app_name", "Peak Staging")
        }
        create("prod") {
            val prodProperties = loadProperties(getPropertiesFile("prod"))
            buildConfigField("String", "FOOD_CATALOG_URL", "\"${prodProperties.foodCatalogUrl()}\"")
            buildConfigField("String", "OFF_CONTACT", "\"${prodProperties.offContact()}\"")
            dimension = "environment"
            resValue("string", "app_name", "Peak")
        }
    }

    signingConfigs {
        create("release") {
            // GitHub's Release workflow passes Peak's own key in the environment (TOM-127).
            // Without it, as on a developer's machine, the debug key signs.
            val keystorePath = providers.environmentVariable("PEAK_KEYSTORE_FILE").orNull
            if (keystorePath.isNullOrBlank()) {
                storeFile = file(System.getProperty("user.home") + "/.android/debug.keystore")
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            } else {
                storeFile = file(keystorePath)
                storePassword = requiredEnv("PEAK_KEYSTORE_PASSWORD")
                keyAlias = requiredEnv("PEAK_KEY_ALIAS")
                keyPassword = requiredEnv("PEAK_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    sourceSets {
        // Room's exported schemas, so MigrationTestHelper can build each old version.
        getByName("androidTest").assets.directories.add("$projectDir/schemas")
    }
    testOptions {
        // android.util.Log and friends return defaults in JVM unit tests instead of throwing.
        unitTests.isReturnDefaultValues = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    androidResources {
        // Writes locales_config.xml from the values-* folders (TOM-138), so the phone's App
        // languages setting lists exactly the languages Peak has. English is the default
        // (res/resources.properties).
        generateLocaleConfig = true
    }
    lint {
        // Every English string needs its Croatian translation, and the reverse (TOM-138).
        error += listOf("MissingTranslation", "ExtraTranslation")
        // Findings from before TOM-138; new ones fail the check.
        baseline = file("lint-baseline.xml")
    }
}

// The list behind "Open source licenses" (TOM-139): R.raw.aboutlibraries, made from each variant's
// own dependencies. Offline, so a build gives the same list anywhere: the licence texts are the
// files in app/licenses/, not downloads. A library under a licence that has no text there fails
// the build: add the official text, then allow it here.
aboutLibraries {
    offlineMode = true
    collect {
        configPath = file("licenses")
        // Version lists (BOMs) hold no code.
        includePlatform = false
    }
    export {
        excludeFields.addAll("description", "developers", "funding", "organization", "scm", "website")
    }
    library {
        requireLicense = true
        // Empty on purpose: Guava has the class.
        exclusionPatterns.add(Pattern.compile("com\\.google\\.guava:listenablefuture"))
    }
    license {
        strictMode = StrictMode.FAIL
        allowedLicenses.addAll("Apache-2.0", "ASDKL", "ML Kit Terms of Service")
        // These texts name a copyright holder, so they fit only these libraries.
        allowedLicensesMap = mapOf(
            "MIT" to listOf("org.checkerframework"),
            "BSD-3-Clause" to listOf("androidx.datastore", "androidx.health.connect"),
        )
    }
}

ksp {
    // Every database version's schema is kept in app/schemas/ and committed: migrations are
    // written and tested against them.
    arg("room.schemaLocation", "$projectDir/schemas")
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

dependencies {
    // Core Android
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.text.google.fonts)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.ui)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // Dependency Injection
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    // Remove once Hilt ships a kotlin-metadata-jvm that reads Kotlin 2.5 metadata
    annotationProcessor(libs.kotlin.metadata.jvm)
    implementation(libs.hilt.navigation.compose)

    // Networking
    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging.interceptor)
    implementation(libs.kotlinx.serialization.json)

    // Database
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.room.paging)
    ksp(libs.androidx.room.compiler)

    // Paging: the food catalogue's 8,000 rows (TOM-116)
    implementation(libs.androidx.paging.runtime)
    implementation(libs.androidx.paging.compose)

    // Image Loading
    implementation(libs.coil.compose)

    // Coroutines
    implementation(libs.kotlinx.coroutines.android)

    // Lifecycle
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)

    // Google's barcode scanner in Play services: no camera permission in Peak (change 0019).
    implementation(libs.play.services.code.scanner)

    // Testing
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    // Datastore preferences
    implementation(libs.datastore)
    implementation(libs.datastore.preferences)

    // Health Connect
    implementation(libs.health.connect.client)

    // Background Health Connect sync (TOM-104)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    // Peak's detekt rules. Not transitive, so the app's Kotlin stdlib doesn't leak into detekt's classpath.
    detektPlugins(project(":detekt-rules")) { isTransitive = false }
}

// Detekt Configuration
detekt {
    buildUponDefaultConfig = true
    allRules = false
    config.setFrom("$projectDir/../detekt.yml")
    baseline = file("$projectDir/detekt-baseline.xml")

    source.setFrom(
        "src/main/java",
        "src/test/java",
        "src/androidTest/java"
    )
}
// Detekt defaults --jvm-target to the JDK running Gradle, which 1.23.x doesn't accept past 22
tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
    jvmTarget = "11"
}

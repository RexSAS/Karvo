import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) keystorePropsFile.inputStream().use { load(it) }
}

android {
    namespace = "com.karvo"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.karvo"
        minSdk = 26
        targetSdk = 36
        versionCode = 25
        // -PversionNameOverride=1.0.9 builds a private test APK that sees the latest release as newer.
        versionName = (findProperty("versionNameOverride") as String?) ?: "4.0.1"
    }

    signingConfigs {
        if (keystorePropsFile.exists()) {
            create("release") {
                fun prop(key: String): String =
                    keystoreProps.getProperty(key)?.takeIf { it.isNotBlank() }
                        ?: throw GradleException("keystore.properties is missing '$key'")
                val path = prop("storeFile")
                val resolved = if (path.startsWith("~/")) {
                    file(System.getProperty("user.home") + path.removePrefix("~"))
                } else {
                    file(path)
                }
                if (!resolved.exists()) {
                    throw GradleException("keystore.properties: storeFile '$path' does not exist")
                }
                storeFile = resolved
                storePassword = prop("storePassword")
                keyAlias = prop("keyAlias")
                keyPassword = prop("keyPassword")
            }
        }
    }

    // github: sideloaded APK with the in-app updater. play: Play updates the app, so no updater, install or internet permission.
    flavorDimensions += "store"
    packaging {
        // PdfBox pulls in Bouncy Castle for encrypted PDFs; its post-quantum tables (~8 MB) are never used.
        resources.excludes += "org/bouncycastle/pqc/**"
        // Text recognition's native library is most of the APK: compressed, the download is about half (unpacked once on install).
        jniLibs.useLegacyPackaging = true
    }

    productFlavors {
        create("github") {
            dimension = "store"
            buildConfigField("boolean", "UPDATER", "true")
            // One APK for every phone: no x86 copies of the text-recognition library (emulators and a few Chromebooks only). Play splits by ABI itself.
            ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
        }
        create("play") {
            dimension = "store"
            buildConfigField("boolean", "UPDATER", "false")
        }
    }

    buildTypes {
        // Debug builds are "Karvo Test" (com.karvo.test): they install next to the real app and never touch its lessons.
        debug {
            applicationIdSuffix = ".test"
            // Karvo Test updates itself from scripts/test-update.sh on the dev computer (same hotspot/Wi-Fi).
            val host = (findProperty("testUpdateHost") as String?) ?: "10.66.100.118:8765"
            buildConfigField("String", "TEST_UPDATES", "\"http://$host/\"")
            buildConfigField("String", "TEST_BUILD", "\"${(findProperty("testBuild") as String?) ?: "0"}\"")
        }
        release {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (keystorePropsFile.exists()) signingConfig = signingConfigs.getByName("release")
            buildConfigField("String", "TEST_UPDATES", "\"\"")
            buildConfigField("String", "TEST_BUILD", "\"\"")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions { unitTests.isIncludeAndroidResources = true }
    // MigrationTestHelper (Robolectric) reads the exported Room schemas from the debug assets; release builds don't ship them.
    sourceSets["debug"].assets.srcDir("$projectDir/schemas")
}

ksp { arg("room.schemaLocation", "$projectDir/schemas") }

dependencies {
    "playImplementation"(libs.play.app.update) // Play's in-app update window, Play build only
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.biometric)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.extensions)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.video)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.haze)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.okhttp)
    implementation(libs.zxing.core)
    implementation(libs.pdfbox.android)
    implementation(libs.mlkit.text.recognition)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.room.testing)
    testImplementation("org.json:json:20240303")
}

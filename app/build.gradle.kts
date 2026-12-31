plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "io.github.raulkivi.sosin"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.github.raulkivi.sosin"
        minSdk = 34 // Android 14, the version the Galaxy S24 shipped with
        targetSdk = 35
        versionCode = 2
        versionName = "1.1"
    }

    // The release is signed with the owner's key. On GitHub the release workflow provides it from the repository's
    // secrets (docs/RELEASING.md); without these variables the release APK is built unsigned.
    val keystoreFile = System.getenv("SOSIN_KEYSTORE_FILE")
    signingConfigs {
        if (keystoreFile != null) {
            create("release") {
                storeFile = file(keystoreFile)
                storePassword = System.getenv("SOSIN_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("SOSIN_KEY_ALIAS")
                keyPassword = System.getenv("SOSIN_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            // Not debuggable, and unused code and resources are removed.
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release")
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
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true // the screen tests render the real UI on the JVM
            all {
                it.systemProperty("roborazzi.test.record", "true") // they also save a picture of each screen
                // Robolectric fetches its Android runtime when the tests start. Maven Central limits how often
                // that large file may be downloaded from one address, so Google's mirror of Central is used.
                it.systemProperty("robolectric.dependency.repo.url", "https://maven-central.storage-download.googleapis.com/maven2")
            }
        }
    }
}

// The unit tests exercise the same code in both build types; running them once is enough,
// and the screen tests need a test activity that only the debug build has.
androidComponents {
    beforeVariants(selector().withBuildType("release")) { it.enableUnitTest = false }
}

dependencies {
    implementation(project(":core"))

    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    val cameraX = "1.4.1"
    implementation("androidx.camera:camera-camera2:$cameraX")
    implementation("androidx.camera:camera-lifecycle:$cameraX")
    implementation("androidx.camera:camera-view:$cameraX")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("io.github.takahirom.roborazzi:roborazzi:1.26.0")
    testImplementation("io.github.takahirom.roborazzi:roborazzi-compose:1.26.0")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.saged.nagham"
    compileSdk = 36

    defaultConfig {
        // The package id stays com.saged.nagham after the rename to Nova, so a new
        // build installs over the old one instead of sitting beside it as a second app.
        applicationId = "com.saged.nagham"
        minSdk = 26
        targetSdk = 36
        versionCode = 7
        versionName = "0.5.0"

        // The app has no native code of its own. The few libraries that ship .so
        // files bring every ABI, so this stays a single universal APK.
    }

    /**
     * A stable key, so one build installs over the previous one instead of being
     * rejected as a different app. The keystore is never committed: CI writes it
     * from a repository secret and passes the path and passwords in the environment.
     */
    signingConfigs {
        create("release") {
            val keystorePath = System.getenv("KEYSTORE_PATH")
            if (keystorePath != null && file(keystorePath).exists()) {
                storeFile = file(keystorePath)
                storePassword = System.getenv("KEYSTORE_PASSWORD")
                keyAlias = System.getenv("KEY_ALIAS") ?: "nagham"
                keyPassword = System.getenv("KEY_PASSWORD") ?: System.getenv("KEYSTORE_PASSWORD")
            }
            // Older signature schemes are checked by older devices and by some
            // installers; enabling all of them costs nothing.
            enableV1Signing = true
            enableV2Signing = true
            enableV3Signing = true
            enableV4Signing = false
        }
    }

    buildTypes {
        debug {
            val release = signingConfigs.getByName("release")
            if (release.storeFile != null) signingConfig = release
        }
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            val release = signingConfigs.getByName("release")
            if (release.storeFile != null) signingConfig = release
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
        // Keep native libraries uncompressed and page aligned, which Android 15+
        // expects and which keeps the APK installable on 16 KB page devices.
        jniLibs {
            useLegacyPackaging = false
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    // Versions are pinned rather than taken from a BOM: the newest Compose, Navigation
    // and Lifecycle releases already require compiling against Android 17, and this
    // app targets Android 16.
    val composeUi = "1.11.0"
    implementation("androidx.compose.ui:ui:$composeUi")
    implementation("androidx.compose.ui:ui-graphics:$composeUi")
    implementation("androidx.compose.ui:ui-tooling-preview:$composeUi")
    implementation("androidx.compose.material3:material3:1.4.0")
    implementation("androidx.compose.material:material-icons-extended:1.7.8")

    implementation("androidx.core:core-ktx:1.18.0")
    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
    implementation("androidx.navigation:navigation-compose:2.9.8")

    implementation("androidx.media3:media3-exoplayer:1.10.1")
    implementation("androidx.media3:media3-session:1.10.1")

    implementation("androidx.datastore:datastore-preferences:1.2.1")

    // The home screen widget. Glance draws the widget with RemoteViews underneath,
    // so it survives the app process being killed, and it needs minSdk 23, which
    // this app is well past.
    implementation("androidx.glance:glance-appwidget:1.1.0")

    debugImplementation("androidx.compose.ui:ui-tooling:$composeUi")
}

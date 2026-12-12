import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.google.services)
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    keystorePropertiesFile.inputStream().use { keystoreProperties.load(it) }
}

android {
    namespace = "com.mylaptopmarket"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.mylaptopmarket"
        minSdk = 24
        targetSdk = 36
        versionCode = 26
        versionName = "1.1.16"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    flavorDimensions += "app"
    productFlavors {
        create("store") {
            dimension = "app"
            isDefault = true
        }
        create("admin") {
            dimension = "app"
            applicationId = "com.mylaptopmarket.admin"
            versionCode = 1
            versionName = "1.0.0"
        }
        create("preview") {
            dimension = "app"
            applicationId = "com.mylaptopmarket.designpreview"
            versionCode = 11
            versionName = "design.11"
        }
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            ndk {
                debugSymbolLevel = "SYMBOL_TABLE"
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
    }

    packaging {
        jniLibs {
            useLegacyPackaging = false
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
        compose = true
    }
}

tasks.configureEach {
    if (name.matches(Regex("(assemble|bundle|package).*Release"))) {
        doFirst {
            if (android.signingConfigs.findByName("release") == null) {
                throw GradleException(
                    "Release signing is missing. Create keystore.properties and the upload keystore first."
                )
            }
        }
    }
}

dependencies {
    implementation(project(":composeApp"))
    implementation(libs.google.material)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.play.app.update)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    "storeImplementation"("com.facebook.android:facebook-android-sdk:19.0.1")

    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)

    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}

tasks.configureEach {
    if (name.contains("Preview") && name.contains("GoogleServices")) {
        enabled = false
    }
}

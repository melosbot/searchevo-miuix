plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "com.jwg.copyevo"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.jwg.copyevo"
        minSdk = 26
        targetSdk = 37
        versionCode = 260501001
        versionName = "2.0.0-miuix"

        ndk {
            abiFilters += "arm64-v8a"
        }
        androidResources {
            localeFilters += listOf("en", "zh", "zh-rCN")
        }
    }

    flavorDimensions += "ocrPack"

    productFlavors {
        create("tiny") {
            dimension = "ocrPack"
            versionNameSuffix = "-tiny"
            buildConfigField("boolean", "HAS_SMALL_MODEL", "false")
            buildConfigField("String", "OCR_PACK_LABEL", "\"PP-OCRv6 Tiny 轻量版\"")
        }
        create("full") {
            dimension = "ocrPack"
            versionNameSuffix = "-full"
            buildConfigField("boolean", "HAS_SMALL_MODEL", "true")
            buildConfigField("String", "OCR_PACK_LABEL", "\"PP-OCRv6 Tiny+Small 完整版\"")
        }
    }

    sourceSets {
        getByName("tiny") {
            assets.directories.add("../app/src/ocrTiny/assets")
        }
        getByName("full") {
            assets.directories.add("../app/src/ocrTiny/assets")
            assets.directories.add("../app/src/ocrSmall/assets")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
        resources {
            excludes += "DebugProbesKt.bin"
            merges += "/META-INF/{AL2.0,LGPL2.1,LICENSE*,NOTICE*}"
        }
    }
}

dependencies {
    implementation(project(":ppocr-sdk"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.animation)

    implementation(libs.miuix.ui)
    implementation(libs.miuix.preference)
    implementation(libs.miuix.icons.symbol)
    implementation(libs.miuix.glass)
    implementation(libs.miuix.blur)
    implementation(libs.miuix.material)
    implementation(libs.miuix.squircle)

    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}

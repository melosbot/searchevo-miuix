plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.searchevo.miuix"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.searchevo.miuix"
        minSdk = 26
        targetSdk = 37
        versionCode = 50201
        versionName = "5.2.1-miuix"

        ndk {
            abiFilters += "arm64-v8a"
        }
        androidResources {
            localeFilters += listOf("en", "zh", "zh-rCN")
        }
    }

    flavorDimensions += "ocrPack"

    productFlavors {
        create("noModel") {
            dimension = "ocrPack"
            versionNameSuffix = "-nomodel"
            buildConfigField("boolean", "HAS_EMBEDDED_PADDLE_OCR", "false")
            buildConfigField("boolean", "HAS_TINY_MODEL", "false")
            buildConfigField("boolean", "HAS_SMALL_MODEL", "false")
            buildConfigField("String", "OCR_PACK_LABEL", "\"无模型版\"")
        }
        create("tiny") {
            dimension = "ocrPack"
            versionNameSuffix = "-tiny"
            buildConfigField("boolean", "HAS_EMBEDDED_PADDLE_OCR", "true")
            buildConfigField("boolean", "HAS_TINY_MODEL", "true")
            buildConfigField("boolean", "HAS_SMALL_MODEL", "false")
            buildConfigField("String", "OCR_PACK_LABEL", "\"Tiny 轻量版\"")
        }
        create("full") {
            dimension = "ocrPack"
            versionNameSuffix = "-full"
            buildConfigField("boolean", "HAS_EMBEDDED_PADDLE_OCR", "true")
            buildConfigField("boolean", "HAS_TINY_MODEL", "true")
            buildConfigField("boolean", "HAS_SMALL_MODEL", "true")
            buildConfigField("String", "OCR_PACK_LABEL", "\"Tiny+Small 完整版\"")
        }
    }

    sourceSets {
        getByName("tiny") {
            kotlin.directories.add("src/withPaddle/java")
            assets.directories.add("src/ocrTiny/assets")
        }
        getByName("full") {
            kotlin.directories.add("src/withPaddle/java")
            assets.directories.add("src/ocrTiny/assets")
            assets.directories.add("src/ocrSmall/assets")
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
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
    "tinyImplementation"(project(":ppocr-sdk"))
    "fullImplementation"(project(":ppocr-sdk"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.datastore.preferences)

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
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)
    implementation(libs.hiddenapibypass)

    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.zxing.core)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
}

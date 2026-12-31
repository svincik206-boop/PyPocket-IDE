plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.chaquopy)
}

android {
    namespace = "com.pypocket.ide"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.pypocket.ide"
        minSdk = 24
        targetSdk = 35
        versionCode = 3
        versionName = "1.2.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        ndk {
            abiFilters += listOf("arm64-v8a", "x86_64")
        }

        buildConfigField("String", "GITHUB_REPO", "\"svincik206-boop/PyPocket-IDE\"")
    }

    flavorDimensions += "pyVersion"
    productFlavors {
        create("py310") {
            dimension = "pyVersion"
            versionNameSuffix = "-py3.10"
            buildConfigField("String", "PYTHON_FLAVOR_VERSION", "\"3.10\"")
        }
        create("py311") {
            dimension = "pyVersion"
            versionNameSuffix = "-py3.11"
            buildConfigField("String", "PYTHON_FLAVOR_VERSION", "\"3.11\"")
        }
        create("py312") {
            dimension = "pyVersion"
            isDefault = true
            versionNameSuffix = "-py3.12"
            buildConfigField("String", "PYTHON_FLAVOR_VERSION", "\"3.12\"")
        }
        create("py313") {
            dimension = "pyVersion"
            versionNameSuffix = "-py3.13"
            buildConfigField("String", "PYTHON_FLAVOR_VERSION", "\"3.13\"")
        }
        create("py314") {
            dimension = "pyVersion"
            versionNameSuffix = "-py3.14"
            buildConfigField("String", "PYTHON_FLAVOR_VERSION", "\"3.14\"")
        }
        create("py315") {
            dimension = "pyVersion"
            versionNameSuffix = "-py3.15"
            buildConfigField("String", "PYTHON_FLAVOR_VERSION", "\"3.15\"")
        }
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
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

chaquopy {
    defaultConfig {
        // Keep raw .py sources visible for accurate IDE tracebacks
        pyc {
            src = false
        }
        pip {
            // Built-in packages can be added here if desired:
            // install("requests")
            // install("numpy")
        }
    }
    productFlavors {
        getByName("py310") { version = "3.10" }
        getByName("py311") { version = "3.11" }
        getByName("py312") { version = "3.12" }
        getByName("py313") { version = "3.13" }
        getByName("py314") { version = "3.14" }
        getByName("py315") { version = "3.15" }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.org.json)
    debugImplementation(libs.androidx.ui.tooling)
}

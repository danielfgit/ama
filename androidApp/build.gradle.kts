plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeCompiler)
    id("ama.jvm17")
}

dependencies {
    implementation(project(":shared"))

    implementation(libs.androidx.activity.compose)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
}

android {
    namespace = "app.zor.ama"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "app.zor.ama"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        // The version lives in gradle.properties (ama.version). versionCode grows with it: 1.2.3 -> 10203.
        val version = providers.gradleProperty("ama.version").get()
        val parts = version.split('.').map { it.toIntOrNull() }
        require(parts.size == 3 && parts.all { it != null && it in 0..99 }) {
            "ama.version must be MAJOR.MINOR.PATCH with each number 0-99: '$version'"
        }
        versionCode = parts[0]!! * 10000 + parts[1]!! * 100 + parts[2]!!
        versionName = version
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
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
    buildFeatures {
        compose = true
    }
}
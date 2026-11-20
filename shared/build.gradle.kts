plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    id("ama.jvm17")
}

kotlin {
    jvm()
    android {
       namespace = "app.zor.ama.shared"
       compileSdk = libs.versions.android.compileSdk.get().toInt()
       minSdk = libs.versions.android.minSdk.get().toInt()
       androidResources {
           enable = true
       }
       withHostTest {
           isIncludeAndroidResources = true
       }
       withDeviceTestBuilder {
           sourceSetTreeName = "test"
       }.configure {
           instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
       }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(project(":core"))
        }
        androidMain.dependencies {
            // BackHandler: the back button asks before leaving a game (GUIA.md section 8).
            implementation(libs.androidx.activity.compose)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmTest.dependencies {
            implementation(project.dependencies.platform(libs.junit.bom))
            // Native Skia: only `DesignShots` needs it, to draw the screen to PNG files.
            implementation(compose.desktop.currentOs)
        }
        getByName("androidDeviceTest").dependencies {
            implementation(libs.androidx.testRunner)
            implementation(libs.junit)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}

// Desktop (JVM) tests run on JUnit 5. Android host and device tests stay on JUnit 4 (AndroidJUnitRunner).
tasks.withType<Test>().matching { it.name == "jvmTest" }.configureEach {
    useJUnitPlatform()
}

// `./gradlew test` runs every module's `test` task. Kotlin Multiplatform does not create one,
// so this module registers it and runs both host test tasks. The device tests need a phone or
// emulator and stay out of it (run them with connectedAndroidDeviceTest).
tasks.register("test") {
    group = "verification"
    description = "Runs the JVM and Android host tests of shared."
    dependsOn("jvmTest", "testAndroidHostTest")
}
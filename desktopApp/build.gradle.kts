import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    id("ama.jvm17")
}

dependencies {
    implementation(project(":shared"))

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
}

compose.desktop {
    application {
        mainClass = "app.zor.ama.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Deb)
            packageName = "app.zor.ama"
            packageVersion = providers.gradleProperty("ama.version").get()
            // Generated from the app picture (shared composeResources/drawable/presentation.png).
            windows { iconFile.set(project.file("icons/ama.ico")) }
            linux { iconFile.set(project.file("icons/ama.png")) }
        }
    }
}
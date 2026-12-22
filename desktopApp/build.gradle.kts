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

    // Only `DesignShots` (design tool that draws the screen to PNG files) is tested here.
    testImplementation(project(":core"))
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlin.testJunit5)
    testImplementation(platform(libs.junit.bom))
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test { useJUnitPlatform() }

// The icon of the window is the one of the installers, never the personal picture of the menu (GUIA.md section 10, improvement 38).
tasks.processResources { from("icons/ama.png") }

compose.desktop {
    application {
        mainClass = "app.zor.ama.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Msi, TargetFormat.Deb, TargetFormat.Dmg)
            // The name people see (GUIA.md section 10, improvement 39). The internal identity stays app.zor.ama.
            packageName = "AMA"
            description = "Ajedrez Maestro y Aprendiz"
            packageVersion = providers.gradleProperty("ama.version").get()
            // Generated from the app picture (shared composeResources/drawable/presentation.png).
            windows {
                iconFile.set(project.file("icons/ama.ico"))
                menu = true
                menuGroup = "AMA"
                shortcut = true
                // Identifies the product for MSI upgrades. Never change it.
                upgradeUuid = "5c3c8411-b8b3-48fe-84fd-fdd92a8c783b"
            }
            // The .deb package name must be lower case.
            linux {
                packageName = "ama"
                iconFile.set(project.file("icons/ama.png"))
            }
            // The .icns is not in Git: iconutil exists only on macOS, so the installers workflow generates it from
            // ama.png before packageDmg. Setting the property does not need the file: other tasks do not read it.
            macOS {
                bundleID = "app.zor.ama"
                iconFile.set(project.file("icons/ama.icns"))
            }
        }
    }
}
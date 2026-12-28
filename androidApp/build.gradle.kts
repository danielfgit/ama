import java.awt.AlphaComposite
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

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

// The Android launcher icon (GUIA §10, improvement 38). icon-default/ holds the normal foreground layer for each density.
// If personal/imagen.png exists, this task draws the personal picture instead, 108 dp per layer, with the picture at 90 %.
// The picture keeps its proportions: it fits inside that square, centred.
// The result goes to build/generated/ama/icon, which is a resource folder of the app, so there is never a duplicate.
// The file name is never printed.
val personalPicture = rootProject.layout.projectDirectory.file("personal/imagen.png").asFile
val defaultIconDir = file("icon-default")
val personalIconDir = layout.buildDirectory.dir("generated/ama/icon")
val prepareIcon = tasks.register("prepareIcon") {
    if (personalPicture.isFile) inputs.file(personalPicture)
    inputs.dir(defaultIconDir)
    outputs.dir(personalIconDir)
    val out = personalIconDir.get().asFile
    val source = personalPicture
    val defaults = defaultIconDir
    doLast {
        out.deleteRecursively()
        if (!source.isFile) {
            defaults.copyRecursively(out, overwrite = true)
            return@doLast
        }
        val picture = try {
            ImageIO.read(source)
        } catch (e: Exception) {
            null
        } ?: throw GradleException("La imagen personal no se puede leer. Debe ser un PNG o JPG válido.")
        // dp per layer, density folder: 108 dp = 108 px at mdpi, and so on.
        val densities = mapOf("mdpi" to 108, "hdpi" to 162, "xhdpi" to 216, "xxhdpi" to 324, "xxxhdpi" to 432)
        for ((density, size) in densities) {
            val canvas = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
            val g = canvas.createGraphics()
            val inner = size * 0.9
            val scale = minOf(inner / picture.width, inner / picture.height)
            val w = (picture.width * scale).toInt()
            val h = (picture.height * scale).toInt()
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
            g.composite = AlphaComposite.Src
            g.drawImage(picture, (size - w) / 2, (size - h) / 2, w, h, null)
            g.dispose()
            val dir = out.resolve("mipmap-$density").apply { mkdirs() }
            ImageIO.write(canvas, "png", dir.resolve("ic_launcher_foreground.png"))
        }
    }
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
        // Demonstration APK for GitHub Actions (docs/WORKFLOWS.md). It is the release build with another
        // applicationId and label, so it lives next to the parents' app. It has no signingConfig: it is built unsigned.
        create("demo") {
            initWith(getByName("release"))
            applicationIdSuffix = ".demo"
            matchingFallbacks += "release"
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
    }
    // AGP creates a Compose Preview task for each variant. It fails without the Android resources in the unit tests,
    // and then Gradle cannot create the full task list (IDE sync). See also gradle.properties.
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
    sourceSets.getByName("main").res.srcDir(personalIconDir.get().asFile)
}

// Every task of a build variant may read the generated icon, so each one runs after prepareIcon. It has no inputs of its own.
tasks.configureEach {
    if (name != prepareIcon.name && (name.contains("Debug") || name.contains("Release") || name.contains("Demo"))) dependsOn(prepareIcon)
}
rootProject.name = "build-logic"

dependencyResolutionManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
    versionCatalogs {
        // Same catalog as the main build: one Kotlin version for the whole repository.
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
    }
}

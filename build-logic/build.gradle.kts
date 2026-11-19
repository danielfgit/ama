plugins {
    `kotlin-dsl`
}

dependencies {
    // The convention plugin configures Kotlin compile tasks, so it needs the Kotlin Gradle plugin API.
    implementation(libs.kotlin.gradlePlugin)
}

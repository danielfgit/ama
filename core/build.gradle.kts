import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.kotlinSerialization)
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
    }
}

dependencies {
    implementation(libs.kotlinx.serializationJson)
    // JUnit 5 for the host tests. The BOM keeps api, engine and launcher on one version
    // (kotlin-test-junit5 alone brings 5.10.1). Android device tests stay on JUnit 4 (AndroidJUnitRunner).
    testImplementation(platform(libs.junit.bom))
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlin.testJunit5)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}

// Kotlin's jvmTarget (above) does not set the Java compile target. Keep both at 17 together:
// if they differ, Gradle fails with "Inconsistent JVM-target compatibility".
// Never use jvmToolchain(25): Android cannot load that bytecode (AGENTS.md).
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

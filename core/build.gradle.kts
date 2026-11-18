plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.kotlinSerialization)
    id("ama.jvm17")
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

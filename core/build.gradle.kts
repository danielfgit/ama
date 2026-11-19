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
    // Time limits depend on the machine, so they have their own task (performanceTest).
    useJUnitPlatform { excludeTags("performance") }
}

// `./gradlew :core:performanceTest` runs only the tests tagged "performance" and prints the measured times.
val performanceTest by tasks.registering(Test::class) {
    group = "verification"
    description = "Runs the time-limit tests (BFS and generator). Not part of ./gradlew test."
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    useJUnitPlatform { includeTags("performance") }
    testLogging {
        showStandardStreams = true
        events("passed", "failed")
    }
    // A time measurement must run every time, never come from the cache.
    outputs.upToDateWhen { false }
}

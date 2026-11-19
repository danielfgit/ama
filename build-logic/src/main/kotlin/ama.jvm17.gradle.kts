import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

// One rule for the whole repository: every JVM bytecode target is 17 (AGENTS.md).
// Android cannot load the bytecode of the JDK that runs Gradle (25).
// Never use jvmToolchain(25).
tasks.withType<KotlinJvmCompile>().configureEach {
    compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
    // Compile against the Java 17 API, not the API of the JDK that runs Gradle (25). A newer API then fails
    // to compile, instead of failing at runtime on an older Android (finding 50).
    compilerOptions.freeCompilerArgs.add("-Xjdk-release=17")
}

// Kotlin and Java targets must match, or Gradle fails with "Inconsistent JVM-target compatibility".
tasks.withType<JavaCompile>().configureEach {
    sourceCompatibility = JavaVersion.VERSION_17.toString()
    targetCompatibility = JavaVersion.VERSION_17.toString()
    // Same as -Xjdk-release=17 for Kotlin: compile against the Java 17 API. Not in Android modules: the Android
    // Gradle plugin rejects `release`, because it sets the bootclasspath itself.
    if (!project.plugins.hasPlugin("com.android.base")) options.release.set(17)
}

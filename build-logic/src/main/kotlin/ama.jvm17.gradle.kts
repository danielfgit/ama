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
}

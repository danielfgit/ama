import java.util.Base64

plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
}

// The user manual (docs/manual/manual.adoc) as one HTML file and one PDF, in build/manual/. AsciidoctorJ runs in its own
// process and its own configuration, so nothing of it reaches the application. See docs/TECNOLOGIA.md.
val asciidoctor = configurations.create("asciidoctor") {
    isCanBeConsumed = false
    isCanBeResolved = true
}

dependencies {
    "asciidoctor"(libs.asciidoctorj)
    "asciidoctor"(libs.asciidoctorj.pdf)
}

fun registerManual(name: String, backend: String, extension: String, extra: List<String>) = tasks.register<JavaExec>(name) {
    group = "documentation"
    description = "Generates the user manual as $extension in build/manual/."
    val source = layout.projectDirectory.dir("docs/manual")
    val fonts = layout.projectDirectory.dir("shared/src/commonMain/composeResources/font")
    val output = layout.buildDirectory.file("manual/ama-manual.$extension")
    inputs.dir(source).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(fonts).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.file(output)
    classpath = asciidoctor
    // The Ruby command line of Asciidoctor, on the JRuby that AsciidoctorJ brings. The command line of AsciidoctorJ has no
    // --failure-level and ends with 0 after an error.
    mainClass = "org.jruby.Main"
    environment("GEM_HOME", "uri:classloader:/")
    environment("GEM_PATH", "uri:classloader:/")
    args("-e", "require 'asciidoctor'; require 'asciidoctor/cli'; cli = Asciidoctor::Cli::Invoker.new(ARGV); cli.invoke!; exit cli.code", "--")
    // JRuby loads native libraries and opens JDK packages; without these flags JDK 25 prints warnings.
    jvmArgs("--enable-native-access=ALL-UNNAMED", "--add-opens=java.base/sun.nio.ch=ALL-UNNAMED", "--add-opens=java.base/java.io=ALL-UNNAMED")
    // A missing picture or a broken link must fail the task.
    args("-b", backend, "--failure-level=WARN", "-a", "ama-version=${providers.gradleProperty("ama.version").get()}")
    args(extra)
    args("-o", output.get().asFile.path, source.file("manual.adoc").asFile.path)
}

val manualHtml = registerManual("manualHtml", "html5", "html", listOf("-a", "data-uri", "-a", "linkcss!"))
manualHtml.configure {
    val html = layout.buildDirectory.file("manual/ama-manual.html").get().asFile
    val fonts = layout.projectDirectory.dir("shared/src/commonMain/composeResources/font").asFile
    // Asciidoctor puts the pictures inside the HTML, but not the fonts of the style.
    doLast {
        html.writeText(Regex("""url\(([a-z_]+\.ttf)\)""").replace(html.readText()) {
            "url(data:font/ttf;base64,${Base64.getEncoder().encodeToString(fonts.resolve(it.groupValues[1]).readBytes())})"
        })
    }
}
val manualPdf = registerManual(
    "manualPdf", "pdf", "pdf",
    listOf("-r", "asciidoctor-pdf", "-a", "pdf-theme=${layout.projectDirectory.file("docs/manual/tema-pdf.yml").asFile.path}", "-a", "pdf-fontsdir=${layout.projectDirectory.dir("shared/src/commonMain/composeResources/font").asFile.path}"),
)

tasks.register("manual") {
    group = "documentation"
    description = "Generates the user manual, HTML and PDF."
    dependsOn(manualHtml, manualPdf)
}

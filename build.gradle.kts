import java.util.Base64
import java.util.Properties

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

// The architecture diagrams (docs/diagramas/*.c4) with LikeC4, a Node.js tool. Node.js comes from `ama.node.home` in
// local.properties or from the PATH. npm, its cache and the browser that draws the pictures stay in build/diagramas/, so
// nothing is installed on the system and nothing reaches the application. See docs/TECNOLOGIA.md.
fun registerDiagrams(name: String, about: String, configure: Exec.(node: String, likec4: String) -> Unit) = tasks.register<Exec>(name) {
    group = "documentation"
    description = about
    val windows = File.separatorChar == '\\'
    val home = providers.fileContents(layout.projectDirectory.file("local.properties")).asText.orNull
        ?.let { text -> Properties().apply { load(text.reader()) } }?.getProperty("ama.node.home").orEmpty().trim()
    val path = providers.environmentVariable("PATH").orNull.orEmpty()
    val folders = if (home.isEmpty()) path.split(File.pathSeparator) else listOf(if (windows) home else "$home/bin")
    val node = folders.map { File(it, if (windows) "node.exe" else "node") }.firstOrNull { it.isFile }
    val work = layout.buildDirectory.dir("diagramas").get().asFile
    val temporary = work.resolve("tmp")
    workingDir = layout.projectDirectory.asFile
    environment("PATH", listOfNotNull(node?.parent, path).joinToString(File.pathSeparator))
    environment("npm_config_cache", work.resolve("cache").path)
    environment("PLAYWRIGHT_BROWSERS_PATH", work.resolve("navegador").path)
    environment("TMPDIR", temporary.path)
    configure(node?.path ?: "node", work.resolve("npm/node_modules/likec4/bin/likec4.mjs").path)
    doFirst {
        if (node == null) throw GradleException("Node.js 22.24 or later is needed: write ama.node.home in local.properties or add node to the PATH (docs/TECNOLOGIA.md, «Diagramas»)")
        temporary.mkdirs()
    }
}

val diagramSource: Directory = layout.projectDirectory.dir("docs/diagramas")
val diagramFiles: FileTree = fileTree(diagramSource) { exclude("img/**") }
val diagramFonts: Directory = layout.projectDirectory.dir("shared/src/commonMain/composeResources/font")

// The exact versions of package-lock.json. The marker file is the one that npm writes at the end.
val diagramasNpm = registerDiagrams("diagramasNpm", "Installs LikeC4 in build/diagramas/npm/.") { node, _ ->
    val folder = layout.buildDirectory.dir("diagramas/npm").get().asFile
    val files = listOf("package.json", "package-lock.json").map { diagramSource.file(it).asFile }
    inputs.files(files).withPathSensitivity(PathSensitivity.NAME_ONLY)
    outputs.file(folder.resolve("node_modules/.package-lock.json"))
    val npm = File(node).resolveSibling(if (File.separatorChar == '\\') "npm.cmd" else "npm").path
    commandLine(npm, "ci", "--prefix", folder.path, "--ignore-scripts", "--no-audit", "--no-fund")
    doFirst { files.forEach { it.copyTo(folder.resolve(it.name), overwrite = true) } }
}

// An error or a warning of LikeC4 stops the build. So does a link to a file of the repository that does not exist.
// A Kotlin file of core or shared that no diagram links is only a notice: it may be too small to draw.
val diagramasValidar = registerDiagrams("diagramasValidar", "Checks the sources of the diagrams and their links to the code.") { node, likec4 ->
    dependsOn(diagramasNpm)
    val root = layout.projectDirectory.asFile
    val sources = diagramFiles.matching { include("*.c4") }
    val code = files(fileTree("core/src/main/kotlin"), fileTree("shared/src") { include("*Main/kotlin/**/*.kt") })
    val report = layout.buildDirectory.file("diagramas/sin-diagrama.txt").get().asFile
    inputs.files(diagramFiles, code).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.file(report)
    commandLine(node, likec4, "validate", "--max-warnings", "0", diagramSource.asFile.path)
    doLast {
        val link = Regex("""https://github\.com/danielfgit/ama/(?:blob|tree)/main/([^\s"')]+)""")
        val linked = sources.files.flatMap { file -> link.findAll(file.readText()).map { it.groupValues[1] } }.toSet()
        val broken = linked.filterNot { root.resolve(it).exists() }
        if (broken.isNotEmpty()) throw GradleException("The diagrams link files that do not exist:\n" + broken.joinToString("\n"))
        val missing = code.files.map { it.relativeTo(root).invariantSeparatorsPath }.filterNot { it in linked }.sorted()
        report.writeText(missing.joinToString("") { "$it\n" })
        if (missing.isNotEmpty()) logger.lifecycle("${missing.size} Kotlin files are in no diagram: ${report.relativeTo(root)}")
    }
}

// One HTML file that works without a network, like the manual.
tasks.register("diagramas") {
    group = "documentation"
    description = "Generates the interactive diagrams as one HTML file in build/diagramas/."
    dependsOn("diagramasWeb")
}
registerDiagrams("diagramasWeb", "Generates build/diagramas/ama-diagramas.html.") { node, likec4 ->
    dependsOn(diagramasValidar)
    val folder = layout.buildDirectory.dir("diagramas/web").get().asFile
    val html = layout.buildDirectory.file("diagramas/ama-diagramas.html").get().asFile
    inputs.files(diagramFiles).withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir(diagramFonts).withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.file(html)
    commandLine(
        node, likec4, "build", "--output-single-file", "--title", "AMA", "--customization", diagramSource.file("personalizacion.js").asFile.path,
        "-o", folder.path, diagramSource.asFile.path,
    )
    doLast {
        // LikeC4 also declares its own font, from a CDN. estilo.css replaces it, so the declaration goes away.
        val remote = Regex("""@font-face\s*\{[^}]*url\(["']?https?://[^}]*\}""")
        // Its page is in English and asks for an icon in another file, which does not travel with this one.
        val icon = Regex("""<link rel="icon"[^>]*>""")
        html.writeText(
            folder.resolve("index.html").readText().replace(remote, "").replace(icon, "")
                .replace("<html lang=\"en-US\">", "<html lang=\"es\">").replace("<title>LikeC4</title>", "<title>AMA · Arquitectura</title>"),
        )
    }
}

// The browser that draws the pictures: the version that LikeC4 asks for.
val diagramasNavegador = registerDiagrams("diagramasNavegador", "Downloads the browser that draws the pictures.") { node, _ ->
    dependsOn(diagramasNpm)
    val work = layout.buildDirectory.dir("diagramas").get().asFile
    inputs.file(diagramSource.file("package-lock.json")).withPathSensitivity(PathSensitivity.NAME_ONLY)
    outputs.dir(work.resolve("navegador"))
    commandLine(node, work.resolve("npm/node_modules/playwright/cli.js").path, "install", "chromium-headless-shell")
}

// The pictures of the documents, because GitHub does not draw .c4 files. They are in Git.
val diagramPictures = listOf("modulos", "capas", "ci", "trabajo-ia")
val diagramThemes = mapOf("claro" to "light", "oscuro" to "dark").map { (folder, theme) ->
    registerDiagrams("diagramasImagenes${folder.replaceFirstChar(Char::uppercase)}", "Draws docs/diagramas/img/$folder/.") { node, likec4 ->
        dependsOn(diagramasValidar, diagramasNavegador)
        val output = diagramSource.dir("img/$folder").asFile
        inputs.files(diagramFiles).withPathSensitivity(PathSensitivity.RELATIVE)
        inputs.dir(diagramFonts).withPathSensitivity(PathSensitivity.RELATIVE)
        inputs.property("pictures", diagramPictures)
        outputs.dir(output)
        commandLine(
            listOf(node, likec4, "export", "png", "--theme", theme, "--flat", "--customization", diagramSource.file("personalizacion.js").asFile.path) +
                diagramPictures.flatMap { listOf("-f", it) } + listOf("-o", output.path, diagramSource.asFile.path),
        )
        doFirst { output.deleteRecursively() }
    }
}
// One after the other: both start a server with the same cache.
diagramThemes[1].configure { mustRunAfter(diagramThemes[0]) }
tasks.register("diagramasImagenes") {
    group = "documentation"
    description = "Draws the pictures of the documents, light and dark, in docs/diagramas/img/."
    dependsOn(diagramThemes)
}

registerDiagrams("diagramasVer", "Shows the diagrams in the browser and updates them while the sources change. Ctrl+C stops it.") { node, likec4 ->
    dependsOn(diagramasNpm)
    commandLine(node, likec4, "serve", "--customization", diagramSource.file("personalizacion.js").asFile.path, diagramSource.asFile.path)
}

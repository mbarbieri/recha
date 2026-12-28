import groovy.json.JsonOutput
import java.security.MessageDigest
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

kotlin {
    androidLibrary {
        namespace = "app.recha.shared"
        compileSdk = 36
        minSdk = 26
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
        androidResources { enable = true }
    }

    // Due versioni dello stesso programma: Wasm per i browser recenti, JavaScript per gli altri.
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName = "recha"
        browser { commonWebpackConfig { outputFileName = "recha.js" } }
        binaries.executable()
    }
    js {
        outputModuleName = "recha"
        browser { commonWebpackConfig { outputFileName = "recha.js" } }
        binaries.executable()
    }

    compilerOptions { freeCompilerArgs.add("-Xexpect-actual-classes") }

    sourceSets {
        commonMain.dependencies {
            api("org.jetbrains.compose.foundation:foundation:1.11.1")
            api("org.jetbrains.compose.material3:material3:1.9.0")
            api("org.jetbrains.compose.components:components-resources:1.11.1")
            api("org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose:2.10.0")
            api("org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
            api("org.jetbrains.kotlinx:kotlinx-datetime:0.7.1")
        }
        androidMain.dependencies {
            implementation("androidx.activity:activity-compose:1.12.2")
        }
        webMain.dependencies {
            implementation("org.jetbrains.kotlinx:kotlinx-browser:0.5.0")
        }
    }
}

compose.resources { packageOfResClass = "app.recha.resources" }

/**
 * Safari 27.2 (anche Chrome su iPhone) passa NaN al posto di 0 e 1 quando JavaScript chiama il Wasm come ultima istruzione
 * di una funzione: Compose calcola misure senza senso e la pagina resta bianca, senza errori.
 * Skiko chiama così tutte le funzioni di disegno; qui il risultato passa prima da una variabile.
 * Difetto https://bugs.webkit.org/show_bug.cgi?id=329421: si può togliere quando nessuno usa più Safari 27.2.
 */
fun evitaPaginaBiancaSuSafari(file: File) {
    val name = "[A-Za-z_$][\\w$]*"
    val call = Regex("""=>(\($name=$name\._(?:\.$name|\["[^"]+"\])\)\(\.\.\.$name\))""")
    val before = file.readText()
    val count = call.findAll(before).count()
    val after = call.replace(before) { "=>{const _esito=${it.groupValues[1]};return _esito}" }
    // Se una nuova versione di Skiko cambia forma, meglio fermarsi che pubblicare una pagina bianca.
    check(count > 900 && Regex("""org_jetbrains_\w+\)\(\.\.\.$name\)(?!;return _esito)""").find(after) == null) {
        "${file.name}: le chiamate di Skiko hanno cambiato forma ($count trovate)"
    }
    file.writeText(after)
}

/** Prepara in docs/app la versione web che GitHub Pages pubblica insieme al sito. */
tasks.register<Sync>("pubblicaWeb") {
    dependsOn("composeCompatibilityBrowserDistribution")
    from(layout.buildDirectory.dir("dist/composeWebCompatibility/productionExecutable")) {
        // Mappe per il debug e copie già contenute negli altri file.
        exclude("*.map", "skiko.mjs", "skiko.wasm", "skikod8.mjs", "js-reexport-symbols.mjs")
    }
    val target = rootProject.layout.projectDirectory.dir("docs/app")
    into(target)
    val template = layout.projectDirectory.file("servizio.js")
    inputs.file(template)
    doLast {
        val root = target.asFile
        listOf("originWasmRecha.js", "originJsRecha.js").forEach { evitaPaginaBiancaSuSafari(root.resolve(it)) }
        val prints = root.walkTopDown().filter { it.isFile && it.name != "sw.js" }.sorted().associate { file ->
            val print = MessageDigest.getInstance("SHA-256").digest(file.readBytes()).take(6).joinToString("") { "%02x".format(it) }
            file.relativeTo(root).invariantSeparatorsPath to print
        }.filterKeys { !it.endsWith(".txt") }
        // Il disegno dello schermo serve a tutti; il programma vero e proprio esiste in due versioni.
        val script = root.resolve("originWasmRecha.js").readText()
        val shared = root.resolve("originJsRecha.js").readText()
        val wasm = prints.filterKeys { it == "originWasmRecha.js" || it.endsWith(".wasm") && it in script && it !in shared }
        val js = prints.filterKeys { it == "originJsRecha.js" }
        fun json(files: Map<String, String>) = JsonOutput.toJson(files)
        root.resolve("sw.js").writeText(
            template.asFile.readText()
                .replace("const FILES = {};", "const FILES = ${json(prints - wasm.keys - js.keys)};")
                .replace("const LARGE = {};", "const LARGE = { wasm: ${json(wasm)}, js: ${json(js)} };"),
        )
    }
}

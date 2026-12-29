import net.fabricmc.loom.api.LoomGradleExtensionAPI
import net.fabricmc.loom.api.fabricapi.FabricApiExtension
import za.co.neroland.gradle.nerolandNode

// A Fabric node (:fabric:<mc>). Everything shared - Loom (loom-remap on obfuscated lines), common/ source, Maven
// publishing, Neroland Core, Sentry, fabric.mod.json tokens, the wiki bundle, the access widener, runs, ecjCheck -
// is za.co.neroland.fabric; this file holds what NeroTrees does differently.
plugins {
    id("za.co.neroland.fabric")
}

// Nerospace, NeroTech and NeroSecurity, compileOnly against their public classes (compat/*Bridge); never shipped or required.
dependencies {
    for (sibling in listOf("nerospace", "nerotech", "nerosecurity", "nerocreatures")) {
        nerolandNode.siblingCompileOnly(sibling, rootProject.property("${sibling}_version").toString())
    }
}

// Client game tests (Fabric API fabric-client-gametest-api-v1), on the 26.4.1 Fabric cell only. They live in a source set
// of their own (fabric/src/gametest) that Loom runs as a second mod, so nothing of them reaches the shipped jar, and no
// build task depends on them. Server game tests stay off here: NeoForge has those.
//   ./gradlew :fabric:26.4.1:runClientGameTest      (opens a game window; pictures go to runs/trees/screenshots)
//   NEROTREES_SPEED=1 ./gradlew ...                 (only measures what five hundred trees cost)
if (nerolandNode.mc == "26.4.1") {
    (project.extensions.getByName("fabricApi") as FabricApiExtension).configureTests {
        createSourceSet.set(true)
        modId.set("nerotrees_clientgametest")
        enableGameTests.set(false)
        enableClientGameTests.set(true)
        clearRunDirectory.set(false) // prepared before the game starts
    }
    val treesRunDir = "runs/trees"
    extensions.getByType<LoomGradleExtensionAPI>().runs.matching { it.name == "clientGameTest" }.configureEach {
        runDir(treesRunDir)
        property("neroland.gallery.outDir", rootProject.file("art/gallery").absolutePath)
    }
    val prepareTreesRun = tasks.register("prepareTreesRun") {
        doLast {
            // A test run must not report to Sentry.
            val configs = file("$treesRunDir/config")
            configs.mkdirs()
            listOf("nerotrees", "nerolandcore").forEach { id ->
                val config = File(configs, "$id.properties")
                val text = if (config.exists()) config.readText(Charsets.UTF_8) else ""
                config.writeText(if (text.contains("telemetryEnabled="))
                    text.replace(Regex("""(?m)^telemetryEnabled=.*$"""), "telemetryEnabled=false")
                else
                    text + "telemetryEnabled=false\n", Charsets.UTF_8)
            }
            // OpenGL: the Vulkan backend loses the device on some drivers when a screen opens.
            val options = file("$treesRunDir/options.txt")
            val lines = if (options.exists()) options.readLines(Charsets.UTF_8) else emptyList()
            options.writeText((lines.filterNot { it.startsWith("preferredGraphicsBackend:") }
                    + "preferredGraphicsBackend:\"opengl\"").joinToString("\n", postfix = "\n"), Charsets.UTF_8)
        }
    }
    tasks.matching { it.name == "runClientGameTest" }.configureEach { dependsOn(prepareTreesRun) }
    // The pictures of the gallery (see art/gallery/README.md); opens a game window.
    tasks.register("captureGallery") {
        group = "gallery"
        description = "Opens the game (Fabric 26.4.1) and captures the gallery images into art/gallery/. Local only."
        dependsOn(prepareTreesRun, "runClientGameTest")
    }
    val captureGalleryPath = "${project.path}:captureGallery"
    gradle.taskGraph.whenReady {
        if (hasTask(captureGalleryPath)) {
            tasks.named<JavaExec>("runClientGameTest").configure {
                systemProperty("neroland.gallery.capture", "true")
            }
        }
    }

    // The Nero Mods Demo exhibit, through the real world list, picker and demo world; same rules as captureGallery.
    //   ./gradlew :fabric:26.4.1:captureDemo          (shots go to build/demo-capture/, listed in demo_shots.json)
    val demoOutDir = layout.buildDirectory.dir("demo-capture")
    tasks.register("captureDemo") {
        group = "gallery"
        description = "Opens the game (Fabric 26.4.1), builds the Nero Mods Demo world and screenshots it. Local only."
        dependsOn(prepareTreesRun, "runClientGameTest")
    }
    val captureDemoPath = "${project.path}:captureDemo"
    gradle.taskGraph.whenReady {
        if (hasTask(captureDemoPath)) {
            tasks.named<JavaExec>("runClientGameTest").configure {
                systemProperty("neroland.demo.capture", "true")
                systemProperty("neroland.demo.outDir", demoOutDir.get().asFile.absolutePath)
            }
        }
    }
}

import za.co.neroland.gradle.nerolandNode

// A NeoForge node (:neoforge:<mc>). Everything shared - ModDevGradle, common/ source, Maven publishing, Neroland
// Core, Sentry JarJar, unit tests, neoforge.mods.toml tokens, the wiki bundle, runs, ecjCheck - is
// za.co.neroland.neoforge; this file holds what NeroTrees does differently.
plugins {
    id("za.co.neroland.neoforge")
}

// Nerospace, NeroTech and NeroSecurity, compileOnly against their public classes (compat/*Bridge); never shipped or required.
dependencies {
    for (sibling in listOf("nerospace", "nerotech", "nerosecurity", "nerocreatures")) {
        nerolandNode.siblingCompileOnly(sibling, rootProject.property("${sibling}_version").toString())
    }
}

// The shared unit tests also read fixtures from common/src/test/resources.
sourceSets.test.get().resources.srcDir("${rootProject.projectDir}/common/src/test/resources")

// Server GameTests, on the 26.4.1 NeoForge cell only: a source set of its own (neoforge/src/gametest, mod id
// nerotrees_gametest) that only the gameTestServer run loads, so nothing in it reaches the shipped jar.
// Run: gradlew :neoforge:26.4.1:runGameTestServer (a failed test fails the task).
if (nerolandNode.mc == "26.4.1") {
    val gametest = sourceSets.maybeCreate("gametest").apply {
        compileClasspath += sourceSets.main.get().output + sourceSets.main.get().compileClasspath
        runtimeClasspath += sourceSets.main.get().output
    }
    neoForge {
        addModdingDependenciesTo(gametest)
        runs {
            register("gameTestServer") {
                type.set("gameTestServer")
                gameDirectory.set(file("runs/gametest"))
                systemProperty("neoforge.enabledGameTestNamespaces", "nerotrees_gametest")
            }
        }
        mods {
            register("nerotrees_gametest") {
                sourceSet(gametest)
            }
        }
    }
    neoForge.runs.configureEach {
        val run = this
        run.loadedMods.set(if (run.name == "gameTestServer")
            listOf(neoForge.mods.getByName("nerotrees"), neoForge.mods.getByName("nerotrees_gametest"))
        else
            listOf(neoForge.mods.getByName("nerotrees")))
    }
}

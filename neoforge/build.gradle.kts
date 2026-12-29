// A NeoForge node (:neoforge:<mc>). Everything shared - ModDevGradle, common/ source, Maven publishing, Neroland
// Core, Sentry JarJar, unit tests, neoforge.mods.toml tokens, the wiki bundle, runs, ecjCheck - is
// za.co.neroland.neoforge; this file holds what NeroTrees does differently.
plugins {
    id("za.co.neroland.neoforge")
}

// The shared unit tests also read fixtures from common/src/test/resources.
sourceSets.test.get().resources.srcDir("${rootProject.projectDir}/common/src/test/resources")

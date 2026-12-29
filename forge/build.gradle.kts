import za.co.neroland.gradle.nerolandNode

// A MinecraftForge node (:forge:<mc>). Everything shared - ForgeGradle, JarJar, the legacy renamer and mixin refmap,
// common/ source, Maven publishing, Neroland Core, Sentry, mods.toml tokens, the wiki bundle, runs, ecjCheck - is
// za.co.neroland.forge; this file holds what NeroTrees does differently.
plugins {
    id("za.co.neroland.forge")
}

// Nerospace, NeroTech and NeroSecurity, compileOnly against their public classes (compat/*Bridge); never shipped or required.
dependencies {
    for (sibling in listOf("nerospace", "nerotech", "nerosecurity", "nerocreatures")) {
        nerolandNode.siblingCompileOnly(sibling, rootProject.property("${sibling}_version").toString())
    }
}

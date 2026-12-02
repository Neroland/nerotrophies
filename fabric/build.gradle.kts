import net.fabricmc.loom.api.fabricapi.FabricApiExtension
import za.co.neroland.gradle.nerolandNode

// A Fabric node (:fabric:<mc>). Everything shared - Loom (loom-remap on obfuscated lines), common/ source, Maven
// publishing, Neroland Core, Sentry, fabric.mod.json tokens, the wiki bundle, the access widener, runs, ecjCheck -
// is za.co.neroland.fabric; this file holds what NeroTrophies does differently.
plugins {
    id("za.co.neroland.fabric")
}

// 26.3 only: the server game tests in fabric/src/gametest (dev-only mod nerotrophies_compliancetest, never
// packaged). `./gradlew :fabric:26.3:runGameTest`.
if (nerolandNode.mc == "26.3") {
    (project.extensions.getByName("fabricApi") as FabricApiExtension).configureTests {
        createSourceSet.set(true)
        modId.set("nerotrophies_compliancetest")
        enableGameTests.set(true)
        enableClientGameTests.set(false)
    }
}

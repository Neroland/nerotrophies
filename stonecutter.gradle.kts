import za.co.neroland.gradle.jsonMap

// Stonecutter controller: the root project's build script (Stonecutter repoints rootProject.buildFileName here).
// The shared node configuration (Java release per line, repositories, common/ processing and renames, resource
// overlays, legacy datapack rewrites, Eclipse projects) is za.co.neroland.controller; this file holds what
// NeroTrophies does differently.
plugins {
    id("za.co.neroland.controller")
}

// The version checked out in the IDE / used by a plain `build`. Switch with the generated
// `stonecutterSwitchTo<v>` tasks (or the IDE button). A string LITERAL: Stonecutter rewrites it in place on switch.
stonecutter active "26.4.1"

neroland {
    dependsOnCore = true
    // No JEI/EMI integration.
    recipeViewers = false
    wikiResources = true
    // NeoForge mods.toml uses `mandatory` below 1.20.5.
    legacyDependencyBelow = "1.20.5"
    forgeJarJarMetadataSplit = false
    // Obfuscated Fabric lines: 1.20.x shares the 1.21.1 access widener.
    fabricLegacyAccessWidener = { if (it == "1.20" || it.startsWith("1.20.")) "1.21.1.accesswidener" else "$it.accesswidener" }
    legacyItemModels = false
    // No syncModels / genAssets helpers.
    syncModels = false
    genAssetsScripts = emptyList()

    // Mechanical renames for older lines, applied after Neroland Core's baseline.
    rename("1.20.5", """(Type<(\w+)> TYPE\s*=\s*TrophyNetwork.type\(TrophyIds\.[A-Z_]+)\);""", "\$1, \$2.class);")
    rename("1.20.5", """be\.saveWithFullMetadata\(this\.level\.registryAccess\(\)\)""", "be.saveWithFullMetadata()")
    rename("1.20.5", """\.normal\(pose,""", ".normal(pose.normal(),")
    rename("1.20.5", """(context\.getItemInHand\(\)|\b(?!components\b)\w+)\.get\((ModDataComponents\.[A-Z_]+)\.get\(\)\)""", "\$2.read(\$1)")
    rename("1.20.5", """\b(\w+)\.set\((ModDataComponents\.[A-Z_]+)\.get\(\),\s*""", "\$2.write(\$1, ")
    rename("1.20.5", """\b(\w+)\.remove\((ModDataComponents\.[A-Z_]+)\.get\(\)\)""", "\$2.clear(\$1)")
    rename("1.20.5", """\bprotected (BlockState rotate|BlockState mirror|RenderShape getRenderShape|void onRemove|void onPlace|VoxelShape getShape|boolean hasAnalogOutputSignal|int getAnalogOutputSignal)\(""", "public \$1(")
    rename("1.20.5", """net\.minecraft\.network\.protocol\.common\.custom\.CustomPacketPayload(?= payload)""", "za.co.neroland.nerolandcore.network.legacy.LegacyPayload")
    rename("1.20.2", """\bAdvancementHolder\b""", "Advancement")
    rename("1.20.2", """\bholder\.id\(\)""", "holder.getId()")
    rename("1.20.2", """server\.getAdvancements\(\)\.get\(advancement\)""", "server.getAdvancements().getAdvancement(advancement)")
    rename("1.20.5", """\.getOrThrow\(\)""", ".result().orElseThrow()")
    // 1.21.11 renamed ResourceLocationArgument -> IdentifierArgument (with ResourceLocation -> Identifier).
    rename("1.21.11", """\bIdentifierArgument\b""", "ResourceLocationArgument")
    // 1.21.2 made blocks/items carry their registry key in their Properties (mandatory .setId(key)); before
    // it the method does not exist and the id comes from registration alone.
    rename("1.21.2", """\.setId\(key\)""", "")
    // --- Renames carried over from the template (generic, no class of this mod referenced) ---
    // 1.21.11 moved RenderType into renderer.rendertype and its factories into RenderTypes.
    rename("1.21.11", """import net\.minecraft\.client\.renderer\.rendertype\.RenderTypes;\r?\n""", "")
    rename("1.21.11", """net\.minecraft\.client\.renderer\.rendertype\.RenderType\b""", "net.minecraft.client.renderer.RenderType")
    rename("1.21.11", """\bRenderTypes\.(entity\w*)\(""", "RenderType.\$1(")
    // 26.1 moved CameraRenderState into renderer.state.level, and renamed GuiGraphics' centred text and outline.
    rename("26.1", """net\.minecraft\.client\.renderer\.state\.level\.CameraRenderState""", "net.minecraft.client.renderer.state.CameraRenderState")
    rename("26.1", """\bg\.centeredText\(""", "g.drawCenteredString(")
    // GuiGraphics' outline was renderOutline, except on 1.21.9-1.21.10 (submitOutline).
    rename("1.21.11", """\bg\.outline\(""", "g.submitOutline(")
    rename("1.21.9", """\bg\.submitOutline\(""", "g.renderOutline(")
    rename("26.1", """\bg\.outline\(""", "g.renderOutline(")
    // 1.21.9's authlib made GameProfile a record (name()); before it the accessor is getName().
    rename("1.21.9", """getGameProfile\(\)\.name\(\)""", "getGameProfile().getName()")
    // 1.21.11 replaced the integer permission levels with PermissionCheck; before it, ask for level 2 directly.
    rename("1.21.11", """Commands\.hasPermission\(Commands\.LEVEL_GAMEMASTERS\)\.test\((\w+)\.createCommandSourceStack\(\)\)""", "\$1.hasPermissions(Commands.LEVEL_GAMEMASTERS)")
    rename("1.21.11", """\.requires\(Commands\.hasPermission\(Commands\.LEVEL_GAMEMASTERS\)\)""", ".requires(s -> s.hasPermission(Commands.LEVEL_GAMEMASTERS))")
    // 1.21.5 renamed Entity.moveTo(x, y, z, yaw, pitch) to snapTo.
    rename("1.21.5", """\.snapTo\(""", ".moveTo(")
    // ServerPlayer.level() returns the ServerLevel from 1.21.6; before it that is serverLevel().
    rename("1.21.6", """\bServerLevel (\w+) = (\w+)\.level\(\);""", "ServerLevel \$1 = \$2.serverLevel();")
    rename("1.21.6", """\bplayer\.level\(\)\.players\(\)""", "player.serverLevel().players()")
    // 1.21.2 added Item.Properties.useBlockDescriptionPrefix(); before it a BlockItem already uses the block's name.
    rename("1.21.2", """\.useBlockDescriptionPrefix\(\)""", "")
}

// 1.20-1.20.4: the trophy block loot tables drop their copy_components functions (no data components there).
subprojects {
    if (name in listOf("1.20", "1.20.1", "1.20.2", "1.20.3", "1.20.4")) {
        tasks.withType<ProcessResources>().matching { it.name == "processResources" }.configureEach {
            val resources = this
            doLast {
                val jsonReader = groovy.json.JsonSlurper()
                project.fileTree(resources.destinationDir).matching {
                    include("data/nerotrophies/loot_tables/blocks/*.json")
                }.forEach { file ->
                    val loot = jsonMap(jsonReader.parse(file))
                    (loot["pools"] as List<*>?)?.forEach { pool ->
                        (jsonMap(pool)["entries"] as List<*>?)?.forEach { e ->
                            val functions = jsonMap(e)["functions"]
                            if (functions is MutableList<*>) {
                                functions.removeAll { (it as Map<*, *>)["function"] == "minecraft:copy_components" }
                            }
                        }
                    }
                    file.writeText(groovy.json.JsonOutput.toJson(loot), Charsets.UTF_8)
                }
            }
        }
    }
}

@file:Suppress("UnstableApiUsage")

plugins {
    kotlin("jvm") version "1.9.22"
    id("dev.architectury.loom") version "1.7-SNAPSHOT"
    id("architectury-plugin") version "3.4-SNAPSHOT"
    id("dev.kikugie.j52j") version "1.0.2"
}

val mod = ModData(project)
val loader = LoaderData(project, loom.platform.get().name.lowercase())
val minecraftVersion = MinecraftVersionData(stonecutter)
val awName = "allthetrims.accesswidener"
val jeiMinecraftVersion = findProperty("jei_minecraft_version")?.toString() ?: minecraftVersion.toString()
val emiVersion = property("emi").toString().let { if ('+' in it) it else "$it+$minecraftVersion" }

version = "${mod.version}-$loader+$minecraftVersion"
group = mod.group
base.archivesName.set(mod.name)

repositories {
    mavenCentral()
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") }
        filter { includeGroup("maven.modrinth") }
    }
    maven("https://maven.isxander.dev/releases") { content { includeGroup("dev.isxander") } }
    maven("https://maven.terraformersmc.com/") { content { includeGroup("com.terraformersmc"); includeGroup("dev.emi") } }
    maven("https://maven.shedaniel.me") { content { includeGroup("me.shedaniel"); includeGroup("me.shedaniel.cloth") } }
    maven("https://maven.blamejared.com/") { content { includeGroup("mezz.jei") } }
    maven("https://maven.enjarai.dev/mirrors/") { content { includeGroup("com.github.bawnorton.mixinsquared") } }
    maven("https://maven.fabricmc.net/") { content { includeGroup("net.fabricmc"); includeGroup("net.fabricmc.fabric-api") } }
    maven("https://maven.quiltmc.org/repository/release/") { content { includeGroup("org.quiltmc"); includeGroup("org.quiltmc.parsers") } }
    maven("https://maven.neoforged.net/releases/") { content { includeGroup("net.neoforged") } }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    modImplementation("maven.modrinth:runtimetrims:POwV8W5M") {
        exclude(group = "maven.modrinth", module = "allthetrims")
    }

    val yaclVersion = property("yacl").toString().let { if ('+' in it) it else "$it+$minecraftVersion-$loader" }
    modImplementation("dev.isxander:yet-another-config-lib:$yaclVersion")

    modCompileOnly("me.shedaniel:RoughlyEnoughItems-$loader:${property("rei")}")
    modCompileOnly("me.shedaniel.cloth:cloth-config-$loader:${property("cloth_config")}")

    modCompileOnly("dev.emi:emi-$loader:$emiVersion:api")
    modCompileOnly("dev.emi:emi-$loader:$emiVersion")

    modCompileOnly("mezz.jei:jei-$jeiMinecraftVersion-$loader-api:${property("jei")}") { isTransitive = false }
    modCompileOnly("mezz.jei:jei-$jeiMinecraftVersion-$loader:${property("jei")}") { isTransitive = false }

    modImplementation("maven.modrinth:modernfix:${property("modernfix")}")
    modImplementation("maven.modrinth:iris:${property("iris")}")
    modImplementation("maven.modrinth:sodium:${property("sodium")}")

    modRuntimeOnly("org.antlr:antlr4-runtime:4.13.1")
    modRuntimeOnly("io.github.douira:glsl-transformer:2.0.1")
    modRuntimeOnly("org.anarres:jcpp:1.4.14")
}

loom {
    accessWidenerPath.set(rootProject.file("src/main/resources/$awName"))

    runConfigs.all {
        ideConfigGenerated(true)
        runDir = "../../run"
    }

}

tasks {
    jar {
        from(rootProject.file("LICENSE"))
    }

    withType<JavaCompile> {
        options.release = minecraftVersion.javaVersion()
    }

    processResources {
        val refmap = "refmap" to "${mod.name}-$minecraftVersion-$loader-refmap.json"
        inputs.properties(refmap)

        filesMatching("allthetrims-compat.mixins.json5") {
            expand(refmap)
        }
    }
}

java {
    withSourcesJar()

    sourceCompatibility = JavaVersion.toVersion(minecraftVersion.javaVersion())
    targetCompatibility = JavaVersion.toVersion(minecraftVersion.javaVersion())
}

val buildAndCollect = tasks.register<Copy>("buildAndCollect") {
    group = "build"
    from(tasks.remapJar.get().archiveFile)
    into(rootProject.layout.buildDirectory.file("libs/${mod.version}"))
    dependsOn("build")
}

stonecutter.debug(true)
if (stonecutter.current.isActive) {
    rootProject.tasks.register("buildActive") {
        group = "project"
        dependsOn(buildAndCollect)
    }
}
stonecutter.dependency("java", minecraftVersion.javaVersion().toString())

StonecutterSwapper(stonecutter)
    .register("armour_material", "1.20.6", "ArmorMaterial", "RegistryEntry<ArmorMaterial>")
    .apply(minecraftVersion.toString())

if(loader.isFabric) {
    dependencies {
        modImplementation("net.fabricmc:fabric-loader:${loader.getVersion()}")
        modImplementation("net.fabricmc.fabric-api:fabric-api:${property("fabric_api")}+$minecraftVersion")

        include(implementation(annotationProcessor("com.github.bawnorton.mixinsquared:mixinsquared-fabric:${property("mixin_squared")}")!!)!!)

        modImplementation("com.terraformersmc:modmenu:${property("mod_menu")}")

        modCompileOnly("maven.modrinth:elytra-trims:${property("elytra_trims")}")
        modCompileOnly("maven.modrinth:show-me-your-skin:${property("show_me_your_skin")}")
        modCompileOnly("maven.modrinth:female-gender:${property("wildfire_gender")}")
        modCompileOnly("maven.modrinth:mythicmetals:${property("mythic_metals")}")
        modCompileOnly("maven.modrinth:bclib:${property("bclib")}")

        if(minecraftVersion.lessThan("1.21")) {
            modImplementation("maven.modrinth:immersive-armors:${property("immersive_armors")}+$minecraftVersion")
        }

        mappings("net.fabricmc:yarn:$minecraftVersion+build.${property("yarn_build")}:v2")
    }

    tasks {
        processResources {
            val modMetadata = mapOf(
                "version" to mod.version,
                "minecraft_dependency" to mod.minecraftDependency,
                "java" to minecraftVersion.javaVersion(),
            )

            inputs.properties(modMetadata)
            filesMatching("fabric.mod.json") { expand(modMetadata) }
        }
    }
}

if (loader.isNeoForge) {
    dependencies {
        neoForge("net.neoforged:neoforge:${loader.getVersion()}")

        compileOnly(annotationProcessor("com.github.bawnorton.mixinsquared:mixinsquared-common:0.2.0-beta.6")!!)
        implementation(include("com.github.bawnorton.mixinsquared:mixinsquared-forge:0.2.0-beta.6")!!)

        modCompileOnly("maven.modrinth:elytra-trims:${property("elytra_trims")}").stripAw(project)

        forgeRuntimeLibrary(runtimeOnly("org.quiltmc.parsers:json:${findProperty("quilt_parsers")}")!!)
        forgeRuntimeLibrary(runtimeOnly("org.quiltmc.parsers:gson:${findProperty("quilt_parsers")}")!!)
        modRuntimeOnly("curse.maven:advanced-netherite-495336:5427379")

        mappings(loom.layered {
            mappings("net.fabricmc:yarn:$minecraftVersion+build.${property("yarn_build")}:v2")
            mappings("dev.architectury:yarn-mappings-patch-neoforge:1.21+build.4")
        })
    }

    tasks {
        processResources {
            val modMetadata = mapOf(
                "version" to mod.version,
                "minecraft_dependency" to mod.minecraftDependency,
                "loader_version" to loader.getVersion()
            )

            inputs.properties(modMetadata)
            filesMatching("META-INF/neoforge.mods.toml") { expand(modMetadata) }
        }

        remapJar {
            atAccessWideners.add(awName)
        }
    }
}

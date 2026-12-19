import dev.kikugie.stonecutter.StonecutterSettings

pluginManagement {
    repositories {
        mavenCentral()
        maven("https://maven.kikugie.dev/releases/") {
            content { includeGroup("dev.kikugie.stonecutter"); includeGroup("dev.kikugie"); includeGroup("dev.kikugie.j52j") }
        }
        maven("https://maven.kikugie.dev/snapshots/") {
            content { includeGroup("dev.kikugie.stonecutter"); includeGroup("dev.kikugie"); includeGroup("dev.kikugie.j52j") }
        }
        maven("https://maven.architectury.dev") {
            content { includeGroup("dev.architectury.loom"); includeGroup("dev.architectury"); includeGroup("architectury-plugin"); includeGroup("architectury-plugin.gradle.plugin") }
        }
        maven("https://maven.fabricmc.net/") {
            content { includeGroup("net.fabricmc"); includeGroup("fabric-loom") }
        }
        maven("https://maven.minecraftforge.net/") {
            content { includeGroup("net.minecraftforge"); includeGroup("de.oceanlabs.mcp"); includeGroup("net.md-5") }
        }
        maven("https://libraries.minecraft.net/") {
            content { includeGroup("com.mojang") }
        }
        gradlePluginPortal()
    }
}

plugins {
	id("dev.kikugie.stonecutter") version "0.5-alpha.4"
}

gradle.rootProject {
	System.setProperty("rootDir", rootDir.absolutePath)
}

fun getProperty(key: String): String? {
	return settings.extra[key] as? String
}

fun getVersions(key: String): Set<String> {
	return getProperty(key)!!.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
}

val versions = mapOf(
	"fabric" to getVersions("fabric_versions"),
	"neoforge" to getVersions("neoforge_versions")
)

val sharedVersions = versions.map { entry ->
	val loader = entry.key
	entry.value.map { "$it-$loader" }
}.flatten().toSet()

extensions.configure<StonecutterSettings> {
	kotlinController = true
	centralScript = "build.gradle.kts"

	shared {
		versions(sharedVersions)
	}

	create(rootProject)
}

rootProject.name = "AllTheTrims"

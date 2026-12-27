// Built once per Minecraft version (see settings.gradle.kts): jar NAME-VERSION+MINECRAFT-fabric.jar
plugins {
    id("dev.kikugie.loom-back-compat")
}

val mc: String = sc.current.version
val modVersion = rootProject.property("mod_version").toString()
val javaVersion = if (sc.current.parsed >= "26.1") 25 else 21

version = "$modVersion+$mc-fabric"
group = "net.kinggregv.plotarmor"
base.archivesName = "plot-armor"

// The in-game check (smoketest.sh). Never part of the released jar.
val smoketest: SourceSet = sourceSets.create("smoketest") {
    compileClasspath += sourceSets["main"].output + sourceSets["main"].compileClasspath
    runtimeClasspath += sourceSets["main"].output + sourceSets["main"].runtimeClasspath
}

// The clutch check with a real game (clutchtest.sh). Never part of the released jar.
val gametest: SourceSet = sourceSets.create("gametest")

loom {
    // the mod has no client code (in singleplayer it runs in the built-in server); this keeps it that way
    splitEnvironmentSourceSets()
}

gametest.compileClasspath += sourceSets["client"].compileClasspath + sourceSets["main"].output
gametest.runtimeClasspath += sourceSets["client"].runtimeClasspath + sourceSets["main"].output

loom {
    mods {
        register("plotarmor") { sourceSet(sourceSets["main"]) }
        register("plotarmor_smoketest") { sourceSet(smoketest) }
        register("plotarmor_gametest") { sourceSet(gametest) }
    }
    runs {
        create("gametest") {
            inherit(getByName("client"))
            source(gametest)
            vmArg("-Dfabric.client.gametest")
        }
    }
    runConfigs.all {
        runDir = if (name == "gametest") "../../run/gametest-$mc" else "../../run/$mc"
        if (name != "gametest" && providers.gradleProperty("smoketest").isPresent) {
            source(smoketest)
        }
    }
}

// Maven Central answers 429 when several builds run at once, and Gradle then fails instead of
// trying another repository: every Maven Central repository (Loom adds its own) uses Google's copy.
repositories.configureEach {
    if (this is MavenArtifactRepository && url.toString().startsWith("https://repo.maven.apache.org")) {
        setUrl("https://maven-central.storage-download.googleapis.com/maven2/")
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$mc")
    loomx.applyMojangMappings()
    modImplementation("net.fabricmc:fabric-loader:${sc.properties["deps.fabric_loader"]}")
    modImplementation("net.fabricmc.fabric-api:fabric-api:${sc.properties["deps.fabric_api"]}")
}

java {
    sourceCompatibility = JavaVersion.toVersion(javaVersion)
    targetCompatibility = JavaVersion.toVersion(javaVersion)
}

tasks {
    withType<JavaCompile>().configureEach {
        options.release = javaVersion
        options.encoding = "UTF-8"
    }

    processResources {
        val props = mapOf(
            "version" to modVersion,
            "minecraft" to sc.properties["mod.mc_compat"].toString(),
            "java" to javaVersion.toString(),
        )
        props.forEach { (key, value) -> inputs.property(key, value) }
        filesMatching("fabric.mod.json") { expand(props) }
    }

    withType<Jar>().configureEach {
        from(rootProject.file("LICENSE")) { rename { "${it}_plot-armor" } }
    }
}

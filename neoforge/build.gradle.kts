import org.apache.tools.ant.filters.ReplaceTokens
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication

// Build script for the NeoForge platform (see settings.gradle)
plugins {
    `java-library`
    id("net.neoforged.moddev") version "2.0.150"
}

val minecraftVersion: String = property("neoforge_minecraft_version").toString()
val javaVersion = 25

version = "${rootProject.version}+mc.$minecraftVersion"
base.archivesName = "${rootProject.name}-NeoForge"

val commonProject: Project = evaluationDependsOn(":common")

repositories {
    mavenCentral()
    maven("https://maven.neoforged.net/releases/")
    maven("https://libraries.minecraft.net/")
    maven("https://repo.william278.net/releases/")
    maven("https://maven.impactdev.net/repository/development/")
    maven("https://jitpack.io")
    // Hosts net.kyori:event-api:5.0.0-SNAPSHOT, required by Impactor's API
    maven("https://repo.minebench.de/")
}

// Libraries Minecraft already supplies at runtime; nesting them would add duplicate modules
val providedByMinecraft = listOf(
    "com.google.code.gson" to "gson",
    "commons-io" to "commons-io",
    "org.apache.commons" to "commons-lang3",
    "org.slf4j" to "slf4j-api",
)

// Like Fabric's include, nested jars are declared explicitly rather than pulled in transitively
configurations.named("jarJar") {
    isTransitive = false
}

neoForge {
    version = property("neoforge_version").toString()

    runs {
        register("server") {
            server()
        }
    }

    mods {
        register("huskhomes") {
            sourceSet(sourceSets.main.get())
            sourceSet(commonProject.extensions.getByType<SourceSetContainer>()["main"])
        }
    }
}

dependencies {
    // Adventure platform for NeoForge, bundled as a nested jar (it also nests the Adventure API itself)
    implementation("net.kyori:adventure-platform-neoforge:${property("neoforge_adventure_platform_version")}")
    jarJar("net.kyori:adventure-platform-neoforge:${property("neoforge_adventure_platform_version")}")

    // Optional integrations, provided at runtime by the respective mods when installed
    compileOnly("net.impactdev.impactor.api:economy:${property("neoforge_impactor_api_version")}")
    compileOnly("net.luckperms:api:5.5")

    // Plain Java libraries bundled as nested jars
    fun bundledLibrary(notation: String) {
        implementation(notation) {
            providedByMinecraft.forEach { (group, module) -> exclude(group = group, module = module) }
        }
        jarJar(notation)
    }
    bundledLibrary("net.william278.toilet:toilet-common:1.1.2")
    bundledLibrary("org.apache.commons:commons-pool2:2.13.1")
    bundledLibrary("redis.clients.authentication:redis-authx-core:0.1.1-beta2")

    // Include driver deps due to no runtime dep loading support
    bundledLibrary("org.xerial:sqlite-jdbc:${property("sqlite_driver_version")}")
    bundledLibrary("com.mysql:mysql-connector-j:${property("mysql_driver_version")}")
    bundledLibrary("org.mariadb.jdbc:mariadb-java-client:${property("mariadb_driver_version")}")
    bundledLibrary("redis.clients:jedis:${property("jedis_version")}")
    bundledLibrary("com.h2database:h2:${property("h2_driver_version")}")

    // :common is merged into the mod jar (see the jar task): as a nested jar it would be a separate module
    // splitting the net.william278.huskhomes package, unable to see other mods' classes for its hooks
    implementation(project(":common")) {
        providedByMinecraft.forEach { (group, module) -> exclude(group = group, module = module) }
    }
    commonProject.configurations["api"].dependencies.forEach { dependency ->
        // MiniMessage must match the Adventure API supplied by adventure-platform-neoforge
        val providedByPlatform = (dependency.group == "net.kyori" && dependency.name == "adventure-text-minimessage")
                || providedByMinecraft.contains(dependency.group to dependency.name)
        if (!providedByPlatform) {
            jarJar(dependency)
        }
    }
    // Manually include config deps due to the way including api deps works
    bundledLibrary("de.exlll:configlib-core:4.8.1")
    bundledLibrary("org.snakeyaml:snakeyaml-engine:2.10")
    bundledLibrary("org.apache.commons:commons-text:1.15.0")

    compileOnly("org.jetbrains:annotations:26.1.0")
    compileOnly("org.projectlombok:lombok:1.18.42")
    annotationProcessor("org.projectlombok:lombok:1.18.42")
}

java {
    toolchain.languageVersion = JavaLanguageVersion.of(javaVersion)
    withSourcesJar()
    withJavadocJar()
}

tasks {
    withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.compilerArgs.addAll(listOf("-Xlint:unchecked", "-Xlint:deprecation"))
        options.release = javaVersion
    }

    javadoc {
        options.encoding = "UTF-8"
        (options as StandardJavadocDocletOptions).addStringOption("Xdoclint:none", "-quiet")
    }

    processResources {
        val tokens = rootProject.extra.properties.mapValues { it.value.toString() }
        inputs.properties(tokens)
        filesMatching(listOf("**/*.json", "**/*.yml")) {
            filter<ReplaceTokens>("beginToken" to "\${", "endToken" to "}", "tokens" to tokens)
        }

        val modTomlProperties = mapOf(
            "version" to project.version.toString(),
            "description" to rootProject.description.toString(),
            "neoforge_version_range" to project.property("neoforge_version_range").toString(),
            "neoforge_loader_version_range" to project.property("neoforge_loader_version_range").toString(),
            "neoforge_minecraft_version_range" to project.property("neoforge_minecraft_version_range").toString(),
        )
        inputs.properties(modTomlProperties)
        filesMatching("META-INF/neoforge.mods.toml") {
            expand(modTomlProperties)
        }
    }

    // The distributable mod jar, with :common merged in and its bundled libraries nested inside
    val commonJar = commonProject.tasks.named<Jar>("jar")
    jar {
        dependsOn(commonJar)
        from(commonJar.map { zipTree(it.archiveFile) }) {
            exclude("META-INF/MANIFEST.MF", "LICENSE")
        }
        from(rootProject.file("LICENSE"))
        destinationDirectory = rootProject.layout.projectDirectory.dir("target")
        archiveClassifier = ""
    }

    named<Jar>("sourcesJar") {
        destinationDirectory = rootProject.layout.projectDirectory.dir("target")
    }

    named<Jar>("javadocJar") {
        destinationDirectory = rootProject.layout.projectDirectory.dir("target")
    }

    clean {
        delete(rootProject.layout.projectDirectory.dir("target"))
    }
}

// Publications live on the root project, which holds the Maven repositories
rootProject.extensions.configure<PublishingExtension> {
    publications.register<MavenPublication>("mavenJavaNeoForge") {
        groupId = "net.william278.huskhomes"
        artifactId = "huskhomes-neoforge"
        version = "${rootProject.version}+$minecraftVersion"
        artifact(tasks.named("jar"))
        artifact(tasks.named("sourcesJar"))
        artifact(tasks.named("javadocJar"))
    }
}

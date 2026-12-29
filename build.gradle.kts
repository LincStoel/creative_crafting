plugins {
    id("java-library")
    id("net.neoforged.moddev") version "2.0.148"
}

version = property("mod_version") as String
group = property("mod_group_id") as String

base {
    archivesName = property("mod_id") as String
}

java.toolchain.languageVersion = JavaLanguageVersion.of(21)

// GameTests, run with runGameTestServer, and the screenshots run. Not part of the mod's jar.
val gametest: SourceSet = sourceSets.create("gametest") {
    compileClasspath += sourceSets.main.get().compileClasspath + sourceSets.main.get().output
    runtimeClasspath += sourceSets.main.get().runtimeClasspath + sourceSets.main.get().output
}

neoForge {
    enable {
        version = property("neo_version") as String
        // Run the original Minecraft classes instead of recompiled sources: recompiling renumbers
        // lambdas, which breaks other mods' mixins in dev runs.
        isDisableRecompilation = true
    }

    parchment {
        mappingsVersion = property("parchment_mappings_version") as String
        minecraftVersion = property("parchment_minecraft_version") as String
    }

    addModdingDependenciesTo(sourceSets.test.get())

    mods {
        register(property("mod_id") as String) {
            sourceSet(sourceSets.main.get())
            sourceSet(gametest)
        }
    }

    runs {
        register("client") {
            client()
            gameDirectory = layout.projectDirectory.dir("run")
        }
        register("server") {
            server()
            gameDirectory = layout.projectDirectory.dir("run-server")
            programArgument("--nogui")
        }
        // Runs every GameTest, then exits with the number that failed.
        register("gameTestServer") {
            type = "gameTestServer"
            sourceSet = gametest
            gameDirectory = layout.projectDirectory.dir("run-gametest")
            systemProperty("neoforge.enabledGameTestNamespaces", property("mod_id") as String)
        }
        // Takes the screenshots in src/gametest's ScreenshotTour, into run-screenshots/screenshots, then quits.
        register("screenshots") {
            client()
            sourceSet = gametest
            gameDirectory = layout.projectDirectory.dir("run-screenshots")
            systemProperty("creative_crafting.screenshots", "true")
            programArguments.addAll("--width", "1280", "--height", "720")
        }
        configureEach {
            systemProperty("forge.logging.markers", "REGISTRIES")
            logLevel = org.slf4j.event.Level.DEBUG
        }
    }
}

repositories {
    mavenCentral()
    // Mods published on Modrinth, as maven.modrinth:<project slug>:<version number>.
    exclusiveContent {
        forRepository { maven("https://api.modrinth.com/maven") { name = "Modrinth" } }
        filter { includeGroup("maven.modrinth") }
    }
    exclusiveContent {
        forRepository { maven("https://maven.blamejared.com") { name = "JEI" } }
        filter { includeGroup("mezz.jei"); includeGroup("net.mezzdev.config") }
    }
}

// Create, whose jar bundles the libraries its classes refer to (loaded from there at runtime).
val createMod: Configuration by configurations.creating { isTransitive = false }

dependencies {
    createMod("maven.modrinth:create:${property("create_version")}")
    implementation("maven.modrinth:create:${property("create_version")}") { isTransitive = false }
    compileOnly(files(createMod.files.map { jar -> zipTree(jar).matching { include("META-INF/jarjar/*.jar") } }))

    // Optional for players, but always there in dev runs.
    val jei = "mezz.jei:jei-${property("minecraft_version")}-neoforge"
    compileOnly("$jei-api:${property("jei_version")}")
    runtimeOnly("$jei:${property("jei_version")}") { isTransitive = false }
    runtimeOnly("net.mezzdev.config:mezz_config-${property("minecraft_version")}-neoforge:${property("mezz_config_version")}") {
        isTransitive = false
    }
    compileOnly("maven.modrinth:kubejs:${property("kubejs_version")}") { isTransitive = false }
    compileOnly("maven.modrinth:rhino:${property("rhino_version")}") { isTransitive = false }
    runtimeOnly("maven.modrinth:kubejs:${property("kubejs_version")}") { isTransitive = false }
    runtimeOnly("maven.modrinth:kubejs-create:${property("kubejs_create_version")}") { isTransitive = false }
    runtimeOnly("maven.modrinth:rhino:${property("rhino_version")}") { isTransitive = false }

    testImplementation(platform("org.junit:junit-bom:6.0.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

// The scripts that KubeJsTests checks.
val copyGametestScripts by tasks.registering(Sync::class) {
    from("src/gametest/kubejs/server_scripts")
    into("run-gametest/kubejs/server_scripts")
}

tasks.named("runGameTestServer") {
    dependsOn(copyGametestScripts)
}

val modMetadataProperties = listOf(
    "minecraft_version",
    "minecraft_version_range",
    "neo_version",
    "neo_version_range",
    "loader_version_range",
    "create_version_range",
    "kubejs_create_version_range",
    "mod_id",
    "mod_name",
    "mod_license",
    "mod_version",
    "mod_authors",
    "mod_description",
).associateWith { project.property(it) as String }

val generateModMetadata by tasks.registering(ProcessResources::class) {
    val replaceProperties = modMetadataProperties
    inputs.properties(replaceProperties)
    expand(replaceProperties)
    from("src/main/templates")
    into("build/generated/sources/modMetadata")
}

sourceSets.main.get().resources.srcDir(generateModMetadata)
neoForge.ideSyncTask(generateModMetadata)

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.jar {
    from("LICENSE")
}

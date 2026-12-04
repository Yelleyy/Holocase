plugins { java }

repositories {
    mavenCentral()
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.3.build.273-stable")
}

java { toolchain.languageVersion.set(JavaLanguageVersion.of(25)) }

tasks.processResources {
    filesMatching("plugin.yml") { expand("version" to project.version) }
}

tasks.jar {
    archiveFileName.set("HoloCase.jar")
    // build/libs by default; pass -PdeployDir=/path/to/server/plugins to drop the jar straight into a server
    destinationDirectory.set(file(providers.gradleProperty("deployDir").orElse("build/libs").get()))
}

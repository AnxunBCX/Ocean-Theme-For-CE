plugins {
    java
}

group = "dev.hmclce"
version = "1.0.0"
description = "JavaFX and Mixin based Ocean Theme plugin for HMCL CE"

repositories {
    mavenCentral()
    maven("https://repo.spongepowered.org/repository/maven-public/")
}

val hmclJarPath = providers.gradleProperty("hmclJar")
    .orElse(providers.environmentVariable("HMCL_JAR"))
    .orNull
val hmclJar = hmclJarPath?.let(::file)?.takeIf { it.isFile }
    ?: error("Set HMCL_JAR or -PhmclJar to a built HMCL CE JAR")

dependencies {
    compileOnly(files(hmclJar))
    compileOnly("org.openjfx:javafx-base:21.0.8:win")
    compileOnly("org.openjfx:javafx-graphics:21.0.8:win")
    compileOnly("org.openjfx:javafx-controls:21.0.8:win")
    compileOnly("org.spongepowered:mixin:0.8.7")
    annotationProcessor("org.spongepowered:mixin:0.8.7:processor")
    compileOnly("org.jetbrains:annotations:26.1.0")

    testImplementation(files(hmclJar))
    testImplementation("org.openjfx:javafx-base:21.0.8:win")
    testImplementation("org.openjfx:javafx-graphics:21.0.8:win")
    testImplementation("org.openjfx:javafx-controls:21.0.8:win")
    testImplementation("org.junit.jupiter:junit-jupiter:6.0.1")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(17)
    options.encoding = "UTF-8"
    options.compilerArgs.add("-proc:none")
}

tasks.withType<AbstractArchiveTask>().configureEach {
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

tasks.processResources {
    exclude("**/.omc/**", "**/.claude/**")
}

tasks.test {
    useJUnitPlatform()
    // JavaFX is consumed as plain classpath jars, so silence the unnamed-module warning path
    // and keep the toolkit alive between test methods.
    systemProperty("javafx.animation.fullspeed", "false")
    testLogging {
        events("passed", "failed", "skipped")
        showExceptions = true
        showCauses = true
        showStackTraces = true
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

tasks.jar {
    archiveBaseName.set("ocean-theme-for-ce")
    from("LICENSE") {
        into("META-INF")
    }
    from("NOTICE") {
        into("META-INF")
    }
    from("THIRD-PARTY-LICENSES") {
        into("THIRD-PARTY-LICENSES")
    }
}

tasks.register<Zip>("packageNpl") {
    dependsOn(tasks.jar)
    archiveFileName.set("dev.hmclce.oceantheme-v${project.version}.npl")
    destinationDirectory.set(layout.buildDirectory.dir("npl"))
    from("plugin.json")
    from("icon.svg")
    from("LICENSE")
    from("NOTICE")
    from("THIRD-PARTY-LICENSES") {
        into("THIRD-PARTY-LICENSES")
    }
    into("libs") {
        from(tasks.jar)
    }
}

tasks.test {
    dependsOn(tasks.named("packageNpl"))
}

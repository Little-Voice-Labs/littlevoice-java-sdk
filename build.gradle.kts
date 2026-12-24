import java.util.zip.ZipFile

plugins {
    `java-library`
    `maven-publish`
}

group = "com.littlevoicelabs"
version = "0.1.0"
description = "Java SDK for the Little Voice API, which scores children's speech."

repositories {
    mavenCentral()
}

dependencies {
    api("com.fasterxml.jackson.core:jackson-databind:2.18.2")

    testImplementation(platform("org.junit:junit-bom:5.11.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    withSourcesJar()
    withJavadocJar()
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(17)
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xlint:all", "-Xlint:-serial"))
}

tasks.javadoc {
    (options as StandardJavadocDocletOptions).apply {
        encoding = "UTF-8"
        addStringOption("Xdoclint:all,-missing", "-quiet")
    }
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("passed", "skipped", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

// examples/ compiles against the library. `./gradlew quickstart` scores the bundled sample;
// add --args="ship.wav ship" to score your own recording.
val examples by sourceSets.creating {
    java.srcDir("examples")
    compileClasspath += sourceSets.main.get().output + sourceSets.main.get().runtimeClasspath
    runtimeClasspath += output + compileClasspath
}

tasks.register<JavaExec>("quickstart") {
    description = "Runs examples/Quickstart.java on the bundled sample, or on --args=\"<audio> <text>\"."
    group = "application"
    classpath = examples.runtimeClasspath
    mainClass.set("Quickstart")
}

// The bundled sample recordings must ship inside the jar.
val verifySamplesInJar by tasks.registering {
    description = "Checks that the jar contains the bundled sample recordings."
    group = "verification"
    val jarFile = tasks.jar.flatMap { it.archiveFile }
    inputs.file(jarFile)
    doLast {
        val names = ZipFile(jarFile.get().asFile).use { zip ->
            zip.entries().asSequence().map { it.name }.toSet()
        }
        for (sample in listOf("word", "reading", "explanation")) {
            val entry = "com/littlevoicelabs/samples/$sample.ogg"
            check(entry in names) { "$entry is missing from ${jarFile.get().asFile.name}" }
        }
    }
}

tasks.check {
    dependsOn(tasks.named("compileExamplesJava"))
    dependsOn(verifySamplesInJar)
}

publishing {
    publications {
        create<MavenPublication>("maven") {
            artifactId = "littlevoice"
            from(components["java"])
            pom {
                name.set("Little Voice Java SDK")
                description.set(project.description)
                url.set("https://littlevoicelabs.com")
                licenses {
                    license {
                        name.set("MIT License")
                        url.set("https://opensource.org/licenses/MIT")
                    }
                }
                developers {
                    developer {
                        id.set("littlevoicelabs")
                        name.set("Little Voice Labs")
                        organization.set("Little Voice Labs")
                        organizationUrl.set("https://littlevoicelabs.com")
                    }
                }
                scm {
                    url.set("https://github.com/Little-Voice-Labs/littlevoice-java-sdk")
                    connection.set("scm:git:https://github.com/Little-Voice-Labs/littlevoice-java-sdk.git")
                    developerConnection.set("scm:git:ssh://git@github.com/Little-Voice-Labs/littlevoice-java-sdk.git")
                }
                issueManagement {
                    system.set("GitHub")
                    url.set("https://github.com/Little-Voice-Labs/littlevoice-java-sdk/issues")
                }
            }
        }
    }
}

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

// examples/ compiles against the library; run with: ./gradlew quickstart --args="ship.wav ship"
val examples by sourceSets.creating {
    java.srcDir("examples")
    compileClasspath += sourceSets.main.get().output + sourceSets.main.get().runtimeClasspath
    runtimeClasspath += output + compileClasspath
}

tasks.register<JavaExec>("quickstart") {
    description = "Runs examples/Quickstart.java. Pass the audio path and text with --args."
    group = "application"
    classpath = examples.runtimeClasspath
    mainClass.set("Quickstart")
}

tasks.check {
    dependsOn(tasks.named("compileExamplesJava"))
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
                // TODO: add <licenses> once the owner chooses a license.
                // TODO: add <developers> and <scm> before publishing to Maven Central.
            }
        }
    }
}

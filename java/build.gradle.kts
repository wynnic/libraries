plugins {
    `java-library`
    `maven-publish`
}

group = "com.wynnic"
version = "0.0.0"

val oldestGson = "com.google.code.gson:gson:2.10"
val newestGson = "com.google.code.gson:gson:2.15.0"

repositories {
    mavenCentral()
}

val writer = sourceSets.create("writer")
val withNewestGson = configurations.create("withNewestGson") {
    extendsFrom(configurations.testImplementation.get(), configurations.testRuntimeOnly.get())
}

dependencies {
    compileOnly(oldestGson)
    "writerImplementation"(oldestGson)
    testImplementation(oldestGson)
    testImplementation(writer.output)
    testImplementation("org.junit.jupiter:junit-jupiter:6.1.3")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:6.1.3")
    withNewestGson(newestGson)
}

tasks.withType<JavaCompile>().configureEach {
    options.release = 17
    options.encoding = "UTF-8"
    options.compilerArgs.addAll(listOf("-Xlint:all,-serial", "-Werror"))
}

tasks.processResources {
    val version = version.toString()
    inputs.property("version", version)
    filesMatching("fabric.mod.json") { expand("version" to version) }
}

java {
    withSourcesJar()
    withJavadocJar()
}

tasks.javadoc {
    (options as StandardJavadocDocletOptions).addBooleanOption("Xdoclint:all,-missing", true)
}

tasks.withType<Jar>().configureEach {
    from("../LICENSE") { into("META-INF") }
}

tasks.jar {
    manifest.attributes("Automatic-Module-Name" to "${project.group}", "FMLModType" to "LIBRARY")
}

tasks.withType<Test>().configureEach {
    val asksTheRealApi = name == "real"
    useJUnitPlatform { if (asksTheRealApi) includeTags("real") else excludeTags("real") }
    systemProperty("library", "${project.name}-java/$version")
    dependsOn(tasks.jar)
    systemProperty("jar", tasks.jar.get().archiveFile.get().asFile.path)
    inputs.file("README.md")
    inputs.dir("../cases")
    inputs.dir("../descriptions")
    inputs.dir("src/main/java")
    testLogging.exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
}

val testWithNewestGson = tasks.register<Test>("testWithNewestGson") {
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().output + sourceSets.main.get().output + withNewestGson
}

tasks.register<Test>("real") {
    description = "Asks the real API and the real files a few times."
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().runtimeClasspath
    outputs.upToDateWhen { false }
}

publishing {
    repositories {
        maven {
            name = "folder"
            url = uri(layout.buildDirectory.dir("repo"))
        }
    }
    publications.create<MavenPublication>("library") {
        from(components["java"])
        pom {
            val repository = "github.com/wynnic/libraries"
            name = project.name
            description = "Territories, guilds, worlds and more of Wynncraft, now and in the past. Wynnic is an unofficial community project. It isn't made or run by Wynncraft."
            url = "https://$repository"
            licenses {
                license {
                    name = "MIT"
                    url = "https://opensource.org/license/mit"
                }
            }
            developers {
                developer {
                    name = project.name
                    url = "https://$repository"
                }
            }
            scm {
                connection = "scm:git:https://$repository.git"
                developerConnection = "scm:git:https://$repository.git"
                url = "https://$repository"
            }
        }
    }
}

tasks.check {
    dependsOn(testWithNewestGson)
}

tasks.register<JavaExec>("types") {
    description = "Writes the types again from the API's description."
    classpath = writer.runtimeClasspath
    mainClass = "${project.group}.WriteTypes"
}

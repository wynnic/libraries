plugins {
    `java-library`
}

version = "0.0.0"

val oldestGson = "com.google.code.gson:gson:2.10.1"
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

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
    systemProperty("library", "${project.name}-java/$version")
    inputs.dir("../cases")
    inputs.dir("../descriptions")
    inputs.dir("src/main/java")
    testLogging.exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
}

val testWithNewestGson = tasks.register<Test>("testWithNewestGson") {
    testClassesDirs = sourceSets.test.get().output.classesDirs
    classpath = sourceSets.test.get().output + sourceSets.main.get().output + withNewestGson
}

tasks.check {
    dependsOn(testWithNewestGson)
}

tasks.register<JavaExec>("types") {
    description = "Writes the types again from the API's description."
    classpath = writer.runtimeClasspath
    mainClass = "placeholder.WriteTypes"
}

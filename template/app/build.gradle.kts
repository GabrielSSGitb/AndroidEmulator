import org.gradle.api.tasks.bundling.AbstractArchiveTask
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose)
    application
}

// Everything the app is: UI, domain and data. :emulator depends on this module and only
// hosts the AppRoot() function inside a phone frame.
dependencies {
    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

// The "console" runnable: runs the domain with no UI at all. Handy for exercising
// business rules quickly, without booting the emulator.
application {
    mainClass.set("__PACKAGE__.MainKt")
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM___JDK__)
    }
}

java {
    sourceCompatibility = JavaVersion.VERSION___JDK__
    targetCompatibility = JavaVersion.VERSION___JDK__
}

// Compose publishes the same artifact through more than one path (runtime-saveable, for
// one). Without this, distZip/distTar from the application plugin stop with
// "... is a duplicate".
tasks.withType<AbstractArchiveTask>().configureEach {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(__JDK__)
    options.encoding = "UTF-8"
}

// The environment (dev/prod) arrives through -PappEnv, which ./run fills in.
//
// Note the name: inside a JavaExec block, `environment` is the task's own property (the
// process environment map), and it would win over a local val with that name - the app
// would silently always start in dev.
val appEnv = providers.gradleProperty("appEnv").getOrElse("dev")
val appArguments = providers.gradleProperty("appArgs").getOrElse("")
val configDir = rootProject.layout.projectDirectory.dir("config").asFile.absolutePath
val projectRoot = rootProject.layout.projectDirectory.asFile

tasks.withType<JavaExec>().configureEach {
    systemProperty("app.env", appEnv)
    systemProperty("app.configDir", configDir)
    systemProperty("file.encoding", "UTF-8")
    workingDir = projectRoot
    if (appArguments.isNotBlank()) args(appArguments.split(" ").filter { it.isNotBlank() })
}

tasks.withType<Test>().configureEach {
    useJUnit()
    systemProperty("app.env", "test")
    systemProperty("app.configDir", configDir)
    testLogging { events("passed", "skipped", "failed") }
}

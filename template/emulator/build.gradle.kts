import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose)
}

// The __PROJECT_NAME__ emulator: a Compose Desktop window that draws a phone frame and
// runs the real :app UI inside it.
dependencies {
    implementation(project(":app"))
    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.coroutines.swing)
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

tasks.withType<JavaCompile>().configureEach {
    options.release.set(__JDK__)
    options.encoding = "UTF-8"
}

// `appEnv`, not `environment`: inside the exec blocks that name belongs to the task.
val appEnv = providers.gradleProperty("appEnv").getOrElse("dev")
val appArguments = providers.gradleProperty("appArgs").getOrElse("")
val configDir = rootProject.layout.projectDirectory.dir("config").asFile.absolutePath
val projectRoot = rootProject.layout.projectDirectory.asFile

compose.desktop {
    application {
        mainClass = "__PACKAGE__.emulator.EmulatorMainKt"
        jvmArgs += listOf(
            "-Dapp.env=$appEnv",
            "-Dapp.configDir=$configDir",
            "-Dfile.encoding=UTF-8",
        )
        // Skiko loads a native library; from JDK 22 on that prints a warning to stderr.
        if (JavaVersion.current() >= JavaVersion.VERSION_22) {
            jvmArgs += "--enable-native-access=ALL-UNNAMED"
        }
        if (appArguments.isNotBlank()) {
            args += appArguments.split(" ").filter { it.isNotBlank() }
        }

        nativeDistributions {
            packageName = "__PROJECT_SLUG__"
            packageVersion = "__VERSION__"
        }
    }
}

tasks.withType<JavaExec>().configureEach {
    workingDir = projectRoot
}

// Root of __PROJECT_NAME__. Plugins are declared here and applied in the modules.
plugins {
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.compose) apply false
}

allprojects {
    group = "__PACKAGE__"
    version = "__VERSION__"
}

// ./gradlew cleanAll  -> wipes build/ in every module
tasks.register<Delete>("cleanAll") {
    group = "build"
    description = "Deletes the build directory of every module."
    delete(rootProject.layout.buildDirectory)
    subprojects.forEach { delete(it.layout.buildDirectory) }
}

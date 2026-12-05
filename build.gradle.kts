plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.compose) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.kmp) apply false
}

// Keep generated artifacts outside a potentially synced Documents checkout.
// A checkout-specific key prevents different working copies from sharing build outputs.
val checkoutKey = rootDir.absolutePath.hashCode().toUInt().toString(16)
val buildRoot = gradle.gradleUserHomeDir.resolve("kbzhu-diary/builds/$checkoutKey")
layout.buildDirectory.set(buildRoot.resolve("root"))
subprojects {
    layout.buildDirectory.set(buildRoot.resolve(name))
}

tasks.register("printBuildPaths") {
    group = "help"
    description = "Prints the external build directory for each module."
    doLast {
        subprojects.forEach { logger.lifecycle("${it.path}: ${it.layout.buildDirectory.get().asFile}") }
    }
}

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import com.android.build.api.dsl.Lint

plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    kotlin("plugin.serialization") version libs.versions.kotlin apply false
    alias(libs.plugins.kotlinAndroid) apply false
}

val ktlintClasspath by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
}

dependencies {
    ktlintClasspath(libs.ktlint.cli)
}

val ktlintPatterns =
    listOf(
        "**/*.kt",
        "**/*.kts",
        "!**/build/**",
        "!**/.gradle/**",
        "!**/generated/**",
    )

tasks.register<JavaExec>("ktlintCheck") {
    group = "verification"
    description = "Checks Kotlin source files and Gradle scripts with ktlint."
    classpath = ktlintClasspath
    mainClass.set("com.pinterest.ktlint.Main")
    workingDir = rootDir
    args("--relative")
    args(ktlintPatterns)
}

tasks.register<JavaExec>("ktlintFormat") {
    group = "formatting"
    description = "Formats Kotlin source files and Gradle scripts with ktlint."
    classpath = ktlintClasspath
    mainClass.set("com.pinterest.ktlint.Main")
    workingDir = rootDir
    jvmArgs("--add-opens=java.base/java.lang=ALL-UNNAMED")
    args("--relative", "-F")
    args(ktlintPatterns)
}

val configureAndroidLint: Lint.() -> Unit = {
    abortOnError = true
    warningsAsErrors = false
    htmlReport = true
    xmlReport = true
}

subprojects {
    pluginManager.withPlugin("com.android.application") {
        extensions.configure<ApplicationExtension> {
            lint(configureAndroidLint)
        }
    }
    pluginManager.withPlugin("com.android.library") {
        extensions.configure<LibraryExtension> {
            lint(configureAndroidLint)
        }
    }
}

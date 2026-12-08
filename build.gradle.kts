plugins {
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.kotlinxSerialization) apply false
}

// Lockfiles pin every resolved version and feed OSV-Scanner in CI. Refresh after bumping: ./gradlew lockDependencies
// Dev-only tools (not shipped) stay unlocked so their own deps don't flag the app.
val unlockedTools = setOf("ktlint", "androidLintTool")
allprojects {
    dependencyLocking { lockAllConfigurations() }
    configurations.matching { it.name in unlockedTools }.configureEach {
        resolutionStrategy.deactivateDependencyLocking()
    }
}

tasks.register("lockDependencies") {
    description = "Rewrite gradle.lockfile for every project (run with --write-locks)"
    dependsOn(allprojects.map { "${it.path.removeSuffix(":")}:dependencies" })
}

val ktlint =
    configurations.create("ktlint") {
        attributes {
            attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
            attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
            attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
            attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
            attribute(
                TargetJvmEnvironment.TARGET_JVM_ENVIRONMENT_ATTRIBUTE,
                objects.named(TargetJvmEnvironment.STANDARD_JVM),
            )
        }
    }

dependencies {
    ktlint(libs.ktlint.cli)
}

val ktlintSources = listOf("**/src/**/*.kt", "**/*.kts", "!**/build/**")

tasks.register<JavaExec>("ktlintCheck") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description = "Check Kotlin code style"
    classpath = ktlint
    mainClass.set("io.github.ktlint.core.Main")
    jvmArgs("--sun-misc-unsafe-memory-access=allow")
    args(ktlintSources)
}

tasks.register<JavaExec>("ktlintFormat") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description = "Format Kotlin code style"
    classpath = ktlint
    mainClass.set("io.github.ktlint.core.Main")
    jvmArgs("--sun-misc-unsafe-memory-access=allow")
    args(listOf("-F") + ktlintSources)
}

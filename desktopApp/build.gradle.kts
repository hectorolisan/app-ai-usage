import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    compilerOptions { jvmTarget = JvmTarget.JVM_17 }
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    implementation(projects.shared)
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.kotlinx.datetime)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.server.cio)
    testImplementation(kotlin("test"))
}

compose.desktop {
    application {
        mainClass = "dev.hectorolisan.aiusage.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "AI Usage"
            packageVersion = (findProperty("appVersion") as String?) ?: "1.0.0"
            description = "Track AI coding agents usage"
            vendor = "hectorolisan"
            licenseFile.set(rootProject.file("LICENSE"))
            windows {
                iconFile.set(project.file("icons/icon.ico"))
                menuGroup = "AI Usage"
                upgradeUuid = "8b0c1f7e-4f3a-4b8e-9d2c-6a1e5f7c3b21"
            }
            macOS { iconFile.set(project.file("icons/icon.icns")) }
            linux { iconFile.set(project.file("icons/icon.png")) }
        }
    }
}

import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

dependencies {
    implementation(projects.shared)

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
    implementation(libs.compose.components.resources)
    implementation(libs.koin.core)
}

tasks.withType<JavaExec>().configureEach {
    jvmArgs("--enable-native-access=ALL-UNNAMED")
}

compose.desktop {
    application {
        mainClass = "de.wobilix.mytimetagging.MainKt"
        jvmArgs("--enable-native-access=ALL-UNNAMED")

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Exe, TargetFormat.Deb)
            packageName = libs.versions.app.name.get()
            packageVersion = libs.versions.app.versionName.get()

            modules("java.sql", "java.prefs", "java.desktop", "jdk.crypto.ec", "jdk.unsupported", "java.instrument", "java.management", "jdk.charsets")

            includeAllModules = false

            buildTypes.release.proguard {
                isEnabled.set(false)
            }
            
            linux {
                iconFile.set(project.file("icon.png"))
            }
            macOS {
                iconFile.set(project.file("icon.icns"))
            }
            windows {
                iconFile.set(project.file("icon.ico"))
                jvmArgs("-Xmx512M")
                shortcut = true
                menu = true
            }
        }
    }
}
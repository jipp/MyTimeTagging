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
}

compose.desktop {
    application {
        mainClass = "de.wobilix.mytimetagging.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Exe, TargetFormat.Deb)
            packageName = libs.versions.app.name.get()
            packageVersion = libs.versions.app.versionName.get()

            modules("java.sql", "java.prefs", "java.desktop", "jdk.crypto.ec")

            includeAllModules = true
            
            linux {
                iconFile.set(project.file("icon.png"))
            }
            macOS {
                iconFile.set(project.file("icon.png"))
            }
            windows {
                iconFile.set(project.file("icon.png"))
                jvmArgs("-Xmx2G")
            }
        }
    }
}
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.sqldelight)
    alias(libs.plugins.buildkonfig)
}

compose.resources {
    publicResClass = true
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }
    iosArm64()
    iosSimulatorArm64()

    val appleTargets = listOf(iosArm64(), iosSimulatorArm64())
    appleTargets.forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = false
            linkerOpts("-lsqlite3")
            export(libs.sqldelight.driver.native)
        }
    }
    
    jvm()
    
    android {
       namespace = "de.wobilix.mytimetagging.shared"
       compileSdk = libs.versions.android.compileSdk.get().toInt()
       minSdk = libs.versions.android.minSdk.get().toInt()
    
       compilerOptions {
           jvmTarget = JvmTarget.JVM_11
       }
       androidResources {
           enable = true
       }
       withHostTest {
           isIncludeAndroidResources = true
       }
    }
    
    sourceSets {
        androidMain.dependencies {
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.sqldelight.driver.android)
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.documentfile)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.koin.android)
        }
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.materialIconsCore)
            implementation(libs.compose.materialIconsExtended)
            implementation(libs.compose.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
            implementation(libs.sqldelight.coroutines.extensions)
            implementation(libs.kotlinx.serialization.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.client.core)
            implementation(libs.ktor.client.content.negotiation)
            implementation(libs.ktor.serialization.kotlinx.json)
            implementation(libs.compose.adaptive)
            implementation(libs.compose.adaptive.layout)
            implementation(libs.compose.adaptive.navigation)
            implementation(libs.compose.adaptive.navigation.suite)
            implementation(libs.koin.core)
            implementation(libs.koin.compose)
            implementation(libs.koin.compose.viewmodel)
            implementation(libs.navigation.compose)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        iosMain.dependencies {
            api(libs.sqldelight.driver.native)
            implementation(libs.ktor.client.darwin)
        }
        jvmMain.dependencies {
            implementation(libs.sqldelight.driver.jvm)
            implementation(libs.ktor.client.cio)
            implementation(libs.slf4j.simple)
        }
        jvmTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutinesTest)
            implementation(libs.sqldelight.driver.jvm)
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}

sqldelight {
    databases {
        create("TimeTaggingDatabase") {
            packageName.set("de.wobilix.mytimetagging.db")
            version = 3
        }
    }
}

buildkonfig {
    packageName = "de.wobilix.mytimetagging"
    objectName = "BuildKonfig"

    val localProperties = Properties().apply {
        val file = rootProject.file("local.properties")
        if (file.exists()) load(file.inputStream())
    }

    defaultConfigs {
        buildConfigField(com.codingfeline.buildkonfig.compiler.FieldSpec.Type.STRING, "APP_NAME", libs.versions.app.name.get())
        buildConfigField(com.codingfeline.buildkonfig.compiler.FieldSpec.Type.STRING, "VERSION_NAME", libs.versions.app.versionName.get())
        buildConfigField(com.codingfeline.buildkonfig.compiler.FieldSpec.Type.INT, "VERSION_CODE", libs.versions.app.versionCode.get())
        val githubRepo = localProperties.getProperty("github.repo", "")
        val githubToken = localProperties.getProperty("github.token", "")

        if (githubRepo.isBlank() || githubToken.isBlank()) {
            logger.warn("WARNING: 'github.repo' or 'github.token' is missing in local.properties. Feedback features will be disabled.")
        }

        buildConfigField(com.codingfeline.buildkonfig.compiler.FieldSpec.Type.STRING, "GITHUB_REPO", githubRepo)
        buildConfigField(com.codingfeline.buildkonfig.compiler.FieldSpec.Type.STRING, "GITHUB_TOKEN", githubToken)
    }
}

tasks.register("syncIosVersion") {
    description = ""
    val versionName = libs.versions.app.versionName.get()
    val versionCode = libs.versions.app.versionCode.get()
    val configFile = rootProject.file("iosApp/Configuration/Config.xcconfig")

    inputs.property("versionName", versionName)
    inputs.property("versionCode", versionCode)
    outputs.file(configFile)

    doLast {
        if (configFile.exists()) {
            val lines = configFile.readLines().map { line ->
                when {
                    line.startsWith("CURRENT_PROJECT_VERSION=") -> "CURRENT_PROJECT_VERSION=$versionCode"
                    line.startsWith("MARKETING_VERSION=") -> "MARKETING_VERSION=$versionName"
                    else -> line
                }
            }
            configFile.writeText(lines.joinToString("\n") + "\n")
        }
    }
}

tasks.matching { it.name == "embedAndSignAppleFrameworkForXcode" }.configureEach {
    dependsOn("syncIosVersion")
}

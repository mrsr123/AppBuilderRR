package com.appbuilderrr.app.data

/**
 * Generates a complete, compilable Kotlin + Jetpack Compose Android project
 * ready for GitHub Actions Gradle compilation.
 */
object AndroidProjectTemplate {

    fun buildProjectFiles(
        appName: String,
        packageName: String,
        mainActivityCode: String
    ): Map<String, String> {
        val safePackage = sanitizePackageName(packageName)
        val packagePath = safePackage.replace('.', '/')
        val safeAppName = appName.trim().ifEmpty { "MyGeneratedApp" }
        val artifactSlug = safeAppName.replace(Regex("[^A-Za-z0-9_-]"), "")
            .ifEmpty { "GeneratedApp" }

        return linkedMapOf(
            "settings.gradle.kts" to settingsGradle(artifactSlug),
            "build.gradle.kts" to rootBuildGradle(),
            "gradle.properties" to gradleProperties(),
            "gradle/libs.versions.toml" to versionCatalog(),
            "app/build.gradle.kts" to appBuildGradle(safePackage),
            "app/proguard-rules.pro" to "-keepattributes *Annotation*\n",
            "app/src/main/AndroidManifest.xml" to androidManifest(),
            "app/src/main/res/values/strings.xml" to stringsXml(safeAppName),
            "app/src/main/res/values/themes.xml" to themesXml(),
            "app/src/main/java/$packagePath/MainActivity.kt" to mainActivityCode,
            ".github/workflows/build-apk.yml" to githubWorkflow(artifactSlug)
        )
    }

    fun sanitizePackageName(raw: String): String {
        val cleaned = raw.trim().lowercase()
            .replace(Regex("[^a-z0-9.]"), "")
            .split('.')
            .filter { it.isNotEmpty() }
            .map { segment ->
                if (segment.first().isDigit()) "a$segment" else segment
            }
        return if (cleaned.size >= 2) cleaned.joinToString(".") else "com.rr.generatedapp"
    }

    private fun settingsGradle(projectName: String) = """
        pluginManagement {
            repositories {
                google {
                    content {
                        includeGroupByRegex("com\\.android.*")
                        includeGroupByRegex("com\\.google.*")
                        includeGroupByRegex("androidx.*")
                    }
                }
                mavenCentral()
                gradlePluginPortal()
            }
        }

        dependencyResolutionManagement {
            repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
            repositories {
                google()
                mavenCentral()
            }
        }

        rootProject.name = "$projectName"
        include(":app")
    """.trimIndent() + "\n"

    private fun rootBuildGradle() = """
        plugins {
            alias(libs.plugins.android.application) apply false
            alias(libs.plugins.kotlin.android) apply false
            alias(libs.plugins.kotlin.compose) apply false
        }
    """.trimIndent() + "\n"

    private fun gradleProperties() = """
        org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
        android.useAndroidX=true
        kotlin.code.style=official
        android.nonTransitiveRClass=true
    """.trimIndent() + "\n"

    private fun versionCatalog() = """
        [versions]
        agp = "8.7.3"
        kotlin = "2.0.21"
        coreKtx = "1.15.0"
        lifecycleRuntimeKtx = "2.8.7"
        activityCompose = "1.9.3"
        composeBom = "2024.12.01"
        coroutines = "1.9.0"

        [libraries]
        androidx-core-ktx = { group = "androidx.core", name = "core-ktx", version.ref = "coreKtx" }
        androidx-lifecycle-runtime-ktx = { group = "androidx.lifecycle", name = "lifecycle-runtime-ktx", version.ref = "lifecycleRuntimeKtx" }
        androidx-activity-compose = { group = "androidx.activity", name = "activity-compose", version.ref = "activityCompose" }
        androidx-compose-bom = { group = "androidx.compose", name = "compose-bom", version.ref = "composeBom" }
        androidx-ui = { group = "androidx.compose.ui", name = "ui" }
        androidx-ui-graphics = { group = "androidx.compose.ui", name = "ui-graphics" }
        androidx-ui-tooling-preview = { group = "androidx.compose.ui", name = "ui-tooling-preview" }
        androidx-material3 = { group = "androidx.compose.material3", name = "material3" }
        androidx-material-icons-extended = { group = "androidx.compose.material", name = "material-icons-extended" }
        kotlinx-coroutines-android = { group = "org.jetbrains.kotlinx", name = "kotlinx-coroutines-android", version.ref = "coroutines" }

        [plugins]
        android-application = { id = "com.android.application", version.ref = "agp" }
        kotlin-android = { id = "org.jetbrains.kotlin.android", version.ref = "kotlin" }
        kotlin-compose = { id = "org.jetbrains.kotlin.plugin.compose", version.ref = "kotlin" }
    """.trimIndent() + "\n"

    private fun appBuildGradle(packageName: String) = """
        plugins {
            alias(libs.plugins.android.application)
            alias(libs.plugins.kotlin.android)
            alias(libs.plugins.kotlin.compose)
        }

        android {
            namespace = "$packageName"
            compileSdk = 35

            defaultConfig {
                applicationId = "$packageName"
                minSdk = 26
                targetSdk = 35
                versionCode = 1
                versionName = "1.0.0"
            }

            buildTypes {
                release {
                    isMinifyEnabled = false
                    proguardFiles(
                        getDefaultProguardFile("proguard-android-optimize.txt"),
                        "proguard-rules.pro"
                    )
                }
            }

            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }

            kotlinOptions {
                jvmTarget = "17"
            }

            buildFeatures {
                compose = true
            }
        }

        dependencies {
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.lifecycle.runtime.ktx)
            implementation(libs.androidx.activity.compose)
            implementation(platform(libs.androidx.compose.bom))
            implementation(libs.androidx.ui)
            implementation(libs.androidx.ui.graphics)
            implementation(libs.androidx.ui.tooling.preview)
            implementation(libs.androidx.material3)
            implementation(libs.androidx.material.icons.extended)
            implementation(libs.kotlinx.coroutines.android)
        }
    """.trimIndent() + "\n"

    private fun androidManifest() = """
        <?xml version="1.0" encoding="utf-8"?>
        <manifest xmlns:android="http://schemas.android.com/apk/res/android">
            <uses-permission android:name="android.permission.INTERNET" />
            <application
                android:allowBackup="true"
                android:label="@string/app_name"
                android:supportsRtl="true"
                android:theme="@style/Theme.GeneratedApp">
                <activity
                    android:name=".MainActivity"
                    android:exported="true"
                    android:windowSoftInputMode="adjustResize">
                    <intent-filter>
                        <action android:name="android.intent.action.MAIN" />
                        <category android:name="android.intent.category.LAUNCHER" />
                    </intent-filter>
                </activity>
            </application>
        </manifest>
    """.trimIndent() + "\n"

    private fun stringsXml(appName: String): String {
        val escaped = appName
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
        return """
            <resources>
                <string name="app_name">$escaped</string>
            </resources>
        """.trimIndent() + "\n"
    }

    private fun themesXml() = """
        <resources>
            <style name="Theme.GeneratedApp" parent="android:Theme.Material.NoActionBar" />
        </resources>
    """.trimIndent() + "\n"

    private fun githubWorkflow(artifactSlug: String) = """
        name: Build Native APK

        on:
          push:
            branches: [ main, master ]
          workflow_dispatch:

        jobs:
          build:
            runs-on: ubuntu-latest

            steps:
              - name: Checkout repository
                uses: actions/checkout@v4

              - name: Set up JDK 17
                uses: actions/setup-java@v4
                with:
                  java-version: '17'
                  distribution: 'temurin'

              - name: Setup Gradle
                uses: gradle/actions/setup-gradle@v4
                with:
                  gradle-version: '8.10.2'

              - name: Accept Android SDK Licenses
                run: yes | "${'$'}ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --licenses > /dev/null 2>&1 || true

              - name: Build Debug APK
                run: gradle assembleDebug --no-daemon

              - name: Upload Debug APK
                uses: actions/upload-artifact@v4
                with:
                  name: $artifactSlug-debug-apk
                  path: app/build/outputs/apk/debug/*.apk
    """.trimIndent() + "\n"
}

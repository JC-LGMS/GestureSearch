// SPDX-FileCopyrightText: 2026 Jean-Cyril Poiraud <jclgms@gmail.com>
// SPDX-License-Identifier: AGPL-3.0-only
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

/*
 * Version automatique (même principe que PressIA) : l'empreinte de `app/src/main` + ce script
 * est comparée à `sourceHash` dans `version.properties`. Si elle a changé, la version mineure
 * (0.x) et `versionCode` sont incrémentés avant la lecture par `defaultConfig`.
 * Un incrément = une évolution terminée, pas une compilation : tant que `version.properties`
 * porte un incrément non commité, la version est conservée. L'empreinte est réécrite à chaque
 * build.
 */
val versionFile = rootProject.file("version.properties")
val versionProps = Properties().apply {
    if (versionFile.exists()) versionFile.inputStream().use { load(it) }
}

fun versionFileIsDirty(): Boolean = try {
    val proc = ProcessBuilder("git", "diff", "--quiet", "HEAD", "--", versionFile.name)
        .directory(rootDir)
        .redirectErrorStream(true)
        .start()
    proc.inputStream.readBytes()
    proc.waitFor() == 1
} catch (e: Exception) {
    false
}

val sourceHash = run {
    val md = MessageDigest.getInstance("SHA-256")
    val base = projectDir
    fileTree(base) {
        include("src/main/**")
        include("build.gradle.kts")
    }.files.sortedBy { it.relativeTo(base).invariantSeparatorsPath }.forEach { f ->
        val path = f.relativeTo(base).invariantSeparatorsPath
        md.update(path.toByteArray(Charsets.UTF_8))
        md.update(0.toByte())
        md.update(f.readBytes())
        md.update(0.toByte())
    }
    md.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
}
val storedSourceHash = versionProps.getProperty("sourceHash", "")
var appVersionCode = versionProps.getProperty("versionCode", "1").toIntOrNull() ?: 1
var appVersionName = versionProps.getProperty("versionName", "0.1")
val sourcesChanged = storedSourceHash.isNotBlank() && storedSourceHash != sourceHash
if (sourcesChanged) {
    if (versionFileIsDirty()) {
        logger.lifecycle(
            "GestureSearch : sources modifiées, version $appVersionName ($appVersionCode) conservée " +
                "(incrément en attente de commit)"
        )
    } else {
        appVersionCode += 1
        val parts = appVersionName.split(".").map { it.toIntOrNull() ?: 0 }.toMutableList()
        while (parts.size < 2) parts += 0
        parts[1] += 1
        appVersionName = parts.take(2).joinToString(".")
        logger.lifecycle("GestureSearch : modification terminée, nouvelle version $appVersionName ($appVersionCode)")
    }
}
if (storedSourceHash != sourceHash ||
    versionProps.getProperty("versionName") != appVersionName ||
    versionProps.getProperty("versionCode") != appVersionCode.toString()
) {
    versionFile.writeText(
        "versionCode=$appVersionCode\nversionName=$appVersionName\nsourceHash=$sourceHash\n",
        Charsets.UTF_8
    )
}

/** Signature release séparée de la clé debug : identifiants dans `keystore.properties` (ignoré par git). */
val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

android {
    namespace = "fr.jeancyrilp.gesturesearch"
    compileSdk = 37

    defaultConfig {
        applicationId = "fr.jeancyrilp.gesturesearch"
        minSdk = 26
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystoreProperties.isNotEmpty()) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Signature debug par défaut (`~/.android/debug.keystore`), distincte de la release.
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (keystoreProperties.isNotEmpty()) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

// Nommage des APK comme dans PressIA : GestureSearch-<version>-<variante>-<date>.apk,
// par une copie dédiée à chaque variante (sans déplacer l'APK d'origine).
fun registerRenameTask(taskName: String, variant: String, apk: String) {
    tasks.register(taskName) {
        group = "build"
        description = "Renomme l'APK $variant en GestureSearch-<version>-$variant-<date>.apk"
        onlyIf {
            tasks.named("assemble${variant.replaceFirstChar { it.uppercase() }}").get().state.failure == null
        }
        doLast {
            val date = SimpleDateFormat("yyyyMMdd", Locale.getDefault()).format(Date())
            val source = layout.buildDirectory.file("outputs/apk/$variant/$apk").get().asFile
            if (source.exists()) {
                source.copyTo(
                    source.parentFile.resolve("GestureSearch-${appVersionName}-$variant-$date.apk"),
                    overwrite = true
                )
            }
        }
    }
}
registerRenameTask("renameDebugApk", "debug", "app-debug.apk")
registerRenameTask("renameReleaseApk", "release", "app-release.apk")
afterEvaluate {
    tasks.named("assembleRelease") { finalizedBy("renameReleaseApk") }
    tasks.named("assembleDebug") { finalizedBy("renameDebugApk") }
}
tasks.configureEach {
    if (name == "packageRelease") {
        doFirst {
            if (keystoreProperties.isEmpty()) {
                throw GradleException(
                    "keystore.properties manquant : la release serait non signée. " +
                        "Restaurer le fichier et la clé de signature release avant de construire."
                )
            }
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")
    implementation("com.google.mlkit:digital-ink-recognition:19.0.0")

    testImplementation("junit:junit:4.13.2")

    androidTestImplementation("androidx.test.ext:junit:1.3.0")
    androidTestImplementation("androidx.test:runner:1.8.0-alpha04")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.8.0-alpha04")
    androidTestImplementation("androidx.test.espresso:espresso-idling-resource:3.8.0-alpha04")
    androidTestImplementation(platform("androidx.compose:compose-bom:2026.09.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

fun localProp(key: String, defaultValue: String): String {
    return (localProps.getProperty(key) ?: System.getenv(key) ?: defaultValue)
        .replace("\"", "\\\"")
}

base {
    archivesName.set("PaperNote")
}

android {
    namespace = "com.papernote.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.papernote.app"
        minSdk = 28
        targetSdk = 35
        versionCode = 2
        versionName = "1.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables {
            useSupportLibrary = true
        }

        buildConfigField("String", "APPWRITE_ENDPOINT", "\"${localProp("APPWRITE_ENDPOINT", "https://sgp.cloud.appwrite.io/v1")}\"")
        buildConfigField("String", "APPWRITE_PROJECT_ID", "\"${localProp("APPWRITE_PROJECT_ID", "6b240224000dc7317422")}\"")
        buildConfigField("String", "APPWRITE_DATABASE_ID", "\"${localProp("APPWRITE_DATABASE_ID", "papernote_db")}\"")
        buildConfigField("String", "APPWRITE_FOLDERS_COLLECTION_ID", "\"${localProp("APPWRITE_FOLDERS_COLLECTION_ID", "folders")}\"")
        buildConfigField("String", "APPWRITE_NOTES_COLLECTION_ID", "\"${localProp("APPWRITE_NOTES_COLLECTION_ID", "notes")}\"")
        buildConfigField("String", "APPWRITE_BUCKET_ID", "\"${localProp("APPWRITE_BUCKET_ID", "note_attachments")}\"")
    }

    signingConfigs {
        create("release") {
            val keystoreFile = file("papernote.jks")
            if (keystoreFile.exists()) {
                storeFile = keystoreFile
                storePassword = localProp("KEYSTORE_PASSWORD", "PaperNote2026!")
                keyAlias = localProp("KEY_ALIAS", "papernote")
                keyPassword = localProp("KEY_PASSWORD", "PaperNote2026!")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            if (file("papernote.jks").exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            versionNameSuffix = "-debug"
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
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/DEPENDENCIES"
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
    arg("room.incremental", "true")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)

    implementation(libs.datastore.preferences)
    implementation(libs.work.runtime.ktx)
    implementation(libs.biometric)
    implementation(libs.coil.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.appwrite.sdk)

    testImplementation(libs.junit)
    debugImplementation(libs.androidx.compose.ui.tooling)
}

afterEvaluate {
    tasks.named("assembleRelease").configure {
        doLast {
            val releaseDir = layout.buildDirectory.dir("outputs/apk/release").get().asFile
            val targetApk = releaseDir.resolve("PaperNote.apk")
            val sourceApk = releaseDir.listFiles()
                ?.firstOrNull { it.extension == "apk" && it.name != "PaperNote.apk" && !it.name.contains("unsigned") }
                ?: releaseDir.listFiles()?.firstOrNull { it.extension == "apk" && it.name != "PaperNote.apk" }
            if (sourceApk != null && sourceApk.exists()) {
                sourceApk.copyTo(targetApk, overwrite = true)
                println("Copied release APK to: ${targetApk.absolutePath} (${targetApk.length()} bytes)")
            } else if (!targetApk.exists()) {
                throw GradleException("Release APK not found in ${releaseDir.absolutePath}")
            }
        }
    }

    tasks.named("assembleDebug").configure {
        doLast {
            val debugDir = layout.buildDirectory.dir("outputs/apk/debug").get().asFile
            val targetApk = debugDir.resolve("PaperNote-debug.apk")
            val sourceApk = debugDir.listFiles()
                ?.firstOrNull { it.extension == "apk" && it.name != "PaperNote-debug.apk" }
            if (sourceApk != null && sourceApk.exists()) {
                sourceApk.copyTo(targetApk, overwrite = true)
                println("Copied debug APK to: ${targetApk.absolutePath} (${targetApk.length()} bytes)")
            }
        }
    }
}

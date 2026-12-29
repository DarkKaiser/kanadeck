plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt.android)
}

val appVersionCode = 1
val appVersionName = "1.0.0"

android {
    namespace = "com.darkkaiser.kanadeck"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.darkkaiser.kanadeck"
        minSdk = 26
        targetSdk = 35
        versionCode = appVersionCode
        versionName = appVersionName

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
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

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.hilt.navigation.compose)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

fun registerNamedApkTask(
    taskName: String,
    buildType: String,
    assembleTaskName: String
) {
    val apkDir = layout.buildDirectory.dir("outputs/apk/$buildType")
    val namedApkFileName = "${rootProject.name}-v${appVersionName}-b${appVersionCode}.apk"

    val copyTask = tasks.register(taskName) {
        group = "build"
        description = "Copies the generated $buildType APK to $namedApkFileName."
        doLast {
            val outputDir = apkDir.get().asFile
            val sourceApk = listOf(
                outputDir.resolve("app-$buildType.apk"),
                outputDir.resolve("app-$buildType-unsigned.apk")
            ).firstOrNull { it.exists() }

            if (sourceApk == null) {
                logger.warn("Source APK not found in: ${outputDir.absolutePath}")
                return@doLast
            }

            val targetApk = outputDir.resolve(namedApkFileName)
            sourceApk.copyTo(targetApk, overwrite = true)
            println("Named APK created: ${targetApk.absolutePath}")
        }
    }

    tasks.matching { it.name == assembleTaskName }.configureEach {
        finalizedBy(copyTask)
    }
}

registerNamedApkTask(
    taskName = "createNamedDebugApk",
    buildType = "debug",
    assembleTaskName = "assembleDebug"
)

registerNamedApkTask(
    taskName = "createNamedReleaseApk",
    buildType = "release",
    assembleTaskName = "assembleRelease"
)

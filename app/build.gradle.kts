plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.room)
    alias(libs.plugins.aboutlibraries)
    alias(libs.plugins.detekt)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.kover)
}

android {
    namespace = "com.waveskein"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.waveskein"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // The release key stays outside the repository, its path is in ~/.gradle/gradle.properties.
    // scripts/build-release.ps1 asks for the password. Without it other builds work and a release is not signed.
    val releaseKey = providers.gradleProperty("waveskein.storeFile").orNull
    val releasePassword = providers.gradleProperty("waveskein.storePassword").orNull
    if (releaseKey != null && releasePassword != null) {
        signingConfigs.create("release") {
            storeFile = file(releaseKey)
            storePassword = releasePassword
            keyAlias = providers.gradleProperty("waveskein.keyAlias").get()
            keyPassword = providers.gradleProperty("waveskein.keyPassword").getOrElse(releasePassword)
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            optimization {
                enable = true
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    androidResources {
        generateLocaleConfig = true
    }

    bundle {
        language {
            // The language can be changed in the app, so every copy needs all of them.
            enableSplit = false
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

/** Puts the published list of hidden stations into the app, for the time before the first download. */
abstract class CopyHiddenStations : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val list: RegularFileProperty

    @get:OutputDirectory
    abstract val assets: DirectoryProperty

    @TaskAction
    fun copy() {
        list.get().asFile.copyTo(assets.file("blocked-stations.json").get().asFile, overwrite = true)
    }
}

val copyHiddenStations = tasks.register<CopyHiddenStations>("copyHiddenStations") {
    list = rootProject.layout.projectDirectory.file("docs/blocked-stations.json")
}

androidComponents.onVariants { variant ->
    variant.sources.assets?.addGeneratedSourceDirectory(copyHiddenStations, CopyHiddenStations::assets)
}

room {
    schemaDirectory("$projectDir/schemas")
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
}

ktlint {
    version = libs.versions.ktlint
}

kover {
    reports {
        filters {
            excludes {
                // Generated code.
                classes(
                    "*_Impl*",
                    "*_Factory*",
                    "*_MembersInjector",
                    "*_HiltModules*",
                    "*_GeneratedInjector",
                    "*.Hilt_*",
                    "*.BuildConfig",
                    "*.ComposableSingletons*",
                    "hilt_aggregated_deps.*",
                    "dagger.hilt.internal.*",
                )
                annotatedBy("dagger.Module")
                // Screens are checked on a device, and those tests are not counted here.
                classes(
                    "com.waveskein.presentation.*Kt",
                    "com.waveskein.presentation.*Kt$*",
                    "com.waveskein.MainActivity*",
                )
            }
        }
        verify.rule { minBound(50) }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)

    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)
    implementation(libs.kotlinx.coroutines.android)

    implementation(libs.retrofit)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.exoplayer.hls)
    implementation(libs.androidx.media3.session)
    constraints {
        implementation(libs.guava) {
            because("Media3 brings a version affected by GHSA-xxph-c9ww-hj94")
        }
    }

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.coil.svg)

    implementation(libs.aboutlibraries.core)

    implementation(libs.timber)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4.accessibility)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

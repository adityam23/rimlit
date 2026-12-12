import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.detekt)
}

android {
    namespace = "app.rimlit"
    //noinspection GradleDependency -- staying on 36 until the android-37 platform is adopted
    compileSdk = 36

    defaultConfig {
        applicationId = "app.rimlit"
        minSdk = 29
        //noinspection OldTargetApi -- staying on 36 until the android-37 platform is adopted
        targetSdk = 36
        // Both are literals: F-Droid reads them from this file with a regex and never runs Gradle. versionCode is
        // major × 10000 + minor × 100 + patch of versionName, so every release installs as an update.
        versionCode = 300
        versionName = "0.3.0"
        val (major, minor, patch) = versionName!!.split('.').map(String::toInt)
        check(versionCode == major * 10_000 + minor * 100 + patch) {
            "versionCode $versionCode doesn't match versionName $versionName: bump both together"
        }
    }

    // AGP otherwise adds a list of the dependencies, encrypted for Google Play, to the APK's signing block. Nobody
    // else can read it, so F-Droid's scanner rejects an APK that carries it.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    // Release signing comes only from environment variables (GitHub secrets in CI); nothing secret lives
    // in the repo. Without them, release builds are simply unsigned.
    val releaseKeystore = providers.environmentVariable("RELEASE_KEYSTORE_PATH").orNull
    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = providers.environmentVariable("RELEASE_KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("RELEASE_KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("RELEASE_KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // AGP otherwise writes the git revision into the APK, for Play's crash tooling. It depends on how the
            // source was checked out (a worktree has none), which would break the build's reproducibility.
            vcsInfo.include = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    lint {
        // Never published to Play (F-Droid and GitHub only) — its battery-optimization policy doesn't apply.
        disable += "BatteryLife"
    }

    buildFeatures {
        compose = true
    }

    packaging {
        // The androidx libraries' small native parts are packaged as they ship. AGP otherwise strips them with
        // whatever NDK the machine has, or not at all without one, so the APK would depend on where it was built.
        jniLibs.keepDebugSymbols += "**/*.so"
    }

    testOptions {
        unitTests.all {
            // The state machine's model check holds every reachable state as a packed code, and its parallel search
            // keeps a level's temporaries alive (72 M states fit in 3 GB, 57 M not in 2 GB); its inputs must never be
            // trimmed to fit.
            it.maxHeapSize = providers.gradleProperty("testMaxHeap").getOrElse("3g")
        }
    }
}

// Static analysis on top of Android Lint: code smells, Compose misuse and official-style formatting.
// Runs with `gradle check` and in CI; the project's overrides live in config/detekt/detekt.yml.
detekt {
    buildUponDefaultConfig.set(true)
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    parallel.set(true)
    // `gradle :app:detektMain -PdetektAutoCorrect` rewrites fixable formatting findings in place.
    autoCorrect.set(providers.gradleProperty("detektAutoCorrect").isPresent)
}

// The copy-paste detector: fails on any run of 30 or more Kotlin tokens repeated in main or test sources.
// Runs with `gradle check` and in CI; a real copy is fixed by sharing it, never by raising the threshold.
val cpd: Configuration by configurations.creating
val cpdCheck by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Fails on Kotlin code copied in main or test sources."
    classpath = cpd
    mainClass.set("net.sourceforge.pmd.cli.PmdCli")
    val sources = listOf("src/main/java", "src/test/java").map(::file)
    inputs.files(sources)
    args("cpd", "--language", "kotlin", "--minimum-tokens", "30")
    sources.forEach { args("--dir", it.path) }
}
tasks.named("check") { dependsOn(cpdCheck) }

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_11)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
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
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.palette.ktx)

    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test.junit)
    // The real org.json for JVM tests of the settings' JSON; the app uses the platform's.
    testImplementation(libs.org.json)

    detektPlugins(libs.detekt.rules.ktlint.wrapper)
    detektPlugins(libs.compose.rules.detekt)

    cpd(libs.pmd.cli)
    cpd(libs.pmd.kotlin)
}

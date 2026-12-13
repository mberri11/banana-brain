import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    // AGP 9 built-in Kotlin: no Kotlin Android plugin here.
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.roborazzi)
}

// ---------------------------------------------------------------------------------------------
// local.properties (never committed). Read by key only; values are never logged.
// ---------------------------------------------------------------------------------------------
val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.isFile) file.inputStream().use { load(it) }
}

fun localProp(key: String): String? = localProps.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }

// Google's public demo ad ids (https://developers.google.com/admob/android/test-ads). Only the
// formats LOGIC uses: app-open (23f), anchored adaptive banner (16), interstitial (11c), rewarded.
val demoAdIds = mapOf(
    "appId" to "ca-app-pub-3940256099942544~3347511713",
    "appOpen" to "ca-app-pub-3940256099942544/9257395921",
    "banner" to "ca-app-pub-3940256099942544/9214589741",
    "interstitial" to "ca-app-pub-3940256099942544/1033173712",
    "rewarded" to "ca-app-pub-3940256099942544/5224354917",
)

// Gradle property, default true: demo ads. When false, release builds read
// bananabrain.admob.{appId,appOpen,interstitial,rewarded,banner} from local.properties
// (values never logged). Debug builds always use the demo ids.
val useTestAds: Boolean = providers.gradleProperty("bananabrain.useTestAds")
    .map { it.trim().toBoolean() }
    .getOrElse(true)

val releaseAdIds: Map<String, String> =
    if (useTestAds) demoAdIds else demoAdIds.keys.associateWith { localProp("bananabrain.admob.$it") ?: "" }

/** local.properties keys a release build without test ads still needs (names only). */
val missingAdKeys: List<String> =
    if (useTestAds) emptyList() else demoAdIds.keys.map { "bananabrain.admob.$it" }.filter { localProp(it) == null }

fun String.asBuildConfigString(): String = "\"" + replace("\\", "\\\\").replace("\"", "\\\"") + "\""

// Release signing: only when all four values exist; otherwise release stays unsigned.
val signingKeys = listOf(
    "bananabrain.storeFile",
    "bananabrain.storePassword",
    "bananabrain.keyAlias",
    "bananabrain.keyPassword",
)
val hasReleaseSigning = signingKeys.all { localProp(it) != null }

/** The AdMob app id (manifest) and the ad unit ids (BuildConfig) of one build type. */
fun com.android.build.api.dsl.ApplicationBuildType.adConfig(ids: Map<String, String>, testAds: Boolean) {
    manifestPlaceholders["admobAppId"] = ids.getValue("appId")
    buildConfigField("boolean", "USE_TEST_ADS", testAds.toString())
    buildConfigField("String", "APP_OPEN_AD_UNIT_ID", ids.getValue("appOpen").asBuildConfigString())
    buildConfigField("String", "BANNER_AD_UNIT_ID", ids.getValue("banner").asBuildConfigString())
    buildConfigField("String", "INTERSTITIAL_AD_UNIT_ID", ids.getValue("interstitial").asBuildConfigString())
    buildConfigField("String", "REWARDED_AD_UNIT_ID", ids.getValue("rewarded").asBuildConfigString())
}

android {
    namespace = "com.simobr.bananabrain"
    // API 37, minor 2 (platform android-37.2): Compose BOM 2026.12.00 needs compileSdk >= 37.1.
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.simobr.bananabrain"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(localProp("bananabrain.storeFile")!!)
                storePassword = localProp("bananabrain.storePassword")
                keyAlias = localProp("bananabrain.keyAlias")
                keyPassword = localProp("bananabrain.keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            // Debug builds always use Google's demo ads.
            adConfig(demoAdIds, testAds = true)
        }
        release {
            adConfig(releaseAdIds, testAds = useTestAds)
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("release")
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

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { test ->
                // Robolectric SDK 36 needs JDK 21. Resolved by Gradle toolchains: no machine path.
                test.javaLauncher.set(
                    javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) },
                )
            }
        }
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    sourceSets {
        // GoldenTest reads tools/ref/banana_golden.json straight from the reference model's folder:
        // regenerating the golden needs no copy step.
        getByName("test") {
            resources.directories.add(rootProject.file("tools/ref").path)
        }
        // MigrationTestHelper reads the exported Room schemas from assets. Robolectric unit tests
        // only see the debug variant's merged assets (test-source-set assets are not merged), so
        // the schemas go into debug assets. Release never carries them.
        getByName("debug") {
            assets.directories.add(file("schemas").path)
        }
    }
}

// Room exports every schema version to app/schemas/ (committed). Every schema change needs a migration.
class RoomSchemaArgProvider(
    @get:InputDirectory @get:PathSensitive(PathSensitivity.RELATIVE) val schemaDir: File,
) : CommandLineArgumentProvider {
    override fun asArguments(): Iterable<String> = listOf("room.schemaLocation=${schemaDir.path}")
}

ksp {
    arg(RoomSchemaArgProvider(file("schemas").apply { mkdirs() }))
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

// ---------------------------------------------------------------------------------------------
// content/ (repo root, source of truth) -> app/src/main/assets/content/ before assets merge.
// ---------------------------------------------------------------------------------------------
val copyContent = tasks.register<Sync>("copyContent") {
    description = "Copies repo-root content/ into app/src/main/assets/content/."
    from(rootProject.layout.projectDirectory.dir("content"))
    into(layout.projectDirectory.dir("src/main/assets/content"))
}

tasks.named("preBuild") { dependsOn(copyContent) }

// ---------------------------------------------------------------------------------------------
// Release guard: demo ads can never ship, and real ads need every key. Runs before any release
// work (assembleRelease, bundleRelease). Prints key names only, never values.
// ---------------------------------------------------------------------------------------------
val checkReleaseAds = tasks.register("checkReleaseAds") {
    description = "Fails a release build that would ship demo ads or lacks an ad key."
    val testAds = useTestAds
    val missing = missingAdKeys
    doLast {
        if (testAds) {
            throw GradleException("release build with test ads: set bananabrain.useTestAds=false (real ids from local.properties).")
        }
        if (missing.isNotEmpty()) {
            throw GradleException("local.properties is missing ${missing.joinToString()} (needed when bananabrain.useTestAds=false).")
        }
    }
}
tasks.configureEach {
    if (name == "preReleaseBuild") dependsOn(checkReleaseAds)
}
tasks.configureEach {
    if (name.startsWith("merge") && name.endsWith("Assets")) dependsOn(copyContent)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.browser)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.process)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.navigation.compose)
    ksp(libs.hilt.compiler)
    ksp(libs.kotlin.metadata.jvm)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore)
    implementation(libs.kotlinx.serialization.json)

    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)

    implementation(libs.play.services.ads)
    implementation(libs.ump)

    testImplementation(libs.junit)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.compiler)
    kspTest(libs.kotlin.metadata.jvm)
    testImplementation(libs.androidx.room.testing)
}

import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
import java.util.Properties

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.roborazzi)
  alias(libs.plugins.secrets)
  // alias(libs.plugins.google.services)
}

// Release signing can come from environment variables (CI), Gradle properties
// (~/.gradle/gradle.properties), or the git-ignored local.properties file:
//   RELEASE_STORE_FILE, RELEASE_STORE_PASSWORD, RELEASE_KEY_ALIAS, RELEASE_KEY_PASSWORD
// Set all four or none.
val localProperties = Properties().apply {
    val localFile = rootProject.file("local.properties")
    if (localFile.exists()) {
        localFile.inputStream().use(::load)
    }
}

fun readSecret(key: String): String? = sequenceOf(
    providers.environmentVariable(key).orNull,
    providers.gradleProperty(key).orNull,
    localProperties.getProperty(key),
).firstOrNull { !it.isNullOrBlank() }
    ?.trim()
    ?.removeSurrounding("\"")
    ?.removeSurrounding("'")
    ?.takeIf { it.isNotBlank() }

val signingKeys = listOf(
    "RELEASE_STORE_FILE",
    "RELEASE_STORE_PASSWORD",
    "RELEASE_KEY_ALIAS",
    "RELEASE_KEY_PASSWORD",
)

val releaseSigning: Map<String, String> = signingKeys.mapNotNull { key ->
    readSecret(key)?.let { key to it }
}.toMap()
val releaseSigningComplete = releaseSigning.size == signingKeys.size

// Only tasks that actually package a release need signing. Unit tests, lint and
// compilation for the release variant must keep working without a keystore.
// Match by prefix + "Release" so flavored tasks (e.g. assembleProdRelease) work too.
val releasePackagingPrefixes =
    Regex("^(assemble|bundle|package|install|publish|sign)", RegexOption.IGNORE_CASE)
val requestedTasks = gradle.startParameter.taskNames.map { it.substringAfterLast(':') }
val requiresReleaseSigning = requestedTasks.any { task ->
    task.contains("Release", ignoreCase = true) && releasePackagingPrefixes.containsMatchIn(task)
}

// Android Studio's "Generate Signed Bundle / APK" wizard injects its own signing
// configuration, so do not block it when RELEASE_* is not configured.
val hasInjectedSigning = providers.gradleProperty("android.injected.signing.store.file").isPresent

if (!hasInjectedSigning) {
    val missingKeys = signingKeys - releaseSigning.keys
    if (releaseSigning.isNotEmpty() && missingKeys.isNotEmpty()) {
        val message = "Incomplete release signing config. Missing: $missingKeys"
        if (requiresReleaseSigning) {
            error("$message. Configure all four RELEASE_* values (see local.properties.example).")
        } else {
            logger.warn("$message (ignored for this build)")
        }
    }
    if (requiresReleaseSigning && releaseSigning.isEmpty()) {
        error(
            "Release signing is not configured. Set ${signingKeys.joinToString()} as environment " +
                "variables, Gradle properties, or entries in local.properties. " +
                "See local.properties.example.",
        )
    }
}


android {
  namespace = "com.ehan.widgetapp"
  compileSdk = 35

  defaultConfig {
    applicationId = "com.ehan.widgetapp"
    minSdk = 24
    targetSdk = 35
    versionCode = 1
    versionName = "1.0"

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  signingConfigs {
        if (releaseSigningComplete) {
            create("release") {
                // Also resolve relative paths against the repository root.
                storeFile = rootProject.file(releaseSigning.getValue("RELEASE_STORE_FILE"))
                storePassword = releaseSigning.getValue("RELEASE_STORE_PASSWORD")
                keyAlias = releaseSigning.getValue("RELEASE_KEY_ALIAS")
                keyPassword = releaseSigning.getValue("RELEASE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            if (!providers.gradleProperty("noDebugSuffix").isPresent) {
                applicationIdSuffix = ".debug"
                versionNameSuffix = "-debug"
                // Launcher label override lives in app/src/debug/res/values/strings.xml.
            }
        }

        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.findByName("release")
        }
    }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  implementation(libs.converter.moshi)
  implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  implementation(libs.firebase.appcheck.recaptcha)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation(libs.logging.interceptor)
  implementation(libs.moshi.kotlin)
  implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  testImplementation(libs.roborazzi)
  testImplementation(libs.roborazzi.compose)
  testImplementation(libs.roborazzi.junit.rule)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  "ksp"(libs.moshi.kotlin.codegen)
}

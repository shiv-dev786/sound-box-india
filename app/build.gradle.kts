import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

// Signing material lives outside the app sources. Reading via providers keeps Gradle's
// configuration cache in sync whenever CI writes keystore.properties before assembleRelease.
val keystorePropertiesText = providers
    .fileContents(rootProject.layout.projectDirectory.file("keystore.properties"))
    .asText
    .orNull
val keystoreProperties = Properties().apply {
    if (!keystorePropertiesText.isNullOrBlank()) {
        keystorePropertiesText.reader().use { load(it) }
    }
    listOf(
        "storeFile" to listOf("SOUNDBOX_KEYSTORE_PATH", "SOUNDBOX_STORE_FILE"),
        "storePassword" to listOf("SOUNDBOX_STORE_PASSWORD"),
        "keyAlias" to listOf("SOUNDBOX_KEY_ALIAS"),
        "keyPassword" to listOf("SOUNDBOX_KEY_PASSWORD"),
        "storeType" to listOf("SOUNDBOX_STORE_TYPE")
    ).forEach { (propKey, gradlePropNames) ->
        if (getProperty(propKey).isNullOrBlank()) {
            gradlePropNames.firstNotNullOfOrNull { name ->
                providers.gradleProperty(name).orNull?.trim()?.takeIf { it.isNotBlank() }
            }?.let { setProperty(propKey, it) }
        }
    }
}
val configuredReleaseStorePath = providers.environmentVariable("SOUNDBOX_KEYSTORE_PATH").orNull
    ?.trim()?.takeIf { it.isNotBlank() }
    ?: providers.environmentVariable("SOUNDBOX_STORE_FILE").orNull
        ?.trim()?.takeIf { it.isNotBlank() }
    ?: keystoreProperties.getProperty("storeFile")?.trim()?.takeIf { it.isNotBlank() }
val configuredReleaseStoreFile = configuredReleaseStorePath?.let { rootProject.file(it) }
val hasReleaseKeystore = configuredReleaseStoreFile != null && configuredReleaseStoreFile.isFile
val requireReleaseSigning =
    providers.environmentVariable("SOUNDBOX_REQUIRE_RELEASE_SIGNING").orNull.equals("true", ignoreCase = true) ||
        providers.gradleProperty("requireReleaseSigning").orNull.equals("true", ignoreCase = true)

// Single source of truth for release versioning (version.properties).
// Never incremented automatically on debug builds; supports explicit -Psoundbox.versionName / -Psoundbox.versionCode
// only for isolated CI or release-verification builds.
val versionPropertiesFile = rootProject.layout.projectDirectory.file("version.properties")
val versionPropertiesText = providers.fileContents(versionPropertiesFile).asText.orNull
    ?: throw GradleException(
        "Missing version.properties at repository root. Define versionName=MAJOR.MINOR.PATCH and versionCode=<int>."
    )
val versionProperties = Properties().apply {
    versionPropertiesText.reader().use { load(it) }
}
val overrideVersionName = providers.gradleProperty("soundbox.versionName").orNull?.trim()?.takeIf { it.isNotBlank() }
val overrideVersionCode = providers.gradleProperty("soundbox.versionCode").orNull?.trim()?.takeIf { it.isNotBlank() }
if ((overrideVersionName != null) != (overrideVersionCode != null)) {
    throw GradleException("Both -Psoundbox.versionName and -Psoundbox.versionCode must be supplied together.")
}

val resolvedVersionName = overrideVersionName
    ?: versionProperties.getProperty("versionName")?.trim().orEmpty()
val semverRegex = Regex("^(0|[1-9]\\d*)\\.(0|[1-9]\\d*)\\.(0|[1-9]\\d*)$")
if (!semverRegex.matches(resolvedVersionName)) {
    throw GradleException(
        "Invalid versionName '$resolvedVersionName' in version.properties. Must follow Semantic Versioning (MAJOR.MINOR.PATCH, e.g. 1.0.0)."
    )
}

val resolvedVersionCodeRaw = overrideVersionCode
    ?: versionProperties.getProperty("versionCode")?.trim().orEmpty()
val resolvedVersionCode = resolvedVersionCodeRaw.toIntOrNull()
    ?: throw GradleException("Invalid versionCode '$resolvedVersionCodeRaw' in version.properties. Must be an integer.")
if (resolvedVersionCode < 7) {
    throw GradleException("versionCode ($resolvedVersionCode) must never be reset below preserved baseline 7.")
}

// Public, release-only update repository. Configure in gradle.properties (never a token):
//   soundbox.update.githubOwner=<owner>
//   soundbox.update.githubRepo=<repo>
// An empty value disables the updater with a clear message instead of guessing a URL.
fun updateRepoProperty(name: String, defaultValue: String): String =
    (providers.gradleProperty(name).orNull ?: defaultValue)
        .trim()
        .replace("\\", "\\\\")
        .replace("\"", "\\\"")

android {
    namespace = "com.soundbox.india"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.soundbox.india"
        minSdk = 26
        targetSdk = 34
        versionCode = resolvedVersionCode
        versionName = resolvedVersionName

        buildConfigField("String", "UPDATE_GITHUB_OWNER", "\"${updateRepoProperty("soundbox.update.githubOwner", "shiv-dev786")}\"")
        buildConfigField("String", "UPDATE_GITHUB_REPO", "\"${updateRepoProperty("soundbox.update.githubRepo", "sound-box-india")}\"")
    }

    signingConfigs {
        create("debugConfig") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
            enableV1Signing = true
            enableV2Signing = true
        }
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = configuredReleaseStoreFile
                // Prefer secrets from the environment; fall back to keystore.properties only as a
                // convenience. Keep keystore.properties out of source control / archives.
                val resolvedStorePassword = providers.environmentVariable("SOUNDBOX_STORE_PASSWORD").orNull
                    ?.takeIf { it.isNotBlank() }
                    ?: keystoreProperties.getProperty("storePassword")
                storePassword = resolvedStorePassword
                keyAlias = providers.environmentVariable("SOUNDBOX_KEY_ALIAS").orNull
                    ?.takeIf { it.isNotBlank() }
                    ?: keystoreProperties.getProperty("keyAlias")
                keyPassword = providers.environmentVariable("SOUNDBOX_KEY_PASSWORD").orNull
                    ?.takeIf { it.isNotBlank() }
                    ?: keystoreProperties.getProperty("keyPassword")?.takeIf { it.isNotBlank() }
                    ?: resolvedStorePassword
                storeType = providers.environmentVariable("SOUNDBOX_STORE_TYPE").orNull
                    ?.takeIf { it.isNotBlank() }
                    ?: keystoreProperties.getProperty("storeType")?.takeIf { it.isNotBlank() }
                    ?: "PKCS12"
                enableV1Signing = true
                enableV2Signing = true
            }
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debugConfig")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            if (hasReleaseKeystore) {
                signingConfig = signingConfigs.getByName("release")
            } else if (file("${rootDir}/debug.keystore").isFile) {
                signingConfig = signingConfigs.getByName("debugConfig")
            }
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
        jniLibs {
            useLegacyPackaging = false
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

ksp {
    // Checked-in schema history makes every future Room migration reviewable.
    arg("room.schemaLocation", "$projectDir/schemas")
}

tasks.register("validateReleaseVersion") {
    group = "verification"
    description = "Validates SemVer versionName and monotonic versionCode in version.properties without mutating state."
    val versionNameOut = resolvedVersionName
    val versionCodeOut = resolvedVersionCode
    doLast {
        logger.lifecycle("[SoundBox Version] Validated versionName=$versionNameOut, versionCode=$versionCodeOut, tag=v$versionNameOut")
    }
}

gradle.taskGraph.whenReady {
    val buildingRelease = allTasks.any { task ->
        task.project == project && (
            task.name.equals("assembleRelease", ignoreCase = true) ||
                task.name.equals("bundleRelease", ignoreCase = true) ||
                task.name.equals("packageRelease", ignoreCase = true)
            )
    }
    if (buildingRelease && requireReleaseSigning) {
        if (!hasReleaseKeystore) {
            throw GradleException(
                "Release signing is required (SOUNDBOX_REQUIRE_RELEASE_SIGNING=true), but no valid keystore was found at SOUNDBOX_KEYSTORE_PATH / SOUNDBOX_STORE_FILE. " +
                    "Configure SOUNDBOX_KEYSTORE_BASE64, SOUNDBOX_KEY_ALIAS, SOUNDBOX_STORE_PASSWORD, and SOUNDBOX_KEY_PASSWORD in GitHub Settings > Secrets and variables > Actions. " +
                    "Refusing to fall back to a debug or mismatched keystore."
            )
        }
        val requiredSecrets = listOf(
            "SOUNDBOX_STORE_PASSWORD" to "storePassword",
            "SOUNDBOX_KEY_ALIAS" to "keyAlias",
            "SOUNDBOX_KEY_PASSWORD" to "keyPassword"
        )
        val missing = requiredSecrets.filter { (envName, propName) ->
            System.getenv(envName).isNullOrBlank() && keystoreProperties.getProperty(propName).isNullOrBlank()
        }.map { it.first }
        if (missing.isNotEmpty()) {
            throw GradleException(
                "Release signing is required, but missing signing credential(s): ${missing.joinToString(", ")}. " +
                    "Configure them in GitHub Settings > Secrets and variables > Actions."
            )
        }
    }
    if (buildingRelease) {
        if (hasReleaseKeystore) {
            val activeAlias = System.getenv("SOUNDBOX_KEY_ALIAS")?.takeIf { it.isNotBlank() }
                ?: keystoreProperties.getProperty("keyAlias").orEmpty()
            val activeType = System.getenv("SOUNDBOX_STORE_TYPE")?.takeIf { it.isNotBlank() }
                ?: keystoreProperties.getProperty("storeType")?.takeIf { it.isNotBlank() }
                ?: "PKCS12"
            logger.lifecycle("[SoundBox Signing] Applying RELEASE signing config")
            logger.lifecycle("[SoundBox Signing]   Keystore path : ${configuredReleaseStoreFile?.path}")
            logger.lifecycle("[SoundBox Signing]   Keystore type : $activeType")
            logger.lifecycle("[SoundBox Signing]   Key alias     : ${if (activeAlias.isNotBlank()) "configured" else "missing"}")
            logger.lifecycle("[SoundBox Signing]   Strict guard  : requireReleaseSigning=$requireReleaseSigning")
        } else {
            logger.lifecycle(
                "[SoundBox Signing] Local verification build without release keystore " +
                    "(set SOUNDBOX_KEYSTORE_PATH and SOUNDBOX_REQUIRE_RELEASE_SIGNING=true for signed CI releases)."
            )
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2025.06.01")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.9.1")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.9.0")
    implementation("com.google.zxing:core:3.5.3")

    implementation("androidx.datastore:datastore-preferences:1.1.7")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    // Structured local history. Room ships consumer ProGuard rules; encryption of sensitive
    // columns is applied by a type converter backed by the Android Keystore.
    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")

    testImplementation(composeBom)
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16.1")
    testImplementation("androidx.test:core-ktx:1.6.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.2")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}

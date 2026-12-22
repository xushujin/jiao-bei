import java.util.Base64
import java.util.Properties
import org.gradle.api.GradleException
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

val appVersionName: String = providers.gradleProperty("APP_VERSION_NAME").get()
val appVersionCode: Int = providers.gradleProperty("APP_VERSION_CODE").get().toInt()
require(Regex("""^\d+\.\d+\.\d+$""").matches(appVersionName)) {
    "APP_VERSION_NAME must be SemVer MAJOR.MINOR.PATCH, got: $appVersionName"
}
require(appVersionCode > 0) { "APP_VERSION_CODE must be positive" }

val updateRepoSlug: String = providers.gradleProperty("jiaobei.updateRepo").get().trim()
val updateRepoParts = updateRepoSlug.split("/")
require(updateRepoParts.size == 2 && updateRepoParts.all { it.isNotBlank() }) {
    "jiaobei.updateRepo must be in owner/repo form, got: $updateRepoSlug"
}
val updateOwner = updateRepoParts[0]
val updateRepoName = updateRepoParts[1]

// Signing channel 1: local keystore.properties (never committed).
// Signing channel 2: CI environment variables (never committed).
val localKeystoreFile = rootProject.file("keystore.properties")
val localKeystoreProps = Properties().apply {
    if (localKeystoreFile.isFile) {
        localKeystoreFile.inputStream().use { load(it) }
    }
}

data class ReleaseSigning(
    val storeFile: File,
    val storePassword: String,
    val keyAlias: String,
    val keyPassword: String,
    val channel: String,
)

fun resolveReleaseSigning(): ReleaseSigning? {
    val envNames = listOf(
        "ANDROID_KEYSTORE_BASE64",
        "ANDROID_KEYSTORE_PASSWORD",
        "ANDROID_KEY_ALIAS",
        "ANDROID_KEY_PASSWORD",
    )
    val envValues = envNames.associateWith { System.getenv(it)?.takeIf(String::isNotBlank) }
    val anyEnv = envValues.values.any { it != null }
    val allEnv = envValues.values.all { it != null }

    if (anyEnv && !allEnv) {
        val missing = envValues.filterValues { it == null }.keys
        throw GradleException("Incomplete CI signing environment. Missing: ${missing.joinToString()}")
    }
    if (allEnv) {
        val decoded = try {
            Base64.getMimeDecoder().decode(envValues.getValue("ANDROID_KEYSTORE_BASE64"))
        } catch (error: IllegalArgumentException) {
            throw GradleException("ANDROID_KEYSTORE_BASE64 is not valid Base64", error)
        }
        val outFile = layout.buildDirectory.file("ci-signing/release.jks").get().asFile
        outFile.parentFile.mkdirs()
        outFile.writeBytes(decoded)
        return ReleaseSigning(
            storeFile = outFile,
            storePassword = envValues.getValue("ANDROID_KEYSTORE_PASSWORD")!!,
            keyAlias = envValues.getValue("ANDROID_KEY_ALIAS")!!,
            keyPassword = envValues.getValue("ANDROID_KEY_PASSWORD")!!,
            channel = "env",
        )
    }

    val requiredLocalKeys = listOf("storeFile", "storePassword", "keyAlias", "keyPassword")
    val presentLocalKeys = requiredLocalKeys.filter { !localKeystoreProps.getProperty(it).isNullOrBlank() }
    if (presentLocalKeys.isEmpty()) return null
    if (presentLocalKeys.size != requiredLocalKeys.size) {
        val missing = requiredLocalKeys - presentLocalKeys.toSet()
        throw GradleException("Incomplete keystore.properties. Missing: ${missing.joinToString()}")
    }
    val storeFile = rootProject.file(localKeystoreProps.getProperty("storeFile"))
    if (!storeFile.isFile) {
        throw GradleException("keystore.properties storeFile does not exist: ${storeFile.absolutePath}")
    }
    return ReleaseSigning(
        storeFile = storeFile,
        storePassword = localKeystoreProps.getProperty("storePassword"),
        keyAlias = localKeystoreProps.getProperty("keyAlias"),
        keyPassword = localKeystoreProps.getProperty("keyPassword"),
        channel = "local",
    )
}

val releaseSigning = resolveReleaseSigning()

android {
    namespace = "com.jiaobei.app"
    compileSdk = 37
    compileSdkMinor = 2
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "com.jiaobei.app"
        minSdk = 28
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersionName

        buildConfigField("String", "APP_VERSION_NAME", "\"$appVersionName\"")
        buildConfigField("int", "APP_VERSION_CODE", appVersionCode.toString())
        buildConfigField("String", "UPDATE_OWNER", "\"$updateOwner\"")
        buildConfigField("String", "UPDATE_REPO", "\"$updateRepoName\"")
    }

    signingConfigs {
        if (releaseSigning != null) {
            create("release") {
                storeFile = releaseSigning.storeFile
                storePassword = releaseSigning.storePassword
                keyAlias = releaseSigning.keyAlias
                keyPassword = releaseSigning.keyPassword
                enableV1Signing = false
                enableV2Signing = true
                enableV3Signing = true
                enableV4Signing = false
            }
        }
    }

    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            isMinifyEnabled = false
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            signingConfig = signingConfigs.findByName("release")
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
        }
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    lint {
        // Zero-warning policy: any lint warning fails the build / CI lint step.
        warningsAsErrors = true
        abortOnError = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        allWarningsAsErrors.set(true)
    }
}

// Fail before any release artifact is produced when neither signing channel is configured.
// Values are copied into local vals so the task action stays configuration-cache compatible.
val releaseSigningConfigured: Boolean = releaseSigning != null
val signingMissingMessage: String =
    "Release signing is not configured. Provide keystore.properties " +
        "(see keystore.properties.example) or the ANDROID_KEYSTORE_BASE64/" +
        "ANDROID_KEYSTORE_PASSWORD/ANDROID_KEY_ALIAS/ANDROID_KEY_PASSWORD environment variables."
val verifyReleaseSigning = tasks.register("verifyReleaseSigning") {
    val configured = releaseSigningConfigured
    val message = signingMissingMessage
    doLast {
        if (!configured) {
            throw GradleException(message)
        }
    }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    dependsOn(verifyReleaseSigning)
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.animation)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.org.json)
}
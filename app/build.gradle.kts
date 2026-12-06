import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
}

val brand = Properties().apply {
    rootProject.file("brand.properties").inputStream().use { load(it) }
}

fun brandValue(key: String): String =
    brand.getProperty(key)?.takeIf { it.isNotBlank() }
        ?: error("Missing '$key' in brand.properties")

/**
 * Release signing inputs. Nothing is hard-coded: values come from environment variables
 * (VEYRA_KEYSTORE_FILE, VEYRA_KEYSTORE_PASSWORD, VEYRA_KEY_ALIAS, VEYRA_KEY_PASSWORD) or
 * from an optional git-ignored keystore.properties at the project root using the same
 * names without the prefix. When neither is present the release APK is built unsigned.
 */
private val keystoreProperties = Properties().apply {
    val file = rootProject.file("keystore.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

private fun signingValue(key: String): String? =
    System.getenv("VEYRA_$key") ?: keystoreProperties.getProperty(key)?.takeIf { it.isNotBlank() }

android {
    namespace = "com.veyra.vpn"
    compileSdk = 36
    buildToolsVersion = "36.1.0"

    defaultConfig {
        applicationId = "com.veyra.vpn"
        minSdk = 24
        targetSdk = 36
        versionCode = 3
        versionName = "0.2.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true

        resValue("string", "app_name", brandValue("appName"))
        resValue("color", "brand_primary", brandValue("primaryColor"))
        resValue("color", "brand_secondary", brandValue("secondaryColor"))
        resValue("color", "brand_icon_background", brandValue("iconBackground"))

        buildConfigField("String", "BRAND_PRIMARY", "\"${brandValue("primaryColor")}\"")
        buildConfigField("String", "BRAND_SECONDARY", "\"${brandValue("secondaryColor")}\"")

    }

    splits {
        abi {
            isEnable = true
            reset()
            include("armeabi-v7a", "arm64-v8a", "x86", "x86_64")
            isUniversalApk = false
        }
    }

    buildTypes {
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            val keystoreFile = signingValue("KEYSTORE_FILE")?.let { file(it) }
            val keyAlias = signingValue("KEY_ALIAS")
            val storePassword = signingValue("KEYSTORE_PASSWORD")
            val keyPassword = signingValue("KEY_PASSWORD") ?: storePassword
            if (keystoreFile != null && keystoreFile.exists() && !keyAlias.isNullOrBlank() && !storePassword.isNullOrBlank()) {
                signingConfig = signingConfigs.create("release") {
                    this.storeFile = keystoreFile
                    this.storePassword = storePassword
                    this.keyAlias = keyAlias
                    this.keyPassword = keyPassword
                }
            }
            // Without signing inputs the APK stays unsigned (name ends in -unsigned.apk);
            // docs/RELEASE.md documents how to provide them.
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    lint {
        abortOnError = true
        checkReleaseBuilds = true
        warningsAsErrors = false
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    // Vendored Xray-core wrapper (AndroidLibXrayLite v26.11.26, LGPL-3.0).
    // Keeping the AAR in app/libs makes builds possible without JitPack/GitHub access.
    implementation(files("libs/libv2ray.aar"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    implementation(libs.koin.android)
    implementation(libs.koin.androidx.compose)
    implementation(libs.kotlinx.coroutines.android)

    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation("org.json:json:20240303")

    // Instrumentation-based device verification (connectedDebugAndroidTest).
    androidTestImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test:core:1.6.1")
}

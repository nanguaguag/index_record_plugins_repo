import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.melonhu.indexrecord.plugin.xiaoheihe"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.melonhu.indexrecord.plugin.xiaoheihe"
        minSdk = 26
        targetSdk = 34
        versionCode = (System.getenv("PLUGIN_VERSION_CODE")?.toIntOrNull()) ?: 1
        versionName = System.getenv("PLUGIN_VERSION_NAME") ?: "1.0.0"
    }

    signingConfigs {
        val localProps = Properties().apply {
            val f = rootProject.file("local.properties")
            if (f.exists()) f.inputStream().use { load(it) }
        }
        val storePath = System.getenv("SIGNING_KEYSTORE_PATH") ?: localProps.getProperty("signing.storeFile")
        val storePass = System.getenv("SIGNING_STORE_PASSWORD") ?: localProps.getProperty("signing.storePassword")
        val keyAliasVal = System.getenv("SIGNING_KEY_ALIAS") ?: localProps.getProperty("signing.keyAlias")
        val keyPass = System.getenv("SIGNING_KEY_PASSWORD") ?: localProps.getProperty("signing.keyPassword")
        if (!storePath.isNullOrBlank() && !storePass.isNullOrBlank() && !keyAliasVal.isNullOrBlank() && !keyPass.isNullOrBlank()) {
            create("release") {
                storeFile = rootProject.file(storePath)
                storePassword = storePass
                keyAlias = keyAliasVal
                keyPassword = keyPass
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    compileOnly("io.github.libxposed:api:102.0.0")
    implementation(project(":sdk:plugin-hook-core"))
    implementation(project(":sdk:plugin-parser-core"))
    testImplementation(project(":sdk:plugin-testing"))
    testImplementation("org.json:json:20240303")
}

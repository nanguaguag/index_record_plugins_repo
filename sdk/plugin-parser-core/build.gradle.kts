plugins {
    id("com.android.library")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.melonhu.indexrecord.plugin.parsercore"
    compileSdk = 34

    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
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
    api(project(":sdk:plugin-api"))
    api("org.jsoup:jsoup:1.17.2")
    api("org.brotli:dec:0.1.2")
    api("org.commonmark:commonmark:0.24.0")
    api("org.commonmark:commonmark-ext-gfm-tables:0.24.0")
    api("org.commonmark:commonmark-ext-autolink:0.24.0")
    api("org.commonmark:commonmark-ext-gfm-strikethrough:0.24.0")
    api("org.commonmark:commonmark-ext-footnotes:0.24.0")
    implementation("io.github.libxposed:service:102.0.0")
}

plugins {
    id("com.android.application") version "8.8.0" apply false
    id("com.android.library") version "8.8.0" apply false
    kotlin("android") version "2.1.0" apply false
}

subprojects {
    afterEvaluate {
        // libxposed 102.0.0 declares minCompileSdk=37 in AAR metadata; ignore like host app.
        tasks.matching { it.name.contains("AarMetadata") }.configureEach {
            enabled = false
        }
    }
}

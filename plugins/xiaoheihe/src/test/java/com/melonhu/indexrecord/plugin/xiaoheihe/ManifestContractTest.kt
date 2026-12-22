package com.melonhu.indexrecord.plugin.xiaoheihe

import com.melonhu.indexrecord.plugin.testing.ManifestContractVerifier
import org.junit.Test
import java.io.File

class ManifestContractTest {
    @Test
    fun manifestMatchesPluginContractAndXposedScope() {
        ManifestContractVerifier.verify(
            manifestFile = File("src/main/assets/plugin-manifest.json"),
            xposedScopeFile = File("src/main/resources/META-INF/xposed/scope.list"),
            expectedPluginId = "com.melonhu.indexrecord.plugin.xiaoheihe"
        )
    }
}

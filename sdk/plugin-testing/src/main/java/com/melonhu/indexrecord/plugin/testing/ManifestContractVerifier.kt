package com.melonhu.indexrecord.plugin.testing

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import java.io.File

/**
 * Contract test verifier included in plugin unit tests to guarantee that
 * assets/plugin-manifest.json and META-INF/xposed/scope.list match host requirements.
 */
object ManifestContractVerifier {
    private val SAFE_PLUGIN_ID = Regex("^[a-z][a-z0-9._-]{2,63}$")
    private val SAFE_PLATFORM_ID = Regex("^[a-z][a-z0-9_]{1,31}$")
    private val SAFE_PKG = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+$")
    private val BLOCKED = setOf("android", "system", "com.android.systemui", "com.melonhu.indexrecord")

    fun verify(
        manifestFile: File,
        xposedScopeFile: File,
        expectedPluginId: String
    ) {
        assertTrue("Missing manifest file: ${manifestFile.path}", manifestFile.isFile)
        assertTrue("Missing scope.list: ${xposedScopeFile.path}", xposedScopeFile.isFile)

        val root = JsonParser.parseString(manifestFile.readText(Charsets.UTF_8)).asJsonObject
        val pluginId = root.get("pluginId")?.asString.orEmpty()
        assertEquals("pluginId must equal expectedPluginId", expectedPluginId, pluginId)
        assertTrue("Invalid pluginId: $pluginId", SAFE_PLUGIN_ID.matches(pluginId))
        assertFalse("Plugin name cannot be blank", root.get("name")?.asString.orEmpty().isBlank())

        val platforms = root.getAsJsonArray("platforms")
        assertTrue("Must declare at least one platform", platforms != null && platforms.size() > 0)

        val manifestTargets = LinkedHashSet<String>()
        for (el in platforms) {
            val p = el.asJsonObject
            val platformId = p.get("platformId")?.asString.orEmpty()
            assertTrue("Invalid platformId: $platformId", SAFE_PLATFORM_ID.matches(platformId))
            val targets = p.getAsJsonArray("targetPackages")
            assertTrue("Platform $platformId must declare targetPackages", targets != null && targets.size() > 0)
            for (t in targets) {
                val pkg = t.asJsonObject.get("packageName")?.asString.orEmpty()
                assertTrue("Invalid target package: $pkg", SAFE_PKG.matches(pkg))
                assertFalse("Blocked target package: $pkg", pkg in BLOCKED || pkg.startsWith("com.android.providers."))
                manifestTargets.add(pkg)
            }
            val types = p.getAsJsonArray("recordTypes")
            assertTrue("Platform $platformId must declare recordTypes", types != null && types.size() > 0)
        }

        val scopes = xposedScopeFile.readLines(Charsets.UTF_8)
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .toSet()
        assertEquals("META-INF/xposed/scope.list must match manifest targetPackages", manifestTargets, scopes)
    }
}

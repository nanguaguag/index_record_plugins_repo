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
    private val HEX_COLOR = Regex("^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$")
    private val VALID_ROLES = setOf("PRIMARY", "SECONDARY")
    private val VALID_LAYOUTS = setOf("standard", "qa_question", "subject_collection", "forum_thread")
    private val VALID_HOME_GROUP_KINDS = setOf("", "ANSWERS", "COLLECTION_ITEMS", "INTERESTS")
    private val VALID_PIPELINE_MODES = setOf("RAW_AND_PARSER", "CANONICAL_DIRECT", "HYBRID")
    private val ALLOWED_IMAGE_HEADERS = setOf("Referer", "User-Agent", "Accept")
    private val BLOCKED = setOf(
        "android",
        "system",
        "com.android.systemui",
        "com.android.settings",
        "com.google.android.gms",
        "com.melonhu.indexrecord",
        "com.topjohnwu.magisk",
        "me.weishu.kernelsu",
        "me.bmax.apatch"
    )

    fun verify(
        manifestFile: File,
        xposedScopeFile: File,
        expectedPluginId: String
    ) {
        assertTrue("Missing manifest file: ${manifestFile.path}", manifestFile.isFile)
        assertTrue("Missing scope.list: ${xposedScopeFile.path}", xposedScopeFile.isFile)

        val root = JsonParser.parseString(manifestFile.readText(Charsets.UTF_8)).asJsonObject
        val schemaVersion = root.get("schemaVersion")?.asInt ?: 0
        assertTrue("schemaVersion must be >= 1", schemaVersion >= 1)
        val protocolVersion = root.get("protocolVersion")?.asInt ?: 0
        assertTrue("protocolVersion must be >= 1", protocolVersion >= 1)
        val minHostVersionCode = root.get("minHostVersionCode")?.asInt ?: 1
        assertTrue("minHostVersionCode must be >= 1", minHostVersionCode >= 1)

        val pluginId = root.get("pluginId")?.asString.orEmpty()
        assertEquals("pluginId must equal expectedPluginId", expectedPluginId, pluginId)
        assertTrue("Invalid pluginId: $pluginId", SAFE_PLUGIN_ID.matches(pluginId))
        assertFalse("Plugin name cannot be blank", root.get("name")?.asString.orEmpty().isBlank())

        root.getAsJsonObject("capabilities")?.get("pipelineMode")?.asString?.trim()?.uppercase()?.let { mode ->
            if (mode.isNotEmpty()) {
                assertTrue("Invalid capabilities.pipelineMode: $mode", mode in VALID_PIPELINE_MODES)
            }
        }

        val platforms = root.getAsJsonArray("platforms")
        assertTrue("Must declare at least one platform", platforms != null && platforms.size() > 0)

        val manifestTargets = LinkedHashSet<String>()
        val seenPlatformIds = HashSet<String>()
        for (el in platforms) {
            val p = el.asJsonObject
            val platformId = p.get("platformId")?.asString.orEmpty()
            assertTrue("Invalid platformId: $platformId", SAFE_PLATFORM_ID.matches(platformId))
            assertTrue("Duplicate platformId: $platformId", seenPlatformIds.add(platformId))
            assertFalse("Platform $platformId displayName cannot be blank", p.get("displayName")?.asString.orEmpty().isBlank())

            for (colorField in listOf("brandColor", "badgeBgColor", "badgeTextColor")) {
                val rawColor = p.get(colorField)?.takeIf { it.isJsonPrimitive }?.asString?.trim().orEmpty()
                if (rawColor.isNotEmpty()) {
                    assertTrue(
                        "Platform $platformId $colorField invalid hex color: $rawColor",
                        HEX_COLOR.matches(rawColor)
                    )
                }
            }

            val targets = p.getAsJsonArray("targetPackages")
            assertTrue("Platform $platformId must declare targetPackages", targets != null && targets.size() > 0)
            val platformPkgs = LinkedHashSet<String>()
            for (t in targets) {
                val pkg = t.asJsonObject.get("packageName")?.asString.orEmpty()
                assertTrue("Invalid target package: $pkg", SAFE_PKG.matches(pkg))
                assertFalse("Blocked target package: $pkg", pkg in BLOCKED || pkg.startsWith("com.android.providers."))
                platformPkgs.add(pkg)
                manifestTargets.add(pkg)
            }
            val defaultPkg = p.get("defaultPackage")?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
            if (defaultPkg.isNotBlank()) {
                assertTrue(
                    "Platform $platformId defaultPackage '$defaultPkg' must be in targetPackages",
                    defaultPkg in platformPkgs
                )
            }

            val types = p.getAsJsonArray("recordTypes")
            assertTrue("Platform $platformId must declare recordTypes", types != null && types.size() > 0)
            val declaredTypes = HashSet<String>()
            for (rtEl in types) {
                val rt = rtEl.asJsonObject
                val type = rt.get("type")?.asString?.trim().orEmpty()
                assertFalse("Platform $platformId has blank recordType", type.isBlank())
                assertTrue("Platform $platformId has duplicate recordType '$type'", declaredTypes.add(type))
                val role = rt.get("role")?.takeIf { it.isJsonPrimitive }?.asString?.trim()?.uppercase() ?: "SECONDARY"
                assertTrue("Platform $platformId recordType '$type' has invalid role '$role'", role in VALID_ROLES)
                val layout = rt.get("layoutTemplate")?.takeIf { it.isJsonPrimitive }?.asString?.trim()?.lowercase() ?: "standard"
                assertTrue("Platform $platformId recordType '$type' has invalid layoutTemplate '$layout'", layout in VALID_LAYOUTS)
                val groupKind = rt.get("homeGroupKind")?.takeIf { it.isJsonPrimitive }?.asString?.trim()?.uppercase() ?: ""
                assertTrue("Platform $platformId recordType '$type' has invalid homeGroupKind '$groupKind'", groupKind in VALID_HOME_GROUP_KINDS)
            }

            p.getAsJsonArray("relatedFilterTabs")?.forEach { tabEl ->
                val tabType = tabEl.asJsonObject.get("recordType")?.asString?.trim().orEmpty()
                assertTrue(
                    "Platform $platformId relatedFilterTab '$tabType' must match a declared recordType",
                    tabType in declaredTypes
                )
            }

            p.getAsJsonArray("imageRules")?.forEach { ruleEl ->
                ruleEl.asJsonObject.getAsJsonObject("headers")?.entrySet()?.forEach { (k, _) ->
                    assertTrue(
                        "Platform $platformId imageRule header '$k' is not in ALLOWED_IMAGE_HEADER_KEYS",
                        ALLOWED_IMAGE_HEADERS.any { it.equals(k, ignoreCase = true) }
                    )
                }
            }
        }

        val scopes = xposedScopeFile.readLines(Charsets.UTF_8)
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .toSet()
        assertEquals("META-INF/xposed/scope.list must match manifest targetPackages", manifestTargets, scopes)
    }
}

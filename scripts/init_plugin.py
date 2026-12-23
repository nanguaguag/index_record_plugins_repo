#!/usr/bin/env python3
"""Interactive scaffold to create a new standalone plugin app module inside plugins/<id>/."""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SAFE_PLUGIN_ID = re.compile(r"^[a-z][a-z0-9._-]{2,63}$")
SAFE_PKG = re.compile(r"^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z0-9_]+)+$")
HEX_COLOR = re.compile(r"^#([0-9A-Fa-f]{6}|[0-9A-Fa-f]{8})$")
BLOCKED_PKGS = {
    "android", "system", "com.android.systemui", "com.android.settings",
    "com.google.android.gms", "com.melonhu.indexrecord",
    "com.topjohnwu.magisk", "me.weishu.kernelsu", "me.bmax.apatch",
}


def main():
    plugin_slug = input("Plugin short ID (e.g. mastodon): ").strip().lower()
    if not re.match(r"^[a-z][a-z0-9_]{1,24}$", plugin_slug):
        sys.exit("Invalid short ID")
    plugin_id = input(f"Application / Plugin ID [com.melonhu.indexrecord.plugin.{plugin_slug}]: ").strip() \
        or f"com.melonhu.indexrecord.plugin.{plugin_slug}"
    if not SAFE_PLUGIN_ID.match(plugin_id):
        sys.exit(f"Invalid pluginId: {plugin_id}")
    display_name = input(f"Platform display name [{plugin_slug.capitalize()}]: ").strip() or plugin_slug.capitalize()
    target_pkg = input("Target Android package name (e.g. org.joinmastodon.android): ").strip()
    if not SAFE_PKG.match(target_pkg) or target_pkg in BLOCKED_PKGS or target_pkg.startswith("com.android.providers."):
        sys.exit(f"Invalid or blocked target package: {target_pkg}")
    brand_color = input("Brand HEX color [#4682B4]: ").strip() or "#4682B4"
    if not HEX_COLOR.match(brand_color):
        sys.exit(f"Invalid HEX color: {brand_color}")

    pascal = "".join(part.capitalize() for part in plugin_slug.split("_"))
    mod = ROOT / "plugins" / plugin_slug
    if mod.exists():
        sys.exit(f"Module already exists: {mod}")

    pkg_path = mod / "src/main/java" / plugin_id.replace(".", "/")
    test_path = mod / "src/test/java" / plugin_id.replace(".", "/")
    for d in [
        pkg_path,
        test_path,
        mod / "src/main/assets",
        mod / "src/main/res/values",
        mod / "src/main/res/drawable",
        mod / "src/main/resources/META-INF/xposed",
    ]:
        d.mkdir(parents=True, exist_ok=True)

    (mod / "proguard-rules.pro").write_text("# Plugin-specific keep rules (SDK consumer-rules.pro are applied automatically)\n", encoding="utf-8")

    (mod / "build.gradle.kts").write_text(f"""plugins {{
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}}

android {{
    namespace = "{plugin_id}"
    compileSdk = 34
    defaultConfig {{
        applicationId = "{plugin_id}"
        minSdk = 26
        targetSdk = 34
        versionCode = (System.getenv("PLUGIN_VERSION_CODE")?.toIntOrNull() ?: 1)
        versionName = (System.getenv("PLUGIN_VERSION_NAME") ?: "0.1.0")
    }}
    signingConfigs {{
        val ksPath = System.getenv("SIGNING_KEYSTORE_PATH")
        if (!ksPath.isNullOrBlank()) {{
            create("release") {{
                storeFile = rootProject.file(ksPath)
                storePassword = System.getenv("SIGNING_STORE_PASSWORD") ?: ""
                keyAlias = System.getenv("SIGNING_KEY_ALIAS") ?: ""
                keyPassword = System.getenv("SIGNING_KEY_PASSWORD") ?: ""
            }}
        }}
    }}
    buildTypes {{
        release {{
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let {{ signingConfig = it }}
        }}
    }}
    compileOptions {{
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }}
    kotlinOptions {{ jvmTarget = "17" }}
}}

dependencies {{
    compileOnly("io.github.libxposed:api:102.0.0")
    implementation(project(":sdk:plugin-hook-core"))
    implementation(project(":sdk:plugin-parser-core"))
    testImplementation(project(":sdk:plugin-testing"))
    testImplementation("org.json:json:20240303")
}}
""", encoding="utf-8")

    (mod / "src/main/AndroidManifest.xml").write_text(f"""<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <queries>
        <package android:name="com.melonhu.indexrecord" />
        <package android:name="{target_pkg}" />
    </queries>
    <application
        android:allowBackup="false"
        android:icon="@drawable/ic_plugin"
        android:label="@string/plugin_name"
        android:description="@string/plugin_description">
        <service
            android:name=".{pascal}ParserService"
            android:exported="true">
            <intent-filter>
                <action android:name="com.melonhu.indexrecord.action.PLUGIN_SERVICE" />
            </intent-filter>
            <meta-data android:name="indexrecord.plugin.protocol_version" android:value="1" />
            <meta-data android:name="indexrecord.plugin.manifest" android:value="plugin-manifest.json" />
        </service>
        <meta-data android:name="xposedmodule" android:value="true" />
        <meta-data android:name="xposeddescription" android:value="@string/plugin_description" />
        <meta-data android:name="xposedminversion" android:value="102" />
    </application>
</manifest>
""", encoding="utf-8")

    (mod / "src/main/res/values/strings.xml").write_text(
        f"<resources>\n    <string name=\"plugin_name\">{display_name}记录插件</string>\n"
        f"    <string name=\"plugin_description\">记录 {display_name} 浏览内容</string>\n</resources>\n",
        encoding="utf-8",
    )
    (mod / "src/main/res/drawable/ic_plugin.xml").write_text(
        f'<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="48dp" android:height="48dp" android:viewportWidth="24" android:viewportHeight="24">'
        f'<path android:fillColor="{brand_color}" android:pathData="M12,2A10,10 0 1,0 22,12A10,10 0 0,0 12,2Z"/></vector>\n',
        encoding="utf-8",
    )

    manifest = {
        "schemaVersion": 1,
        "pluginId": plugin_id,
        "name": f"{display_name}记录插件",
        "nameI18n": {"zh": f"{display_name}记录插件", "en": f"{display_name} Record Plugin"},
        "description": f"自动记录 {display_name} 浏览内容",
        "author": "Community",
        "homepage": "",
        "minHostVersionCode": 1,
        "protocolVersion": 1,
        "capabilities": {
            "pipelineMode": "RAW_AND_PARSER",
            "rootPullSupported": True,
            "requiresNativeHook": False,
            "supportsDiagnostics": True,
        },
        "platforms": [{
            "platformId": plugin_slug,
            "displayName": display_name,
            "displayNameI18n": {"zh": display_name, "en": display_name},
            "brandColor": brand_color,
            "defaultPackage": target_pkg,
            "targetPackages": [{"packageName": target_pkg, "label": display_name}],
            "recordTypes": [
                {"type": "post", "label": "帖子", "role": "PRIMARY", "supportsLocalReplies": True, "layoutTemplate": "standard"},
                {"type": "comment", "label": "回复", "role": "SECONDARY", "supportsLocalReplies": True, "layoutTemplate": "standard"},
            ],
            "imageRules": [],
            "deepLinkSchemes": ["https", "http"],
        }],
        "settings": [],
    }
    (mod / "src/main/assets/plugin-manifest.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    (mod / "src/main/resources/META-INF/xposed/module.prop").write_text("minApiVersion=102\ntargetApiVersion=102\nstaticScope=true\nexceptionMode=protective\n", encoding="utf-8")
    (mod / "src/main/resources/META-INF/xposed/java_init.list").write_text(f"{plugin_id}.{pascal}PluginModule\n", encoding="utf-8")
    (mod / "src/main/resources/META-INF/xposed/scope.list").write_text(f"{target_pkg}\n", encoding="utf-8")

    (pkg_path / f"{pascal}PluginModule.java").write_text(f"""package {plugin_id};

import com.melonhu.indexrecord.hook.BasePluginModule;
import com.melonhu.indexrecord.hook.PlatformHook;

public final class {pascal}PluginModule extends BasePluginModule {{
    public static final String PLUGIN_ID = "{plugin_id}";

    @Override protected String getPluginId() {{ return PLUGIN_ID; }}
    @Override protected PlatformHook resolveHook(String packageName) {{
        return "{target_pkg}".equals(packageName) ? new {pascal}Hook() : null;
    }}
}}
""", encoding="utf-8")

    (pkg_path / f"{pascal}Hook.java").write_text(f"""package {plugin_id};

import com.melonhu.indexrecord.hook.HookContext;
import com.melonhu.indexrecord.hook.PlatformHook;

public final class {pascal}Hook implements PlatformHook {{
    @Override
    public void init(HookContext context, ClassLoader classLoader) {{
        context.onApplicationAttach(app -> context.log("Attached to " + context.getPackageName()));
    }}
}}
""", encoding="utf-8")

    (pkg_path / f"{pascal}ParserService.kt").write_text(f"""package {plugin_id}

import com.melonhu.indexrecord.plugin.api.PluginItemResultDto
import com.melonhu.indexrecord.plugin.parser.ParseContext
import com.melonhu.indexrecord.plugin.parser.PluginParserService
import com.melonhu.indexrecord.plugin.parser.RawCaptureItem

class {pascal}ParserService : PluginParserService() {{
    override fun parseItem(item: RawCaptureItem, ctx: ParseContext): PluginItemResultDto {{
        return PluginItemResultDto.ignored(item.rawId, "TODO: implement parser")
    }}
}}
""", encoding="utf-8")

    (test_path / "ManifestContractTest.kt").write_text(f"""package {plugin_id}

import com.melonhu.indexrecord.plugin.testing.ManifestContractVerifier
import org.junit.Test
import java.io.File

class ManifestContractTest {{
    @Test
    fun manifestValid() {{
        ManifestContractVerifier.verify(
            manifestFile = File("src/main/assets/plugin-manifest.json"),
            xposedScopeFile = File("src/main/resources/META-INF/xposed/scope.list"),
            expectedPluginId = "{plugin_id}"
        )
    }}
}}
""", encoding="utf-8")
    print(f"Created plugin module at {mod}. Add \":plugins:{plugin_slug}\" to settings.gradle.kts.")


if __name__ == "__main__":
    main()

#!/usr/bin/env python3
"""Interactive scaffold to create a new standalone plugin app module inside plugins/<id>/."""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def main():
    plugin_slug = input("Plugin short ID (e.g. mastodon): ").strip().lower()
    if not re.match(r"^[a-z][a-z0-9_]{1,24}$", plugin_slug):
        sys.exit("Invalid short ID")
    plugin_id = input(f"Application / Plugin ID [com.melonhu.indexrecord.plugin.{plugin_slug}]: ").strip() \
        or f"com.melonhu.indexrecord.plugin.{plugin_slug}"
    display_name = input(f"Platform display name [{plugin_slug.capitalize()}]: ").strip() or plugin_slug.capitalize()
    target_pkg = input("Target Android package name (e.g. org.joinmastodon.android): ").strip()
    brand_color = input("Brand HEX color [#4682B4]: ").strip() or "#4682B4"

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
        versionCode = 1
        versionName = "0.1.0"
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
            android:exported="true"
            android:process=":parser">
            <intent-filter>
                <action android:name="com.melonhu.indexrecord.action.PLUGIN_SERVICE" />
            </intent-filter>
            <meta-data android:name="indexrecord.plugin.protocol_version" android:value="1" />
            <meta-data android:name="indexrecord.plugin.manifest" android:value="plugin-manifest.json" />
        </service>
        <meta-data android:name="xposedmodule" android:value="true" />
        <meta-data android:name="xposedminversion" android:value="102" />
    </application>
</manifest>
""", encoding="utf-8")

    (mod / "src/main/res/values/strings.xml").write_text(
        f"<resources>\n    <string name=\"plugin_name\">{display_name} 采集插件</string>\n"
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
        "name": f"{display_name} 采集插件",
        "description": f"自动记录 {display_name} 浏览内容",
        "author": "Community",
        "protocolVersion": 1,
        "capabilities": {"pipelineMode": "RAW_AND_PARSER", "rootPullSupported": True},
        "platforms": [{
            "platformId": plugin_slug,
            "displayName": display_name,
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

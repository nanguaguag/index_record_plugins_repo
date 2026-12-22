#!/usr/bin/env python3
"""
Generates a unified Index Record plugin repository index.json from built plugin APKs.
Used by GitHub Actions release workflow to publish all plugins in a single Release.
"""
import argparse
import hashlib
import json
import time
import zipfile
from pathlib import Path


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--apk-dir", required=True, help="Directory containing collected plugin APKs")
    parser.add_argument("--download-base-url", required=True, help="Base URL for GitHub Release assets")
    parser.add_argument("--version-name", required=True)
    parser.add_argument("--version-code", type=int, required=True)
    parser.add_argument("--signing-cert-sha256", default="")
    parser.add_argument("--icon-base-url", default="https://raw.githubusercontent.com/nanguaguag/index_record_plugins_repo/main/icons")
    parser.add_argument("--changelog", default="")
    parser.add_argument("--output", required=True)
    args = parser.parse_args()

    apk_dir = Path(args.apk_dir)
    base_url = args.download_base_url.rstrip("/")
    now_ms = int(time.time() * 1000)

    plugins = []
    for apk_path in sorted(apk_dir.glob("*.apk")):
        with zipfile.ZipFile(apk_path, "r") as zf:
            try:
                manifest_raw = zf.read("assets/plugin-manifest.json").decode("utf-8")
            except KeyError:
                continue
        manifest = json.loads(manifest_raw)
        plugin_id = manifest["pluginId"]
        slug = plugin_id.rsplit(".", 1)[-1]
        icon_base = args.icon_base_url.rstrip("/")
        icon_url = f"{icon_base}/{slug}.png" if icon_base else ""
        abi = "arm64-v8a" if manifest.get("capabilities", {}).get("requiresNativeHook") else "universal"
        platforms = [p["platformId"] for p in manifest.get("platforms", [])]
        target_pkgs = [
            t["packageName"]
            for p in manifest.get("platforms", [])
            for t in p.get("targetPackages", [])
        ]
        plugins.append({
            "pluginId": plugin_id,
            "name": manifest.get("name", plugin_id),
            "nameI18n": manifest.get("nameI18n", {}),
            "summary": manifest.get("description", ""),
            "author": manifest.get("author", "melonhu"),
            "trustLevel": "OFFICIAL",
            "iconUrl": icon_url,
            "homepageUrl": manifest.get("homepage", ""),
            "platforms": platforms,
            "targetPackages": target_pkgs,
            "protocolVersion": manifest.get("protocolVersion", 1),
            "minHostVersionCode": manifest.get("minHostVersionCode", 1),
            "latestVersion": {
                "versionName": args.version_name,
                "versionCode": args.version_code,
                "releasedAt": now_ms,
                "changelog": args.changelog or f"Release {args.version_name}",
                "signingCertSha256": args.signing_cert_sha256,
                "apks": [
                    {
                        "abi": abi,
                        "downloadUrl": f"{base_url}/{apk_path.name}",
                        "sha256": sha256_file(apk_path),
                        "sizeBytes": apk_path.stat().st_size,
                    }
                ],
            },
        })

    repo_index = {
        "repoSchemaVersion": 1,
        "repoId": "official",
        "repoName": "小茵记录官方插件源",
        "repoDescription": "由小茵记录官方统一构建与发布的 LSPosed 采集插件",
        "updatedAt": now_ms,
        "plugins": plugins,
    }
    out = Path(args.output)
    out.parent.mkdir(parents=True, exist_ok=True)
    out.write_text(json.dumps(repo_index, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"Generated {out} with {len(plugins)} plugins.")


if __name__ == "__main__":
    main()

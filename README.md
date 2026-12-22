# Index Record Plugins

**小茵记录（Index Record）** 官方 LSPosed 采集插件合集仓库。每个插件都是一个独立的无桌面图标 Android App（LibXposed API 102 模块），由 GitHub Actions 统一编译、做零权限安全审计并打包发布 GitHub Release 与仓库索引 `index.json`。

## 仓库结构

- `sdk/` — 插件公共 SDK 模块
  - `:sdk:plugin-api`：AIDL 接口与标准 DTO 契约
  - `:sdk:plugin-hook-core`：纯 Java、零 Kotlin 依赖的 LSPosed Hook & 隔离队列 v2 基础设施
  - `:sdk:plugin-parser-core`：`PluginParserService` 独立进程解析服务基类与公共工具
  - `:sdk:plugin-testing`：Manifest 与 `scope.list` 契约单元测试工具
- `plugins/` — 15 个独立平台插件 App：
  - `zhihu`（知乎 / 知乎++ / 知乎++ Lite）
  - `douban`（豆瓣）
  - `tieba`（百度贴吧 / Tieba Lite）
  - `x`（X / Twitter）
  - `threads`（Threads）
  - `reddit`（Reddit）
  - `weibo`（微博 / 微博国际版）
  - `coolapk`（酷安）
  - `hupu`（虎扑）
  - `xiaoheihe`（小黑盒）
  - `bluesky`（Bluesky）
  - `nga`（NGA 玩家社区）
  - `bilibili`（Bilibili 国内版 / 国际版）
  - `piliplus`（PiliPlus，含 arm64 原生 TLS 桥接）
  - `netease`（网易云音乐）
- `scripts/`
  - `init_plugin.py`：交互式新插件脚手架生成器
  - `generate_repo_index.py`：自动从构建产物生成主 App 可订阅的 `index.json`
- `docs/` — 完整插件开发与协议文档

## 本地构建与验证

```sh
# 运行所有插件的单元测试与 Manifest 契约测试
./gradlew testDebugUnitTest

# 统一构建全部 15 个插件 APK
./gradlew assembleDebug

# 单独构建某个插件
./gradlew :plugins:zhihu:assembleDebug
```

## 新建社区插件

```sh
python3 scripts/init_plugin.py
```

详细开发指南请参考 [docs/05-developer-guide.md](./docs/05-developer-guide.md)。

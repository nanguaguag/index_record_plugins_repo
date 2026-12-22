# Index Record Plugins

**小茵记录（Index Record）** 官方 LSPosed 采集插件合集仓库。

每个插件都是一个独立的无桌面图标 Android App（基于 **LibXposed API 102**，支持 LSPosed Next / JingMatrix Vector 等现代框架），由 GitHub Actions 统一执行单元测试、零联网权限安全审计、Release 构建，并自动发布到 GitHub Releases 与主应用可订阅的仓库索引 `index.json`。

---

## 官方插件市场订阅地址

主应用（`Index Record` 插件版）已内置官方仓库源，无需手动配置；如需在自定义源中重新添加，可使用：

```text
https://github.com/nanguaguag/index_record_plugins_repo/releases/latest/download/index.json
```

---

## 官方插件列表（15 个平台）

| 图标 | 插件名称 | 模块目录 | 支持目标应用 | 说明 |
| :---: | :--- | :--- | :--- | :--- |
| <img src="icons/zhihu.png" width="32" alt="知乎记录插件"/> | **知乎记录插件** | [`plugins/zhihu`](./plugins/zhihu) | 知乎、`知乎++`、`知乎++ Lite` | 问题、回答、文章、想法、评论 |
| <img src="icons/douban.png" width="32" alt="豆瓣记录插件"/> | **豆瓣记录插件** | [`plugins/douban`](./plugins/douban) | 豆瓣 | 书影音条目、短评、长评、小组话题、日记、动态 |
| <img src="icons/tieba.png" width="32" alt="贴吧记录插件"/> | **贴吧记录插件** | [`plugins/tieba`](./plugins/tieba) | 百度贴吧、`Tieba Lite` | 主帖、楼层回复（含 Protobuf 二进制解析） |
| <img src="icons/x.png" width="32" alt="X记录插件"/> | **X记录插件** | [`plugins/x`](./plugins/x) | X (Twitter) | 推文、引用、回复线程 |
| <img src="icons/threads.png" width="32" alt="Threads记录插件"/> | **Threads记录插件** | [`plugins/threads`](./plugins/threads) | Threads | 主帖、回复（含流式响应解析） |
| <img src="icons/reddit.png" width="32" alt="Reddit记录插件"/> | **Reddit记录插件** | [`plugins/reddit`](./plugins/reddit) | Reddit | 帖子与评论（支持阅读/推送双模式与广告清洗） |
| <img src="icons/weibo.png" width="32" alt="微博记录插件"/> | **微博记录插件** | [`plugins/weibo`](./plugins/weibo) | 微博、微博国际版 | 博文、超话、评论（可选仅记录阅读） |
| <img src="icons/coolapk.png" width="32" alt="酷安记录插件"/> | **酷安记录插件** | [`plugins/coolapk`](./plugins/coolapk) | 酷安 | 动态、图文、评论 |
| <img src="icons/hupu.png" width="32" alt="虎扑记录插件"/> | **虎扑记录插件** | [`plugins/hupu`](./plugins/hupu) | 虎扑 | 帖子、亮评与回复 |
| <img src="icons/xiaoheihe.png" width="32" alt="小黑盒记录插件"/> | **小黑盒记录插件** | [`plugins/xiaoheihe`](./plugins/xiaoheihe) | 小黑盒 | 社区帖子、长文与评论 |
| <img src="icons/bluesky.png" width="32" alt="Bluesky记录插件"/> | **Bluesky记录插件** | [`plugins/bluesky`](./plugins/bluesky) | Bluesky | 帖子、线程与回复 |
| <img src="icons/nga.png" width="32" alt="NGA记录插件"/> | **NGA记录插件** | [`plugins/nga`](./plugins/nga) | NGA 玩家社区 | 主题帖与楼层回复 |
| <img src="icons/bilibili.png" width="32" alt="Bilibili记录插件"/> | **Bilibili记录插件** | [`plugins/bilibili`](./plugins/bilibili) | Bilibili（国内版 / 国际版） | 视频、动态、专栏与评论 |
| <img src="icons/piliplus.png" width="32" alt="PiliPlus记录插件"/> | **PiliPlus记录插件** | [`plugins/piliplus`](./plugins/piliplus) | PiliPlus | 含 `arm64-v8a` 原生 TLS 桥接，捕获视频与动态 |
| <img src="icons/netease.png" width="32" alt="网易云音乐记录插件"/> | **网易云音乐记录插件** | [`plugins/netease`](./plugins/netease) | 网易云音乐 | 歌曲评论与社区内容 |

---

## 快速使用

1. 打开 **小茵记录 → 设置 → 插件管理 → 插件市场**，按需下载并安装对应平台插件（也可直接前往 [Releases](https://github.com/nanguaguag/index_record_plugins_repo/releases) 下载 APK 导入安装）。
2. 在 **LSPosed 管理器** 中启用该插件，并勾选对应的目标应用作用域，重启目标应用。
3. 浏览目标应用后回到小茵记录下拉刷新即可同步；建议在主应用开启 **Root 模式** 以获得免唤醒高速批量直拉体验。

---

## 仓库结构

- `sdk/` — 插件公共 SDK 模块
  - `:sdk:plugin-api`：AIDL 接口与标准 DTO 契约（`IPluginParserService`、`PluginProtocol`）
  - `:sdk:plugin-hook-core`：纯 Java、零 Kotlin 依赖的 LSPosed Hook、Hook 活跃心跳与隔离队列 v2 基础设施
  - `:sdk:plugin-parser-core`：`PluginParserService` 基类（支持主进程 `XposedService` 状态查询与宿主页隔离 `PathClassLoader` 快速解析）
  - `:sdk:plugin-testing`：`plugin-manifest.json` 与 `scope.list` 契约单元测试工具
- `plugins/` — 15 个独立平台插件 App 模块
- `icons/` — 15 个官方插件的高清图标（供插件市场 `iconUrl` 直接展示）
- `scripts/`
  - `init_plugin.py`：交互式新建插件模块脚手架
  - `generate_repo_index.py`：从构建产物自动生成主应用可订阅的 `index.json`（含 SHA-256、体积与图标地址）
- `docs/` — 插件系统架构、协议、Root 兼容与开发者指南文档

---

## 安全与架构特性

- **零联网权限审计**：CI 自动使用 `aapt2` 检查全部插件 APK，严禁声明 `android.permission.INTERNET`，杜绝采集数据外传风险。
- **隔离队列 v2**：各插件在目标 App 私有缓存目录下使用独立子目录 `cache/index_record_queue/<pluginId>/` 与独立文件锁，多插件互不干扰且完全兼容主应用 Root 模式单会话批量直拉。
- **OEM 后台限制兼容**：针对 HyperOS / MIUI / ColorOS 等限制跨应用 `bindService()` 的系统，解析端提供隔离 `PathClassLoader` 快速路径，状态检测结合主进程 `XposedService`、Hook 被动心跳与 Root 队列探测。

---

## 本地构建与开发

### 运行测试与构建

```sh
# 运行所有插件的单元测试与 Manifest 契约测试
./gradlew testDebugUnitTest

# 统一构建全部 15 个插件 Debug APK
./gradlew assembleDebug

# 统一构建全部 15 个插件 Release APK（未配置 Release Keystore 时自动回退 Debug 签名）
./gradlew assembleRelease

# 单独构建某个插件
./gradlew :plugins:zhihu:assembleDebug
```

### 新建社区插件

```sh
python3 scripts/init_plugin.py
```

### CI 与自动发布 Release

- 推送 `v*` 格式标签（如 `git tag -a v1.0.0 -m "..." && git push origin v1.0.0`）或在 GitHub Actions 手动触发 **Release All Plugins** 工作流，即可自动测试、审计、构建全部 15 个插件 APK、生成 `index.json` 并发布 GitHub Release。
- 如需使用正式签名密钥，在仓库 Settings → Secrets 中配置 `SIGNING_KEYSTORE_BASE64`、`SIGNING_STORE_PASSWORD`、`SIGNING_KEY_ALIAS`、`SIGNING_KEY_PASSWORD`（与主应用保持一致即可使插件自动获得「官方」签名认证）。

---

## 文档索引

- [架构设计总览](./docs/README.md)
- [01 - 总体架构与插件边界](./docs/01-architecture.md)
- [02 - 协议规范与 SDK 契约](./docs/02-protocol-and-sdk.md)
- [03 - Root 模式多插件兼容性](./docs/03-root-mode-compatibility.md)
- [04 - 插件浏览、市场与管理](./docs/04-plugin-browser-and-manager.md)
- [05 - 插件开发者指南](./docs/05-developer-guide.md)
- [06 - 插件工程模板规范](./docs/06-plugin-template-spec.md)

<p align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="84" height="84" alt="miss Logo">
</p>
<h1 align="center">miss</h1>
<p align="center"><strong>极简、纯净、无打扰的原生 Android 浏览客户端。</strong></p>
<p align="center">双 WebView 隔离架构 · Compose Cupertino 界面 · 毛玻璃胶囊导航 · 多镜像源热切换 · 广告与页面净化</p>
<p align="center">
  <a href="https://github.com/cuvilox/miss/releases/latest"><img alt="最新版本" src="https://img.shields.io/github/v/release/cuvilox/miss?style=flat-square&amp;color=171717&amp;label=Release"></a>
  <a href="https://github.com/cuvilox/miss/actions/workflows/build-apk.yml"><img alt="Build &amp; Release APK" src="https://github.com/cuvilox/miss/actions/workflows/build-apk.yml/badge.svg"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?style=flat-square&amp;logo=android&amp;logoColor=white">
  <img alt="Kotlin &amp; Compose" src="https://img.shields.io/badge/Kotlin-Compose%20Cupertino-7F52FF?style=flat-square&amp;logo=kotlin&amp;logoColor=white">
</p>
<p align="center">
  <a href="https://github.com/cuvilox/miss/releases/latest"><strong>下载 Android 版</strong></a> ·
  <a href="#界面预览">界面预览</a> ·
  <a href="#核心功能">核心功能</a> ·
  <a href="#开发与构建">本地构建</a> ·
  <a href="CHANGELOG.md">更新日志</a> ·
  <a href="https://github.com/cuvilox/miss/issues">反馈问题</a>
</p>

---

## 下载与安装

前往 **[最新正式版 Releases](https://github.com/cuvilox/miss/releases/latest)** 下载安装包：

| 文件 | 用途 |
| --- | --- |
| `miss-v<版本>.apk` | **Android 通用安装包（支持 Android 8.0 / API 26 及以上），普通用户下载这个** |
| `SHA256SUMS.txt` | APK 校验和文件，用于核对安装包完整性 |
| GitHub 自动提供的 `Source code` | 对应标签的源码快照，不是可直接安装的 APK |

> **首次安装提示**：
> - 本应用为开源独立打包版本，未上架应用商店。安装时若系统提示「禁止安装未知来源应用」或安全检测提醒，请允许当前浏览器/文件管理器的安装权限并选择「继续安装」。
> - 后续版本直接覆盖安装即可，已保存的**登录 Cookie、自定义镜像源与偏好设置**会自动保留。

---

## 界面预览

| 「我的」频道仪表盘 | 账号与设置 · 访问线路 |
| :---: | :---: |
| <img src="docs/images/mine.png" width="280" alt="Compose Cupertino 我的频道仪表盘"> | <img src="docs/images/settings.png" width="280" alt="账号与设置与多镜像源切换"> |

---

## 核心功能

- **双独立 WebView 架构**：「浏览」主页与「我的」二级频道页分别维护独立的 WebView 实例与返回栈，切页互不打断播放进度与列表滚动位置。
- **Compose Cupertino 原生「我的」页**：基于 `Compose Cupertino` 打造纯暗黑原生 iOS 风格面板，集成全宽精选横滑卡、Apple Reminders 风格 2×2 个人库（影片收藏 / 观看历史 / 播放列表 / 女优收藏）、分段频道宫格及独立「账号与设置」页。
- **三态毛玻璃悬浮胶囊（BlurView）**：
  - 主页自动显示 `[ 浏览 | 我的 ]` 实时高斯模糊悬浮切换栏；
  - 进入具体影片、模块列表或设置页自动缩窄变形为 `[ ← 返回 ]` 或 `[ ← 返回 | 🔍 ]`；
  - 点击 `🔍` 在原位平滑延展为毛玻璃搜索胶囊，自动避让输入法，支持模块定向搜索与个人收藏/历史页本地即时筛选，一键退出回到原页面。
- **多镜像源切换 & 自定义源管理**：内置 5 个常用镜像源（`missav.ws` / `missav.ai` / `missav.live` / `missav.com` / `missav123.com`），可在「我的 → 账号与设置 → 访问线路」一键切换，也支持手动添加或删除自定义镜像域名，无需重新打包。
- **默认锁定简体中文（`/cn`）**：无论代理节点位于何地，自动重定向至简体中文路径并附带中文请求头，亦可在设置中随时关闭。
- **广告净化 & 智能去重**：拦截第三方广告域名、底部悬浮广告、非用户主动点击跳转，自动清理网页冗余顶栏、页脚与推广文字块（Cloudflare 验证页自动完整放行）；内置「自动去重影片」开关，自动识别同番号的多个重复版本并优先保留无码流出 / 中文字幕等高价值版本。
- **原生播放器手势 & 持久登录**：横屏与小屏统一支持左右滑动快进/快退（B 站风格极简时间 + 细进度条浮窗）、长按 2.0× 倍速播放（波浪矢量箭头胶囊）、双击直接暂停/继续（不退小屏）、单击呼出/再点隐藏控制栏，退出全屏无缝续播不暂停；持久化 Cookie 与 DOM Storage、自动同步登录态与下载管理。

---

## 交互与导航设计

| 场景 | 底部毛玻璃胶囊形态 | 交互说明 |
| --- | --- | --- |
| 首页 / 「我的」主面板 | `[ 浏览 \| 我的 ]` | 双 Tab 独立保活，支持流畅指示器滑块动画 |
| 视频详情 / 账号与设置 | `[ ← 返回 ]` | 紧凑窄胶囊，不遮挡播放器与内容区，支持系统返回手势 |
| 频道模块 / 个人收藏页 | `[ ← 返回 \| 🔍 ]` | 点击 `🔍` 原地展开搜索胶囊，输入后点击「搜索」或回车执行 |
| 搜索 / 本地筛选结果页 | `[ ← 退出搜索 \| 🔍 ]` | 一键直接返回搜索前的原始频道页，无需逐层回退 |

---

## 数据与隐私

- 本应用为纯本地客户端，不包含任何第三方统计、埋点或数据上报 SDK。
- 登录状态（Cookie / DOM Storage）、镜像源列表（含自定义域名）与主题偏好均仅保存在本机应用沙盒（`SharedPreferences` 与系统 `WebView` 存储）中。
- 在「账号与设置 → 清理页面缓存」中可一键清理网页缓存，同时保留登录状态与自定义线路。

---

## 开发与构建

### 环境要求
- **JDK 17**
- **Android SDK**（`compileSdk = 35`，`minSdk = 26`）
- **Gradle 8.13** / **Android Studio**

### 技术栈
- **Kotlin 2.1** + **AndroidX** (`AppCompat` / `SwipeRefreshLayout` / `WebKit`)
- **Jetpack Compose** + **[Compose Cupertino](https://github.com/schott12521/compose-cupertino)**（原生 iOS 风格组件与 SF Symbols 图标）
- **[BlurView](https://github.com/Dimezis/BlurView)**（底部实时高斯模糊渲染）

### 本地构建

```bash
# 构建 Debug 安装包
gradle assembleDebug

# 构建 Release 安装包（未配置签名环境变量时自动回退调试签名，可直接安装）
gradle assembleRelease
```

产物输出路径：
- Debug：`app/build/outputs/apk/debug/app-debug.apk`
- Release：`app/build/outputs/apk/release/app-release.apk`

### 自动发版（GitHub Actions）

推送语义化版本标签即可触发 [Build & Release APK](.github/workflows/build-apk.yml) 自动构建 APK、生成 `SHA256SUMS.txt` 并发布到 GitHub Releases：

```bash
git tag -a v1.0.1 -m "v1.0.1"
git push origin v1.0.1
```

> 如需在 CI 中使用正式签名证书，可在仓库 **Settings → Secrets and variables → Actions** 配置 `ANDROID_KEYSTORE_BASE64`、`ANDROID_KEYSTORE_PASSWORD`、`ANDROID_KEY_ALIAS`、`ANDROID_KEY_PASSWORD`；未配置时自动使用默认签名保证产物可直接安装。

---

## 目录结构

```text
app/src/main/
├── java/com/miss/app/
│   ├── MainActivity.kt               # 双 WebView 管理、毛玻璃三态导航、原地搜索、多源切换与页面净化
│   ├── FullscreenPlayerContainer.kt  # 横屏全屏原生手势控制（滑动快进、长按 2x 倍速、双击暂停）
│   └── MineMiuixScreen.kt            # Compose Cupertino「我的」主仪表盘与「账号与设置」页面
├── res/
│   ├── layout/activity_main.xml # 主容器与底部三态 BlurView 胶囊布局
│   ├── drawable/                # 矢量图标、毛玻璃边框与胶囊背景
│   └── mipmap-*/                # 自适应应用图标（Adaptive Icon）
└── AndroidManifest.xml          # 权限、自适应图标与 Activity 配置
.github/workflows/
└── build-apk.yml                # CI 构建与 Tag 自动发布 GitHub Release
docs/images/                     # README 界面预览截图
CHANGELOG.md                     # 版本变更记录
```

---

## 帮助与反馈

- 变更记录见 [CHANGELOG.md](CHANGELOG.md)
- 遇到问题或有功能建议，欢迎提交 [Issue](https://github.com/cuvilox/miss/issues)

---

## 免责声明

本项目仅作为原生 Android WebView 与 Jetpack Compose（Compose Cupertino）技术学习及个人自用封装示例，本身不存储、不提供亦不分发任何第三方音视频内容，请遵守所在国家或地区的相关法律法规。

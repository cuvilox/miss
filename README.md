# miss

一个轻量级原生 Android（Kotlin + Jetpack Compose + WebView）封装客户端，提供沉浸式全屏浏览、去广告净化、默认中文锁定与原生 iOS（Compose Cupertino）风格「我的」频道仪表盘。

## 主要特性

- **双独立 WebView 架构**：「浏览」主页与「我的」二级频道各自保留独立页面与滚动状态，切换互不干扰
- **Compose Cupertino 原生「我的」页**：全宽精选横滑卡、Apple Reminders 风格 2×2 个人库（影片收藏 / 观看历史 / 播放列表 / 女优收藏）、分段频道宫格，以及独立「账号与设置」二级页
- **动态毛玻璃底部胶囊（BlurView）**：主页为 `[ 浏览 | 我的 ]`，进入视频、设置或模块页时自动缩窄变形为 `[ ← 返回 ]` 或 `[ ← 返回 | 🔍 ]`，点击 `🔍` 原地延展毛玻璃搜索胶囊，支持频道组合搜索与个人页本地即时筛选
- **多镜像源切换 & 自定义源管理**：内置 5 个常用镜像源（`missav.ws` / `missav.ai` / `missav.live` / `missav.com` / `missav123.com`），支持在「我的 → 账号与设置 → 访问线路」中一键切换，也可手动添加或删除自定义镜像域名，无需重新打包
- **默认锁定简体中文（`/cn`）**：不受代理节点地区影响，并可在设置中随时开关
- **广告与冗余元素净化**：拦截第三方广告域名、底部悬浮弹窗、非用户点击外链跳转、顶部网页导航栏、冗余页脚与推广链接（Cloudflare 安全验证页自动完全放行）
- **持久登录 & 全屏播放**：本地持久化 Cookie/DOM Storage、自动识别登录态、全屏横屏常亮与下载管理

## 技术栈

- **Kotlin** + **AndroidX** (`minSdk = 26`, `compileSdk = 35`)
- **Jetpack Compose** + **Compose Cupertino**（iOS 风格原生组件与 SF Symbols 图标）
- **BlurView**（底部实时高斯模糊悬浮胶囊）
- **Android WebView** + **SwipeRefreshLayout**

## 项目结构

- `app/src/main/java/com/miss/app/MainActivity.kt` - 双 WebView 管理、毛玻璃胶囊导航、原地搜索、广告与页面净化
- `app/src/main/java/com/miss/app/MineMiuixScreen.kt` - Compose Cupertino「我的」主页与「账号与设置」页
- `app/src/main/res/layout/activity_main.xml` - 主容器与底部三态毛玻璃胶囊布局
- `app/src/main/AndroidManifest.xml` - 权限、自适应图标与 Activity 配置
- `.github/workflows/build-apk.yml` - GitHub Actions 自动构建 Debug APK

## 构建方式

1. 使用 **Android Studio** 打开本项目根目录，等待 Gradle Sync 完成。
2. 连接 Android 真机（开启 USB 调试）或启动模拟器，点击 **Run** 直接运行。
3. 或通过命令行构建调试包：

```bash
gradle assembleDebug
```

产物路径：`app/build/outputs/apk/debug/app-debug.apk`

## 免责声明

本项目仅作为原生 Android WebView 与 Jetpack Compose 技术学习及个人自用封装示例，不包含或分发任何第三方音视频内容，请遵守所在国家或地区的相关法律法规。

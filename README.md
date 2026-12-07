# SinoRus TradeLite — Android Client (November 2026 Stable Stack, Room + SQLite)

纯 Android 原生工程（仅使用 **Room + SQLite** 本地持久化，无需配置 PostgreSQL），完全对齐课程设计说明书图 14–23 与第 4、8、10、11.4、12.7 章。

## 主流稳定依赖版本（2026 年 11 月）

| 组件 | 版本 | 说明 |
| :--- | :--- | :--- |
| Android Gradle Plugin (AGP) | `9.5.0` | 内置 Kotlin 支持（不再需要 `kotlin-android` 插件） |
| Kotlin | `2.4.21` | 2026 年 11 月稳定版 |
| KSP | `2.3.12` | 适配 Kotlin 2.4.21 |
| Jetpack Compose BOM | `2026.11.01` | Compose 1.13 + Material 3 1.5 |
| AndroidX Room (SQLite) | `2.8.5` | 本地 8 张业务与离线同步表 (`tradelite.db`) |
| AndroidX Navigation Compose | `2.10.2` | 4 标签底部导航 + 全 14 屏路由 |
| AndroidX WorkManager | `2.12.0` | 15 分钟周期离线同步队列 |
| AndroidX CameraX | `1.7.0` | 离线条码/二维码扫描取景 |
| Dagger Hilt / AndroidX Hilt | `2.60.1` / `1.4.0` | 编译期依赖注入 (KSP) |
| Retrofit / OkHttp | `3.0.0` / `5.5.1` | REST 接口层（可选联调） |
| SDK 配置 | `minSdk 26`, `targetSdk 36`, `compileSdk 37` | 覆盖 Android 8.0+ |

## 运行方式
1. 使用最新稳定版 Android Studio 打开本目录。
2. 等待 Gradle Sync 完成（内置 Room + SQLite 演示数据，首次启动自动初始化）。
3. 直接点击 Run 运行至 Android 8.0+ 模拟器或真机。

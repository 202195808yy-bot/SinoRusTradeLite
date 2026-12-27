# SinoRus TradeLite — Native Android Client (Kotlin + Jetpack Compose + Room Offline-First)

面向中俄跨境 B2B 贸易轻量化协同平台的 **Android 原生客户端**（弗拉基米尔国立大学 ВлГУ ПРИк-223 班课程设计，作者：严尧 / Янь Яо）。

采用 **Offline-first（Room SQLite + WorkManager + 幂等 `sync_log`）** 架构，与统一后端 [sinorus_tradelite_web](https://github.com/202195808yy-bot/sinorus_tradelite_web)（Django 5 + DRF + SimpleJWT）1:1 联调。

---

## 核心功能亮点

- **统一身份认证（密码 / 一次性验证码 OTP + 防爆破锁定）**：支持工作邮箱/用户名 + 密码或 6 位 OTP 验证码登录，实时展示后端 5 次失败锁定（HTTP `429`）提示，自动存储与刷新 JWT 访问令牌，支持 Android Keystore 生物识别快捷登录。
- **多企业组织切换与权限/数据实时同步**：首页工作台与「我的/设置」均内置组织切换器，调用 `/api/v1/organizations/switch/` 实时刷新当前角色、操作权限徽章、JWT 与本地业务数据视野，遵守职责分离（SoD）原则。
- **Offline-first 离线自治与幂等同步**：本地 Room SQLite（`tradelite.db`，8 张核心业务与同步表）支持仓库/口岸无网作业，离线变更自动写入 `sync_log`（全局唯一 `operation_uid`），由 `WorkManager` 周期后台批量回传 `/api/v1/sync/`。
- **全流程外贸协同**：商品与 RFQ 询价创建、供应商报价多维对比、选标成单与 **SHA-256 简易电子签章（63-ФЗ）**、7 阶段订单状态机流转、CameraX 离线条码/二维码扫描、报关单证上传核验、中俄双语会话（RU↔ZH）与三语界面切换（`中文 / Русский / EN`）。
- **4 大主界面产品级交互优化**：
  - **工作台**：支持下拉刷新（Pull-to-Refresh）、等宽快捷入口磁贴、单行筛选胶囊与数量/金额/单位本地化展示；
  - **订单列表**：新增 3 格状态汇总条、搜索框与自动隐藏零计数的筛选胶囊，支持多订单高效检索与活跃阶段进度指示；
  - **双语聊天**：改为自底向上渲染（`reverseLayout`），新增日期分割线、`HH:mm` 时间戳、**发送消息自动翻译（RU↔ZH）**及合并式会话切换栏；
  - **我的/设置**：内联三语切换分段胶囊、在线同步状态徽章、演示账号切换弹窗与退出登录二次确认。
- **单证完整性严格校验**：切换账号/企业时自动重置状态并校验有效订单，补全加载中/空态/不匹配/重试界面，杜绝 `0%` 空订单误判为已通过绿标。
- **Release 包体优化**：启用 `arm64-v8a` ABI 裁剪、R8 代码与资源压缩（`isMinifyEnabled` / `isShrinkResources`）及 `useLegacyPackaging`，控制 Release APK 体积 `≤ 16 MB`。
- **数据库与设计文档同步**：与课设说明书及演示文稿保持 1:1 一致——服务端 PostgreSQL 16（18 张核心表 / 34 条关系 / 38 个外键，7 阶段订单流转，GCS 对象存储），移动端 Room SQLite（8 张本地离线表）。

---

## 主流稳定技术栈

| 组件 | 版本 | 说明 |
| :--- | :--- | :--- |
| Android Gradle Plugin (AGP) | `9.5.0` | 内置 Kotlin 支持 |
| Kotlin | `2.4.21` | 协程 + `StateFlow` 响应式 MVVM |
| KSP | `2.3.12` | 适配 Kotlin 2.4.21 编译期注解处理 |
| Jetpack Compose BOM | `2026.11.01` | Compose 1.13 + Material 3 1.5 |
| AndroidX Room (SQLite) | `2.8.5` | 本地 8 张业务与离线同步表 (`tradelite.db`) |
| AndroidX Navigation Compose | `2.10.2` | 4 标签底部导航 + 13 个页面路由 |
| AndroidX WorkManager | `2.12.0` | 周期性离线同步队列 (`SyncWorker`) |
| AndroidX CameraX | `1.7.0` | 离线条码/二维码扫描取景 |
| Dagger Hilt / AndroidX Hilt | `2.60.1` / `1.4.0` | 编译期依赖注入 |
| Retrofit / OkHttp | `3.0.0` / `5.5.1` | 对接 Django 5 `/api/v1/` REST API |
| SDK 配置 | `minSdk 26`, `targetSdk 36`, `compileSdk 37` | 覆盖 Android 8.0+ |

---

## 本地运行与前后端联调

1. **启动统一 Django 后端**（参见 [sinorus_tradelite_web](https://github.com/202195808yy-bot/sinorus_tradelite_web)）：
   ```bash
   python manage.py runserver 0.0.0.0:8000
   ```
2. **真机 / 模拟器连接配置**：
   - **Android 模拟器**：登录页后端地址填 `http://10.0.2.2:8000/`；
   - **USB / 无线调试真机**：执行 `adb reverse tcp:8000 tcp:8000` 后地址填 `http://127.0.0.1:8000/`（或同一局域网 IP `http://<LAN_IP>:8000/`）。
3. **命令行构建与测试**（推荐使用 `--no-daemon`）：
   ```bash
   ./gradlew testDebugUnitTest assembleDebug --no-daemon
   ```
4. **演示账号**（统一密码 `TradeLite2026!`）：`buyer_ivan`（支持双俄企组织切换）、`supplier_li`、`logistics_sergey`、`customs_elena`、`finance_olga`。

---

## 仓库与作者

- **作者**：严尧（Янь Яо），弗拉基米尔国立大学（ВлГУ），ПРИк-223 班
- **Android 仓库**：[github.com/202195808yy-bot/SinoRusTradeLite](https://github.com/202195808yy-bot/SinoRusTradeLite)
- **Web 统一后端仓库**：[github.com/202195808yy-bot/sinorus_tradelite_web](https://github.com/202195808yy-bot/sinorus_tradelite_web)

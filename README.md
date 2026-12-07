# NewAircraftwar

将 Java/Swing 版《飞机大战》迁移到 Android。目标是交付竖屏触控射击、三档单机难度、本地与联网排行榜，以及双人实时分数对战。

*An Android migration of a Java/Swing aircraft shooter for a software construction course.*

[开发状态](#开发状态) · [Quick Start](#quick-start) · [版本对照](#版本对照) · [变更记录](#变更记录) · [English](#english)

[迁移任务书](docs/迁移计划与任务书.md) · [小组分工与验收](docs/分工与验收.md) · [AI 使用日志](docs/AI使用日志.md)

## 开发状态

**项目已进入安卓迁移阶段。** 仓库中的桌面版用于复现原有玩法，安卓开发按以下顺序推进。

| 模块 | 当前进度 |
| --- | --- |
| 桌面对照基线 | 已入仓。包括三档难度、敌机与道具、音效和本地 CSV 排行榜。[固定基线 47c577c](https://github.com/Zachary-Jin/AircraftWar/tree/47c577c66776147cd3a47da75eadef87fc41e9b5) |
| Java 战斗内核 | core 已接入五种弹道、实体工厂、碰撞、计分、冰冻与火力时限。 |
| Android 客户端 | 已实现难度与声音设置首页、三档地图、暂停恢复及结算重开。 |
| 存储与网络 | 实验四采用 Room 保存本地成绩。服务端提供 HTTPS 云榜和 WebSocket 双人比分对战。 |

## Quick Start

### Android 客户端

用 Android Studio Panda 打开仓库根目录，选择 app 与 API 30 或更高的设备。构建使用 Gradle 9.2.1、AGP 9.0.0、SDK 36 和 JDK 17 或以上（本机使用 Panda 自带 JBR 21）。

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:installDebug
```

调试包输出到 `app/build/outputs/apk/debug/app-debug.apk`。

### 规则测试与本地服务

运行 `.\gradlew.bat :core:test` 回归碰撞、单发计分、冰冻与重开。运行 `.\gradlew.bat :server:run` 启动 Spring Boot，访问 http://127.0.0.1:8080/health 检查服务。

### 运行桌面对照基线

需要 JDK 11 或更高版本、Maven 和桌面图形环境。从仓库根目录执行。

```bash
git clone https://github.com/Zachary-Jin/2026Aircraftwar.git
cd 2026Aircraftwar
mvn test
java -cp target/classes edu.hitsz.application.Main
```

桌面版用鼠标拖动英雄机并自动射击。资源按相对路径加载，请保持运行目录为仓库根目录。[原桌面工程](https://github.com/Zachary-Jin/AircraftWar)

## 版本对照

| 能力 | 桌面基线 | 安卓目标 |
| --- | --- | --- |
| 操作与绘制 | 鼠标、Swing 窗口 | 触控与竖屏适配，Canvas 按状态快照绘制 |
| 战斗循环 | 桌面定时器和面板 | 每局独立的 Java 内核，以 40 ms 固定步长更新 |
| 结算与存储 | 结算弹窗、按难度分开的 CSV | 单局生成一次结算结果，SQLite 保存成绩 |
| 联网能力 | 单机游戏和本地榜单 | 云榜按对局 ID 去重，双人使用共同刷怪脚本比拼分数 |

[比较桌面原始提交与当前 main](https://github.com/Zachary-Jin/2026Aircraftwar/compare/c11d558...main)

## 变更记录

### 2026-12-08 · 实验三

接入三档难度、设置、结算、MediaPlayer 和 SoundPool。模拟器逐档启动、Home 恢复、困难局结束后再开及静音持久化通过。

### 2026-12-08 · 实验二 4/4

接入纯 Java 规则、滚屏、触控、计分与 Spring Boot。4 项 JVM 回归通过，模拟器实机画面显示战斗结束及 40 分，服务健康检查返回 up。

### 2026-12-08 · 实验二 3/4

SurfaceView 子线程绘制逻辑战场，API 30 上成功安装启动，截图确认等比显示地图与英雄机。

### 2026-12-08 · 实验二 2/4

迁入 16 张地图与精灵，按原始像素加载；APK 构建安装通过，截图确认简单地图与英雄机可见。

### 2026-12-08 · 实验二 1/4

建立 Java Android 工程，API 30 模拟器安装成功，冷启动 MainActivity 返回 Status ok。

### 2026-12-08 · 核对正式开题书

对照附录 B、C 核对三模块边界、A/B 职责和云榜验收项；将 Room、Spring Boot 与断网重试纳入本轮计划。

### 2026-12-08 · 实验一

核对四份指导书及桌面模块，确认 A 提供原工程，完成任务书、两项网络设计及 A/B 课堂分工。已逐项核对实验一要求。

### 2026-11-23 · 桌面基线与安卓迁移启动

- **桌面基线** 修复撞机漏判、单发重复命中、重复冰冻和 CSV 坏行中断读取。
- **安卓进度** 本地纯 Java 原型已完成不射击、直射、双发直射、散射和环射。5 项内核测试与 30 组新旧弹道对照通过。
- **仓库文档** 将开发状态、Quick Start 和版本对照集中到本页，在 `AGENTS.md` 中登记提交记录约定。仓库内 4 项桌面测试通过，已核对桌面入口与资源路径。

### 提交记录约定

每次提交都在本 README 的「变更记录」追加一条，最新记录放在最上方。写明日期、版本或开发阶段、实际改动及验证结果。涉及版本、模块状态、依赖或运行命令时，同一提交同步更新对应章节。验证范围按实际执行情况记录。

## English

This project ports a desktop aircraft shooter to Android. The migration starts with a standalone Java combat core, followed by touch controls, rendering, local scores, a cloud leaderboard, and two-player score challenges.

The repository includes the desktop baseline and an Android app. See Quick Start for the build and installation commands.

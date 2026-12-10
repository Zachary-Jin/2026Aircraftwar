# NewAircraftwar

将 Java/Swing 版《飞机大战》迁移到 Android。目标是交付竖屏触控射击、三档单机难度、本地与联网排行榜，以及双人实时分数对战。

*An Android migration of a Java/Swing aircraft shooter for a software construction course.*

[开发状态](#开发状态) · [Quick Start](#quick-start) · [版本对照](#版本对照) · [变更记录](#变更记录) · [English](#english)

[迁移任务书](docs/迁移计划与任务书.md) · [小组分工与验收](docs/分工与验收.md) · [AI 使用日志](docs/AI使用日志.md)

## 开发状态

本分支交付实验一至四。根目录可直接作为 Android Studio 工程打开，原桌面版保留作玩法对照。

| 模块 | 当前进度 |
| --- | --- |
| 桌面对照基线 | 已入仓。包括三档难度、敌机与道具、音效和本地 CSV 排行榜。[固定基线 47c577c](https://github.com/Zachary-Jin/AircraftWar/tree/47c577c66776147cd3a47da75eadef87fc41e9b5) |
| Java 战斗内核 | core 已接入五种弹道、实体工厂、碰撞、计分、冰冻与火力时限。 |
| Android 客户端 | 已实现难度与声音设置首页、三档地图、暂停恢复及结算重开。 |
| 存储与网络 | SQLiteOpenHelper 保存本地成绩（`rank.db`），WorkManager 重试上传，Spring Boot/H2 提供 HTTPS 分难度云榜。双人比分对战列入实验五。 |

## Quick Start

### Android 客户端

用 Android Studio Panda 打开仓库根目录，选择 app 与 API 30 或更高的设备。构建使用 Gradle 9.2.1、AGP 9.0.0、SDK 36 和 JDK 17 或以上（本机使用 Panda 自带 JBR 21）。

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:installDebug
```

调试包输出到 `app/build/outputs/apk/debug/app-debug.apk`。

### 单独启动云榜（Windows）

打开模拟器，在项目根目录双击 [启动云榜.cmd](启动云榜.cmd)。看到“云榜已就绪”或“云榜已经运行”后，打开游戏的“排行榜”，选择“云榜”和本局难度。首次启动服务的窗口需保持打开，按 Ctrl+C 停止服务。

脚本会为当前在线的模拟器或 USB 调试设备设置 8443 端口转发。模拟器后启动或重新连接时，再双击一次即可补上转发。单机游戏和本地榜可以直接在应用里使用。

### Windows 课堂演示

在 Android Studio 的 Device Manager 启动 API 30 以上的模拟器，或连接一部开启 USB 调试的手机。打开项目根目录的 PowerShell，执行：

```powershell
.\scripts\课堂演示.ps1
```

若有多台设备，用 `-Device emulator-5554` 指定其中一台。脚本运行内核测试，安装 APK，将设备 8443 端口转发到电脑，然后打开首页并启动 HTTPS 服务。看到 Tomcat 的 8443 启动日志后可验收云榜。保留这个终端，Ctrl+C 结束服务。音乐开关控制整局，主页可进入三档难度或直接查榜。

**双设备。** 保持第一台的服务运行。用 SDK 的 adb 在第二台设备安装同一个 APK，并单独设置转发。两台设备在云榜中选择相同难度，点击刷新可见同一排名。

```powershell
$adb = "$env:LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"
& $adb devices
& $adb -s emulator-5556 install -r app/build/outputs/apk/debug/app-debug.apk
& $adb -s emulator-5556 reverse tcp:8443 tcp:8443
```

**分开运行。** `.\gradlew.bat :server:test` 检查同局并发去重、分难度查询、分页排序和内容冲突。`.\gradlew.bat :core:test` 检查碰撞、计分、冻结和重新开局。`.\gradlew.bat :server:run` 启动服务，健康检查路径为 `GET /health`。服务绑定电脑回环地址，云榜数据保存在 `server/data/`。手机成绩保存在应用私有目录的 `databases/rank.db`。

**成绩同步。** 结算页输入昵称并保存后，即可离线查本地榜。联网后 WorkManager 重试，也可点“刷新并重试”。按本局 UUID 去重，同分按服务端提交时间升序排列。删除只影响本机选中的记录，已经上传的成绩会继续显示在云榜。

**HTTPS 配置。** 默认调试地址为 `https://localhost:8443`。Gradle 在本机生成开发证书和私钥，调试 APK 仅对 localhost 信任该证书。第一次构建或清理 server/build 后，安装同次构建的 APK。使用已部署的 HTTPS 服务时，可用 `-PscoresUrl=https://你的域名` 构建，远端域名使用系统受信证书。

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
| 联网能力 | 单机游戏和本地榜单 | 云榜按对局 ID 去重。实验五计划使用共同刷怪脚本比拼分数 |

[比较桌面原始提交与当前 master](https://github.com/Zachary-Jin/2026Aircraftwar/compare/c11d558...master)

## 变更记录

### 本地存储与音频对齐课件写法

按实验三、四课件重写两块实现，行为不变。

- **实验四 · 本地存储**：移除 Room 依赖，改为课件的 `SQLiteOpenHelper` + `Cursor` 写法。新增 `RankDbHelper`（`onCreate` 建 `scores` 表与 `idx_rank` 索引、`onUpgrade` 迁移），`ScoreDao` 用 `ContentValues` 与 `insert/query/update/delete` 完成增删改查，查询后按课件要求 `close()` 游标。数据库文件改为 `databases/rank.db`，`ScoreEntry` 去掉注解成为普通数据类，`ScoreDatabase` 只保留单实例与 IO 线程池。榜单改为删除后重新查询并 `notifyDataSetChanged()` 刷新。
- **实验三 · 音频**：新增 `music` 包的 `MyMediaPlayer`（`bgm.wav` 与 `bgm_boss.wav` 互斥切换、循环、暂停恢复）与 `MySoundPool`（`bullet_hit`、`bomb_explosion`、`get_supply`、`game_over` 四个预加载短音），由 `BaseGame` 在每帧快照上触发；`GameActivity` 只保留终局跳转，`ResultActivity` 复用 `MySoundPool` 补一次结束音。删除原 `AudioManager`。
- **验证**：`core` 40 个源文件、`app` 16 个源文件的 javac 编译校验通过。APK 构建、`:core:test`、`:server:test` 需在装有 Android SDK 的机器上复跑；服务端代码未改动。

### 独立云榜启动入口

新增 Windows 双击启动脚本，自动连接在线设备并复用已运行的服务。已验证独立启动、重复运行、HTTPS 查榜和模拟器端口转发。

### 实验一至四课堂验收

细化 A/B 逐实验分工、结算字段交接和六分钟双设备演示流程。复核文档中的源码入口，并重跑 4 项内核测试和 2 项服务端测试，全部通过。

### 安卓工程并入主线

将实验一至四的安卓迁移成果合入主线，保留各实验提交。变更记录按开发阶段整理。离线构建 APK 成功，4 项内核测试与 2 项服务端测试全部通过。

### 实验四

交付 Room 本地榜、按 ID 删除、WorkManager 离线重试及 Spring Boot HTTPS 云榜。双模拟器分榜查询与恢复连接自动上传通过，六次并发提交只产生一条记录。干净源码构建、4 项内核测试、2 项服务端测试和课堂脚本通过；Android Lint 为 0 错误、14 条警告。

### 实验三

接入三档难度、设置、结算、MediaPlayer 和 SoundPool。模拟器逐档启动、Home 恢复、困难局结束后再开及静音持久化通过。

### 实验二 4/4

接入纯 Java 规则、滚屏、触控、计分与 Spring Boot。4 项 JVM 回归通过，模拟器画面显示战斗结束及 40 分，服务健康检查返回 up。

### 实验二 3/4

SurfaceView 子线程绘制逻辑战场，API 30 上成功安装启动，截图确认等比显示地图与英雄机。

### 实验二 2/4

迁入 16 张地图与精灵，按原始像素加载；APK 构建安装通过，截图确认简单地图与英雄机可见。

### 实验二 1/4

建立 Java Android 工程，API 30 模拟器安装成功，冷启动 MainActivity 返回 Status ok。

### 实验一

核对四份指导书及桌面模块，确认 A 提供原工程，完成任务书、两项网络设计及 A/B 课堂分工。已逐项核对实验一要求。

### 桌面基线与安卓迁移启动

- **桌面基线** 修复撞机漏判、单发重复命中、重复冰冻和 CSV 坏行中断读取。
- **安卓进度** 本地纯 Java 原型已完成不射击、直射、双发直射、散射和环射。5 项内核测试与 30 组新旧弹道对照通过。
- **仓库文档** 将开发状态、Quick Start 和版本对照集中到本页，在 `AGENTS.md` 中登记提交记录约定。仓库内 4 项桌面测试通过，已核对桌面入口与资源路径。

### 提交记录约定

每次提交都在本 README 的「变更记录」追加一条，最新记录放在最上方。写明版本或开发阶段、实际改动及验证结果。涉及版本、模块状态、依赖或运行命令时，同一提交同步更新对应章节。验证范围按实际执行情况记录。

## English

This project ports a desktop aircraft shooter to Android. The migration starts with a standalone Java combat core, followed by touch controls, rendering, local scores, a cloud leaderboard, and two-player score challenges.

The repository includes the desktop baseline and an Android app. See Quick Start for the build and installation commands.

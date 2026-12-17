# 人物备忘录（Memorandum）

一本用来记住身边的人，也给自己留点空间的 Android 手账。可以记下朋友的咖啡口味、保存一段声音，或给一年后的自己写封信。

**无需账号，记录保存在本机。** 人物、相册、情绪日历和时间胶囊都可以离线使用。只有主动翻开「答案之书」抽取答案时，应用才会向配置的服务发起网络请求。

## 从哪里开始

| 底部栏目 | 可以做什么 |
| --- | --- |
| 人物 | 在照片墙、紧凑列表和关系星球之间切换。按关系筛选，按姓名或更新时间排序，搜索姓名、简介、词条和对话。 |
| 拾光 | 回答每日一问，按时间回看记录，按月浏览相册，在情绪日历里补记心情，或写一封定期打开的时间胶囊。 |
| 答案 | 心里默念问题，轻触书封或向左滑动。书页翻动后，签卡会展开显示中英文答案。再次轻触可重抽，右滑或按返回键合书。 |
| 设置 | 切换白纸与星夜、六种主题色和轻触反馈，配置悬浮助手和桌面组件，管理关系、分类与备份。 |

第一次打开时，人物簿是空的。点 **人物 → 右下角 ＋** 新建档案，进入详情后添加词条。也可以从 **拾光 → 写一句** 开始，选择「新建『自己』」把第一条记录留给自己。

首次建库会写入 6 种关系（朋友、同事、家人、同学、客户、其他）和 4 个分类（兴趣爱好、性格特点、生活习惯、重要日期）。首次保存每日一问时，应用会按需创建「拾光」分类。

## 记录与回看

- **照片**：每条词条最多 4 张。导入时会重新编码为 JPEG，长边不超过 1600 像素，每张不超过 512 KiB。应用保存的是压缩副本，不适合作为原图备份。
- **音视频**：每条词条最多 3 个音视频附件，单个不超过 100 MiB。可在词条里录音、选择音频或视频，也可从其他应用的系统分享面板导入。保存后在词条详情中播放。
- **悬浮助手**：在设置中开启并授权，点悬浮球后先选人物。可手动输入、点「读取剪贴板」收集对话，或点「＋ 音视频」进入附件表单。只有主动点击才会读取剪贴板。
- **桌面组件**：在 **设置 → 桌面小组件 → 添加到桌面** 中添加。紧凑布局显示日期和每日一问，拉高后可直接记录心情或抽取答案。组件不展示私人记录。
- **情绪与胶囊**：每天可选一种心情，短记选填，也可修改或删除。胶囊按手机本地日期判断是否到期，未到期时不显示正文；这是一项阅读限制，不是加密保护。

有附件时可以留空词条名称。删除词条会一并删除其中的附件；删除人物会一并删除关联词条、附件和原始对话。

## 备份与换机

入口：**设置 → 备份与恢复**。备份包含人物、关系、分类、词条、照片、音视频、原始对话、情绪和时间胶囊，不包含主题色等设备偏好。

> **接收备份不会修改本机记录。确认恢复会替换全部记录，不会合并。** 恢复前应用会自动保留一份本机快照。卸载应用或清除应用数据也会删除本机备份，请先完成迁移并核对新手机上的记录。

1. 两台手机都安装支持该备份格式的版本，开启蓝牙，在系统设置中完成配对。
2. **旧手机**：点「创建本机备份」，确认时间和记录数量。
3. **新手机**：点「从旧手机接收」，选择旧手机并点「开始接收」，屏幕会显示 6 位验证码。
4. **旧手机**：在对应备份下点「迁移到新手机」，选择新手机，输入验证码，在 2 分钟内建立连接。
5. **新手机**：收到并校验通过后，核对「蓝牙收到」的备份信息。需要应用这份数据时，再点「恢复」并确认替换。

蓝牙只用于已配对设备间的整份备份迁移，单份传输上限为 1 GiB。备份使用 SHA-256 校验完整性，文件本身未加密，请只迁移到自己信任的设备。

## 网络与权限

| 场景 | 使用范围 |
| --- | --- |
| 答案之书 | 默认请求 `GET https://60s.viki.moe/v2/answer`，不提交问题、人物、对话或附件。断网或限流时可稍后重试。 |
| 录音 | 主动点「录音」后申请麦克风权限。切到后台会停止录音。拒绝授权仍可导入已有文件。 |
| 文件导入 | 使用系统选择器或接收其他应用主动分享的单个音视频文件。不能直接读取微信私有聊天语音；仅支持微信允许另存或分享且设备能识别的文件。 |
| 悬浮助手 | 使用悬浮窗权限和前台服务，Android 13 及以上还会申请通知权限。不开启助手也能在应用内记录。 |
| 蓝牙迁移 | 只列出已配对设备。Android 12 及以上需授权「附近设备」，本机备份不需要蓝牙权限。 |

使用默认答案服务无需配置密钥。自建兼容服务可在 **设置 → 高级设置 → 答案之书** 中填写 HTTPS 地址，核对请求地址后确认更换。要切回默认服务，选择「恢复官方」并确认。

## 构建与测试

准备 Android SDK Platform 37，并在项目根目录的 `local.properties` 中设置 `sdk.dir`。使用仓库自带的 Gradle Wrapper；[Gradle Daemon 配置](gradle/gradle-daemon-jvm.properties) 指定 JDK 25。应用最低支持 Android 7.0（API 24），`compileSdk` 和 `targetSdk` 均为 37。

```bash
# 在项目根目录运行全部模块单元测试，并构建 Debug APK
./gradlew test :app:assembleDebug

# 安装到已连接并授权 USB 调试的 Android 设备
./gradlew :app:installDebug
```

- Debug APK：`app/build/outputs/apk/debug/app-debug.apk`
- 应用 ID：`com.jfeng2048.memorandum`
- 构建和依赖版本：[Gradle Wrapper](gradle/wrapper/gradle-wrapper.properties) · [版本目录](gradle/libs.versions.toml) · [Android 应用约定](build-logic/convention/src/main/kotlin/AndroidApplicationConventionPlugin.kt)

## 工程结构

Kotlin 多模块工程，使用单 Activity、Jetpack Compose Material 3、Navigation Compose、Hilt、Room 和 KSP。页面采用 MVI，通过 `UiState`、`Event` 和 `Effect` 管理状态与交互。

| 目录 | 职责 |
| --- | --- |
| [app](app) | 应用入口、导航装配、系统分享接收、桌面组件 |
| [core](core) | 日期工具、路由、设计系统、悬浮主题资源加载 |
| [domain](domain) | 纯 Kotlin 模型、仓库接口、搜索过滤和每日问题 |
| [data](data) | Room、仓库实现、偏好设置、媒体处理、答案服务与备份格式 |
| [feature/home](feature/home) | 四个底栏页面、关系星球、情绪日历、时间胶囊和翻书动画 |
| [feature/person](feature/person) · [feature/entry](feature/entry) | 人物档案、词条编辑和附件导入 |
| [feature/relationship](feature/relationship) · [feature/category](feature/category) | 关系与词条分类管理 |
| [feature/transfer](feature/transfer) | 本机备份、蓝牙迁移和恢复界面 |
| [service/floating](service/floating) | 悬浮助手前台服务与收集面板 |
| [build-logic](build-logic) | Android、Compose、Hilt、Room 和 JVM 约定插件 |

功能模块之间不互相依赖，通过 `domain` 接口访问数据，由 [AppNavHost](app/src/main/kotlin/com/jfeng2048/memorandum/navigation/AppNavHost.kt) 连接页面。完整模块清单见 [settings.gradle.kts](settings.gradle.kts)。

**数据兼容性**：Git 标签 `v1.2.0` 对应 [Room 数据库 v9](data/src/main/kotlin/com/jfeng2048/memorandum/data/local/AppDatabase.kt)，提供 `6 → 7 → 8 → 9` 迁移。缺少迁移路径时仍可能重建数据库，详见 [DatabaseModule](data/src/main/kotlin/com/jfeng2048/memorandum/data/di/DatabaseModule.kt)。[备份格式](data/src/main/kotlin/com/jfeng2048/memorandum/data/backup/BackupFormat.kt) 写入 `MBK3`，可读取 `MBK1`、`MBK2` 和 `MBK3`。

## 开发与设计资料

- [项目开发规范](AGENTS.md) · [开发笔记](docs/develop/develop.md) · [悬浮窗实现笔记](docs/develop/android-floating-window-notes.md)
- [悬浮主题资源](core/floatingtheme/src/main/assets/floating_themes) · [Lucide 图标许可](feature/home/src/main/assets/lucide-LICENSE.txt)

以下为历史版本的设计资料，界面和功能以对应版本为准。下载 HTML 后可在浏览器中打开交互原型。

| 版本 | 需求 | 交互原型 | 预览 |
| --- | --- | --- | --- |
| v1.1.0 | [PRD](docs/PRDs/v1.1.0.md) | [HTML](docs/prototype/v1.1.0.html) | [PNG](docs/images/v1.1.0.png) |
| v1.0.0 | [PRD](docs/PRDs/v1.0.0.md) | [HTML](docs/prototype/v1.0.0.html) | [PNG](docs/images/v1.0.0.png) |

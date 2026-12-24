# 筊杯（JiaoBei）

> **中文名称：筊杯**（系统桌面/应用信息里的 launcher label 为 `筊杯`，顶栏、关于页、分享文本头均以“筊杯”为主名称）；英文品牌与全部工程标识为 **JiaoBei**（包名 `com.jiaobei.app`，内部类 `JiaoBeiApp` / `JiaoBeiRoot` / `JiaoBeiTheme`，数据库 `jiaobei_history.db`，设置文件 `jiaobei_settings`，Gradle 属性 `jiaobei.updateRepo`，Release 资产名 `JiaoBei-<version>.apk/.aab`）。由于 applicationId 已更换，之前用旧包名安装的测试包不会被覆盖，需先卸载旧测试包再安装。

一款原生 Android 应用，用**二枚筊杯**的传统民俗问卜方式，把心里的问题落成一个可以保存、分享的“卦录”。技术栈为 **Kotlin + Jetpack Compose**，单 Activity、自绘拟态民俗风界面；不使用第三方 UI 库、DI 框架、网络库或 ORM。

- 包名：`com.jiaobei.app`（debug 构建自动加 `.debug` 后缀）
- 当前版本：`1.1.1`（`versionCode = 4`）
- 最低系统：Android 9（API 28）；`targetSdk = 37`
- 语言：简体中文

---

## 1. 功能总览

| 模块 | 实现 |
| --- | --- |
| 问卜 | 输入问题（最多 60 字，自动去换行），**上下摇动**手机或点按钮投掷**二枚**筊杯（左右晃动不触发）；二枚为有序二元组，共 4 种结果，按传统习俗归并为 3 种卦象（圣杯 / 笑杯 / 阴杯） |
| 筊杯与卦象 | 每枚筊杯为 `YANG`（阳面·平面朝上）/ `YIN`（阴面·凸面朝上）；一平一凸 = 圣杯，两平 = 笑杯，两凸 = 阴杯；见下表 |
| 结果解读 | 每个卦象含卦名、吉凶（`Fortune`：上吉 / 中平 / 不利，双字吉凶印章 `SealMark` 单行显示、双字缩放 0.40 不再被裁切）、签语、简明解读（卦意）与行止建议；另设**所问场景**维度：`QuestionScene` 9 类（事业 / 感情 / 财运 / 学业 / 出行 / 健康 / 人际 / 抉择 / 综合）× 3 卦象 = 27 条独立场景短评 `SceneGuidance`（4 字结论 + 20–60 字解读），`SceneReadingCatalog` 提供全量读取，`QuestionSceneClassifier` 按问题关键词加权自动归类（具体主题优先于“该不该/要不要”等抉择词，未命中回退综合），结果页同时给出**匹配场景详解**与**可点选的 3×3 场景速览**（格内显示“场景名 + 4 字结论”，当前选中项朱砂高亮；点选任意格即可切换下方“场景详解”卡查看该场景完整解读，27 条场景解读全部可达）；真实筊杯图片由内置文生图模型 `seedream_5.5` 生成并做透明通道校验/统一裁切（`drawable-nodpi/cup_yang.png`、`cup_yin.png`，512×512 RGBA；用户本轮指定的 LowSeek 接口调用失败，见 9.4），配 1800ms 多阶段随机投掷编排（蓄势聚拢后仰 → 弹射翻飞：两枚不同高度抛物线/横向弧线、端对端翻面切换阴阳贴图、Z 轴 360°/720° 旋转、透视倾斜、放大，带 2 层残影拖尾 → 落台压扁 + 冲击环与金尘粒子 → 回弹/二次微弹 → 阻尼摆动定筊）；每次投掷由 `tossToken` 生成不同随机参数（落点、倾角、旋转、飞行高度、弹跳幅度），舞台顶栏与杯下实时显示“起势 / 翻飞 / 落台 / 回弹 / 定筊”相位 |
| 结果弹出 | 每次投掷落定（`state.revealed` 且 `tossToken` 递增）后，`HomeScreen` 自动弹出 `ResultDialog` 结果弹窗，展示真实筊杯图、卦象、双字吉凶印章、签语、简明解读、场景详解卡（默认匹配问题自动归类的场景，可点选 3×3 场景速览任意格切换查看全部 9 类场景解读）、3×3 可点选场景速览与“再问一卦 / 分享此卦 / 保存图片 / 收起”；**“所问何事”独立成块**（标签行右侧显示“所问归类 · 事业”等，正文完整问题最多 6 行、不省略），位于卦名下方、筊杯卡上方，正文结果卡同一位置也保留该块；弹窗为**紧凑一屏版**：`BoxWithConstraints` + `WindowInsets.safeDrawing` 按可用宽高自适应（两栏筊杯卡 46–58dp 杯图、compact/tight 两档字号与间距、卦意最多 4 行、场景详解最多 3 行、场景速览每格一行场景名 + 一行 4 字结论，所问不截断），按 Compose 尺寸估算内容约 650–690dp，1080×2344 竖屏安全区可用高度约 760dp 可一屏完整显示；可用高度不足约 650dp 的小屏/横屏/超大字体保留 `verticalScroll` 兜底（真机新排版未实测）；关闭后正文结果卡仍保留（含 `AdviceBlock` 行止建议、可点选切换的场景速览与含“行止总纲”的场景详解卡），其底部同样有“再问一卦 / 分享此卦 / 保存图片” |
| 投掷音效 | `CupSoundPlayer` 用系统框架 `MediaPlayer` 播放 `res/raw/cup_clack.wav`（木筊落台 clack，单声道 22050Hz 16-bit，约 0.87s）；新投掷动画 1188ms（`TossTimeline.LANDING_MS`，1800ms 时间轴的 66%）首次落台时刻触发音效并伴随触感反馈，1880ms 揭示结果并弹出弹窗，不重播历史投掷 |
| 摇动检测 | `ShakeDetector` 纯 Kotlin：**只认上下（竖直）晃动**。低通重力基准仅在总加速度接近标准重力（±1.5 m/s²）时更新，摇动瞬间冻结基准，避免水平晃动污染方向；把线性加速度投影到重力方向，要求竖直分量 ≥ 8.5 m/s² 且 ≥ 水平分量 × 1.5 才触发；**左右/水平晃动（含持续左右甩动）垂直分量为 0，不触发**；**陀螺仪可选辅助**（竖直分量 ≥ 4.5 且角速度 ≥ 3.0 rad/s 可降低阈值，但仍必须竖直方向占优，不能绕过方向门限）；释放迟滞 3.2 m/s²、1.2s 冷却、采样间隔超过 250ms 时重设重力基准并等待释放后再武装。`ShakeSensorMonitor` 强制注册加速度计、陀螺仪尽力注册，只用加速度事件时间戳喂检测器 |
| 传感器降级 | 无加速度计、加速度计 `registerListener` 返回 `false` 或摇动开关关闭时，自动改用主按钮手动投掷，并在界面说明原因；没有陀螺仪也能正常上下摇动触发；左右晃动不触发；不会崩溃 |
| 历史记录 | SQLite 本地存储（schema v3）；列表、展开详情（卦意、行止建议，并追加“所问场景 · 类别 + 4 字结论 + 场景解读”卡）、收藏筛选、单条分享、单条删除、清空（均带确认弹窗）；展开后的记录卡新增“存图”，与展开界面一致并可保存到相册 |
| 分享 | `ShareTextFormatter` 纯 Kotlin 拼装文本（卦名、所问、二筊、签语、解读、建议、所问归类与场景解读、吉凶落款、免责声明），经 `ACTION_SEND` + `createChooser` 分享 |
| 结果存图 | 弹窗结果卡、正文结果卡、历史记录展开卡均可保存为 PNG：用 Compose `rememberGraphicsLayer()` + `Modifier.drawWithContent { layer.record { drawContent() }; drawLayer(layer) }` 捕获**真实渲染**的结果卡（不是另画一套 Canvas），保存期间切到 capture 模式隐藏按钮/收起/点选提示等交互控件，捕获图在 Android 9+ 上可能是 `GraphicsLayer.toImageBitmap()` 返回的 HARDWARE 位图（`Bitmap.createBitmap(Picture)` + `requiresHardwareAcceleration`），合成前统一 `Bitmap.copy(ARGB_8888, false)` 复制为软件位图，避免软件 Canvas 绘制时报 `Software rendering doesn't support hardware bitmaps`；再用 Android Canvas 把软件位图合成到当前主题的纸面渐变背景上（含顶部柔光、纸纤维、角云、柔和阴影），保持与界面一致的主题配色、所选场景高亮、所问何事、真实筊杯图、卦象、简明解读、场景详解、3×3 场景速览与免责声明；输出 PNG 宽度上限 1440px（超宽等比缩放），文件名 `筊杯_<卦象>_yyyyMMdd_HHmmss.png`（重名追加 `_1`/`_2`，过滤非法字符、空标题回退“卦象”）；Android 10+ 通过 MediaStore 写入 `Pictures/JiaoBei`（`IS_PENDING` 占位，失败清理），Android 9 先申请 `WRITE_EXTERNAL_STORAGE` 后直接写公共 Pictures 目录并 `MediaScannerConnection.scanFile` 通知相册；保存成功/失败用 Toast 提示 |
| 设置 | 四套配色主题：朱砂笺 Cinnabar、青黛卷 Indigo、玄漆描金 Lacquer（深色）、檀木简 Sandalwood；摇动投掷开关；触感反馈开关；全部写入 DataStore Preferences 单一设置源，主题全局生效（含状态栏/导航栏图标明暗） |
| 关于 | 应用名、版本号/build、技术栈、支持范围、权限说明、应用内更新面板 |
| 应用内更新 | 从 GitHub Releases 最新发布检查更新：版本比较、Release Notes 摘要、APK 大小/短 SHA-256 展示、HTTPS 流式下载（进度/取消）、SHA-256 校验、`FileProvider` 拉起系统安装器；失败可分场景重试 |

### 3 种传统卦象（二筊）

| 卦象 | 二筊组合（顺序不限） | 有序结果数 | 独立均匀概率 | 吉凶 |
| --- | --- | ---: | ---: | --- |
| 圣杯 | 一枚阳面（平）+ 一枚阴面（凸） | 2 / 4 | 1/2 | 上吉 |
| 笑杯 | 两枚皆阳面（平） | 1 / 4 | 1/4 | 中平 |
| 阴杯 | 两枚皆阴面（凸） | 1 / 4 | 1/4 | 不利 |

（测试覆盖全部 4 种有序二筊结果到 3 种卦象的映射；解读文本仅作民俗娱乐参考，应用内与分享文本均含免责声明。）

### 界面与视觉

- 拟态纸面：`FolkPaperBackground` 用确定性 Canvas 画纸纤维、斑点与角部云纹；`JbPaperCard` 多层阴影 + 渐变 + 内高光边。
- 真实筊杯素材：`CupArt` 使用两张 512×512 RGBA 透明 PNG（阳面/阴面），待掷状态用 `ColorMatrix` 去饱和（0.55）+ 0.78 透明度；新素材为两张 512×512 RGBA 透明 PNG：阳面为**平整无凹陷的老红木实心平面**（仅边缘有薄金线与木块厚度）+ 磨旧金漆描边，阴面为朱红大漆凸面 + 金边，统一裁切为居中约 88% 画幅；`CupStage` 展示两枚筊杯及 1800ms 多阶段随机投掷动画，纯数学/时间轴在 `core/toss/TossChoreography.kt`（`TossTimeline`、`TossCupProfile`、`TossCupPose`、`DustParticle`），Compose 层只负责按进度渲染残影、翻转与 Canvas 冲击环/金尘/柔光；舞台行高 236dp、杯宽约 0.74 行宽，给抛物线和回弹留出空间。
- 落台音效：`CupSoundPlayer` 加载 `R.raw.cup_clack`，投掷开始后 1188ms（`TOSS_LANDING_MS`，首次落台时刻）播放 clack；`HomeScreen` 通过 `DisposableEffect` 在离开时释放。
- 品牌图标：新版应用 Logo 为深朱砂漆底 + 金环回纹 + 一木一漆两枚筊杯环抱的圆形徽章（内置 `seedream_5.5` 生成），经缩放居中、漆底延展与羽化融合处理为 1024×1024 自适应图标前景 `drawable-nodpi/ic_launcher_foreground.png`（徽章外环落在 108dp 安全区内）；`ic_launcher.xml` / `ic_launcher_round.xml` 背景色 `#2A0908`，单色主题图标使用自绘矢量 `drawable/ic_launcher_monochrome.xml`；应用内顶栏与关于页头部使用同一徽章裁成的 512×512 `drawable-nodpi/brand_logo.png`（`BrandLogo` 组件，圆角 13/21dp + 金边阴影）。
- 悬浮底栏：`JbBottomBar` 为圆角胶囊悬浮栏（`navigationBarsPadding()` + 外边距 + 阴影 + 渐变描边），内部由 `animateDpAsState(spring)` 驱动朱砂渐变滑块跟随选中项，图标带弹性缩放；标签单行不换行。
- 按钮单行且**完整显示**：`JbPrimaryButton` / `JbSecondaryButton` / `JbTinyAction` / `JbFilterPill` 全部 `maxLines = 1`、`softWrap = false`、`overflow = TextOverflow.Clip`（不再使用省略号，也不再用 `weight(1f, fill = false)` 挤压文字）；新写的 `JbFittedButtonText` 在 `onTextLayout` 检测到横向溢出时按 0.5sp 逐级缩小字号，主按钮最低 10sp、次按钮最低 10sp、小按钮/筛选胶囊最低 9sp（`shrunkButtonFontSize` 有单测），同时收紧主/次按钮水平内边距为 14dp/13dp、图标间距 7dp/5dp，确保“手动投掷二筊 / 再问一卦 / 分享此卦 / 保存图片”等标签在窄屏和弹窗三按钮并排时也一行显示全，不折行、不截断。
- 结果弹窗：`ResultDialog` 为 Compose `Dialog`（`usePlatformDefaultWidth = false`），新结果揭示时自动弹出；`BoxWithConstraints` 读取安全区后的可用宽高，紧凑两栏筊杯卡 + 压缩间距 + **“所问何事”完整问题块**（`QuestionAskedBlock`，上限 6 行、`TextOverflow.Clip`，与正文结果卡复用），目标是常见竖屏无需滚动即可一屏看完，包含收起 / 再问 / 分享 / 保存图片与免责声明；结果卡上挂 `GraphicsLayer` 捕获层，点“保存图片”时切换为 capture 模式后合成导出 PNG（实际屏幕适配与真机存图未验证）。
- 四页：问卜（首页）、卦录（历史）、设置、关于，`Crossfade` 切换；根布局 `enableEdgeToEdge()`。

---

## 2. 工程结构

```
app/src/main/java/com/jiaobei/app/
├── JiaoBeiApp.kt              # Application，lazy 创建 AppContainer
├── AppContainer.kt            # 手写依赖容器（无 DI 框架）
├── MainActivity.kt            # 单 Activity：edge-to-edge、主题、insets
├── core/
│   ├── divination/            # 筊杯/卦象模型、ResultInterpreter、TossEngine(SecureRandom)、TossSource、SceneReadingCatalog（9 场景 × 3 卦象解读与问题归类）
│   ├── sensor/ShakeDetector.kt
│   ├── toss/TossChoreography.kt # 二筊投掷时间轴、随机参数 profile、姿态 pose、金尘粒子（纯 Kotlin）
│   ├── share/ShareTextFormatter.kt
│   ├── share/ResultImageFileNamer.kt # 存图文件名与重名去重（纯 Kotlin）
│   └── update/                # SemVer、Sha256、GitHubReleaseParser/Client、UpdateDownloader、格式化器
├── data/
│   ├── settings/              # AppSettings、SettingsRepository(DataStore)
│   └── history/               # HistorySchema、HistoryDatabase(SQLiteOpenHelper)、DivinationRecord、HistoryRepository
├── sensor/ShakeSensorMonitor.kt
├── update/                    # UpdateManager、ApkVerifier、UpdateInstaller
└── ui/
    ├── MainViewModel.kt
    ├── JiaoBeiRoot.kt
    ├── theme/Theme.kt         # 四套 JbPalette、JiaoBeiTheme
    ├── components/            # Paper.kt、CupArt.kt、Navigation.kt（悬浮底栏+滑块）
    ├── screens/               # HomeScreen、HistoryScreen、SettingsScreen、AboutScreen、ResultSheet（结果卡/弹窗/导出共用组件）
    └── util/                  # ContextExt.kt（findActivity、ShareHelper）、CupSoundPlayer.kt、ResultImageExporter.kt（捕获/海报合成/相册写入/权限）
app/src/main/res/              # drawable-nodpi/cup_yang.png、cup_yin.png、brand_logo.png、ic_launcher_foreground.png；drawable/ic_launcher_monochrome.xml；raw/cup_clack.wav
app/src/test/                  # 23 个测试类，112 条单测；fixtures/ 为 GitHub Release JSON 样例
.github/workflows/release.yml  # 仅 tag 触发的构建与发布
tools/verify_artifacts.sh      # 对真实 APK/AAB 做完整性、签名、Manifest、自适应图标 XML、PNG/WAV 真实解析、校验和验证
gradle/libs.versions.toml      # 版本目录
keystore.properties.example    # 本地签名配置模板
```

第三方依赖仅：AndroidX Core/KTX、Activity Compose、Lifecycle、Compose（UI/Foundation/Material3/Animation，BOM 管理）、DataStore Preferences、Kotlin Coroutines；测试用 JUnit 4、Robolectric、coroutines-test、org.json。**没有**第三方 UI 组件库、DI 框架、图片加载库、网络库或数据库 ORM。

---

## 3. 构建环境

| 项 | 版本 |
| --- | --- |
| JDK | 21（构建运行时）；Kotlin 目标字节码 Java 17 |
| Gradle Wrapper | 9.9.4 |
| Android Gradle Plugin | 9.5.3 |
| Kotlin | 2.5.0（Compose 编译器插件同版本） |
| Compose BOM | 2026.12.00（Foundation 1.13.1） |
| compileSdk | 37，`compileSdkMinor = 2`（Android 37.2） |
| Build-Tools | 37.0.0 |
| minSdk / targetSdk | 28 / 37 |
| AndroidX | core-ktx 1.20.0、activity-compose 1.13.1、lifecycle 2.11.1、datastore-preferences 1.3.0 |
| Coroutines | 1.11.0 |
| 测试 | JUnit 4.13.2、Robolectric 4.18.1（`robolectric.properties` 固定 sdk=35）、org.json 20261213 |

零警告约束已写进构建：

- `kotlin.compilerOptions.allWarningsAsErrors = true`：Kotlin 任何编译警告直接失败。
- `android.lint { warningsAsErrors = true; abortOnError = true }`：Lint 任何 warning 直接失败。
- 建议构建命令带 `--warning-mode=fail`，Gradle 弃用警告也会失败。

### 环境变量

```bash
export JAVA_HOME=<JDK 21 路径>
export ANDROID_HOME=<Android SDK 路径>
export ANDROID_SDK_ROOT="$ANDROID_HOME"
```

SDK 需安装 `platforms;android-37.2`、`build-tools;37.0.0`、`platform-tools`。可把 `ANDROID_HOME` 写入未入库的 `local.properties`（`sdk.dir=...`）。

### 常用命令

```bash
# 1) Debug 构建（使用 debug 签名，包名 com.jiaobei.app.debug）
./gradlew :app:assembleDebug --console=plain --warning-mode=fail --no-daemon

# 2) Release APK + AAB（必须已配置任一签名通道，见第 4 节）
./gradlew :app:assembleRelease :app:bundleRelease --console=plain --warning-mode=fail --no-daemon

# 本地构建时指定更新仓库（默认值在 gradle.properties，可被 -P 覆盖）
./gradlew :app:assembleRelease :app:bundleRelease -Pjiaobei.updateRepo=<owner>/<repo> --no-daemon

# 3) 单元测试（112 条）
./gradlew :app:testDebugUnitTest --console=plain --warning-mode=fail --no-daemon

# 4) Lint
./gradlew :app:lintDebug --console=plain --warning-mode=fail --no-daemon

# 5) 复制并校验真实 release 产物 → build/release-assets/
tools/verify_artifacts.sh
```

内存较小的机器（如 4GB 云主机）请加 `--no-daemon`，或先 `./gradlew --stop`；常驻 daemon + 并行任务可能耗尽内存导致测试卡住。

`tools/verify_artifacts.sh` 会生成：
- `build/release-assets/JiaoBei-<version>.apk`
- `build/release-assets/JiaoBei-<version>.aab`
- `build/release-assets/SHA256SUMS.txt`
- 报告写入 `build/verify-reports/`（ZIP entries、apksigner、jarsigner、aapt2 badging、manifest xmltree、aapt2 resources、从 APK/AAB 解出的 PNG/WAV）

---

## 4. 签名：两条通道

Release 签名只认以下两条通道，**环境变量优先于本地文件**。两条通道任一“只配置一部分”都会让 Gradle 配置阶段直接抛错；两条都未配置时，`:app:verifyReleaseSigning` 会在任何 release 产物生成前失败（`:app:assembleDebug` 不受影响）。

签名配置：V1 关闭，V2/V3 开启；minSdk 28 下 `apksigner` 默认按适用方案选择 v3（验证脚本加 `--min-sdk-version 24` 可同时确认 v2 与 v3 均为 true）。

### 4.1 通道一：本地 `keystore.properties`（不入库）

1. 生成自己的 keystore（PKCS#12，示例用 RSA 4096；`validity` 自定）：

```bash
mkdir -p keystore
keytool -genkeypair -v \
  -keystore keystore/jiaobei-release.jks \
  -storetype PKCS12 \
  -alias jiaobei \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=JiaoBei Release, OU=Mobile, O=JiaoBei, C=CN"
```

2. 复制模板并填写：

```bash
cp keystore.properties.example keystore.properties
```

```properties
# 相对仓库根目录；文件不存在会报错
storeFile=keystore/jiaobei-release.jks
storePassword=<你的 keystore 密码>
keyAlias=jiaobei
keyPassword=<你的 key 密码；PKCS12 与 storePassword 相同>
```

`keystore.properties`、`keystore/`、`*.jks`、`*.keystore` 已被 `.gitignore` 忽略，**不要提交**。仓库里也没有附带任何可用于正式发布的 keystore。

### 4.2 通道二：CI 环境变量

四个变量必须同时存在且非空：

| 环境变量 | 值 |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | release keystore 文件的 Base64（整文件、可含换行；构建脚本用 MIME Base64 解码后写到 `app/build/ci-signing/release.jks`） |
| `ANDROID_KEYSTORE_PASSWORD` | keystore 密码（`storePassword`） |
| `ANDROID_KEY_ALIAS` | 密钥别名（如 `jiaobei`） |
| `ANDROID_KEY_PASSWORD` | 密钥密码（PKCS12 keystore 与 `ANDROID_KEYSTORE_PASSWORD` 相同） |

本地生成 Base64：

```bash
# Linux
base64 -w 0 keystore/jiaobei-release.jks > /tmp/jks.b64
# macOS
base64 -i keystore/jiaobei-release.jks | tr -d '\n' > /tmp/jks.b64
```

本地也可用环境变量临时覆盖本地文件做验证：

```bash
ANDROID_KEYSTORE_BASE64="$(cat /tmp/jks.b64)" \
ANDROID_KEYSTORE_PASSWORD='<storePassword>' \
ANDROID_KEY_ALIAS='<alias>' \
ANDROID_KEY_PASSWORD='<keyPassword>' \
./gradlew :app:assembleRelease :app:bundleRelease --console=plain --warning-mode=fail --no-daemon
```

---

## 5. GitHub Flow 与仅 tag 触发的发布

`.github/workflows/release.yml` 的触发条件只有：

```yaml
on:
  push:
    tags:
      - 'v*.*.*'
```

**推送分支、创建 PR、合并到 `main` 都不会触发该 workflow。** 它不监听 `push.branches`、`pull_request` 或 `workflow_run`。加 `workflow_dispatch` 也没有，只能推 tag。

### 5.1 日常 GitHub Flow

1. `main` 保持可构建；每项改动从 `main` 切短分支（如 `feat/xxx`）提交并开 PR。
2. 合并回 `main`：不触发发布 workflow（本仓库未配置其他 CI；需要本地跑第 3 节命令自检）。
3. 准备发版时，在 `main` 上同时递增：
   - `gradle.properties` 的 `APP_VERSION_NAME`（必须 `MAJOR.MINOR.PATCH`）
   - `gradle.properties` 的 `APP_VERSION_CODE`（必须正整数，每次发布递增）
4. 提交版本号变更，打与版本号完全一致的 tag 并推送：

```bash
git tag v1.1.1
git push origin v1.1.1
```

tag 必须是 `v${APP_VERSION_NAME}`（例如 `v1.1.1`），否则 workflow 的 “Validate tag against gradle.properties” 步骤报错退出。

### 5.2 工作流做了什么

单 job `build-and-release`，`runs-on: ubuntu-latest`，`permissions: contents: write`，`concurrency: release-${{ github.ref_name }}`（`cancel-in-progress: false`，同 tag 不取消正在进行的发布）。

1. `actions/checkout@v7`（`fetch-depth: 0`）
2. `actions/setup-java@v6`：Temurin JDK 21
3. `gradle/actions/setup-gradle@v6`
4. 用 `sdkmanager` 安装 `platforms;android-37.2`、`build-tools;37.0.0`、`platform-tools` 并接受许可
5. `chmod +x gradlew tools/verify_artifacts.sh`
6. 校验 tag、`APP_VERSION_NAME`、`APP_VERSION_CODE`，写入 `VERSION` / `VERSION_CODE` 到 `GITHUB_ENV`
7. 检查四个签名 secret 非空
8. `./gradlew :app:assembleRelease :app:bundleRelease -Pjiaobei.updateRepo="${GITHUB_REPOSITORY}" --console=plain --warning-mode=fail`（四个签名 secret 映射为环境变量；`GITHUB_REPOSITORY` 自动作为应用内更新仓库）
9. `./gradlew :app:testDebugUnitTest --console=plain --warning-mode=fail`
10. `./gradlew :app:lintDebug --console=plain --warning-mode=fail`
11. `tools/verify_artifacts.sh`（真实 APK/AAB 完整性、v2/v3 签名、jarsigner、Manifest、APK/AAB 内 PNG/WAV 真实二进制解析、SHA256SUMS）
12. `actions/upload-artifact@v7` 上传 APK/AAB/SHA256SUMS（保留 14 天）
13. `gh release create` 创建 Release（`--verify-tag --title "JiaoBei v$VERSION" --generate-notes --latest`，`GH_TOKEN` 用内置 `secrets.GITHUB_TOKEN`）；若同 tag 的 Release 已存在则改用 `gh release upload --clobber` 覆盖资产，支持重跑。

### 5.3 仓库需要配置的 Actions 参数和值

到 GitHub 仓库 `Settings → Secrets and variables → Actions → New repository secret` 逐一添加：

| 名称（Secret） | 是否必需 | 值 / 获取方式 |
| --- | --- | --- |
| `ANDROID_KEYSTORE_BASE64` | 必需 | 你的发布 keystore 文件的完整 Base64：Linux `base64 -w 0 keystore/jiaobei-release.jks`；macOS `base64 -i keystore/jiaobei-release.jks \| tr -d '\n'`。保存时直接粘贴整段（可无换行） |
| `ANDROID_KEYSTORE_PASSWORD` | 必需 | 该 keystore 的 `storePassword`（即生成 keytool 时输入的 keystore 密码） |
| `ANDROID_KEY_ALIAS` | 必需 | 密钥别名，例如 `jiaobei`（与 `keytool -list -keystore ...` 显示的 alias 一致） |
| `ANDROID_KEY_PASSWORD` | 必需 | 该 alias 的 key 密码；PKCS12 keystore 下与 `ANDROID_KEYSTORE_PASSWORD` 相同 |

不需要手动配置的项：

- `GITHUB_TOKEN`：由 GitHub Actions 自动提供，workflow 内以 `${{ secrets.GITHUB_TOKEN }}` 传给 `gh`；不要自己创建同名 secret。
- 仓库 Variables：**无**。更新仓库地址不需要配 Variable，CI 构建时通过 `-Pjiaobei.updateRepo="${GITHUB_REPOSITORY}"` 自动传入。
- 仓库 Workflow permissions：workflow 顶层已声明 `permissions: contents: write`。若组织策略把默认 GITHUB_TOKEN 权限锁死，请在 `Settings → Actions → General → Workflow permissions` 选择 “Read and write permissions”（本 workflow 的显式权限通常已足够）。

本地发布相关非 Actions 配置：`gradle.properties` 的 `jiaobei.updateRepo` 默认已指向 `xushujin/jiao-bei`；若 fork 到其他仓库，本地构建时用 `-Pjiaobei.updateRepo=<owner>/<repo>` 覆盖。CI 会自动用 `GITHUB_REPOSITORY` 覆盖该值。

---

## 6. 应用内更新

- 更新源：GitHub Releases 最新正式版
  `GET https://api.github.com/repos/{owner}/{repo}/releases/latest`
  请求头 `Accept: application/vnd.github+json`、`X-GitHub-Api-Version: 2022-11-28`。
  `owner/repo` 来自 `BuildConfig.UPDATE_OWNER` / `BuildConfig.UPDATE_REPO`（本地默认 `xushujin/jiao-bei`，CI 为 `GITHUB_REPOSITORY`）。
- 未配置检查：owner 仍为占位值 `your-github-owner`（例如手动覆盖成模板值）时，直接提示“尚未配置更新仓库”，不发请求。
- 版本比较：`SemVer` 只接受 `MAJOR.MINOR.PATCH`（可带前导 `v`/`V`，不接受预发布或 build metadata 后缀），按 major→minor→patch 比较 `tag_name` 与当前 `BuildConfig.APP_VERSION_NAME`；只有远端版本更高才展示更新。下载完成后 `ApkVerifier` 还会解析 APK 并校验：包名等于当前包名、`longVersionCode` 大于当前版本、签名证书摘要与已安装应用一致。
- 资产选择：Release assets 中优先匹配 `JiaoBei-*.apk` 的 APK，大小与 SHA-256 展示在更新面板；期望 SHA-256 的解析顺序是：① 优先使用 GitHub API 返回的 APK asset `digest`（`sha256:...`）；② 该字段缺失时才下载同 Release 的 `SHA256SUMS.txt` 并查找对应文件名（两者都没有则拒绝更新）。
- 下载：`UpdateDownloader` 仅允许 HTTPS，最多跟随 5 次重定向；写入 `cacheDir/updates/` 的 `.part` 临时文件，边下载边算 SHA-256，回调进度（字节/总字节），取消会停止并删除临时文件；完成后与期望 SHA-256 比对，不通过则删除并报校验失败。
- 安装：`UpdateInstaller` 通过 `FileProvider`（authority `${applicationId}.fileprovider`，路径 `res/xml/file_paths.xml` → `cache-path name="update_apks" path="updates/"`）生成 `content://` URI，调起系统包安装器。首次需用户在系统设置里允许“安装未知应用”（`REQUEST_INSTALL_PACKAGES` 特殊权限）；界面区分已拉起安装、需授权、失败三种提示。
- 限制（必须知道）：
  - **只有 Release 包且远端版本更高时才可更新**。`debug` 包名是 `com.jiaobei.app.debug` 且为 debug 签名、`versionNameSuffix="-debug"`，不能作为 Release 更新包安装；测试更新需安装 release 包并用更高版本号的 release 包验证。
  - 新 APK 必须与已安装版本使用**同一签名证书**，否则 Android 拒绝覆盖安装。
  - GitHub API 匿名请求有限流（60 次/小时/IP）；未配置 token，仅适合低频检查。
  - 本地默认构建的占位 owner 不能用；推送 tag 后由 CI 构建的 Release 安装包才会指向真实仓库。
- 更新面板包含状态：`Idle → Checking → UpToDate / Available / Failed → Downloading → Verifying → Ready`，另含取消下载、失败重试（可按状态重试下载或重新检查）。`AboutScreen` 穷举展示每个状态。

---

## 7. 本地存储与 schema 迁移

### 7.1 设置：DataStore Preferences（唯一设置源）

- `SettingsRepository` 是主题、摇动开关、触感开关的唯一读写入口；`MainViewModel` 通过 `stateIn` 暴露 `StateFlow<AppSettings>`，整个 Compose 树共享同一份 `settings`。
- 主题切换只调用 `MainViewModel.selectTheme -> SettingsRepository.setTheme`，`MainActivity` 用 `collectAsStateWithLifecycle()` 读取 `settings.theme` 传给 `JiaoBeiTheme(themeId)`，因此主题全局生效且只有一套设置实现。
- `ThemeId` 四个值：`CINNABAR`（朱砂笺，浅色）、`INDIGO`（青黛卷，浅色）、`LACQUER`（玄漆描金，深色）、`SANDALWOOD`（檀木简，浅色）。
- 传感器与触感是普通偏好开关，不申请任何运行时权限；传感器数据只在内存中用于摇动判定，不落盘、不上传。

### 7.2 历史记录：SQLite（`SQLiteOpenHelper`）

- 数据库：`jiaobei_history.db`，当前 `DB_VERSION = 3`，表 `divinations`（问题、二枚筊面顺序、卦象 key、吉凶、时间戳、来源、收藏标记等，定义见 `HistorySchema.kt`）。
- 迁移链（全部显式，由 `migrationSteps()` 按版本逐级执行；`onCreate` 建 v1 后也走同一条迁移链，`onUpgrade` 运行在 `SQLiteOpenHelper` 提供的事务中；**禁止 destructive migration**）：
  - v1 → v2：`MIGRATION_1_2_ADD_FAVORITE` = `ALTER TABLE divinations ADD COLUMN favorite INTEGER NOT NULL DEFAULT 0`。
  - v2 → v3：传统习俗改为二筊后，对旧三杯历史记录做显式数据迁移，不丢行：
    1. `MIGRATION_2_3_PATTERN`：旧 `pattern_key` 含 `sheng` 的归为 `sheng_bei`；否则旧三枚中 `YANG` 数 ≥ `YIN` 数归为 `xiao_bei`，其余归为 `yin_bei`。
    2. `MIGRATION_2_3_FACES`：`sheng_bei → YANG,YIN`；`xiao_bei → YANG,YANG`；其余 `→ YIN,YIN`。
    3. `MIGRATION_2_3_FORTUNE`：`sheng_bei → 上吉`；`xiao_bei → 中平`；其余 `→ 不利`。
    `question`、`source`、`created_at`、`favorite`、`id` 均保留。
- 安全失败：缺少对应迁移步骤或发生降级时，`migrationSteps()` / `onDowngrade()` 直接抛异常，不删除、不重建表，也不启用 `fallbackToDestructiveMigration`。若迁移中途某条 SQL 失败，`SQLiteOpenHelper` 回滚事务并保留旧版本数据库。
- 测试 `HistoryDatabaseMigrationTest`（5 条）覆盖：真实创建 v1 表结构 → 沿显式迁移链升级到 v3，旧行保留并转换；真实创建 v2 表结构并插入 6 条不同类型的旧三杯记录 → 升级到 v3 后逐行核对卦象/筊面/吉凶/收藏/来源/时间顺序；全新安装 v3；缺少显式迁移抛错；降级抛错。
- 仓库层 `HistoryRepository` 暴露 `StateFlow<List<DivinationRecord>>`，写操作经 `Mutex` 串行，读取时要求恰好 `CUP_COUNT = 2` 枚筊面且卦象 key 有效，损坏行跳过而不是崩溃。

---

## 8. 权限说明

Manifest 中仅声明：

| 权限 / feature | 用途 | 运行时权限 |
| --- | --- | --- |
| `android.permission.INTERNET` | 检查 GitHub Release 更新、下载 APK | 否 |
| `android.permission.REQUEST_INSTALL_PACKAGES` | 调起系统安装器安装更新包（首次跳系统“安装未知应用”授权页） | 特殊权限，系统设置页授予 |
| `android.permission.WRITE_EXTERNAL_STORAGE`（`maxSdkVersion="28"`） | 仅 Android 9（API 28）点“保存图片/存图”时写入 `Pictures/JiaoBei/*.png` | 是（仅 API ≤28，仅存图时申请；拒绝后仅本次不能存图，不影响其他功能） |
| `uses-feature android.hardware.sensor.accelerometer`（`required=false`） | 摇动投掷主检测 | 否 |
| `uses-feature android.hardware.sensor.gyroscope`（`required=false`） | 摇动投掷可选辅助 | 否 |

位置、相机、麦克风、通讯录等权限均未申请，也不读取相册或外部存储中的其他文件；Android 10 及以上保存图片通过 MediaStore 写入，不申请任何运行时权限。Manifest 源文件只额外声明 `WRITE_EXTERNAL_STORAGE`（`maxSdkVersion="28"`）；`aapt2 dump badging` 会因权限继承额外列出 `READ_EXTERNAL_STORAGE maxSdkVersion='28'`（编译后 Manifest 树中无此节点）。`verify_artifacts.sh` 用 Python 解析编译后 `AndroidManifest.xml` 树，断言 `uses-permission` 恰好为 `INTERNET`、`REQUEST_INSTALL_PACKAGES`、`WRITE_EXTERNAL_STORAGE(maxSdkVersion=28)` 三项，出现 `READ_EXTERNAL_STORAGE`、`ACCESS_FINE_LOCATION`、`CAMERA`、`RECORD_AUDIO` 等其他权限即失败。

---

## 9. 测试与验证结果（真实执行记录）

以下为最终代码（在 2026-12-24 的 4GB Linux 环境，JDK 21 + Android SDK 37.2，未接真机/模拟器）实际跑出的结果。

### 9.1 单元测试

命令：`./gradlew :app:testDebugUnitTest --console=plain --warning-mode=fail --no-daemon` → **BUILD SUCCESSFUL**。
解析 `app/build/test-results/testDebugUnitTest/TEST-*.xml`：**23 个测试类，112 条测试，0 failure，0 error，0 skipped**。

| 测试类 | 条数 | 覆盖 |
| --- | ---: | --- |
| `core.divination.ResultInterpreterTest` | 9 | 4 种有序二筊结果 → 3 卦象、计数、卦名/吉凶/解读、参数校验 |
| `core.divination.TossEngineTest` | 3 | 确定性两枚投掷、SecureRandom 3 种卦象/筊面均衡、全部有序对 |
| `core.sensor.ShakeDetectorTest` | 15 | 单次竖直甩动触发、左右单次/持续水平晃动不触发、水平+强陀螺不触发、竖直陀螺辅助、仅旋转不触发、连续竖直摇只触发一次、冷却/释放/长间隔/重置、倾斜手机沿重力触发且垂直方向不触发、平放手机 Z 轴上下触发且 X 轴左右不触发 |
| `sensor.ShakeSensorMonitorTest` | 5 | Robolectric 真实 `SensorManager`/`SensorEvent`：缺加速度计降级、仅加速度计竖直摇动触发、陀螺仪可选辅助、左右水平晃动即使带陀螺仪也不触发、注册失败降级 |
| `core.toss.TossChoreographyTest` | 7 | 1800ms 时间轴与 1188ms 落台点一致、profile 确定性与每次投掷差异、起止静止竖直、蓄势聚拢后仰、飞行抬升与翻面、落地压扁/回弹/定筊朝前、金尘粒子确定性与阶段覆盖 |
| `ui.components.ButtonTextFitTest` | 2 | 按钮文字自适应字号：每次缩小 0.5sp、到可读下限不再缩小 |
| `ui.components.SealMarkGlyphTest` | 2 | 双字吉凶印章字号缩放：上吉/中平/不利按 0.40 缩放、单行两个字形宽度不超过容器 0.85，避免第二字被裁切 |
| `core.divination.SceneReadingCatalogTest` | 4 | 3 卦象 × 9 场景共 27 条齐全、27 条解读互不重复、代表性结论（圣杯×事业 稳中有进、笑杯×感情 心意待明、阴杯×财运 守财为先、阴杯×健康 及时就医 等）、key/label 唯一 |
| `core.divination.QuestionSceneClassifierTest` | 4 | 9 类典型问题归类（该不该离职→事业、与男朋友分手→感情、买房/投资→财运、考研→学业、搬家/出差→出行、失眠/医院→健康、室友误会→人际、该不该继续坚持→抉择、明天会更好吗/空串→综合）、具体主题优先于“该不该”、英文大小写（OFFER）与开放问题回退 |
| `core.share.ShareTextFormatterTest` | 4 | 分享文本结构（头为“筊杯 JiaoBei”）、所问/二筊/所问归类与场景解读/免责声明、事业问题归类（该不该离职→事业·稳中有进）、笑杯/阴杯文案 |
| `core.share.ResultImageFileNamerTest` | 4 | 存图中文文件名与时间戳格式、非法路径字符过滤、空标题回退“卦象”、同名同秒去重 `_1`/`_2` |
| `ui.ResultImageExportTest` | 4 | Robolectric `NATIVE` + 真实 Compose 渲染 `ResultSheet`（圣杯/事业/朱砂笺/所问“该不该离职？”）经 `GraphicsLayer.toImageBitmap()` 捕获，快照 1095×1697；`composeResultPoster` 输出 1203×1805 PNG 写入磁盘并校验 8 字节 PNG 签名、IHDR 宽高/位深 8/RGBA、`BitmapFactory.decodeFile` 解码与纸背景/墨色/朱砂像素统计（预览见 9.1 末）；尺寸填充与主题背景合成；超宽等比缩至 1440px；Robolectric SDK 35 下 `ResultImageSaver.save` 经 MediaStore 写入真实 PNG，再用 `contentResolver.openInputStream` 解码核对尺寸与像素 |
| `ui.ResultImageLegacySaveTest` | 1 | Robolectric SDK 28 授予 `WRITE_EXTERNAL_STORAGE` 后走旧版存储通道写入 `Pictures/JiaoBei/筊杯_笑杯_*.png`，同一秒第二次保存自动追加 `_1.png`；用 `BitmapFactory.decodeFile` 解码真实文件核对尺寸（64×48）与像素颜色 |
| `core.update.FormattersTest` | 5 | Release Notes 去标记/截断、字节大小、短 SHA |
| `core.update.GitHubReleaseClientTest` | 6 | fixtures 解析、占位仓库、404/403/429、SHA256SUMS 回退 |
| `core.update.GitHubReleaseParserTest` | 10 | Release/asset 字段、digest、SemVer/tag 边界 |
| `core.update.SemVerTest` | 3 | 版本解析与比较 |
| `core.update.Sha256Test` | 4 | 流式 SHA-256、空/非法输入 |
| `core.update.UpdateDownloaderTest` | 7 | HTTPS 限制、重定向次数、进度、取消清理 `.part`、校验失败删除 |
| `data.history.HistoryDatabaseMigrationTest` | 5 | 真实 v1→v3、v2→v3 旧三杯记录转换、全新 v3、缺迁移抛错、降级抛错 |
| `data.settings.SettingsRepositoryTest` | 3 | DataStore 读写/默认值/单源更新 |
| `ui.MainViewModelTest` | 4 | 手动投掷延迟落卦+历史落库+分享、空问题报错、编辑清旧卦、设置流 |
| `MainActivitySmokeTest` | 1 | Robolectric 启动 `MainActivity`、容器存在、销毁、应用名 `R.string.app_name` 与 `applicationInfo.loadLabel` 均为“筊杯” |

测试运行时控制台可能出现 Robolectric/SQLite 后台线程栈迹日志，但 XML 报告 0 failure / 0 error。

存图预览（由 `ResultImageExportTest` 从真实 `ResultSheet` 渲染捕获并经导出管线生成，不是手绘示意图，也不是真机截图）：`app/build/reports/result-image-preview.png`，PNG 1203×1805、430,596 字节；已人工查看确认包含“落筊结果 / 圣杯 + 上吉 / 印章上吉 / 一平一凸，圣意相应 / 所问何事 + 所问归类·事业 + 该不该离职？ / 阴面（凸）、阳面（平）真实筊杯图 / 简明解读 / 场景详解·事业·稳中有进 / 场景速览·九类所问（事业高亮）/ 免责声明”，背景为朱砂笺纸面渐变与纤维/角云，按钮与“收起”等交互控件不进入图片。

### 9.2 编译与 Lint

| 检查 | 命令/条件 | 结果 |
| --- | --- | --- |
| Debug 编译 | `:app:assembleDebug --warning-mode=fail`，`allWarningsAsErrors=true` | 成功，无警告；产物 `app/build/outputs/apk/debug/app-debug.apk`（38,634,207 字节） |
| Release 编译 | `:app:assembleRelease :app:bundleRelease --warning-mode=fail`，`allWarningsAsErrors=true` | 成功，无警告；R8 + shrinkResources 开启 |
| Lint | `:app:lintDebug --warning-mode=fail`，`lint.warningsAsErrors=true` | 成功；`lint-results-debug.txt` 输出 `No issues found.`，XML **0 findings** |
| 本地 `keystore.properties` 通道 | 最终产物构建 | 成功（本轮改动后的最终 APK/AAB 即由此通道构建） |
| 未配置签名 | 移除 `keystore.properties` 且无签名环境变量 | 上一版已验证 `:app:verifyReleaseSigning` 会在 release 产物生成前失败、debug 不受影响；本轮未改动签名脚本，未重跑 |
| CI 环境变量通道 | 本地用四个环境变量模拟（隐藏 `keystore.properties`） | 上一版已验证 `assembleRelease bundleRelease` 成功且 apksigner v2/v3 均 true、AAB `jar verified.`；本轮未改动签名脚本，未重跑 |

最终 release 产物用本地 `keystore.properties` 通道（本地测试 keystore）构建，`BuildConfig.UPDATE_OWNER="xushujin"`、`UPDATE_REPO="jiao-bei"`。CI 会用环境变量通道和 `GITHUB_REPOSITORY` 重新构建正式包。

### 9.3 真实产物验证（`tools/verify_artifacts.sh`）

最终一次执行 `tools/verify_artifacts.sh` exit 0：

- `build/release-assets/JiaoBei-1.1.1.apk`：4,744,146 字节
- `build/release-assets/JiaoBei-1.1.1.aab`：5,898,699 字节
- `SHA256SUMS.txt`：

```
e618705a6d76556e9c66f08d09a7213be79864ead2edada99ccd8bd2e34efc24  JiaoBei-1.1.1.apk
c0aa9085cc337f49b41b13217ddb8c705362ed8721b632281da1e03959d4250e  JiaoBei-1.1.1.aab
```

- ZIP 容器完整性：`unzip -tqq` APK/AAB 均通过；APK 含 `classes.dex`，AAB 含 `base/manifest/AndroidManifest.xml`。
- 签名：`apksigner verify --min-sdk-version 24 --print-certs` → `Verifies`、v2 true、v3 true；测试证书 SHA-256 `7df080f62ae58847805d77b024f500280cd39b82deb303a9a6f3f79d74066a9f`。AAB `jarsigner -verify` → `jar verified.`。
- Manifest（`aapt2 dump badging/xmltree`）：包名 `com.jiaobei.app`、versionCode 4、versionName 1.1.1、minSdk 28、targetSdk 37、label `筊杯`（`application-label:'筊杯'`）、launchable-activity `com.jiaobei.app.MainActivity`；编译后 Manifest 的 `uses-permission` 恰好为 `INTERNET`、`REQUEST_INSTALL_PACKAGES`、`WRITE_EXTERNAL_STORAGE(maxSdkVersion=28)`（脚本逐块解析断言）；badging 额外报告 `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`（AndroidX 自动生成，非危险权限）及由旧版存储权限继承出的 `READ_EXTERNAL_STORAGE maxSdkVersion='28'`（源 Manifest 与编译后 Manifest 树均无该节点）；两个传感器 `uses-feature-not-required`；声明 `JiaoBeiApp`、`FileProvider`（`com.jiaobei.app.fileprovider` + `android.support.FILE_PROVIDER_PATHS`）；无其他危险权限。
- 资源真实二进制解析（第 4 步）：用 `aapt2 dump resources` 从 APK 资源表定位 `drawable/cup_yang`、`drawable/cup_yin`、`drawable/brand_logo`、`drawable/ic_launcher_foreground`、`raw/cup_clack` 的实际文件（R8 资源优化后路径会变，本次为 `res/eI.png`、`res/t0.png`、`res/6_.png`、`res/Wn.png`、`res/_Q.wav`），同时从 AAB 的 `base/res/...` 取出同名文件；`aapt2 dump xmltree` 解析编译后的 `mipmap/ic_launcher`，确认包含 `adaptive-icon` 的 `background` / `foreground` / `monochrome` 三个节点。脚本用 Python 完整解析 PNG（校验 8 字节签名、逐块 CRC、`IDAT` zlib 解压并反滤波全部行，检查尺寸、颜色类型、透明/不透明像素与画面层次）与 WAV（`wave` 解析 RIFF/PCM 与全部采样）：
  - `cup_yang.png`：512×512、8-bit RGBA、透明像素 168,935 / 262,144、不透明像素 90,347，SHA-256 `496fe18f5698ec928add9db0f4409f2fe11b449249021a81444efc4cba36f4c7`（阳面为平整实心木面，已替换早期误生成的碗状凹面版本）
  - `cup_yin.png`：512×512、8-bit RGBA、透明像素 171,066 / 262,144、不透明像素 88,232，SHA-256 `486ee7152133c0e3baec61b1895f6eff44a7578097e1f6ff5e6da9c122d495d6`
  - `brand_logo.png`：512×512、8-bit RGB（AAPT 去除冗余 alpha）、256 级色调，SHA-256 `ce2642b177d8c433889bb75e3d146d403df82e7d37269a315631bfe7d6d3be60`
  - `ic_launcher_foreground.png`：1024×1024、8-bit RGB、256 级色调，SHA-256 `3c6cee359497b025f8df6b8165afd33bf15d6034c5dc688b82ecbe945ce049a2`
  - `cup_clack.wav`：0.870s、22050Hz、单声道、16-bit PCM、peak 29607、RMS 2174.7（非静音），SHA-256 `5917d5d3a755ea11391fc91ef5bd500eaa4617e9cd6a1b9f4a0dafa575bc1a6a`
  - 上述 5 个文件分别验证 APK 与 AAB 中字节完全一致。
- `sha256sum -c SHA256SUMS.txt` 两项均 OK。

历史 CI 记录：`v1.1.0` tag 触发的 Release workflow（run `51496673128`）已实际成功（4m59s）并自动发布 Release：<https://github.com/xushujin/jiao-bei/releases/tag/v1.1.0>，资产页含 `JiaoBei-1.1.0.apk`、`JiaoBei-1.1.0.aab`、`SHA256SUMS.txt`（CI 哈希 `dbd8e0368e2b406fb4c53836afb58dade77dfdf38cc1144338d8117f228ec9da` / `0e7fd36eda771f87ff2eb8bc673c49f672bb844aa15e7a42417c556c4b1b7929`）。`v1.1.1`（真机硬件位图修复）tag 触发的 Release workflow（run `51503119577`）已实际成功（约 5 分钟）并自动发布 Release：<https://github.com/xushujin/jiao-bei/releases/tag/v1.1.1>，资产页含 `JiaoBei-1.1.1.apk`（4,744,146 字节）、`JiaoBei-1.1.1.aab`（5,898,672 字节）、`SHA256SUMS.txt`；CI 哈希为 `883a2c345d7e98c5b3c1fabfb28075d10d0a17694314bb60998c24d3b75d67c9  JiaoBei-1.1.1.apk`、`2179520ff8c0f16911716e830be356cda2e78cc728acd09d56dd5094aa8fb288  JiaoBei-1.1.1.aab`，已在 Release 下载核对 `SHA256SUMS.txt` 与 APK/AAB 响应 `content-length`。

### 9.4 明确标为“未验证”的项

没有真机或模拟器，因此下列事项**未做端到端验证**，不能视为已通过：

1. **真实设备传感器与摇动手感**：`ShakeDetector` 纯 Kotlin 单测与 `ShakeSensorMonitor` Robolectric 真实 `SensorManager`/`SensorEvent` 测试已覆盖“竖直甩动触发、左右水平晃动不触发（含持续左右与陀螺仪场景）、无陀螺仪可触发、倾斜/平放姿态、降级”等逻辑，但真机上的上下晃动阈值灵敏度、左右误触、不同厂商加速度计噪声与握姿差异**未在真机摇晃验证**。
2. **系统安装器流程**：`REQUEST_INSTALL_PACKAGES` 授权跳转、`FileProvider` 调起 `PackageInstaller`、覆盖安装同一签名高版本，未在真机/模拟器实际点通。
3. **真实 GitHub 在线更新**：本机访问 GitHub API 匿名返回 403 rate limit，未能抓到真实 `/releases/latest` 响应；`GitHubReleaseClient/Parser` 的测试使用 `app/src/test/resources/fixtures/` 中按 GitHub REST 结构手写的 JSON。真实仓库上的检查更新、下载、SHA256SUMS 匹配、进度 UI、通知/安装链路未实测。
4. **GitHub Actions 实际运行**：仓库 `xushujin/jiao-bei` 上 `v1.0.0`、`v1.0.1` 两个 tag 已实际触发 `.github/workflows/release.yml` 并成功自动发布 Release（`v1.0.1` 对应 run `51223136017`，约 6m20s；Release 资产 APK 4,711,334 字节 / AAB 5,867,147 字节；CI 重新构建的哈希与本地构建不同）。`v1.1.0` 对应 run `51496673128` 也已实际成功并自动发布 Release；`v1.1.1` 对应 run `51503119577` 也已实际成功并自动发布 Release。
5. **构建环境差异**：仓库 Actions secrets 已配置本地测试 keystore 对应的 4 个变量，`v1.0.0`/`v1.0.1` 的 CI 环境变量签名通道已在托管 runner 实际跑通；正式用户自己的发布 keystore 未提供。本地 JDK 21 构建与托管 runner 构建的 APK/AAB 字节哈希不同（D8/R8 与时间戳等环境差异），README 中记录的哈希为本地产物，CI Release 以 Release 页资产与 `SHA256SUMS.txt` 为准。
6. **UI 视觉与真机适配**：四套主题、新版真实筊杯图与 1800ms 多阶段投掷动画（残影/翻转/冲击环/金尘）、含完整“所问何事”块、匹配场景详解与 3×3 场景速览后的紧凑结果弹窗（固定尺寸估算约 650–690dp，未在真机重新截图）在真实竖屏/小屏/横屏/折叠屏及大字体下是否确实一屏显示完整且无裁切、双字吉凶印章修复（`sealGlyphScale` 纯函数单测覆盖）是否在真机各字号档位均完整显示、3×3 场景速览点选切换与高亮（仅代码实现与编译/Lint，未做仪器或真机点击测试）、按钮字号自适应在真机/大字体下是否都能一行显示全（`shrunkButtonFontSize` 仅有纯函数单测，`onTextLayout` 链路未真机验证）、结果弹窗三按钮并排与新增“保存图片/存图”按钮排版、悬浮底栏弹簧滑块、异形屏安全区、深色主题状态栏图标、新版 Logo（自适应图标正圆/圆角/方形遮罩、主题单色图标、桌面与关于页）在真机上的实际显示，仅有 Robolectric 启动冒烟（含 label 断言）、编译与 Lint 检查，没有截图比对、仪器测试或 UI 自动化测试。
7. **投掷音效听感与触感时序**：`cup_clack.wav` 已从生成的真实音频裁剪，并在 APK/AAB 内通过 WAV 解析验证非静音，但未在真机扬声器/耳机试听音量、音色与 1188ms 落台同步手感；`MediaPlayer` 播放链路只用编译与代码审查确认，未真机点击试听。
8. **API 28–37 全版本兼容**：单测/冒烟覆盖 Robolectric sdk=35 与 sdk=28（仅 `ResultImageLegacySaveTest` 一条旧版存图测试），未在 API 28、29、33、34、36、37 真机或模拟器逐版本验证。
9. **应用内更新实际 UI 交互**：`UpdatePanel` 各状态由代码穷举与 ViewModel/核心单测覆盖，未通过仪器测试或真机点击验证。
10. **debug 包不能安装 release 更新**：这是 Android 包名/签名机制限制（已在第 6 节说明）；如需真机验证更新，请安装两次递增版本号的 release 包（同一 keystore）。
11. **本轮指定生图接口未验证/未使用**：用户提供的 LowSeek 跳转地址 `linux.sb/jump?...` 返回 `503 Service Unavailable`（上游连接超时），直连 `https://api.lowseek.ai/v1` 的 `/models`、`/chat/completions`、`/images/generations` 均返回 `401 {"code":"API_KEY_DISABLED","message":"API key is disabled"}`，因此该接口没有产出任何图片；新版筊杯图与 Logo 改用内置 `seedream_5.5` 文生图工具生成。若必须使用 LowSeek 出图，需要重新启用/更换 Key 后再重生成并替换资源。
12. **场景归类准确率**：`QuestionSceneClassifier` 为确定性关键词加权规则，已用 9 类典型问题 + 边界用例单测；未使用真实用户问题集评估，含混、跨场景或未收录说法可能归入“综合”，用户可在 3×3 场景速览中看到全部 9 类结果。
13. **双字印章真机复测**：上一张用户真机截图显示“上吉”印章第二字被裁切，本轮已把双字字号从 0.52 降到 0.40、行高 0.48、强制单行并将字形宽度约束写进 `SealMarkGlyphTest`；无真机环境，未重新截图确认，结论为“单测与实际编译通过 + 尺寸核算应可完整显示”。

14. **保存图片链路（真机）**：Robolectric NATIVE 已验证“真实 Compose `ResultSheet` 渲染 → `GraphicsLayer` 捕获 → 海报合成 → PNG 编码 → 二进制解码 → MediaStore 写入并读回（SDK 35）/ 旧版 Pictures 文件写入并读回（SDK 28）”，预览 PNG 已人工目视确认。**真机反馈与修复（v1.1.1）**：用户真机点击“保存图片”时出现 Toast `保存图片失败：Software rendering doesn't support hardware bitmaps`；根因是 Android 9+ 的 `GraphicsLayer.toImageBitmap()` 底层 `Bitmap.createBitmap(Picture)` 返回 HARDWARE 位图，而 `composeResultPoster` 用软件 Canvas 直接绘制它。v1.1.1 已改为先 `captured.copy(Bitmap.Config.ARGB_8888, false)` 得到软件位图再合成；Robolectric 的 `Bitmap.createBitmap(Picture)` 始终返回软件 ARGB_8888，无法在本地构造真实 HARDWARE 位图复现该分支，因此该修复依赖 Android `Bitmap.copy()` 对 HARDWARE→ARGB_8888 的官方读回支持，**尚未在真机重新点击验证保存成功**。此外仍未验证历史记录展开卡存图、Android 9 的运行时权限弹窗与“拒绝后仅提示不存图”流程、不同厂商相册对 `Pictures/JiaoBei` 的展示/重名处理、Toast 可见性，以及真机自定义字体/字号下导出的图片是否与屏幕逐像素一致（导出基于同一组件与主题，但响应式宽高由当时窗口决定）。

此外，`.gitignore` 已排除 `local.properties`、`keystore.properties`、`keystore/`、`*.jks`、`*.keystore`；远端仓库为 `https://github.com/xushujin/jiao-bei.git`，发版流程见第 5 节。

---

## 10. 需求 — 代码 — 测试对照

| 需求 | 实现位置 | 对应验证 |
| --- | --- | --- |
| Kotlin + Jetpack Compose 原生应用、跨平台框架约束 | `app/build.gradle.kts`、`gradle/libs.versions.toml`、`MainActivity.kt` | `assembleDebug/Release`、`MainActivitySmokeTest` |
| 不引第三方 UI 库 / DI 框架；核心能力自实现 | 仅 AndroidX/Compose 官方库；`AppContainer.kt` 手写容器；`ShakeDetector`、`GitHubReleaseClient`、`UpdateDownloader`、`Sha256`、`HistoryDatabase` 均自实现 | 依赖表见 `libs.versions.toml`；全部核心单测 |
| 输入问题后投掷二枚筊杯、展示阴/阳/圣杯与简明解读 | `HomeScreen.kt`、`CupArt.kt`、`core/divination/*` | `ResultInterpreterTest`、`TossEngineTest`、`MainViewModelTest` |
| 修复 1：摇动可完成投掷（单次明显甩动、加速度主驱动、陀螺仪可选） | `ShakeDetector.kt`、`ShakeSensorMonitor.kt`、`HomeScreen.kt` | `ShakeDetectorTest`、`ShakeSensorMonitorTest`（Robolectric 传感器事件）；真机手感未验证 |
| 修复 9：摇动方向控制（必须上下晃动，左右晃动不触发） | `ShakeDetector.kt`（重力方向投影 + 冻结基准 + 竖直占优 1.5 倍门限，陀螺仪辅助也受方向门限约束）、`ShakeSensorMonitor.kt`、`SettingsScreen.kt`、`AboutScreen.kt`、`HomeScreen.kt`（界面文案改为上下摇动） | `ShakeDetectorTest`（15 条，含左右/持续水平/倾斜/平放姿态）、`ShakeSensorMonitorTest`（5 条 Robolectric）；真机方向手感未验证 |
| 修复 2：真实落台投掷音效 | `ui/util/CupSoundPlayer.kt`、`res/raw/cup_clack.wav`、`HomeScreen.kt`（`TossTimeline.LANDING_MS` = 1188ms 落台触发） | `verify_artifacts.sh` 真实 WAV 解析非静音；真机听感未验证 |
| 修复 3：按传统习俗改为二筊（3 种卦象） | `DivinationModels.kt`、`ResultInterpreter.kt`、`TossEngine.kt`、`ShareTextFormatter.kt`、`HistorySchema.kt` v2→v3 | `ResultInterpreterTest`、`TossEngineTest`、`ShareTextFormatterTest`、`HistoryDatabaseMigrationTest` |
| 修复 4：投掷结果主动弹出 | `HomeScreen.kt`（`ResultDialog` + `revealed/tossToken` 触发） | 编译/Lint/`MainViewModelTest` 揭示状态；弹窗 UI 交互未仪器测试 |
| 修复 5：生图真实筊杯图片 + 真实投掷动态 | `res/drawable-nodpi/cup_yang.png`、`cup_yin.png`（本轮改用内置 `seedream_5.5` 生成、统一裁切与透明通道校验）、`TossChoreography.kt` + `CupArt.kt`（1800ms 随机蓄势/翻飞/残影/落台冲击/回弹/定筊） | `verify_artifacts.sh` 对 APK/AAB 内 PNG 完整解码校验透明抠图与像素；真机动画未验证 |
| 修复 6：底部悬浮菜单 + 滑块等动效 | `Navigation.kt`（胶囊悬浮底栏、弹簧滑块偏移、图标缩放） | 编译/Lint；真机动效未验证 |
| 修复 7 + 本轮：按钮文字不折行且完整显示 | `Paper.kt`（`JbFittedButtonText` 溢出缩字号、`overflow = Clip` 无省略号、收紧内边距与图标间距） | `ButtonTextFitTest`（2 条）、编译/Lint；真机窄屏/大字体未验证 |
| 本轮 1：投掷动作更丰富 | `core/toss/TossChoreography.kt`、`CupArt.kt`（起势→翻飞→落台→回弹→定筊，随机 profile、残影、冲击环、金尘、相位标签） | `TossChoreographyTest`（7 条）、编译/Lint；真机动效未验证 |
| 本轮 2：结果弹窗尽量一屏显示全 | `HomeScreen.kt`（`ResultDialog` 的 `BoxWithConstraints` + 安全区 + compact/tight 自适应紧凑版） | 编译/Lint；真实屏幕一屏适配未验证 |
| 本轮 4：结果页显示所问何事 | `HomeScreen.kt`（`QuestionAskedBlock`，弹窗与正文结果卡共用，完整正文最多 6 行、不省略） | 编译/Lint；真机排版未验证 |
| 本轮 5：更精美筊杯图 + 优化 App Logo | `cup_yang.png`、`cup_yin.png`、`brand_logo.png`、`ic_launcher_foreground.png`（内置 `seedream_5.5` 生成）、`ic_launcher_monochrome.xml`、`CupArt.kt`（`BrandLogo`）、`Navigation.kt`、`AboutScreen.kt` | `verify_artifacts.sh` 对 APK/AAB 内 4 张 PNG 与自适应图标 XML 真实校验；LowSeek 接口失败已标注；真机图标显示未验证 |
| 本轮 6：右上角“上吉/中平/不利”双字印章显示不全 | `Paper.kt`（`sealGlyphScale`/`sealGlyphLineHeightScale`，双字 0.40 字号、0.48 行高、`maxLines = 1`、`softWrap = false`、`TextOverflow.Clip`） | `SealMarkGlyphTest`（2 条）；无真机复测 |
| 修复 8：阳面（平面）被生成为碗状凹面 | `res/drawable-nodpi/cup_yang.png`（用 `seedream_5.5` 以阴面凸面图为参考翻转生成平整实心木面，512×512 RGBA 裁切居中，替换原凹面图） | `verify_artifacts.sh` 对 APK/AAB 内新 PNG 完整解码校验（512×512 RGBA、透明像素 168,935、不透明 90,347、SHA-256 `496fe18f…f4c7`）；真机显示未验证 |
| 本轮 7：结果与简明解读全面覆盖所有场景 | `SceneReadingCatalog.kt`（9 场景 × 3 卦象 27 条解读 + 关键词归类）、`HomeScreen.kt`（弹窗与正文结果卡：归类标签、场景详解卡、可点选的 3×3 场景速览，点选任意格可查看该卦象 × 该场景的完整解读）、`HistoryScreen.kt`（展开详情场景卡）、`ShareTextFormatter.kt`（分享文本归类与场景解读） | `SceneReadingCatalogTest`（4 条）、`QuestionSceneClassifierTest`（4 条）、`ShareTextFormatterTest`（4 条）、编译/Lint；真机新排版未验证 |
| 本轮 3：应用中文名称 | `strings.xml`（`app_name=筊杯`）、`Navigation.kt`、`AboutScreen.kt`、`ShareTextFormatter.kt` | `MainActivitySmokeTest` 的 `app_name`/`loadLabel` 断言、`ShareTextFormatterTest`、`verify_artifacts.sh` badging label 断言 |
| 传感器不可用降级为手动投掷按钮 | `ShakeSensorStatus.Unavailable`、`HomeScreen.kt` 主/次按钮切换与提示 | `ShakeSensorMonitorTest` 缺传感器/注册失败；未真机断传感器验证 |
| 历史记录、分享 | `HistoryScreen.kt`、`HistoryRepository`、`ShareTextFormatter`、`ShareHelper` | `HistoryDatabaseMigrationTest`、`ShareTextFormatterTest`、`MainViewModelTest` |
| 本轮（v1.1.0）：掷筊结果可下载/保存为图片，图片与界面显示一致 | `ui/util/ResultImageExporter.kt`（`GraphicsLayer` 捕获真实 Compose 结果卡 + `composeResultPoster` 按当前主题纸面/柔光/纤维/角云/阴影合成 + 1440px 上限 + MediaStore/旧版 Pictures 保存 + Android 9 权限申请）、`core/share/ResultImageFileNamer.kt`、`ui/screens/ResultSheet.kt`（弹窗结果卡与导出共用组件、capture 模式）、`HomeScreen.kt`（弹窗/正文卡接捕获层与“保存图片”）、`HistoryScreen.kt`（展开卡“存图”）、`JiaoBeiRoot.kt`（Toast 提示）、`AboutScreen.kt`、`AndroidManifest.xml`、`tools/verify_artifacts.sh` | `ResultImageFileNamerTest`（4 条）、`ResultImageExportTest`（4 条：真实渲染捕获 + 真实 PNG 二进制/解码/像素校验 + 超宽缩放 + MediaStore 写入读回）、`ResultImageLegacySaveTest`（1 条：SDK 28 旧版存储真实文件写入/重名/解码）、`verify_artifacts.sh`（权限与真实产物）；预览图已目视核对；真机相册/权限弹窗未验证 |
| 拟态风格、多套配色主题、全局生效、单一设置实现 | `Theme.kt`、`Paper.kt`、`SettingsScreen.kt`、`MainActivity.kt`、`SettingsRepository` | `SettingsRepositoryTest`、`MainViewModelTest` 设置流；主题视觉未真机验证 |
| 存储方案 + 显式迁移、禁止 destructive migration | `HistorySchema.kt`（v1→v2→v3）、`HistoryDatabase.kt`、`SettingsRepository.kt` | `HistoryDatabaseMigrationTest`（真实 SQLite v1→v3、v2→v3） |
| 关于页：应用名+版本号+技术栈+支持范围+权限说明 | `AboutScreen.kt` | 编译检查；冒烟不校验文案 |
| 签名双通道（本地 keystore.properties / CI 环境变量） | `app/build.gradle.kts` | 两通道均构建成功；AAB/APK 签名真实校验 |
| 仅推送 tag 触发 CI 构建 + 自动发布 Release | `.github/workflows/release.yml` | YAML 解析通过；`v1.0.0`、`v1.0.1`、`v1.1.0`（run `51496673128`）已在 GitHub Actions 实际成功发布 Release；`v1.1.1`（run `51503119577`）已成功发布 Release |
| 应用内更新：GitHub 源、下载进度、校验、安装 | `core/update/*`、`update/*`、`AboutScreen.kt` | `GitHubReleaseParserTest`、`GitHubReleaseClientTest`、`UpdateDownloaderTest`、`Sha256Test`、`FormattersTest`；在线/安装器未真机验证 |
| 编译零警告 | `allWarningsAsErrors=true`、`lint.warningsAsErrors=true`、Compose 1.13 `BasicTextField` 新 API、`Modifier.offset {}`、`toUri()`、monochrome 图标 | Debug/Release/Lint 实际执行均为 0 警告 |
| 修复（v1.1.1）：真机保存图片失败 `Software rendering doesn't support hardware bitmaps` | `ui/util/ResultImageExporter.kt`（`composeResultPoster` 先 `captured.copy(Bitmap.Config.ARGB_8888, false)` 将 Android 9+ `GraphicsLayer.toImageBitmap()` 的 HARDWARE 位图复制成软件位图，再绘制到软件 Canvas） | 原有 4 条 `ResultImageExportTest` 与 1 条 `ResultImageLegacySaveTest` 全过（现在均经过同一 `copy(ARGB_8888,false)` 代码路径）；Robolectric 无法构造真实 HARDWARE 位图，真机复测待用户验证 |
| 核心逻辑单测 | 23 个测试类 | 112 条全过 |
| 二进制/格式类解析用真实文件验证 | `tools/verify_artifacts.sh` 对真实 APK/AAB 调用 unzip/apksigner/jarsigner/aapt2/sha256sum，并用 Python 完整解析包内 PNG/WAV；`HistoryDatabaseMigrationTest` 用真实 SQLite 文件；`ShakeSensorMonitorTest` 用 Robolectric 真实 `SensorEvent` | 见 9.3；GitHub API 仅手写 fixture，未在线验证已如实标注 |
| README 覆盖构建、签名、发版全流程 + 仓库参数表 | 本文件 | — |

---

## 11. 常见问题

- **Release 构建报 `verifyReleaseSigning` 失败**：没有配置任何签名通道。按第 4 节创建 `keystore.properties` 或导出四个环境变量。
- **Gradle 报 `APP_VERSION_NAME must be SemVer ...` 或 tag 校验失败**：`gradle.properties` 的版本号与 tag 不一致，改成 `vX.Y.Z` 对应关系。
- **`keystore.properties` 或 `keystore/` 被误提交**：立即从 git 移除并更换密钥；这两个路径已被 `.gitignore` 忽略，`git add -f` 也不应使用。
- **本地打包后点“检查更新”提示“尚未配置更新仓库”**：说明 `jiaobei.updateRepo` 被改成了占位值 `your-github-owner/...`；恢复为 `xushujin/jiao-bei`（或 fork 对应的 `owner/repo`）重新打包，或直接使用 CI 产出的 Release APK。
- **更新下载失败/401/403/429**：GitHub API 限流或仓库还没有 Release；过一段时间重试，或先在 GitHub 创建带 `JiaoBei-<version>.apk` 的 Release。
- **更新包安装失败**：确认新包与旧包签名一致、包名为 `com.jiaobei.app`、versionCode 递增，且已在系统里允许该应用安装未知应用。
- **测试卡住/内存不足**：先 `./gradlew --stop`，再用 `--no-daemon` 单独运行测试任务。
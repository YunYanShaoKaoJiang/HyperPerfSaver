# HyperPerfSaver 开发文档

> 面向 HyperOS 4（Android 17）的 Xposed 刷新率与 Joyose 性能控制模块。
> 最后更新：2026-12-16

HyperPerfSaver 是一个独立重建的 Xposed 模块：保留旧 MIUIPerfSaver 的核心 Hook 能力，界面全部用 Miuix 0.9.5-rc06 重写，并针对 HyperOS 4 的「柔性悬浮」大屏形态做了导航栏与页面自适应。

---

## 1. 项目定位

- 应用名：`HyperPerfSaver`
- 包名：`com.kernel.hyperperfsaver`（debug 为 `.debug`）
- 最低系统：Android 13（API 33）；目标/编译：Android 17（API 37 / 37.2）
- 模块类型：LSPosed / Xposed 模块（`assets/xposed_init`、`xposedmodule` 元数据）
- 作用域：`com.miui.powerkeeper`（电量和性能）、`com.xiaomi.joyose`（Joyose）；LSPosed 2.2.2 实测无需将 HyperPerfSaver 自身加入作用域即可由 `HookSelf` 显示激活状态。

主要能力：

1. **刷新率控制**：为所有应用设置全局默认刷新率，也可为单个应用覆盖刷新率（存储在 `settings` SharedPreferences，通过自建 `ConfigProvider` 跨进程提供给 powerkeeper Hook）。
2. **Joyose 控制**：云端策略规则（5 种）、全局「禁用云控」、显示/复制当前 Joyose 配置、Root 操作（清除 Joyose 数据、启停 SmartOpService）。Joyose 本地设置 Activity 在当前 HyperOS 4 已被系统禁用，相关入口已移除。
3. **首次启动引导 OOBE**：参考 NexioSchedule 的固定底部主操作 + 浅色渐变样式；包含欢迎、权限/激活检查、开发者推荐的设置项（带逐应用 120Hz 勾选）、完成页。
4. **自适应导航**：窄窗口（手机）使用底部 `GlassNavigationBar`；可用宽度 ≥ 840dp 的宽窗口（平板横/竖屏、部分大屏/悬浮窗）使用可展开/收起的 `GlassNavigationRail`。
5. **其他**：搜索、排序与筛选（仅显示已自定义应用等）、HyperOS 应用列表权限引导、关于页 / 特别致谢页 / 隐藏桌面图标 / 重新开始 OOBE。

## 2. 参考项目

- [rdtoy/MIUIPerfSaver](https://github.com/rdtoy/MIUIPerfSaver)：原项目与核心 Hook 思路（旧版克隆保留在本地 `src/`，不参与构建）。
- [ReChronoRain/HyperCeiler](https://github.com/ReChronoRain/HyperCeiler)：禁用云控（跳过 Joyose 云控同步任务）的参考实现；本项目用普通 Xposed API 重新实现，不依赖 DexKit。
- [Miuix](https://github.com/compose-miuix-ui/miuix) `0.9.5-rc06`：全部 UI 组件与玻璃效果。
- [tiann/KernelSU](https://github.com/tiann/KernelSU)：大屏 / 柔性窗口导航（`GlassNavigationRail` + 宽度阈值 + 页面内边距）的设计参考（本地研究副本在 `.ref/kernelsu*`）。
- [HaoZai000/NexioSchedule](https://github.com/HaoZai000/NexioSchedule)：OOBE 视觉与交互参考（本地研究副本在 `.ref/nexioschedule/`）。

## 3. 构建环境

| 项 | 值 |
| --- | --- |
| Gradle wrapper | `9.9.2`（`gradle-wrapper.properties`） |
| Android Gradle Plugin | `9.5.3` |
| Kotlin | `2.5.0`（AGP 9 内置 Kotlin；只需 `org.jetbrains.kotlin.plugin.compose`） |
| JDK | 21 |
| compileSdk | `release(37) { minorApiLevel = 2 }` |
| targetSdk / minSdk | 37 / 33 |
| versionName / versionCode | `1.0.0` / `1` |
| Miuix | `top.yukonga.miuix.kmp:miuix-*-android:0.9.5-rc06` |

依赖要点（见 `app/build.gradle.kts`）：

- `miuix-ui` / `miuix-preference` / `miuix-icons-symbol` / `miuix-material` / `miuix-blur` / `miuix-glass` / `miuix-squircle`（rc06，`-android` 制品）
- `androidx.activity:activity-compose:1.13.0`、`kotlinx-coroutines-android:1.10.2`
- `compileOnly("de.robv.android.xposed:api:82")` —— 只在编译期引用 Xposed 类；因此 `settings.gradle.kts` 额外保留了 Aliyun 的 jcenter 镜像（`https://maven.aliyun.com/repository/jcenter`）。
- 不依赖 appcompat / material / navigation / kotlinx-serialization。

构建命令（PowerShell 示例）：

```powershell
$env:JAVA_HOME = "<JDK 21 路径>"
.\gradlew.bat :app:assembleDebug --console=plain
# 产物：app/build/outputs/apk/debug/app-debug.apk
```

> `local.properties`（`sdk.dir`）不入库；需本机配置。Windows 下建议显式指定 `JAVA_HOME` 为 JDK 21。
> 借助 `adb -s <serial> install -r app\build\outputs\apk\debug\app-debug.apk` 安装；debug 包名为 `com.kernel.hyperperfsaver.debug`，入口为 `.ui.MainActivity`（桌面启动器经 `.ui.LauncherAlias`）。

### Release 签名与打包

- 在项目根放置不入库的 `keystore.properties`（已被 `.gitignore` 忽略），字段：`storeFile`、`storePassword`、`keyAlias`、`keyPassword`。签名文件放在仓库外并单独备份，**不得提交**。
- `app/build.gradle.kts` 读取该文件并创建 PKCS12 `signingConfigs.release`；`buildTypes.release.signingConfig` 只使用该配置，不存在时不会回退 debug 签名。
- 产物：`.\gradlew.bat :app:assembleRelease --console=plain` → `app/build/outputs/apk/release/app-release.apk`；用 `apksigner verify --verbose --print-certs` 验证 v2 签名与证书指纹。
- 正式包（debug 后缀除外）的 `applicationId` 为 `com.kernel.hyperperfsaver`，versionName `1.0.0`，versionCode `1`。

## 4. 工程结构

```
app/src/main/
├─ AndroidManifest.xml
├─ assets/xposed_init                          # xposed 入口列表：HookMain / HookSelf
├─ java/com/kernel/hyperperfsaver/
│  ├─ MainApplication.kt                      # 启动时 Configuration.init()；提供激活版本桥
│  ├─ Constants.kt                            # 包名、pref key、ContentProvider authority、Joyose 规则常量
│  ├─ Configuration.kt                       # 内存 + settings prefs 的状态中心（主进程进程内可用）
│  ├─ ConfigProvider.kt                      # 跨进程 ContentProvider（app 与 Hook 进程）
│  ├─ Utils.kt                               # 刷新率列表、亮度、应用/服务/Activity 可用性、Root 检查
│  ├─ ui/
│  │  ├─ MainActivity.kt                     # edge-to-edge；设置系统栏样式；setContent { HyperPerfSaverApp() }
│  │  ├─ HyperPerfApp.kt                     # MiuixTheme + onboarding 门控 + 壳层（Pager/导航/rail/致谢）
│  │  ├─ OnboardingScreen.kt                 # NexioSchedule 风格 OOBE（4 步）
│  │  ├─ AppsPage.kt                         # 刷新率页（概览/搜索/排序筛选/全局/DC/应用列表/宽屏网格）
│  │  ├─ JoyosePage.kt                       # Joyose 页（概览/云控/规则/ Root 操作/当前配置 JSON）
│  │  ├─ AboutPage.kt                        # 关于页（hero/链接/外观/环境/许可证）
│  │  ├─ SpecialThanksPage.kt                # 特别致谢二级页（全屏覆盖层）
│  │  ├─ DeveloperNotesPage.kt               # 开发者碎碎念（特别致谢内的二级子页）
│  │  ├─ PageCommon.kt                       # HyperPage；滚动修饰；LocalHyper* CompositionLocal
│  │  ├─ CardSegment.kt                      # Miuix 分组卡片（squircle 背景 + 接缝 bleed）
│  │  ├─ Widgets.kt                          # IconTile / StatusPill / StatTile / PreferenceGlyph
│  │  ├─ AppIcons.kt                         # 缓存 Miuix 变量符号（导航/内容/选中三级字重）
│  │  ├─ GlassTuning.kt                      # 清透玻璃 material/style/visuals 自定义
│  │  ├─ UiPreferences.kt                    # ui_preferences（排序/筛选/引导完成标记）
│  │  └─ AppCommon.kt                        # AppEntry、应用列表加载/过滤排序、su 执行、AppIcon 缓存
│  └─ xposed/
│     ├─ HookMain.kt                         # 按包分发 JoyoseHook / PowerKeeperHook（各自 try/catch）
│     ├─ HookSelf.kt                         # 自身包内替换 getActiveXposedVersion 返回值
│     ├─ JoyoseHook.kt                       # 云控/网络/解析/禁用云控同步 Hook
│     ├─ PowerKeeperHook.kt                  # DisplayFrameSetting Hook + 每应用 FPS 计算
│     ├─ DCFPSCompat.kt                      # DC 调光兼容分支（当前真机不触发）
│     └─ XposedExtensions.kt                 # 反射调用辅助
└─ res/
   ├─ values/values-zh-rCN/strings.xml       # 英/中双语文案与推荐应用数组
   ├─ values/configs.xml                     # hook_scope
   ├─ values/themes.xml 等                   # 启动主题 / splash
   └─ mipmap-*/drawable-nodpi/               # 自适应与应用内图标
```

## 5. 数据与跨进程通信

### 5.1 SharedPreferences

**`settings`（`Constants.SETTINGS_SP_KEY`）—— 模块核心配置（`Configuration.kt` 负责写入）**

| Key | 类型 | 默认 | 含义 |
| --- | --- | --- | --- |
| `preference_saved_app_list` | StringSet | 空 | 条目 `"包名|刷新率"`；可含伪包名 `*_FAKE_PKG_DEFAULT_FPS`、`*_FAKE_PKG_DC_COMPAT` |
| `preference_joyose_profile_rule` | String | `block_all` | `block_all` / `remove_app_list` / `remove_app_dynamic_fps` / `modify_app_dynamic_fps` / `keep_all` |
| `preference_joyose_disable_cloud_control` | Boolean | `false` | 全局禁用云控（跳过 `f.h$a.run()` 云控同步任务） |
| `preference_joyose_profile_content` | String | `""` | 当前拦截到的 Joyose 云控 profile JSON（按 version 合并） |
| `preference_dc_fps_limit` | Int | `0` | DC 调光的刷新率上限（0 关闭） |
| `preference_dc_brightness` | Int | `0` | DC 调光触发的亮度阈值 |
| `preference_sort_order` 等 | — | — | 旧字段已迁至 UI 偏好文件，见下 |

**`ui_preferences`（`UiPreferences.kt`）**

| Key | 默认 | 含义 |
| --- | --- | --- |
| `preference_sort_order` | `0`（应用名） | `0` 应用名 / `1` 包名 / `2` 安装时间 / `3` 更新时间 |
| `preference_show_saved_first` | `true` | 已保存自定义刷新率的应用置顶 |
| `preference_show_system` | `false` | 是否显示系统应用 |
| `show_customized_only` | `false` | 仅显示已自定义刷新率的应用 |
| `onboarding_completed` | `false` | 首次引导是否完成；设回 `false` 即重新进入 OOBE |

`Configuration` 是单例 `object`：`MainApplication.onCreate()` 调用 `Configuration.init()` 读取 `settings`，并在同一进程内提供 `setPkgFps` / `setJoyoseProfileRule` / `setJoyoseDisableCloudControl` / `setDCFpsLimit` / `setDCBrightness` / `updateJoyoseProfile` / `resetJoyoseProfile` / `getJoyoseProfile` 等 API。所有写操作都会持久化并 `ConfigProvider.notifyChange(...)` 通知监听者。

### 5.2 ConfigProvider（跨进程）

- authority：`${applicationId}.config_provider`（debug 自动带 `.debug`）
- URI（见 `ConfigProvider.kt` companion）：

| URI | query 内容 | 写入 |
| --- | --- | --- |
| `content://<authority>/app_list` | `package_name`、`package_fps`（`getPkgFpsMap().toMap()` 快照） | 应用内 `Configuration.setPkgFps` 直接写 prefs + notify |
| `content://<authority>/joyose_config` | `profile_rule`、`disable_cloud_control` | 应用内 setter |
| `content://<authority>/dc_compat_config` | `dc_fps_limit`、`dc_brightness` | 应用内 setter |
| `content://<authority>/joyose_profile` | — | JoyoseHook 拦截到云控 JSON 后 `update()` 写入；`Configuration.updateJoyoseProfile` 解析并按每个 key 的 `version` 合并旧值，写 prefs 并 notify |

- **调用者校验（M-1 加固）**：`query`/`update` 先执行 `isTrustedCaller(context)`：调用 UID 等于本应用 UID，或该 UID 的包列表包含 `com.xiaomi.joyose` / `com.miui.powerkeeper`；否则 `query` 返回 `null`、`update` 返回 `0`（adb shell 的 `content` 调用会被拒绝）。
- `observeChange(context, uri, callback): ContentObserver` 用主线程 Handler 注册 `ContentObserver`，返回 observer 供调用方（如 `JoyosePage` 的 `DisposableEffect`）注销。
- `notifyChange(context, uri = ALL_URI)` 触发通知。

### 5.3 刷新率语义

- `Configuration.supportedFPS` 来自 `Utils.getSupportFps(context)`：DisplayManager 主屏 `supportedModes.refreshRate.roundToInt()` 去重降序；为空时兜底 `[60]`。
- `FAKE_PKG_DEFAULT_FPS` 条目表示「全局默认刷新率」；没有单独设置的应用使用它。
- `setPkgFps(pkg, null)` 删除该应用的自定义值。
- 无效/不再受支持的已保存刷新率会在 `AppsPage` 刷新时被清理（`setPkgFps(key, null)`）。

## 6. Xposed Hook 机制

入口：`assets/xposed_init`

```
com.kernel.hyperperfsaver.xposed.HookMain
com.kernel.hyperperfsaver.xposed.HookSelf
```

`values/configs.xml` 的 `hook_scope`：`com.miui.powerkeeper`、`com.xiaomi.joyose`。
LSPosed 2.2.2 实测：模块自身不在作用域表中时，`HookSelf` 仍会把 `MainApplication.getActiveXposedVersion()` 替换为 `XposedBridge.getXposedVersion()`（冷启动后关于页/引导页显示「API 102 已激活」且无 `Xposed framework is inactive` 日志），因此无需让用户把 HyperPerfSaver 自身加入作用域。

`HookMain.handleLoadPackage` 对 `JoyoseHook.initHook` 与 `PowerKeeperHook.initHook` 分别 try/catch（互不影响）；各 `initHook` 开头检查 `lpparam.packageName`。

### 6.1 JoyoseHook（`com.xiaomi.joyose`）

- `Application.onCreate` before：持有 `Context`；从 `ConfigProvider.getJoyoseConfig(context)` 同步 `rule` 与 `disableCloudControl` 两个 holder；`observeChange(JOYOSE_CONFIG_URI)` 实时刷新并记日志。
- **HttpURLConnection 拦截**：在连接器（`connect`/`getOutputStream`/`getInputStream`）对匹配 `(tracking|ad)(\.[^/]+)*\.(miui|xiaomi)\.com/` 的请求抛出 `IOException`。
- **云控 JSON 改写**：`Gson JsonParser.parse(JsonReader)` after hook：
  - 解析 `common_config` / `booster_config`，按规则 `hackProfile`；
  - `ConfigProvider.updateJoyoseProfile(...)` 保存到本模块配置；
  - 用改写后的 `JsonReader` 调用原方法返回。
  - 5 条规则：`block_all` / `remove_app_list` / `remove_app_dynamic_fps` / `modify_app_dynamic_fps` / `keep_all`。
  - Gson 与 `SettingsCloudData` 都用 `findClassIfExists`，缺失时只记日志并跳过，不影响其余 Hook（M-7）。
- `android.provider.MiuiSettings$SettingsCloudData.getCloudDataList` before → 返回 `null`。
- **禁用云控**：`hookDisableCloudControl` 查找 `f.h$a` 的无参 `run()`，before 中当 `disableCloudControl == true` 时 `param.result = null`（跳过该云控同步任务），首次记 `cloud control sync skipped`。这是 HyperCeiler「禁用云控」的普通 Xposed 版实现（原版用 DexKit 定位 `job exist, sync local...` 的 void 方法）。

### 6.2 PowerKeeperHook（`com.miui.powerkeeper`）

- Hook `com.miui.powerkeeper.statemachine.DisplayFrameSetting`（反射/类名在该版本已验证）。
- `DisplayFrameSetting(Context, Looper)` 构造函数 after → `DCFPSCompat.init(context, frameSettingObject, callback)`（当前 DC 兼容默认关闭）。
- `onForegroundChanged(miui.process.ForegroundInfo)` before → `FPSSaver.ensureInit(thisObject)` 并把 `FPSSaver.excludeIfMatch(fg)` 返回的 cleanup 压入 **ThreadLocal 队列**；after → 弹出并执行（避免重入覆盖，M-6）。
- `setScreenEffect(String, int, int)` before → `ensureInit` + 计算目标 fps，再改写 `args[1]`/`args[2]` 为 fps 与对应 cookie（`244` 默认 / `247` 排除）。
- `FPSSaver`（private object）：`@Volatile` 的 `initialized`、`savedApps: Map<String, Int>`（每次配置变更整体替换快照）、`supportFps`、`hookedExcludeAppSet`、`globalFpsLimit`；`ensureInit` 先校验全部反射结果成功后才置 `initialized = true`；通过 `ConfigProvider.observeChange(APP_LIST_URI)` 实时更新 `savedApps` 并回调刷新前台状态。
- `setFps` 等反射调用已统一用正确 receiver 并包 try/catch（H-2），异常返回 false 并记日志。

### 6.3 DCFPSCompat（DC 调光兼容）

`Utils.isDCIncompatible()` 反射 `miui.util.FeatureParser.getBoolean("dc_backlight_fps_incompatible", false)`。在测试设备（HyperOS 4）上为 `false`，因此整条路径休眠；代码已修复重复注册观察者、重试 Runnable 取消、`setFps` receiver 等。真机未验证该分支。

### 6.4 日志

- tag：`HyperPerfSaver`（`Constants.LOG_TAG`）。
- 运行日志：LSPosed 日志 `/data/adb/lspd/log/verbose_*.log`（或管理器「日志」）。
- 常用期望日志：`process hooked: ...`、`config updated. supportFps: ..., global: ..., fpsMap: ...`、`joyose config updated: rule ... -> ..., disableCloudControl=...`、`cloud control sync hooked: f.h$a.run()`、`cloud control sync skipped: f.h$a.run()`。

## 7. UI 架构

### 7.1 主题与壳层

- `MainActivity`：`ComponentActivity` + `enableEdgeToEdge`（系统栏样式随深浅模式），Android Q+ `window.isNavigationBarContrastEnforced = false`，`setContent { HyperPerfSaverApp() }`。
- `HyperPerfSaverApp()`：`MiuixTheme(ThemeController(ColorSchemeMode.System))`；读取 `UiPreferences.isOnboardingCompleted(context)`（`rememberSaveable` 状态门控）——未完成显示 `OnboardingScreen`，完成显示 `HyperPerfSaverShell()`。
- `HyperPerfSaverShell()`：
  - `shellBackdrop = rememberBlurBackdrop()`；`rememberPagerState(0) { 3 }`；`HorizontalPager` 3 页（刷新率 / Joyose / 关于），`beyondViewportPageCount = 2`。
  - `selectedPage`（`rememberSaveable`）+ `navJob/navToken/isNavigating` 协调器；`selectPage(page)` 使用 `pagerState.springAnimateToPage(page)`（`PagerNavigationSpringSpec` 作为 `PagerDefaults.flingBehavior`），并做 H-1 防卡死修正：
    - 若 `page == selectedPage && currentPage == page && currentPageOffsetFraction == 0f` 才直接返回；
    - 取消旧 job 后**无条件**启动新的 `springAnimateToPage`，`finally` 中仅当 `token == navToken` 时复位 `isNavigating` 与 `selectedPage`。
    - `snapshotFlow { currentPage }` 在非导航时同步 `selectedPage`。
  - `navigationItems`（玻璃底栏 / rail 共用 `GlassNavigationItem`）由 `stringResource` 与 symbol 构建并用 `remember(本地化标题)` 缓存。

### 7.2 自适应导航（手机 / 平板）

- **阈值判断**（`HyperPerfApp.kt`）：
  - `safeInsets = systemBars ∪ captionBar ∪ displayCutout`；
  - `availableWidth = WindowInfo.containerSize.width - safeInsets.left - safeInsets.right`（px）；
  - `useNavigationRail = availableWidth >= 840.dp`（px 换算后）。
- **窄窗口（手机 / `<840dp`）**：底部 `GlassNavigationBar`，外层 `Box(padding(horizontal = 36.dp, vertical = 4.dp))`；进入特别致谢覆盖层时通过 `animateFloatAsState`/`animateDpAsState` 做 alpha/translation 过渡并 `clearAndSetSemantics`，底栏仍保留组合以保持 Scaffold `innerPadding` 稳定。
- **宽窗口（`>=840dp`）**：
  - `GlassNavigationRail`（Miuix 组件）铺在内容之上：`expandedWidth 250.dp + Margin 12.dp = 262.dp`；可展开为左侧悬浮玻璃侧栏，也可收起为顶部居中悬浮胶囊（内置 toggle；`expandContentDescription = nav_rail_expand`、`collapseContentDescription = nav_rail_collapse`）。
  - 页面内容宽度固定为 `windowWidth - railWidth`（`pageRailInsets` 以安全区 + 半条 rail 宽度作为左右基线），**rail morph 时不改页面宽度**：整页只做 `graphicsLayer { translationX = halfRailWidthPx * railState.progress }` 平移，顶栏标题透明度用 `LocalHyperPageTitleAlpha` 在 rail progress 下淡除。此方案取代了早期每帧改 padding 的做法（曾导致 90th 约 48ms 的 morph 卡顿）。
  - rail 外观使用清透玻璃参数：`style = rememberClearGlassPopupStyle()`、`material = rememberClearGlassMaterial().copy(blurRadius = 12.dp)`（`GlassTuning.kt`）。实测 12dp 较 42dp 明显降低帧耗时。
  - `wideContent = useNavigationRail && pageContentWidthPx >= 720.dp`，经 `LocalHyperWideContent` 下发到三个页面。
- **页面内边距 / CompositionLocal（`PageCommon.kt`）**：
  - `LocalHyperPageTitleAlpha`：`() -> Float`，HyperPage 传给 `GlassTopAppBar(titleAlpha=...)`；
  - `LocalHyperPageRailInsets`：`WindowInsets?`，HyperPage 用它给 Scaffold 加 `windowInsetsPadding(...)`（宽屏时内容绕开 rail）；
  - `LocalHyperWideContent`：`Boolean`，由 Apps/Joyose/About 读取以切换宽屏布局。
- **特别致谢页 / 开发者碎碎念**：`AnimatedVisibility`（`slideInHorizontally { it } + fadeIn`，退出 `slideOutHorizontally/fadeOut`，`FastOutSlowInEasing`/`FastOutLinearInEasing`），位于 Scaffold 之上的覆盖层；内部用 `AnimatedContent(targetState = developerNotes)` 在特别致谢与 `DeveloperNotesPage` 间做淡入淡出 + 横向位移过渡（进入 240/280ms、退出 180/220ms）；`BackHandler(enabled = specialThanks)` 优先关闭碎碎念、再关闭致谢；覆盖时 rail/底栏仍保留组合但淡出并清语义。
- **弹层**：玻璃下拉用 `GlassDropdownPreference`、底部设置表用 `GlassBottomSheet`、确认弹窗用 `GlassDialog` + `GlassDialogButton`（确认按钮 Primary / Destructive），均传 `backdrop = shellBackdrop` 的页面背书或对应 backdrop。

### 7.3 OOBE（`OnboardingScreen.kt`）

- 嵌套 `MiuixTheme(ThemeController(ColorSchemeMode.Light))`，固定浅色背景；主 `OnboardingContent` 持有步骤状态与系统检查；`AnimatedContent` 在步骤间做 fade + scale 过渡（约 360ms/260ms）。
- `HyperPerfSaverApp` 用 `AnimatedContent(targetState = onboardingDone)` 做 OOBE ↔ 主壳层切换的淡入淡出（进入 `fadeIn(tween(320))`、退出 `fadeOut(tween(220))`），兼容「开始使用」与关于页「重新开始 OOBE」双向过渡。
- **视觉**（参考 NexioSchedule，不移植其全屏 shader）：
   - 背景 `OobeBackgroundBrush` 竖向渐变 `#FFE3EEFF → #FFEFF6FF → #FFF8FBFF`，标题黑色 `#000000`、说明 `#66000000`；70dp `OobeBlueGlyph`（蓝色渐变圆角块）、`OobeAppHero`（app 图标 + 径向蓝光晕）；
   - 顶部操作层：`step > 0` 左侧显示 `GlassIconButton` 返回（28dp `AppIcons.back`，玻璃圆形 backdrop）；仅 `step == 1` 时右侧对称显示 `GlassIconButton` 刷新（28dp `AppIcons.refresh`，内容描述 `onboarding_recheck`，触发 `refreshKey++` 重新检测），不再在权限卡下方放文本按钮；
   - `LocalOobeTopBarClearance`：欢迎页 `OobeWelcomeTopClearance = 32.dp`（较旧版上移 24dp），其余步骤 `OobeStepTopClearance = 56.dp`；`OobePageFrame` 将其作为可滚动内容顶部的 `Spacer`，随滚动进入顶部渐变；
   - `OobePageFrame`：`windowInsetsPadding(safeDrawing)` 先于 `verticalScroll`，保证滚动内容在状态栏以下/导航栏以上被裁切；顶部覆盖高度 `topInset + clearance` 的渐隐层（状态栏范围保持 `OobeBackgroundTop`，clearance 区间渐变至 Transparent）；底部固定操作区 `navigationBarsPadding + oobeHorizontalPadding(28.dp) + bottom 38.dp` + 196dp 底部渐变 scrim；`oobeHorizontalPadding(base)` 在 600dp 宽以内用 `base`，600–1200dp 线性增加最多 216dp；
   - `OobeTitleBlock`：标题 32sp / 42sp lineHeight / Medium / 居中 / 黑色；说明 14sp / 20sp lineHeight / `#66000000`；`OobeStandardHeader`（62dp 上距 + 70dp 插图 + 10dp + 标题块 + 20dp）。
- **步骤**：
  1. `WelcomeStep`：app hero、标题/说明、三条特性卡片、固定底部「跳过」（TextButton）+「继续」（`OobePrimaryButton`，50dp 胶囊）。
   2. `PermissionsStep`：4 项 CheckRow —— Xposed 激活（`MainApplication.getActiveXposedVersion()`）、应用列表权限（HyperOS 的 `com.android.permission.GET_INSTALLED_APPS`）、Root（可选，`Utils.isRootAvailable()`）、Joyose/电量和性能已安装。右侧状态列右对齐：Xposed 行使用 `onboarding_item_xposed_ready`（`API %1$d 已激活`，版本在“已激活”之前），其余为已授予/已授权/已安装。首次进入 step 1 时 `LaunchedEffect` 在 IO 线程重新检测；未安装或未激活项按原文提示；顶栏右侧玻璃刷新按钮负责重新检测。
   3. `RecommendedStep`（「开发者推荐的设置项」）：
     - 卡片外的 `SmallTitle` 与推荐说明均为左对齐：`SmallTitle(..., modifier = Modifier.fillMaxWidth())`；推荐刷新率说明使用 `60Hz/90Hz`（无全角斜杠）/英文 `60 Hz / 90 Hz`；
     - 三个开关默认：**禁用云控 = 关；已保存的应用优先 = 开；显示系统应用 = 关**；
     - 推荐刷新率卡片：对 15 个推荐应用逐项 `Checkbox`：默认勾选所有「已安装且非相机」的应用；**相机 `com.android.camera` 默认不勾选**；未安装项显示灰色「未安装」StatusPill 且不可勾；
     - 15 个包（顺序来自 `R.array.recommended_app_packages`）：已安装应用显示名优先读取 `PackageManager.getApplicationLabel(appInfo)`（与 App 列表一致），读取失败或未安装时回退 `R.array.recommended_app_names` 数组名：
       `com.milink.service`（设备互联）、`com.android.calendar`（日历）、`com.android.deskclock`（时钟）、`com.android.soundrecorder`（录音机）、`com.mipay.wallet`（钱包）、`com.android.providers.downloads.ui`（下载管理）、`com.miui.huanji`（小米换机）、`com.miui.compass`（指南针）、`com.xiaomi.scanner`（AI扫描）、`com.android.camera`（相机）、`com.miui.virtualsim`（全球上网）、`com.miui.video`（小米视频）、`com.miui.miservice`（服务与反馈）、`com.xiaomi.vipaccount`（小米社区）、`com.miui.player`（小米音乐）。
     - 「应用推荐设置」：写入三个开关值到全局配置；若设备支持 120Hz（`120 in Configuration.supportedFPS`），对已安装且勾选的应用 `Configuration.setPkgFps(pkg, 120)`；**不会清除**非勾选项已存在的自定义刷新率（如需重置为默认需另行操作）；然后进入完成页。
   4. `FinishStep`：hero、设置完毕、摘要两行（`onboarding_finish_summary` 中英文案使用字面 `\n` 换行，不是 `&#10;`）、固定「开始使用」；不再显示使用提示标题/卡片（`onboarding_finish_tip_*` 已删除）。
   - **重开 OOBE**：关于页「显示桌面图标」下的「重新开始 OOBE」(`about_restart_oobe`) 调 `UiPreferences.setOnboardingCompleted(context, false)` 并把 `onboardingDone` 置 false，经过 `AnimatedContent` 淡入欢迎页；`HyperPerfSaverShell` 通过 `onRestartOnboarding` 回调传下。
- **跳过**：仅欢迎页有「跳过」，直接 `onFinished`（写 `onboarding_completed = true`）。

### 7.4 页面

#### AppsPage（刷新率）
- 状态：`revision`（配置写后 +1 触发重读）、`savedFps = remember(revision) { Configuration.getPkgFpsMap().toMap() }`、`supportedFps`、`defaultFps`、`dcCompatible`、`dcFpsLimit`、`dcBrightness`、`sortOrder`、`showSavedFirst`、`showSystem`、`showCustomizedOnly`、`showOptions`、`query`、`allApps`、`loading`、`loadFailed`、`appListPermissionGranted`。
- 列表加载：`loadAppList(context)` 在 IO 线程执行（`getInstalledPackages(0)`），返回 `List<AppEntry>?`（失败为 null → `loadFailed` 错误文案）；`reloadApps()` 用 `Mutex.withLock` 防重入（M-3/L-5）。
- 搜索/排序：`filterAndSortApps(apps, query, sortOrder, showSavedFirst, showSystem, savedFps)` 在 `Dispatchers.Default` 上运行，搜索输入有 120ms 防抖；`AppEntry` 预缓存 `searchLabel` / `searchPackageName`（小写）。`showCustomizedOnly` 额外过滤。
- 宽屏布局（`wideContent`）：搜索框限宽 520dp；「屏幕刷新率」概览卡横向（左图标+标题/描述，右两个 148dp StatTile：默认刷新率、最高支持）；应用列表 2 列网格（`filteredApps.chunked(2)`，每行 Row spacedBy 12dp，每应用独立 `CardSegment` + `GlassDropdownPreference`，`animateItem()` 在行上）。
- 手机布局：单列应用卡。
- 选项 GlassBottomSheet：排序方式（4 项）、已保存的应用优先、显示系统应用、仅显示已自定义。
- 每个应用行：`AppIcon`（LruCache 96，key `pkg@sizePx@version`，`version=lastUpdateTime` 防图标陈旧；未加载用 surfaceContainerHigh 占位） + 下拉（`Default` + supported fps）。
- 全局默认刷新率：`GlassDropdownPreference`（`System` + 各支持 Hz），入口带 Refresh 图标；DC FPS 上限用 PlaybackSpeed、亮度阈值用 DisplayBrightness。
- DC 调光兼容组：仅 `Utils.isDCIncompatible()` 时显示，上限 + 亮度阈值。
- 应用列表权限：HyperOS 额外运行时权限 `com.android.permission.GET_INSTALLED_APPS`（`GET_INSTALLED_APPS_PERMISSION`）；`supportsMiuiAppListPermission()` 判断（`com.lbe.security.miui` 权限控制器）；权限卡打开应用详情设置；授权后自动/手动刷新。未授权时列表只有自己。
- 首次选择 `isSelected` 时如 POWER_KEEPER 被禁用会 Snackbar 警示一次（`powerKeeperWarningShown`）。
- 启动 `LaunchedEffect(Unit) { reloadApps() }`，不再自动弹权限弹窗（M-3）。

#### JoyosePage
- 顶部「屏幕刷新率」概览（IconTile Power + 状态标题/说明 + 两个 StatTile：当前规则、云控同步状态）；宽屏横向一行，手机竖排。
- 「云控」组：`SwitchPreference`「禁用云控」→ `Configuration.setJoyoseDisableCloudControl`。
- 「云端策略规则」组：5 个 `RadioButtonPreference`（block_all 默认）。
  - 宽屏：每个规则独立 `CardSegment` 两列网格（`ruleOptions.chunked(2)`，行 Row `padding(horizontal=12.dp)`、spacedBy 12dp；每卡 `weight(1f)`、`outerHorizontalPadding=0.dp`、`outerBottomPadding=12.dp`）；奇数行补 Spacer；规则说明独立 Text 在卡片外（padding 28h/2top/12bottom）。
  - 手机：保持单卡 5 行竖列。
- 「Root 操作」组：清除 Joyose 数据 (`pm clear com.xiaomi.joyose`，Destructive 确认弹窗)、启动/停止 SmartOpService（`Utils.isServiceAvailable` 时显示）。原「打开 Joyose 本地设置」入口在 HyperOS 4 验证为系统禁用 Activity（`disabledComponents` 含 `com.xiaomi.joyose.cloud.LocalCtrlActivity`，root `am start` 也报不存在），故已移除入口与常量/检查代码。宽屏独立卡两列、手机单卡竖列；执行中 `rootRunning`（`rememberSaveable`）+ 重入守卫；`runSuCommand` 15s 超时并销毁进程（L-1）。
- 「当前配置」组：`Configuration.getJoyoseProfile()` → `JSONObject.toString(2)`，以等宽字体折叠 14 行显示；右侧 IconButton（Copy）→ 确认 `GlassDialog` → 剪贴板 + Snackbar；可折叠时显示展开/收起按钮（ArrowDown 旋转 180 表示状态）；`DisposableEffect` 注册 `ConfigProvider.observeChange(JOYOSE_PROFILE_URI)` 实时刷新（M-2）。
- Joyose 被禁用时进入页面 Snackbar 警告一次。
- 宽屏概览卡为横向，手机竖排。

#### AboutPage
- Hero 卡：手机居中（图标 72dp 圆角18dp + 版本/描述/标签全部由 `AboutIntro` 按 `horizontalAlignment = if (wideContent) Start else CenterHorizontally` 对齐）；宽屏横向（图标 88dp 圆角22dp + 右侧 Intro 左对齐）。
- 链接组：GitHub 仓库（urlProjectPage）、特别致谢（打开 `SpecialThanksPage` 覆盖层）。
- 外观组：显示桌面图标 `SwitchPreference` —— 通过 PackageManager 启停 `.ui.LauncherAlias`（不要再禁用 MainActivity 本体，避免 `ModuleSettings` alias 打不开，M-4）；try/catch 失败回滚开关并 Snackbar `about_launcher_icon_failed`；另有兼容旧版 `LaunchedEffect` 将旧的被禁用 MainActivity 恢复；新增「重新开始 OOBE」ArrowPreference（重新开始引导）。
- 环境组：显示 Xposed 激活状态（`MainApplication.getActiveXposedVersion()`）与版本描述、状态徽标。
- 许可证组：GPL-3.0 行 → 打开 GNU GPL-3.0 链接。
- 宽屏：Hero 在上，下面两列（左：链接 + 外观；右：环境 + 许可证）；手机：上述分组单列。

#### SpecialThanksPage / DeveloperNotesPage
- `SpecialThanksPage(shellPadding, onBack, onOpenDeveloperNotes)`：`HyperPage` 带返回箭头；无介绍段，只保留「原项目」→ MIUIPerfSaver（<https://github.com/rdtoy/MIUIPerfSaver>）与「组件库」→ Miuix（<https://github.com/compose-miuix-ui/miuix>）两个单行 `ArrowPreference`（`PreferenceGlyph(AppIcons.link)` / `AppIcons.starred`）；底部独立卡片为「开发者碎碎念」入口（`PreferenceGlyph(AppIcons.profile)`, `onOpenDeveloperNotes`）；作为 `AnimatedVisibility` 全屏覆盖层出现（详见 7.2）。
- `DeveloperNotesPage(shellPadding, onBack)`：`HyperPage(title = developer_notes_title)` + 28dp 返回；单个 Lazy item 的 Column 放两张 `CardSegment`：第一张的顶段为 `IconTile(AppIcons.profile, 46dp/24dp, primaryContainer)` + 右侧 `developer_notes_p1`（title3）/`p2`（body1），`dividerLine` 之后第二段同样为 `Row(Top)`：`IconTile(AppIcons.frameRateLimit, 46dp/24dp, primaryContainer)` + 右侧 `developer_notes_p3`（title3，`到现在也不能理解。`）/`developer_notes_p3_body`（body1，`小米为什么要在默认刷新率档位下…`）；第二张 `primaryContainer/onPrimaryContainer` 卡片放 `p4`。由特别致谢页通过 `AnimatedContent` 切换进入，返回时回到特别致谢再回关于页。

### 7.5 通用组件 / 玻璃调参

- `PageCommon.kt`：`rememberBlurBackdrop()`，`pageScrollModifiers(scrollBehavior)`（`scrollEndHaptic().overScrollVertical(...).nestedScroll(...)`），`pageContentPadding(...)`，`HyperPage(title, shellPadding, snackbarHostState, backdrop, navigationIcon, actions, overlay, extraTop, content)` —— Scaffold 透明 + `GlassTopAppBar(expandable=true, progressiveBlur=true)`，内容 Box(backdrop) → LazyColumn，SnackbarHost 在底部导航上方。
- `CardSegment.kt`：分组卡片背景用 `squircleSurface`（首尾圆角 16dp、中间 0），非末段用 `drawBehind` 画 2px 接缝；外层 12dp 水平 padding；`groupedCardItems`；`CardItem`。
- `Widgets.kt`：`IconTile`、`StatusPill`、`StatTile`、`PreferenceGlyph`。
- `AppIcons.kt`：统一缓存 29 个 Miuix 变量符号 `ImageVector`（避免每次组合都调用 `toImageVector()` 重建向量），参考 KernelSU 管理器的 Miuix 图标层级：
  - 导航 / 顶栏 / 返回等 chrome 图标使用默认 Regular（`refresh`、`tune`、`info`、`back`）；
  - `PreferenceGlyph`（24dp）、`IconTile` 与 OOBE 特性/蓝色徽标使用 Medium；
  - OOBE 权限清单的完成勾用 `Ok(weight = SymbolWeights.Max)`，未完成提示用 `Info(weight = SymbolWeights.Demibold)`；
  - 语义图标：权限卡用 `PrivacySecurity`、全局默认用 `Refresh`、云控用 `CloudFill`、配置状态用 `Notes/NotesFill`、停止服务用 `Pause`、许可证用 `File`；全部使用 Miuix Symbols，不引入 Material 图标。
- `GlassTuning.kt`：
  - `rememberClearGlassMaterial()`：自定义清透 `GlassMaterial`（blurRadius 42.dp 等）；
  - `rememberClearGlassPopupStyle()`：`GlassDefaults.Style.copy(...)`（更通透的 inner/edge/reflect/refract/blur 参数）；
  - `rememberClearGlassPopupVisuals()`：`GlassPopupDefaults.visuals(style, material, containerColor = surfaceContainer)`（函数内部已有 remember）。
- `UiPreferences.kt` 默认值：`showSavedFirst=true`、`showSystem=false`（本轮为 OOBE 推荐默认显示系统应用关闭而调整；手机/平板列表默认为隐藏系统应用）；`sortOrder=0`、`showCustomizedOnly=false`。

## 8. 资源与文案

- 英文默认 `app/src/main/res/values/strings.xml`，中文 `values-zh-rCN/strings.xml`；**新增文案必须两份同时加**（当前约 190+ 行）。
- 推荐应用数组（仅这两个需要两份一致结构）：
  - `recommended_app_packages`（15 项，第一项是 `com.milink.service`）
  - `recommended_app_names`（15 项，中/英兜底显示名；已安装应用优先取系统应用 Label，仅未安装或读取失败时回退数组名）。
- 主要新增 OOBE 文案 key：`onboarding_welcome_title/subtitle`、`onboarding_permissions_title`、`onboarding_recommended_title/intro/fps_title/fps_summary/fps_unsupported/apply/not_installed`、`onboarding_finish_title/summary`、`onboarding_skip/next/back/start`、`onboarding_grant/recheck`、`about_restart_oobe(+_summary)`；`onboarding_item_xposed_ready` 现为 `API %1$d 已激活` / `API %1$d active`。特别致谢/开发者碎碎念使用 `thanks_original_project`（MIUIPerfSaver）、`thanks_projects_title`、`thanks_miuix_title`、`thanks_miuix_library`、`url_miuix`、`developer_notes_title`、`developer_notes_p1`（无逗号）、`developer_notes_p2`、`developer_notes_p3`（小标题「到现在也不能理解。」）、`developer_notes_p3_body`（正文）、`developer_notes_p4`；已删除 `thanks_intro`、`thanks_miuix_skill`、`url_miuix_skill` 及 `onboarding_finish_tip_title/tip_refresh/tip_joyose/tip_apps`。
- 应用图标：自适应图标 `mipmap-anydpi-v26/ic_launcher(.round).xml`，各密度 PNG 在 mipmap-*，应用内 About/OOBE 用 `R.drawable.ic_launcher_about`（PNG，不能用 adaptive-icon mipmap 直接给 Compose `Image(painterResource)`，会触发 rasterized 类型异常）。
- 截图归档在 `docs/screenshots/`（命名规则 `NN_device_*.png` / `NN_device_pad_*.png`）。最新 OOBE：19（欢迎）、20（权限与激活，状态列右对齐）、22（完成，两行摘要）、29（推荐设置，标题左对齐），另有 30/32/33（平板/滚动参考）；34 为特别致谢、35 为开发者碎碎念。`21`（旧 Basics 步骤）已删除。

## 9. 测试与调试

### 9.1 测试环境（累计）

- 手机：Xiaomi 17 Pro Max（`2509FPN0BC`，HyperOS 4 / Android 17 / API 37，1200×2608，中文）；Root：KernelSU（SukiSU Nova）；LSPosed 2.2.2（API 102）。
- 平板：Xiaomi Pad 7S Pro 12.5（`25053RP5CC` / violin，HyperOS 4.0.6.0 / Android 17 / API 37，物理 2136×3200 @400dpi，横屏 3200×2136；中文）。
- 模拟器：API 37，1080×2400（仅 UI 调试；无 PowerKeeper/Joyose/应用列表权限）。
- 手表/旧设备不适用。LSPosed 模块需启用并勾选作用域 `com.miui.powerkeeper`、`com.xiaomi.joyose`（无需勾选 HyperPerfSaver 自身；LSPosed 2.2.2 实测 scope 无自身时 `HookSelf` 也生效）。

### 9.2 常用命令

```powershell
$adb = "<Android SDK>\platform-tools\adb.exe"
& $adb devices -l
& $adb -s <serial> install -r app\build\outputs\apk\debug\app-debug.apk
& $adb -s <serial> shell am force-stop com.kernel.hyperperfsaver.debug
& $adb -s <serial> shell am start -n com.kernel.hyperperfsaver.debug/com.kernel.hyperperfsaver.ui.MainActivity
& $adb -s <serial> shell uiautomator dump /sdcard/ui.xml
& $adb -s <serial> pull /sdcard/ui.xml ui.xml
& $adb -s <serial> shell screencap -p /sdcard/shot.png
& $adb -s <serial> pull /sdcard/shot.png shot.png
& $adb -s <serial> shell dumpsys gfxinfo com.kernel.hyperperfsaver.debug reset
& $adb -s <serial> shell run-as com.kernel.hyperperfsaver.debug cat shared_prefs/settings.xml
```

提示：
- `uiautomator dump` 生成的 XML 用 UTF-8 读；PowerShell 里 `Get-Content -Raw -Encoding UTF8`。
- 截图务必 `screencap -p /sdcard/...` 再 `adb pull`，不要用 PowerShell 重定向（会损坏 PNG）。
- 多设备或 mDNS 重连会同时出现手工 transport 与 mDNS 副本，操作前先 `adb devices -l` 确认 serial。
- 平板处于 HyperOS 桌面/多窗口模式时，页面可能是自由窗口，坐标随窗口变化；先用 dump 查找文本再 tap。
- 性能对比必须无 uiautomator 干扰：`am force-stop` → `dumpsys gfxinfo ... reset` → 只做输入序列 → 读 `Total frames`/`Janky frames`/percentiles。

### 9.3 手工回归清单（重点）

- [ ] 首次启动/重开 OOBE：4 步顺序、返回键、跳过、底部固定按钮始终可见、滚动内容不钻到顶部返回键下方。
- [ ] 推荐页默认值：禁用云控关 / 已保存优先开 / 显示系统应用关；相机未勾选；设备互联行 `com.milink.service` 已勾选；未安装应用显示「未安装」灰徽标；支持 120Hz 的设备点「应用推荐设置」后主界面计数/已保存列表正确。
- [ ] 手机（窄）/平板横竖屏（宽）：底栏 / rail 展开收起往返，切页不卡中间（快速连点），滚动位置保留；`special thanks` 滑入/退出、返回键。
- [ ] AppsPage：搜索防抖、排序、已保存优先、显示系统应用、仅自定义过滤、全局默认下拉、应用下拉、应用列表权限拒绝后的恢复、图标加载。
- [ ] JoyosePage：云控开关写入/读取、规则 5 选 1、Root 操作（清除数据弹破坏性确认；服务/Activity 不存在时隐藏）、当前配置 JSON 展开/复制、配置变更实时刷新。
- [ ] About：手机 Hero 居中、平板 Hero 横向、链接可打开、显示桌面图标（切到 LauncherAlias 的 disabled/enabled 后从桌面启动与 `MODULE_SETTINGS` 入口仍正常）、重新开始 OOBE、环境/许可证。
- [ ] Xposed：模块启用后作用域重启，看 LSPosed 日志：powerkeeper `process hooked`、配置刷新、`config updated ...`；joyose `process hooked`、`cloud control sync hooked`；打开禁用云控后出现 `cloud control sync skipped: f.h$a.run()`；规则变化时 `joyose config updated ...`；无 `failed to hook`。
- [ ] ConfigProvider 安全：adb shell `content query --uri content://com.kernel.hyperperfsaver.debug.config_provider/app_list` 返回无结果（被拒），`content update` 返回 0。

## 10. 已知限制 / 待确认

- **README**：按要求已从仓库移除，等待和用户商讨文案后再写；**不要**在未确认前添加 README。仓库目前也没有 `LICENSE` 文件，重写 README 时需和用户确认许可/署名（原项目 GPL-3.0、HyperCeiler AGPL-3.0 参考关系）。
- **DCFPSCompat**：`isDCIncompatible=false` 的测试设备上不会启用；真机 DC 调光机型尚未验证。
- **Hook 真机回归**：Hook 硬化（Provider 校验、PowerKeeper 并发修复、JoyoseHook findClassIfExists 等）后，平板当时尚未做 LSPosed 注入级回归；后续修 UI 未再改 Hook 逻辑。如有条件建议重跑一次 Hook 回归（规则/云控/全局/单应用）。
- **推荐设置应用范围**：`应用推荐设置`只写入勾选项到 120Hz，不会清除未勾选项已有的自定义刷新率；要不要做「重置其它自定义」需产品决定。
- **配置来源**：`Configuration.supportedFPS` 来自主屏显示模式，模拟器无 PowerKeeper/Joyose，因此功率相关 Hook 只能在真机验证。
- **Miuix rc06** 是候选版本，API 可能变动；与 Miuix 组件相关的自定义参数见 `GlassTuning.kt`。
- 设置项 `preference_sort_order` 等键名沿用于 `ui_preferences`；`settings` 中旧字段不参与（不要混用两个 SharedPreferences）。
- **Release 签名**：`keystore.properties` 与外部 `.jks` 均被 `.gitignore` 排除，需自行备份；遗失后无法用同一签名覆盖安装未来版本。

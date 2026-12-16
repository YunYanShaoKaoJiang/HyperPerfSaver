# 开发记录（Changelog）

> 按提交顺序记录 HyperPerfSaver 的开发里程碑、验证结果与遗留事项。  
> 仓库：<https://github.com/YunYanShaoKaoJiang/HyperPerfSaver>（`main`）

## 2026-12-16

### 正式版发布：Release 签名、开发者碎碎念排版与仓库发布整理
- 开发者碎碎念：`developer_notes_p1` 去掉「说实话」后的逗号；「到现在也不能理解」拆为独立小标题 `developer_notes_p3` + 正文 `developer_notes_p3_body`，采用与第一段相同的排版（`IconTile(AppIcons.frameRateLimit, 46dp/24dp, primaryContainer)` + `title3` 标题 + `body1` 正文）；英文同步为 `I still can't understand.` / `Why does Xiaomi lock system components...`。真机验证见 `35_device_developer_notes.png`：两段蓝色 IconTile（文档、倍速）排版一致。
- Release 签名：两个旧 PKCS12 keystore 因密码未知无法使用；新建外部 `HyperPerfSaver-Release.jks`（PKCS12，alias `hyperperfsaver`，RSA 4096，有效期 10000 天，证书 SHA-256 `63:F8:25:62:E9:87:E7:2D:90:CB:BB:A9:C4:48:5A:2F:33:0A:1E:05:4B:E0:AE:73:E3:60:25:78:80:66:0D:AB`），项目根 `keystore.properties` 不入库；`app/build.gradle.kts` 的 release 使用该签名配置（无 debug 回退）。`:app:assembleDebug :app:assembleRelease` 成功；`apksigner` 验证 release APK v2 签名通过，`app-release.apk` SHA-256 `7B14C59E0A50EC195773DA45A4E1D05DDEDA85559BC388FC5F4BC528A6F23C80`。
- 仓库整理：按用户要求以最终发布快照重写历史，只保留一次正式发布提交（不含 `.ref`、签名材料与临时内容）；删除过期交接文档 `docs/NEXT_STEPS.md`，清理旧提交哈希说明；桌面校对 TXT 重新导出（中/英各 183 条 strings + 各 15 条推荐应用名）。

### 午后二：OOBE 细节对齐与致谢精简，新增开发者碎碎念
- 权限与激活页把 Xposed 状态改为「API 102 已激活」（`onboarding_item_xposed_ready` 中英文案，API 版本在“已激活”之前），与「已授予 / 已授权 / 已安装」列右对齐；推荐页卡片外标题 `SmallTitle` 加 `Modifier.fillMaxWidth()` 左对齐；完成页 `onboarding_finish_summary` 改用字面 `\n` 换行（真正两行，`&#10;` 只被 Compose 显示成空格）；推荐刷新率说明保持 `60Hz/90Hz`。
- 特别致谢页精简：删除说明卡、`thanks_intro` 与 Miuix Skills 链接；分组改为「原项目」→ MIUIPerfSaver（`thanks_original_project`）、「组件库」→ Miuix（`thanks_miuix_title/thanks_miuix_library`）；底部新增「开发者碎碎念」入口。
- 新增 `ui/DeveloperNotesPage.kt`：两段 `CardSegment` 排版（`IconTile(AppIcons.profile)` + 标题/正文、分隔线、浅蓝 `primaryContainer` 尾段），文案 `developer_notes_p1`–`p4` 中英同步；`SpecialThanksPage` 内用 `AnimatedContent` 做淡入淡出+轻微横移，`BackHandler` 优先返回特别致谢再返回关于页。
- 验证：`:app:assembleDebug` 成功并安装手机；从关于页重新开始 OOBE 走完流程：权限页右上重新检测/左上返回、4 项状态右对齐，推荐页标题左对齐且显示 `60Hz/90Hz` 与系统 Label「设备互联」，应用推荐设置后完成页摘要分两行，开始使用后 `onboarding_completed=true`、`show_system=false`、`show_saved_first=true`、14 条 `|120` 保持不变；特别致谢页、开发者碎碎念页、返回过渡与系统返回均正常，无 FATAL。
- 截图：更新 `20_device_onboarding_permissions.png`、`22_device_onboarding_finish.png`、`29_device_onboarding_recommended.png`、`34_device_special_thanks.png`（原 `34_device_special_thanks_miuix.png`），新增 `35_device_developer_notes.png`。

### 午后：OOBE 交互收尾、过渡动画与 Miuix 致谢链接
- OOBE 顶部与底部视觉对齐：`OobePageFrame` 增加 `topInset + clearance` 高度的顶部渐隐（`OobeBackgroundTop` → Transparent）；clearance 改为随内容滚动的 `Spacer`，欢迎页 32dp（整体上移 24dp）、其余步骤 56dp，欢迎页底部说明不再被底部渐变遮挡。
- 权限页「重新检测」不再作为卡片下方单独文本按钮：改为仅 step 1 出现的顶栏右侧 `GlassIconButton(AppIcons.refresh)`，与左侧返回键对称，点击 `refreshKey++` 重新检测。
- 完成页 `onboarding_finish_summary` 拆成两行（`&#10;`），删除使用提示标题/卡片及 `onboarding_finish_tip_title/tip_refresh/tip_joyose/tip_apps` 中英文案，仅保留 hero、标题、两行摘要和固定「开始使用」。
- `HyperPerfSaverApp` 用 `AnimatedContent` 为 OOBE ↔ 主界面（开始使用 / 重新开始 OOBE）添加淡入淡出过渡（进入 320ms、退出 220ms）。
- 特别致谢页新增「Miuix 相关项目」分组：Miuix 组件库 <https://github.com/compose-miuix-ui/miuix>、Miuix Skills <https://github.com/limczhh/miuix-skill>，三条链接均带 Link 图标。
- 验证：`:app:assembleDebug` 成功；手机（2509FPN0BC / HyperOS 4）真机从关于页重新开始 OOBE 走完欢迎/权限/推荐/完成并开始使用，确认 `60Hz/90Hz`、系统 Label「设备互联」、两行摘要、过渡中帧、`onboarding_completed=true`、14 个应用 120Hz 与默认系统设置保持不变；特别致谢页 Miuix 两条链接与排版正常。
- 截图：刷新 `19_device_onboarding_welcome.png`、`20_device_onboarding_permissions.png`、`22_device_onboarding_finish.png`、`29_device_onboarding_recommended.png`，新增 `34_device_special_thanks_miuix.png`。

### 晚：文案笔误修正、设备互联 Label 与 Miuix 图标体系
- 修正 `onboarding_recommended_intro`（消除“这些这些”、补为“应用这些设置以获得更好的体验”）、`onboarding_feature_miuix_summary` 缺句号；`onboarding_recommended_fps_summary` 的 `60Hz／90Hz` → `60Hz/90Hz`；同步英文翻译。
- OOBE 推荐页的设备互联（`com.milink.service`）与其它应用统一：已安装项使用系统 `ApplicationLabel`，未安装/读取失败才回退 `recommended_app_names` 数组名；同步更新开发文档。
- 新增 `ui/AppIcons.kt`：参考 KernelSU 管理器的 Miuix 图标用法缓存变量符号 `ImageVector`，并建立 Regular（导航/顶栏/返回）→ Medium（偏好行/卡片/特性图标）→ Max（完成勾选）的权重层级；OOBE 返回箭头 24dp → 28dp、`PreferenceGlyph` 22dp → 24dp。
- 语义图标优化：权限行 `PrivacySecurity`、全局默认 `Refresh`、DC FPS 上限 `PlaybackSpeed`、禁用云控 `CloudFill`、当前配置 `Notes/NotesFill`、停止服务 `Pause`、许可证 `File` 等；所有页面仍只使用 Miuix 图标，无 Material 图标。

### 文案校对同步与 HyperOS 4 不可用入口清理
- 按用户校对后的中文文案同步 `values-zh-rCN/strings.xml`，重写 `values/strings.xml` 对应英文翻译（含 OOBE 欢迎/权限/推荐页、About、刷新率设置说明等）。
- 关于页顶部标签由 3 个改为 2 个：`Xposed Hook`、`可选的 Root 功能支持`（`about_tag_xposed`、`about_tag_root`）；删除 `about_tag_hyperos` / `about_tag_miuix`。
- 移除「打开 Joyose 本地设置」：HyperOS 4 上 `LocalCtrlActivity` 已被系统禁用；删除 `joyose_cmd_open_settings`、`JOYOSE_ACTIVITY`、`START_JOYOSE_CMD`、`Utils.isActivityAvailable` 及 JoyosePage 入口。
- `hook_scope` 移除自身包名（实测 LSPosed 2.2.2 无需自身作用域即可激活 `HookSelf`）；同步修正激活/权限说明文案。

## 2026-12-15

### 夜：OOBE 按 NexioSchedule 风格重做
- 参考 `HaoZai000/NexioSchedule`（本地研究副本 `.ref/nexioschedule/`）重写 `ui/OnboardingScreen.kt`：
  - 固定浅色 MiuixTheme、浅蓝渐变背景、居中 32sp 标题 / 14sp 说明 / 蓝色渐变图标块与径向光晕；
  - 顶部左侧玻璃圆返回键（仅 step>0）、底部固定主操作按钮（不随滚动丢失）；
  - `AnimatedContent` 淡入 + 缩放过渡；`OobePageFrame` 底部渐变 scrim；
  - 修复滚动内容会滑到状态栏/返回键下方：`LocalOobeTopBarClearance = 56.dp` + 先 `windowInsetsPadding` 再 `verticalScroll`。
- 推荐设置页最终规格：
  - 开关默认：**禁用云控 = 关、已保存的应用优先 = 开、显示系统应用 = 关**；
  - 应用改为逐项 Checkbox，默认勾选所有「已安装且非相机」的推荐应用；**相机 `com.android.camera` 默认不勾选**；
  - 设备互联项改为 `com.milink.service`（显示名取数组「设备互联」，不使用系统 label）；
  - 未安装应用（如平板上的指南针 `com.miui.compass`、全球上网 `com.miui.virtualsim`）显示灰色「未安装」徽标且不可勾选；
  - 「应用推荐设置」写三个开关到全局配置，并仅对已安装且勾选的应用写入 120Hz（需设备支持 120Hz），不清除其它已保存的自定义值。
- 其它：`UiPreferences.getShowSystem` 默认值 `true → false`；`recommended_app_packages` 首项 `com.xiaomi.mi_connect_service → com.milink.service`；`onboarding_recommended_fps_summary` 中/英文案更新。
- 验证：
  - 手机 `2509FPN0BC` 全流程（重新开始 OOBE → 欢迎 → 权限与激活 → 推荐 → 应用推荐设置 → 设置完毕 → 开始使用），确认默认值、勾选状态、Apply 写入与完成标记；验证后清理了旧测试遗留的两条脏数据（`com.xiaomi.mi_connect_service|24`、`com.android.camera|120`），最终手机为 14 个推荐应用 120Hz。
  - 平板 `25053RP5CC` 横屏（3200×2136）走推荐页宽屏、三默认开关、未安装项显示、返回 + 跳过退出；平板未执行 Apply（设置未改）。
  - 构建 `:app:assembleDebug` 通过；logcat 无 FATAL。
- 截图：更新 `19_device_onboarding_welcome.png`、`20_device_onboarding_permissions.png`、`22_device_onboarding_finish.png`、`29_device_onboarding_recommended.png`、`30_device_pad_onboarding_recommended.png`，新增 `32_device_onboarding_recommended_scrolled.png`、`33_device_pad_onboarding_recommended_list.png`，删除旧 `21_device_onboarding_basics.png`。

### 深夜：Pad 卡片拆分、推荐设置页、About 修正、重新开始 OOBE
- 手机 About Hero 排版修复：`AboutIntro` 的 Column 按 `wideContent` 使用 `Start` / `CenterHorizontally`，手机居中一致。
- 平板 Joyose 页宽屏：
  - 规则 5 项从「单卡内两列」改为**每个选项一张独立 CardSegment**（2 列网格，行间距 12dp，外层水平 12dp，说明文本移到卡片外）；
  - Root 操作各为独立卡（清除数据 → Destructive 确认；启动/停止服务、打开本地设置按可用性显示）；
  - 手机端保持原单卡分组样式（用户认可）。
- OOBE 新增「开发者推荐的设置项」页（当时版本）以及 `Configuration.joyoseDisableCloudControl` 默认值 `true → false`、`UiPreferences.getShowSavedFirst/getShowSystem` 默认改 true（后 `showSystem` 在下一提交改回 false）。
- About 页「显示桌面图标」下新增「重新开始 OOBE」入口（ArrowPreference，`about_restart_oobe(+_summary)`）；`HyperPerfSaverApp` 通过 `UiPreferences.setOnboardingCompleted(context, false)` + `onboardingDone = false` 即回到欢迎页。
- 验证：平板宽屏 Joyose 独立卡、About 宽屏；手机 About 居中、重新开始 OOBE 入口、全流程走通；构建通过；已推送。

### 22:38：rail 动画性能修复 + Pad 宽屏布局
- 根因分析：rail 展开/收起时父级 `windowInsetsPadding(railInsets)` 每帧变化 → Pager 视口宽度变化 → 三层已组合页面每帧整体重排（当前页也重排），`gfxinfo` 90th ≈ 48ms。
- 最终方案：
  - 页面宽度固定为 `windowWidth - railWidth`（262dp），基准居中，只有 `graphicsLayer.translationX = halfRailWidthPx * railState.progress` 做绘制阶段平移；
  - 顶栏标题透明度跟随 rail `progress`（`LocalHyperPageTitleAlpha`）；
  - rail 使用清透玻璃材质：`style = rememberClearGlassPopupStyle()`、`material = rememberClearGlassMaterial().copy(blurRadius = 12.dp)`（42dp 版本更慢，6dp 反而抖动更多，12dp 最优）；
  - `PageCommon.kt` 引入 `LocalHyperPageRailInsets`、`LocalHyperWideContent`；`HyperPerfApp.kt` 计算 `wideContent = useNavigationRail && pageContentWidthPx >= 720.dp`。
- Pad 宽屏布局：
  - Apps：概览卡横向（标题/描述 + 148dp 两个 StatTile）；搜索框限宽 520dp；应用列表两列独立卡片网格（`chunked(2)`、key 由行内包名组成、`animateItem()` 在 Row 上）；
  - Joyose：宽屏概览卡横向，规则/Root 操作独立卡片网格（手机保持单卡分组）；
  - About：宽屏 Hero 横向（88dp 图标 + 左对齐 intro）+ 两列分组（左 链接/外观，右 环境/许可证）；手机 Hero 居中。
- 性能（平板，120Hz，`dumpsys gfxinfo`，无 uiautomator 干扰，收起→展开序列）：
  - 优化前：294 frames / Janky 9 (3.06%) / 90th 48ms / 95th 61ms / 99th 69ms；
  - 固定宽度 + 平移 + 12dp blur：**386 frames / Janky 0 (0.00%) / 50th 9ms / 90th 17ms / 95th 20ms / 99th 24ms / GPU 2/5/5ms**。
  - 宽屏布局改完后复测：378 frames / Janky 2 (0.53%) / 90th 19ms / 95th 20ms / 99th 25ms（属正常范围）。
- 验证：平板横屏 + 手机（单列/底栏无回归）；截图 25–28 更新/新增；已推送。

### 22:05：宽窗自适应导航 rail
- 根据 `LocalWindowInfo.containerSize` 减去安全区后的可用宽度 `>= 840dp` 启用 `GlassNavigationRail`（`GlassNavigationRailDefaults.ExpandedWidth 250dp + Margin 12dp`），折叠时为顶部居中悬浮胶囊；窄窗仍使用底部 `GlassNavigationBar`。
- 宽屏下页面使用 rail insets 避让；`LocalHyperPageTitleAlpha`（rail progress=0 时隐藏标题）；`GlassNavigationRail` 传入 `expandContentDescription = nav_rail_expand`、`collapseContentDescription = nav_rail_collapse`；`defaultWindowInsetsPadding = false` + `windowInsetsPadding(safeInsets)`。
- 验证：平板横屏 expanded/collapsed 往返、切页、滚动、About 与特别致谢覆盖层返回；模拟器竖屏走底栏、横屏（914dp）走 rail；logcat 无异常。
- 截图：`23_device_pad_rail_home.png`、`24_device_pad_rail_collapsed.png` 等。

### 21:49：独立 Bug 审查修复（bug-auditor，高 2 / 中 7 / 低 6）
通过一个只读子代理（`bug-auditor`）对全源码做了审查，随后逐项修复并验证：
- **H-1** 快速连点底栏/rail 时 pager 卡在两页之间、`isNavigating` 永久 true：`selectPage` 改为「已选中且已稳定（currentPage==page 且 offsetFraction==0）」才 early-return；取消旧动画后无条件启动新的 `springAnimateToPage`；`finally` 以 token 防旧任务覆盖。`beyondViewportPageCount = 1 → 2`。
- **H-2** `DCFPSCompat.setFps` 反射调用 receiver 错误（`method.invoke(fps, cookie)`）：统一传 `frameSettingObject`，两个分支都包 try/catch 记日志返回 false。
- **M-1** `ConfigProvider` 任意应用可读/写：`query/update` 增加 `isTrustedCaller`（本应用 UID，或调用者 UID 对应包包含 Joyose / PowerKeeper）；拒绝时 query null / update 0；update 解析 JSON 加 try/catch。实测 adb shell `content query/update` 被拒。
- **M-2** Joyose 配置更新链路无通知：`updateJoyoseProfile/resetJoyoseProfile` 写 prefs 后 `notifyChange(JOYOSE_PROFILE_URI)`；删除未使用的 `joyoseProfileCallback/setJoyoseProfileCallback`；JoyosePage 用 `DisposableEffect` 注册 observer 并 onDispose 注销实现页面实时刷新。
- **M-3** AppsPage 离开组合重载 + 自动弹权限：`reloadApps` 加 `Mutex` 防重入与 `loadFailed` 状态；移除 `LaunchedEffect(Unit)` 中的自动 `permissionLauncher.launch`（应用列表权限卡改用打开应用详情设置），`beyondViewportPageCount=2` 保持页面组合；警告 Snackbar 仅首次；`loadAppList` 返回可空 `List<AppEntry>?` 以区分失败与空。
- **M-4** 隐藏桌面图标仅禁用 `MainActivity`，`ModuleSettings` alias 指向被禁组件：新增 `.ui.LauncherAlias` activity-alias 承载 launcher + MULTIWINDOW_LAUNCHER intent-filter，`MainActivity` 无 intent-filter；About 通过 `ComponentName("...ui.LauncherAlias")` 切换显示并 try/catch 回滚。
- **M-5** `hook_scope` 缺本应用导致「Xposed 未激活」：`values/configs.xml` 增加 `com.kernel.hyperperfsaver`、`com.kernel.hyperperfsaver.debug`；Onboarding 重新检测时重算 `xposedVersion/packagesReady`；文案提示把 HyperPerfSaver 自身加入作用域。
- **M-6** PowerKeeperHook 重入覆盖 cleanup、`savedApps` 无同步、`ensureInit` 提前置 initialized：cleanup 改为 ThreadLocal 栈；`savedApps` 为 `@Volatile Map` 整体快照替换；`ensureInit` 同步且所有反射校验成功后才置 initialized；`getTargetFPS/excludeIfMatch` 读局部快照。
- **M-7** JoyoseHook 直接 `findClass` 抛 Error 会中断后续 Hook：Gson 类与 `SettingsCloudData` 改 `findClassIfExists` 并判空跳过；`HookMain` 两个 Hook 独立 try/catch。
- **L-1** `runSuCommand` 超时/挂起：改为 `waitFor(15s)`（超时 `destroyForcibly`，并行 async 读输出），`rootRunning` 改 `rememberSaveable` + 重建后复位；**L-2** `getPkgFpsMap()` 返回 `toMap()` 快照；**L-3** `getSupportFps` 改 `roundToInt()` + 空列表兜底 60，`getMaxFPS` 安全取值（实际不再使用）；**L-4** DCFPSCompat 单次注册观察者/接收器、重试 Runnable 精准取消、`beforeApplyFps` 更新缓存；**L-5** AppsPage 清理不再受支持的已保存帧率、图标缓存 key 加 version、错误态、重载互斥；**L-6** 删除 `rememberClearGlassPopupVisuals` 的多余外层 remember（改为直接调用，`GlassPopupDefaults.visuals` 内部自带 remember）。
- 验证：构建通过；手机/平板安装；H-1 连点、M-1 拒绝、Provider 数据等测试通过；推送成功。
- 备注：该次 Hook 改动仅做编译与 Provider 层验证，未重新在 LSPosed 中做完整注入回归。

### 21:12：切页动画与性能优化
- 切页由 `scrollToPage` 改为 `springAnimateToPage`（Miuix `PagerNavigationSpringSpec`，`PagerDefaults.flingBehavior` 挂到 `HorizontalPager`）。
- 特别致谢覆盖层改为 `AnimatedVisibility(slideInHorizontally{it}+fadeIn / slideOutHorizontally+fadeOut)`；底栏保留组合，用 `animateFloatAsState`/`animateDpAsState` 控制 alpha(→0)/translationY(→72dp) 过渡，避免 Scaffold innerPadding 抖动。
- 减少组合期开销：`navigationItems` 与底部 tab 文案 remember；列表 Hz/排序文案 `remember` + `context.getString`；`AppEntry` 预计算 `searchLabel/searchPackageName` 小写；`MiuixScrollBehavior` 传入 remembered stable `canScroll` lambda 与 `snapAnimationSpec = spring(stiffness=2500f)`；AppCard 共用页面级 `glassPopupVisuals`，`onFpsChanged` 用 `remember(app.packageName)`。
- 验证：手机/模拟器切页/特别致谢滑入滑出截图核对；真机 `gfxinfo`（632 frames，Janky 3 / 0.47%）；无 FATAL。

### 20:15：刷新率页新功能与配置卡片交互优化
- AppsPage：概览卡（已自定义数量、默认刷新率、最高支持）、仅显示已自定义筛选（`showCustomizedOnly` 持久化于 `ui_preferences`）、选项面板第 4 个开关、各下拉图标（全局 DisplayBrightness、DC Refresh/DisplayBrightness、权限卡 Info）；修复「1 apps」英文语法。
- Joyose 当前配置卡重做：右上角紧凑 Copy 图标按钮（36dp，`surfaceContainerHigh`，圆角 12dp）；底部分隔可展开/收起按钮（透明紧凑按钮 + ArrowDown，展开时旋转 180°，显示 `Show all (N lines)` / `Collapse`），折叠 14 行；`profileCollapsible = lines > 16`；移除旧底部大复制按钮。
- 全局配置卡、描述间距、`extraTop` 等调整（`PageCommon.HyperPage` 增 `extraTop`，About/Joyose 用 16dp 增加标题与首卡间距）。
- 验证：模拟器/手机设置尺寸，profile JSON 展开/收起、Copy 确认弹窗、切换全局 60Hz、筛选勾选持久化；已推送。

### 19:33：Joyose 与关于页 Miuix 规范重设计
- Joyose：顶部概览状态卡（云控状态 + 当前规则/云控同步 StatTile）、云控开关卡、规则 Radio 附描述、Root 操作图标化、当前配置空态与 JSON 代码块/复制按钮；删除冗余文案。
- About：居中 Hero（图标/名称/版本/描述/标签）、链接与外观带图标、环境状态行 + 徽标、许可证行（打开 GPL-3.0）。
- 玻璃弹层统一改用 `GlassDialog` / `GlassBottomSheet` / `GlassDropdownPreference`；新增 `GlassTuning.kt` 清透玻璃参数。
- 按要求暂时从仓库移除 README（等待和用户商讨文案）。**之后不要再擅自添加 README**。

### 18:35：首次启动引导 + 全局禁用云控
- Onboarding（第一版 4 步）门控：`HyperPerfSaverApp` 读 `UiPreferences.isOnboardingCompleted`，未完成显示 `OnboardingScreen`；权限/激活/包安装检查 + 首次基础设置 + 完成页。
- 移植 HyperCeiler 的「禁用云控」为全局 Xposed Hook：hook `f.h$a.run()`（`f.h$a` 为 `job exist, sync local...` 的云控同步任务），开关为 `preference_joyose_disable_cloud_control`；`ConfigProvider` 的 `/joyose_config` 增加 `disable_cloud_control` 列；Joyose 页开关实时生效。
- 修复 `.gitignore` 的 `src/` 误忽略 `app/src/` 的问题（改为 `/src/`，仅忽略根目录旧源码克隆）。
- 真机验证：全局刷新率 60 → dumpsys display 60；单应用 30；规则切换实时；禁用云控日志 `cloud control sync hooked/skipped`。已推送。

### 傍晚：初始开发与早期工作
- 新项目 `HyperPerfSaver` 从旧项目 `rdtoy/MIUIPerfSaver` 重建（包名 `com.kernel.hyperperfsaver`，debug `.debug`）；UI 全部用 Miuix 0.9.5-rc06 Compose 重写。
- 移植数据层：`Constants`、`Configuration`、`ConfigProvider`、`Utils`、`MainApplication` 与 `xposed/*`（HookMain/HookSelf/JoyoseHook/PowerKeeperHook/DCFPSCompat/XposedExtensions），最小 API 33，compileSdk 37.2，AGP 9.5.3，Kotlin 2.5.0，Gradle 9.9.2，JDK 21。
- 完成首版 3 页（刷新率 / Joyose / 关于）+ HorizontalPager + 底栏；Joye/About 按 Miuix 规范使用 SmallTitle + 12dp 分组卡片；玻璃下拉/底部弹层/对话框。
- 真机首轮 Hook 验证通过（KernelSU/SukiSU root、LSPosed 2.2.2 API 102，作用域 powerkeeper + joyose）：`process hooked`、`config updated supportFps [120,90,60,30,24]`，60Hz 全局与 Chrome 30Hz 单应用生效；Joyose 规则生效；无 failed。
- 应用列表权限：HyperOS 需要额外运行时权限 `com.android.permission.GET_INSTALLED_APPS`（MIUI 权限控制器 `com.lbe.security.miui`）；未授时只列自身，授权后正常（85 → 441 / 491 等实测）。
- 仓库创建：<https://github.com/YunYanShaoKaoJiang/HyperPerfSaver>（`main`）；已推送提交链，初始化读数和截图归档在 `docs/screenshots/`。

## 开发/验证环境摘要

- 手机：Xiaomi 17 Pro Max（2509FPN0BC，HyperOS 4 / Android 17 / API 37，1200×2608）；KernelSU（SukiSU Nova）root；LSPosed 2.2.2 (API 102)。
- 平板：Xiaomi Pad 7S Pro 12.5（25053RP5CC / violin，HyperOS 4.0.6.0 / Android 17 / API 37，2136×3200 @400dpi，横屏 3200×2136）。
- 模拟器：API 37，1080×2400（用于纯 UI；无 PowerKeeper/Joyose）。
- 构建：AGP 9.5.3 / Kotlin 2.5.0（Compose 插件）/ Gradle 9.9.2 / JDK 21；`:app:assembleDebug` 通过；APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。
- 截图：`docs/screenshots/`（编号 08–33；12、21 已删除；21 为旧版「基础设置」引导页，已被推荐设置页替代）。

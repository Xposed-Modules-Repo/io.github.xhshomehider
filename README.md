# 小红书首页屏蔽模块（XHSHomeHider）

一个 **LSPosed / Xposed 模块**，唯一功能：**隐藏小红书（`com.xingin.xhs`）的首页推荐瀑布流**，
让首页变空白，把小红书当成纯搜索引擎用。**搜索、个人主页、消息、笔记详情等完全不受影响。**

---

## 一、功能与安全说明（务必先读）

> ✅ **本模块已在真机实测通过**：小红书 **9.31.2**、Android（KernelSU root + LSPosed）。
> 首页推荐瀑布流被隐藏，个人主页「我」、搜索结果均正常不受影响。
> 实测结论已写入代码：小红书**资源名被混淆**（靠资源 id 名定位无效），
> 但 **Fragment 类名未混淆**，因此代码以「Fragment 类名 + 瀑布流结构」为主锚点。

### 它做什么
- 只在小红书进程里，把「首页/发现页」的推荐列表 `View` 设为 `GONE`（隐藏），并可选显示一句占位提示。
- 提供开关（模块自带设置界面），默认开启。

### 它**绝不**做什么（把封号风险降到最低的设计）
- ❌ 不 Hook 任何网络层（不碰 OkHttp/Retrofit/RealCall），不拦截、不修改、不丢弃任何请求或响应。
- ❌ 不碰任何上报/埋点/签名/加密逻辑，不碰 Native 层，不绕过反调试。
- ❌ 不 Hook 登录/账号/设备指纹相关方法。
- ❌ 不去水印、不批量下载、不采集数据。
- ✅ 纯被动：只隐藏 UI，不主动发起任何额外请求或自动化操作。
- ✅ 全程 `try-catch` 兜底，定位失败就静默跳过，**绝不让小红书崩溃**。

> 说明：纯客户端隐藏 UI 在原理上风险很低，但**没有任何方案能保证 100% 安全**。请自行评估，理性使用。

### 关于 Xposed API 的选择本模块使用**经典 Xposed API**（`de.robv.android.xposed:api`）+ `assets/xposed_init` 注册。
原因：它在 **LSPosed（含 Zygisk 模式）上最稳定、兼容性最好、文档最全**，最不容易踩坑。

> 新版 libxposed API（`io.github.libxposed`，配合 Vector 框架）也可用，但目前仍在演进、配置更复杂。
> 你现在用的是 LSPosed，经典 API 完全够用且更稳。若将来要迁移到 libxposed：
> 把入口从 `IXposedHookLoadPackage` 换成 `io.github.libxposed.api.XposedModule`，
> 并改用 `META-INF/xposed/java_init.list`（service-provider 方式）注册，Hook 业务逻辑（`Config`/`HookEntry` 思路）不用大改。

---

## 二、项目结构

```
xhs/  (项目根目录)
├── settings.gradle.kts            # 模块声明 + 仓库（含 Xposed api 仓库）
├── build.gradle.kts              # 根脚本，声明 AGP / Kotlin 插件版本
├── gradle.properties             # AndroidX / JVM 参数
├── gradlew  /  gradlew.bat       # Gradle Wrapper 脚本（jar 由 Android Studio 自动生成）
├── gradle/wrapper/
│   └── gradle-wrapper.properties # 指定 Gradle 8.7
├── README.md                     # 本文件
└── app/
    ├── build.gradle.kts          # 模块构建：minSdk 26、compileOnly xposed:api
    ├── proguard-rules.pro        # 保留入口类，避免被改名
    └── src/main/
        ├── AndroidManifest.xml   # Xposed meta-data + 设置界面 Activity
        ├── assets/
        │   └── xposed_init       # 注册入口类（经典 API 方式）
        ├── res/values/
        │   ├── strings.xml       # 模块名/描述
        │   └── arrays.xml        # xposedscope：只勾 com.xingin.xhs
        └── java/io/github/xhshomehider/
            ├── Config.kt         # 【集中配置区】所有要改的类名/id 都在这
            ├── HookEntry.kt      # 主 Hook 入口（多重策略 + 异常兜底）
            ├── Prefs.kt          # 跨进程读开关（XSharedPreferences）
            ├── XLog.kt           # 仅 logcat 日志，独立 TAG
            └── SettingsActivity.kt # 开关界面（纯代码 UI，无额外依赖）
```

---

## 三、编译

### 环境
- **Android Studio**（推荐，自带 JDK，会自动下载 SDK 和生成 Gradle Wrapper）。
- 或命令行：JDK 17 + Android SDK（`compileSdk=34`）。

### 方式 A：Android Studio（最省心，强烈推荐）
1. `File > Open`，选择本项目根目录 `xhs/`。
2. 等待 Gradle Sync 完成（首次会自动下载 Gradle 8.7、AGP、SDK 组件）。
3. 菜单 `Build > Build Bundle(s) / APK(s) > Build APK(s)`。
4. 构建完成后点弹窗的 `locate`，得到 APK。

### 方式 B：命令行
```bash
# Windows PowerShell（在项目根目录）
.\gradlew.bat assembleDebug

# macOS / Linux
./gradlew assembleDebug
```
> 注意：仓库里没有附带 `gradle-wrapper.jar`（二进制）。用 Android Studio 打开一次会自动生成它；
> 或如果你本机已装 Gradle，先执行 `gradle wrapper --gradle-version 8.7` 生成后再用 `gradlew`。

### APK 输出路径
```
app/build/outputs/apk/debug/app-debug.apk
```
（Release 版在 `app/build/outputs/apk/release/`，本模块未开混淆，debug 版即可用。）

---

## 四、安装与启用

1. 把 `app-debug.apk` 装到手机（已 root + 已装 LSPosed/Zygisk）：
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
2. 打开 **LSPosed 管理器 → 模块**，找到「小红书首页屏蔽」，**打开启用开关**。
3. 点进该模块的**作用域（Scope）**，**只勾选「小红书」**（其它一律不勾）。
   - 模块已在 `AndroidManifest` 里声明 `xposedscope=com.xingin.xhs`，通常会帮你预选好。
4. **完全退出小红书**（从最近任务划掉），再重新打开。进入首页即应看到推荐被隐藏。
5. 想开/关屏蔽：打开桌面上的「小红书首页屏蔽」App，切换开关；回到小红书重进首页生效
   （必要时彻底退出小红书再进）。

### 看日志调试
```bash
# 过滤本模块日志
adb logcat -s XHSHomeHider
```
或在 LSPosed 管理器的「日志」里看 `[XHSHomeHider] ...`。

---

## 五、★ 重点：适配新版本时如何定位（实测最有效的方法）

> 重要实测结论：小红书 9.31.2 **资源 id 名被混淆**（全是 `0_resource_name_obfuscated`），
> 所以**靠资源 id 名定位行不通**；但 **Fragment 类名没被混淆**，本模块就用它当主锚点。
> 因此下面**首推「看 logcat 诊断日志」这条路**，比 jadx/Layout Inspector 都快。

### 路线 1（最快、最推荐）：打开诊断日志，直接抄真实 Fragment 类名
1. 打开 `Config.kt`，把 `DIAGNOSTIC` 改成 `true`，重新编译安装（见第三/四节）。
2. 电脑上开一个终端跑：
   ```bash
   adb logcat -c ; adb logcat -s XHSHomeHider
   ```
3. 手机彻底退出小红书后重开，停在**首页**那一屏，上下滑两下。
4. 日志里会打印类似：
   ```
   候选瀑布流: bounds=... frag=com.xingin.xhs.homepage.explorefeed.mainfeed.ExploreRecommendFragment ...
   VP祖先[内→外]= ExploreViewPager(cur=0) -> HomeViewPager(cur=1) -> ExploreScrollableViewPager(cur=0)
   ```
   - `frag=` 后面就是**首页 feed 的真实 Fragment 全类名**。
   - 把其中能区分首页的关键字（如 `explorefeed`）填到
     `Config.HOME_FEED_FRAGMENT_KEYWORDS`。
5. 切到「我」「消息」等其它 Tab，看日志里那些 Fragment 的 `frag=` 名字——
   **确保你的关键字不会命中它们**（避免误伤）。
6. 调好后把 `DIAGNOSTIC` 改回 `false`，重新编译安装。

> 当前代码已内置 9.31.2 实测命中的关键字：`explorefeed` / `homepage.livesquare` 等。
> 多数小版本更新这些包名不变，**可能根本不用改**。

### 路线 2（备选）：Layout Inspector 看结构
若你想确认瀑布流结构（本模块靠 `StaggeredGridLayoutManager` + `ViewPager.currentItem` 兜底）：
1. 手机连电脑、开 USB 调试（见文末附录）。
2. Android Studio：`Tools > Layout Inspector` → 选 `com.xingin.xhs` 进程。
3. 点中那片推荐瀑布流，确认它是 `RecyclerView`，其 LayoutManager 为 `StaggeredGridLayoutManager`，
   并看它外层的 `ViewPager` 选中项（首页应为 `currentItem==0`，对应 `Config.HOME_BOTTOM_TAB_INDEX`）。

### 路线 3（进阶）：jadx 反编译
拿到 APK 后用 jadx-gui 打开，按 Fragment 类名（路线 1 抄到的）搜索源码，确认其 feed/Adapter 结构：
```bash
adb shell pm path com.xingin.xhs          # 找 base.apk 路径
adb pull <上面的路径>  xhs.apk            # 拉到电脑
```
若想用「数据层清空」策略：在该 Fragment 里找 `recyclerView.setAdapter(xxx)` 的 `xxx` 类型，
把全类名填到 `Config.FEED_ADAPTER_CLASS`、方法名补到 `Config.FEED_ADAPTER_SET_DATA_METHODS`，
并把 `Config.ENABLE_ADAPTER_HOOK` 设 `true`。

---

## 六、多重策略与降级逻辑（代码里已实现，按此顺序尝试）

| 优先级 | 策略 | 配置项 | 说明（实测） |
|---|---|---|---|
| 1（主·精准） | **Fragment 类名**命中 → 隐藏其内的瀑布流 `RecyclerView` | `HOME_FEED_FRAGMENT_KEYWORDS` | 类名未混淆，最稳；天然不误伤「我」的个人主页。**当前生效的就是它。** |
| 2（结构·兜底） | 瀑布流(`StaggeredGrid`) + 最外层 `ViewPager.currentItem==首页` | `STAGGERED_LM_KEYWORD` / `HOME_BOTTOM_TAB_INDEX` | 类名万一改了也能靠结构命中。androidx 类名不混淆。 |
| 3（资源 id·备用） | 按**资源 id 名**隐藏 | `FEED_VIEW_ID_NAMES` | 本版本资源名已混淆→无效；保留给其它版本/App。 |
| 4（数据层·进阶） | 把 Adapter 的列表清空 | `ENABLE_ADAPTER_HOOK` + `FEED_ADAPTER_CLASS` | 需 jadx 定位，默认关。 |

隐藏动作 = 对目标 `RecyclerView` 反复 `setVisibility(GONE)`（含 post/延迟重试，防数据回来后又显示）。
每个 Hook 都包了 `try-catch`，任何一处失败都只记日志、不抛异常，**绝不让小红书崩溃**。

---

## 七、适配说明：小红书更新后失效了，改哪里？

**几乎只需要改 `Config.kt` 一个文件：**

1. **首页没被隐藏（屏蔽失效）→ Fragment 类名变了（最常见）**
   - 按「第五节·路线 1」打开 `DIAGNOSTIC=true` 看日志，把新的 `frag=` 关键字补进
     `HOME_FEED_FRAGMENT_KEYWORDS`，调好后改回 `false`。

2. **首页空了，但「我」/消息/购物等也被误伤 → 关键字太宽泛**
   - 收紧 `HOME_FEED_FRAGMENT_KEYWORDS`（用更长、更专属的子串，如 `homepage.explorefeed`）；
     或把结构兜底的 `HOME_BOTTOM_TAB_INDEX` 调成首页实际的索引。

3. **类名彻底变得无规律（被混淆）→ 改用结构兜底**
   - 把 `HOME_FEED_FRAGMENT_KEYWORDS` 清空，只靠策略 2；
     必要时用日志里的 `VP祖先 ... (cur=N)` 确认首页那个 `currentItem`，更新 `HOME_BOTTOM_TAB_INDEX`。

4. **怎么都隐藏不住（数据回来又显示）→ 用数据层**
   - 按「第五节·路线 3」打开 `ENABLE_ADAPTER_HOOK` 并填 `FEED_ADAPTER_CLASS`。

5. **想加/改占位提示文字**
   - `Config.SHOW_HINT`、`Config.HINT_TEXT`。

改完 `Config.kt` → 重新 `assembleDebug` → `adb install -r` → **彻底退出**小红书再重开。

---

## 附录：让电脑识别手机（adb）

本机已通过 winget 安装好 `adb`（Android Platform Tools）。常用命令：
```bash
adb devices -l          # 列设备
adb install -r xxx.apk  # 安装/覆盖安装
adb logcat -s XHSHomeHider
```

**如果 `adb devices` 显示 `unauthorized`：**
1. 手机：设置 → 关于手机 → 连点「版本号」7 次，开启「开发者选项」。
2. 开发者选项里打开「USB 调试」。
3. 重新插 USB（或 `adb kill-server; adb start-server`），手机会弹「允许 USB 调试吗？」，
   勾选「一律允许」→ 确定。
4. 再次 `adb devices`，状态应变为 `device`。

> 安装好 adb 后**新开的终端**才会带上 PATH；若 `adb` 命令找不到，重开一个终端窗口即可。

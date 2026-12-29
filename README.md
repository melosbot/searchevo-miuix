<div align="center">
  <img src="app/src/main/res/drawable-nodpi/ic_launcher_hyperos.png" width="84" alt="SearchEVO MIUIX 应用图标">
  <h1>搜索进化 · SearchEVO MIUIX</h1>
  <p>面向 Android 的轻量极速聚合搜索、120Hz 扇形手势轮盘与离线识屏工具，基于纯 Jetpack Compose 与 Miuix 构建。</p>
  <p>
    <a href="https://github.com/melosbot/searchevo-miuix/releases/latest">下载发布版</a> ·
    <a href="CHANGELOG.md">更新日志</a> ·
    <a href="docs/building.md">构建与签名</a> ·
    <a href="docs/privacy.md">权限与数据</a> ·
    <a href="THIRD_PARTY_NOTICES.md">第三方声明</a>
  </p>
</div>

---

## 核心特性

| 能力 | 说明 |
| --- | --- |
| **聚合搜索与悬浮快搜** | 应用（拼音/首字母/包名）、联系人、短信、系统设置、本机文件、浏览器书签/历史一站检索；支持任意界面一键唤起悬浮面板 |
| **剪贴板离线直达与计算** | 本机离线匹配 **67 条**应用直达/口令/快递单号规则与电话号码；内置四则运算与常用单位换算 |
| **引擎标签、捷径与 Shell** | `-tag` 前后缀速搜、应用静态/动态捷径折叠管理、Custom Tabs 网页捷径，以及支持 `evo_toast` / `evo_customtab` 的 Root/Shizuku Shell 捷径 |
| **边缘热区与扇形轮盘** | 侧边/底角 L 形热区、120Hz 物理弹簧动效、最多 **12 一级槽位 + 每项 2–8 个二级悬停子菜单**、原生小窗与前台冻结联动 |
| **离线识屏、取词与翻译** | 无障碍 / 录屏 / Root 三模式单帧截屏、独立进程 **PP-OCRv6** 离线识别、相册图片 EXIF 修正识别、本机 **Jieba** 分词与内置 Google 翻译 |
| **克制纯净的 Miuix 体验** | 基于 **Miuix `0.9.5-rc07`** 纯 Compose 实现，无 `appcompat` / `material3` 依赖；统一「玻璃效果」开关、自适应窄/宽屏导航及 **920 Miuix + 2,197 Lucide** 全量内置图标库 |

---

## 下载与版本选择

正式安装包发布在 [GitHub Releases](https://github.com/melosbot/searchevo-miuix/releases/latest)，由 GitHub Actions 自动构建、16 KB 页对齐并以同一证书签名，附带 `SHA256SUMS.txt`。

| 应用（包名） | 变体 | 内置 OCR 模型 | 适用场景 |
| --- | --- | --- | --- |
| 主应用 `com.searchevo.miuix` | **`tiny`（推荐）** | PP-OCRv6 Tiny | 开箱即用离线识屏，兼顾识别速度与包体 |
| 主应用 `com.searchevo.miuix` | `full` | PP-OCRv6 Tiny + Small | 需离线高精度模型，可在设置中随时切换 |
| 主应用 `com.searchevo.miuix` | `noModel` | 无内置模型（约 4.4 MiB） | 极致精简；识屏可配合 CopyEVO 插件或在线 OCR，屏幕取词独立可用 |
| CopyEVO `com.jwg.copyevo` | `tiny` / `full` | PP-OCRv6 Tiny / Tiny + Small | 可选独立 OCR 插件；`tiny` / `full` 主应用无需安装 |

> **系统要求**：最低 Android 8.0（API 26），`arm64-v8a`。主应用 Debug（`com.searchevo.miuix.debug`）与 Release 可并存；同为 Release 时三个变体共用包名，不可同时安装。

---

## 功能一览

### 1. 搜索首页与悬浮快搜

悬浮快搜与首页共享应用索引与搜索来源，可通过桌面图标长按菜单、系统快捷设置磁贴（**快速搜索 / 屏幕取词 / 截屏 OCR / 翻译(剪贴板)**）或边缘手势随时唤起。

<p align="center">
  <a href="docs/screenshots/search-home.jpg"><img src="docs/screenshots/search-home.jpg" width="38%" alt="搜索首页：引擎栏、应用捷径与常用应用"></a>
  <a href="docs/screenshots/floating-search.jpg"><img src="docs/screenshots/floating-search.jpg" width="38%" alt="悬浮快搜：在当前应用上方直接检索"></a>
</p>

- **应用检索与管理**：支持名称、全拼、首字母（如 `mj` → 米家、`zgyh` → 中国银行）与包名匹配；安装、更新或卸载自动增量刷新。长按应用可打开系统应用详情、置顶、隐藏、加入轮盘、**小窗打开**，或在 Root / Shizuku 授权下冻结与解冻。
- **MIUI / HyperOS 原生小窗优先**：「小窗打开」与轮盘「小窗前台」优先调用系统原生小窗参数（不改字体与显示密度）；不支持原生参数时自动回退 Android 自由窗口（需 Root 或 Shizuku）。
- **常用应用排序**：置顶项支持拖拽排序；其余应用默认按本应用启动频次排序，在「设置 → 首页应用 → 常用应用排序」授权使用情况访问后，可按近 7 个自然日的系统前台频次排序。
- **本机多源索引**：支持联系人（拼音/号码）、短信（正文与验证码复制）、系统设置页、已授权媒体文件，以及开启「Root 只读同步」后的 Chrome / Edge 书签与浏览历史。展示顺序与开关可在「设置 → 搜索来源与排序」自由拖拽调整。
- **剪贴板识别、输入与计算**（开关位于「设置 → 输入与复制」，支持「回车打开首项」「复制后自动退出」）：
  - 搜索框为空时展示剪贴板内容：本机离线匹配 **67 条**直达规则（电商口令、短视频/社区链接、网盘口令、大写快递单号等），仅对已安装应用提供一键直达；含网址时可一键打开链接。
  - 识别到明确手机号/座机号时提供快捷拨号与短信入口（仅预填号码，不自动外拨或发送）。
  - 输入算式或单位自动实时计算，点击结果复制（如 `(128 + 72) × 0.8 = 160`、`0℃ = 32 °F`）。

---

### 2. 搜索引擎、捷径与扇形轮盘

「捷径」页集中管理扇形轮盘、搜索引擎与应用捷径，所有条目均支持置顶、拖拽排序与自定义图标。

<p align="center">
  <a href="docs/screenshots/engines-and-shortcuts.jpg"><img src="docs/screenshots/engines-and-shortcuts.jpg" width="38%" alt="捷径管理页：轮盘配置、搜索引擎与已置顶捷径"></a>
  <a href="docs/screenshots/gesture-wheel.jpg"><img src="docs/screenshots/gesture-wheel.jpg" width="38%" alt="从屏幕底角滑出扇形轮盘"></a>
</p>

#### 引擎标签速搜

点击引擎栏图标即可用当前关键词（或输入框为空时的最新剪贴板内容）搜索；也可在关键词前后附加 `-标签`（输入 `-` 弹出提示）：

| 示例输入 | 执行操作 |
| --- | --- |
| `-gh Jetpack Compose` | 在 GitHub 搜索 `Jetpack Compose` |
| `南京长江大桥 -zh` | 在知乎搜索 `南京长江大桥` |
| `-fy 你好，世界` | 在应用内使用 Google 翻译 |

自定义搜索引擎使用 `{query}` 作为关键词占位符（例如 `https://github.com/search?q={query}`）。

#### 应用捷径、网页与 Root/Shizuku Shell

- **折叠与扫描**：同一应用的多条未置顶捷径自动折叠；支持扫描系统静态捷径（开启 Root 只读同步后一并扫描动态捷径），已卸载应用的捷径自动隐藏但保留数据。
- **自定义捷径**（保存前支持一键测试）：
  - **打开网页**：自动补全 `https://`（`localhost` / `127.0.0.1` 补全 `http://`），默认通过 Chrome Custom Tabs 打开并按设置回退系统浏览器。
  - **Shell 命令**：通过 Root 或 Shizuku 在后台执行（10 秒超时），可挂载至主页、快搜与轮盘一/二级槽位，并随 `.evoBak` 备份迁移。

Shell 捷径内置输出指令，外部 Root / ADB 脚本也可发送受 `android.permission.DUMP` 保护的广播：

| 能力 | Shell 捷径内置写法（推荐） | Root / ADB 广播调用（`com.searchevo.miuix`） |
| --- | --- | --- |
| 自定义吐司 | `evo_toast "完成"` / `evo_toast -l "长提示"` / `evo_toast ""`（静默），或输出 `EVO_TOAST:文案` | `am broadcast -a com.searchevo.miuix.ACTION_TOAST -p com.searchevo.miuix --es msg "文案" [--ez long true]` |
| 打开 Custom Tab | `evo_customtab "http://127.0.0.1:9090"`，或输出 `EVO_CUSTOMTAB:https://...`（默认静默） | `am broadcast -a com.searchevo.miuix.ACTION_OPEN_CUSTOM_TAB -p com.searchevo.miuix --es url "http://..." [--es pkg com.android.chrome]` |

#### 边缘手势与 120Hz 扇形轮盘

在「设置 → 边缘触发与权限」开启（需悬浮窗权限或无障碍服务），支持左/右侧边条与底部左右 L 形角落热区独立配置与预览：

- **扇形轮盘**：一级最多 **12 项**（底角前 8 项采用 3 + 5 双环、第 9–12 项扩展至第三环，侧边自适应内外环），驱动自停止 VSync 物理弹簧，支持应用、捷径、搜索引擎与内置动作。
- **悬停二级子菜单**：任意一级槽位可挂 **2–8 个**二级子项（挂载满 2 项即启用子菜单）。手指悬停达设定时长（默认 600 ms，可调 300–1200 ms）后震动展开二级扇区，一级背景平滑虚化退后；滑至子项松手触发，留在母项安全区或空白处松手取消。
- **底角快搜 & 直接手势**：底角起滑后在 30–175 dp 区间内未命中图标松手即拉起悬浮快搜；亦可切换为「直接手势」模式，免轮盘映射短内滑、长内滑、上滑、下滑与底角斜滑。

---

### 3. 屏幕取词、离线 OCR 与效率工具

<p align="center">
  <a href="docs/screenshots/ocr-selection.jpg"><img src="docs/screenshots/ocr-selection.jpg" width="38%" alt="截屏 OCR：按选择顺序编号多段文字"></a>
  <a href="docs/screenshots/ocr-segmentation.jpg"><img src="docs/screenshots/ocr-segmentation.jpg" width="38%" alt="中文分词：点选词组与单字快速拼接"></a>
</p>

#### 截屏 OCR 三模式（互不自动回退）

在「设置 → 识屏与扫码 → 截屏方式」按需选择：

| 截屏方式 | 工作原理 | 特点与边界 |
| --- | --- | --- |
| **无障碍（默认）** | 调用 Android 11+ 无障碍单帧截屏（零拷贝硬件位图传递） | 免逐次系统弹窗，响应最快；未开启无障碍时引导设置 |
| **录屏** | 每次请求 `MediaProjection` 屏幕共享，前台服务取 1 帧后立即停止 | 无需无障碍权限，不保留共享授权 |
| **Root** | 手动触发时调用 `screencap` 获取单帧 | **仅限内置离线 PP-OCRv6**，配置仅存本机且禁止切换在线引擎 |

#### 取词、分词、扫码与外观定制

<p align="center">
  <a href="docs/screenshots/tools.jpg"><img src="docs/screenshots/tools.jpg" width="38%" alt="效率工具页：扫码、图片识字与文本分词"></a>
  <a href="docs/screenshots/appearance-settings.jpg"><img src="docs/screenshots/appearance-settings.jpg" width="38%" alt="设置页外观与个性化配置"></a>
</p>

- **原图框选与分词**：支持点选/框选按序合并文字块，拖拽磁吸悬浮球快捷切换操作；点「分词」通过本机 Jieba 拆分为词组或单字，直接复制、搜索、翻译或分享。
- **独立工具与翻译**：内置 CameraX + ZXing 扫码器（可设优先调用小米扫码）、相册图片识字（自动修正 JPEG / HEIF / WebP EXIF 旋转）、离线文本分词，以及可通过轮盘、`-fy` 标签或「翻译(剪贴板)」磁贴唤起的 Google 翻译浮层。
- **OCR 引擎扩展**：除内置 PP-OCRv6（支持导入外置模型 ZIP）外，可选配百度 / 讯飞在线 OCR，或搭配 [CopyEVO](copyevo/) 独立插件。
- **全量内置图标库**：引擎、捷径与轮盘一/二级槽位统一支持相册选图及内置 **Miuix Icons（920 个）** + **Lucide 1.92.0（2,197 个）**，支持中英文搜索与 11 种圆角渐变/透明风格。
- **材质与布局**：窄屏自动底部浮动导航、宽屏切换可折叠侧边导航栏；「设置 → 外观 → 玻璃效果」单一开关统一控制 Android 13+ Miuix 玻璃预设与 Android 12+ 轮盘窗口模糊。

---

## 隐私与数据边界

完整源码级行为说明见 [权限与数据说明](docs/privacy.md)：

- **默认离线优先**：内置 PP-OCRv6、Jieba 分词、67 条复制直达规则与电话号码识别全部在本机运行，不上传剪贴板或屏幕画面。
- **联网透明可控**：仅在主动发起网页搜索、在线翻译、在线 OCR 或开启搜索联想时联网；可在「设置 → 搜索与网页 → 搜索联想」切换为「仅本地」。
- **备份与存储**：本机采用分区 DataStore 存储；主应用与插件均已禁用 Android 自动备份（`android:allowBackup="false"`）。手动导出/导入兼容原版 `.evoBak` 格式（带 ZIP 解压上限防护；注意备份文件未加密，切勿公开分享）。

---

## 架构与构建

### 模块结构

| 模块 | 职责 |
| --- | --- |
| [`:app`](app/) | 主应用（Compose + Miuix `0.9.5-rc07`、搜索引擎/捷径/轮盘/快搜/取词/OCR/扫码/翻译） |
| [`:ppocr-sdk`](ppocr-sdk/) | PP-OCRv6 离线推理引擎（ONNX Runtime + OpenCV）及独立 `:ocr` 进程共享 IPC |
| [`:copyevo`](copyevo/) | 可选独立 OCR 插件（复用 `:ppocr-sdk` 与 Miuix 设置界面） |

### 快速构建与测试

需要 **JDK 21**、**Android SDK Platform `37.2`** 与 **Build Tools `36.0.0`**（详细步骤、多变体命令、签名脚本与 CI 配置见 [docs/building.md](docs/building.md)）：

```sh
# 构建并安装 Tiny 调试版
./gradlew :app:assembleTinyDebug
adb install -r app/build/outputs/apk/tiny/debug/app-tiny-debug.apk

# 运行全模块单元测试
./gradlew :ppocr-sdk:testDebugUnitTest :app:testTinyDebugUnitTest :copyevo:testTinyDebugUnitTest

# 构建未签名 Release（已开启 R8 代码与资源压缩）
./gradlew :app:assembleTinyRelease :app:assembleNoModelRelease :copyevo:assembleTinyRelease
```

---

## 许可

本项目自有代码采用 [Apache License 2.0](LICENSE) 许可。第三方开源库、OCR 模型与词典遵循各自原始许可，详见 [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md)。

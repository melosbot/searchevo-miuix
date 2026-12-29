<div align="center">
  <img src="app/src/main/res/drawable-nodpi/ic_launcher_hyperos.png" width="80" alt="搜索进化应用图标">
  <h1>搜索进化 · SearchEVO MIUIX</h1>
  <p><a href="https://github.com/melosbot/searchevo-miuix/releases/latest">下载</a> · <a href="CHANGELOG.md">更新日志</a> · <a href="docs/building.md">构建与安装</a> · <a href="docs/privacy.md">权限与数据</a> · <a href="THIRD_PARTY_NOTICES.md">第三方声明</a></p>
</div>

搜索进化是一款 Android 搜索工具，可查找本机内容、启动应用、执行捷径或搜索网页。应用内还提供扫码、文字识别和中文分词功能。

## 下载与安装

安装包发布在 [GitHub Releases](https://github.com/melosbot/searchevo-miuix/releases/latest)，由 GitHub Actions 构建并使用同一证书签名，每个 Release 同时提供 `SHA256SUMS.txt` 校验文件。

| 应用 | 变体 | 内置 OCR 模型 |
| --- | --- | --- |
| 主应用 `com.searchevo.miuix` | `tiny` | PP-OCRv6 Tiny |
| 主应用 `com.searchevo.miuix` | `full` | PP-OCRv6 Tiny 和 Small，可在设置中切换 |
| 主应用 `com.searchevo.miuix` | `noModel` | 不含本地模型，截屏识字需安装 CopyEVO 插件或配置在线 OCR；屏幕取词独立可用 |
| CopyEVO `com.jwg.copyevo` | `tiny` | PP-OCRv6 Tiny |
| CopyEVO `com.jwg.copyevo` | `full` | PP-OCRv6 Tiny 和 Small |

主应用最低支持 Android 8.0（API 26），内置 OCR 的版本适用于 `arm64-v8a` 设备。主应用的 Debug 包与 Release 包应用 ID 不同，可同时安装；同为 Debug 或同为 Release 时，三个变体共用应用 ID，不能同时安装。

CopyEVO 是可选的独立 OCR 插件。主应用的 `tiny` 和 `full` 版可自行截屏并离线识别，无需安装插件。

## 搜索与悬浮快搜

搜索首页按来源展示结果，可切换分类查看。悬浮快搜使用相同的搜索来源，在当前应用上方显示搜索框和结果。悬浮面板有三个入口：桌面图标长按菜单中的「悬浮快搜」、系统快捷设置中的「快速搜索」磁贴和边缘手势。

<p align="center">
  <a href="docs/screenshots/search-home.jpg"><img src="docs/screenshots/search-home.jpg" width="38%" alt="搜索首页的引擎栏、应用捷径和常用应用"></a>
  <a href="docs/screenshots/floating-search.jpg"><img src="docs/screenshots/floating-search.jpg" width="38%" alt="悬浮快搜中与 Google 匹配的浏览记录、应用和捷径"></a>
</p>

### 应用搜索与排序

应用可按名称、拼音、首字母或包名查找。例如输入 `mj` 可找到「米家」，输入 `zgyh` 可找到「中国银行」。首页和悬浮快搜共用应用索引，安装、更新或卸载应用后会自动更新对应条目。

在首页或悬浮快搜中，点按应用即可启动，长按打开操作菜单。选择「应用详情」可进入该应用的系统管理页，管理权限、通知或卸载应用。菜单也支持置顶、隐藏、加入轮盘和小窗打开。冻结和解冻应用需要 Root 或 Shizuku 授权。

「小窗打开」和轮盘的「小窗前台」在支持的 MIUI / HyperOS 上优先请求系统原生小窗，由系统决定整个应用画面的缩放比例，不修改字体大小或屏幕密度。切换前台应用时会短暂返回桌面，再尝试恢复原任务。系统不提供原生小窗参数时，改用 Android 自由窗口，可能需要 Root 或 Shizuku；这种模式下应用可能重新排版，文字不一定缩小。

「常用应用」中的置顶项可手动排序。其余应用按启动次数从多到少排列，默认只统计从 SearchEVO 发起的启动。

在「设置 → 首页应用 → 常用应用排序」中授权访问使用情况后，SearchEVO 根据最近 7 个自然日的系统记录估算各应用进入前台的次数。同一应用内连续切换页面只计一次。撤销授权或没有可用记录时，恢复默认排序。

### 本机内容

- **联系人与短信**：授权后可按姓名、拼音或号码查找联系人，按正文搜索短信，或复制短信中的验证码。
- **系统设置与文件**：可直接打开 Wi-Fi、蓝牙等系统设置页，或按文件名查找已授权访问的媒体文件。
- **浏览器记录**：开启「Root 只读同步」后，可将 Chrome 和 Edge 的书签、浏览历史同步到本机索引。

各类结果的显示顺序和开关位于「设置 → 搜索来源与排序」。

### 搜索框

- **最近搜索**：点击历史记录可将关键词填入搜索框，也可清空历史记录。
- **剪贴板识别与复制直达**：首页和悬浮快搜的搜索框为空时，点剪贴板文字可填入整段原文。文字中含有 `http://` 或 `https://` 网址时，点右侧「打开链接」可直接打开第一条有效网址。应用在本机离线匹配 67 条常见应用链接、淘口令、网盘口令与大写快递单号规则。若同时匹配已安装的应用，可点应用名直达，或点旁边的链接图标打开网页。识别时不会上传剪贴板内容或自动访问网址，可在「设置 → 输入与复制」关闭「剪贴板识别」。
- **剪贴板电话号码**：识别到一个明确的电话号码时，点电话或短信图标可打开系统拨号盘或短信编辑页。只填入号码，不会自动拨号或发送短信。点文字仍填入整段原文。
- **实时计算**：输入算式或带单位的数值，点击结果即可复制。例如，`(128 + 72) × 0.8` 的结果是 `160`，`0℃` 换算为 `32 °F`。

## 引擎、捷径与轮盘

「捷径」页用于管理搜索引擎、应用捷径和扇形轮盘。引擎和捷径可以单独置顶，也可以加入轮盘。

<p align="center">
  <a href="docs/screenshots/engines-and-shortcuts.jpg"><img src="docs/screenshots/engines-and-shortcuts.jpg" width="38%" alt="引擎与捷径页的轮盘配置、搜索引擎和已置顶捷径"></a>
  <a href="docs/screenshots/gesture-wheel.jpg"><img src="docs/screenshots/gesture-wheel.jpg" width="38%" alt="从屏幕底角滑出扇形轮盘"></a>
</p>

### 引擎标签

点击引擎图标可用该引擎搜索当前关键词。也可将标签放在关键词前或后，两者用空格分隔。输入 `-` 可查看标签提示。以下示例使用默认标签：

| 输入 | 操作 |
| --- | --- |
| `-gh Jetpack Compose` | 在 GitHub 搜索 `Jetpack Compose` |
| `南京长江大桥 -zh` | 在知乎搜索 `南京长江大桥` |
| `-fy 你好，世界` | 在应用内使用 Google 翻译 |

添加自定义引擎时，在搜索网址中用 `{query}` 标记关键词的位置，例如 `https://github.com/search?q={query}`。

### 应用捷径、网页与 Shell 命令

应用捷径可直接打开微信扫一扫、支付宝付款码等页面。同一应用有多条未置顶捷径时，点应用名可展开或收起。置顶捷径、单条捷径和搜索结果可直接点按，清空搜索后保留原来的展开状态。

「捷径」页支持扫描已安装应用声明的静态捷径（开启「Root 只读同步」后可扫描动态捷径），也支持通过「新增捷径」添加以下两类自定义捷径（均支持保存前一键测试）：

- **打开网页**：输入名称和网址（自动补全 `https://`，`localhost` / `127.0.0.1` 自动补全 `http://`）。纯网页捷径启动时默认通过 Chrome Custom Tabs 打开，跟随「设置」中的 Custom Tabs 开关并在无支持浏览器时回退系统浏览器。
- **Root Shell 命令**：通过 `su -c` 在后台线程执行自定义脚本（超时 10 秒），可在主页、悬浮快搜与轮盘（含二级子项）中一键触发，并随 `.evoBak` 备份导出和恢复。

已有 URL Scheme 或 `intent:#Intent;...` 捷径可在编辑弹窗中继续修改。实际可用的应用捷径取决于目标应用的版本与访问限制。

#### Shell 自定义吐司与 Custom Tabs 接口

Shell 捷径内置了两个轻量辅助函数（也可直接输出对应前缀行，或从外部 Root / ADB 脚本发送广播，广播受 `android.permission.DUMP` 保护）：

| 能力 | Shell 捷径内置指令（推荐） | Root / ADB 广播调用（包名 `com.searchevo.miuix`） |
| --- | --- | --- |
| 自定义吐司 | `evo_toast "完成"` / `evo_toast -l "长提示"` / `evo_toast ""`（静默），或 `echo "EVO_TOAST:文案"` | `am broadcast -a com.searchevo.miuix.ACTION_TOAST -p com.searchevo.miuix --es msg "文案" [--ez long true]` |
| 打开 Custom Tab | `evo_customtab "http://127.0.0.1:9090"`，或 `echo "EVO_CUSTOMTAB:https://..."`（默认静默） | `am broadcast -a com.searchevo.miuix.ACTION_OPEN_CUSTOM_TAB -p com.searchevo.miuix --es url "http://..." [--es pkg com.android.chrome]` |

### 边缘手势与扇形轮盘

「设置 → 边缘触发与权限」中的触发区默认关闭。启用时需要悬浮窗权限或无障碍服务。开启后显示手势动作、侧边和底角参数；关闭时保留这些设置，仍可从「捷径」页编辑轮盘。左侧、右侧和底部双角落可分别开关。两个底角的触发区呈 L 形，横边和竖边的宽高可分别调整，左右共用同一组尺寸。

- **扇形轮盘**：一级最多 12 项。底角轮盘前 8 项沿用 3 + 5 双环，第 9–12 项放到第三环；侧边轮盘根据可用空间分配内外圈。支持应用、捷径、搜索引擎和内置操作，编辑器内支持拖拽排序、拼音搜索与防重复添加。滑到图标上松手即执行对应操作；选择搜索引擎时，若输入框为空会直接使用最新剪贴板内容搜索。
- **悬停二级子菜单**：任意一级槽位可挂载最多 8 个二级子项。滑动停留在带有子项的图标上达到触发时长（默认 600 ms，可在设置中调整为 300–1200 ms）后震动展开二级扇形，其余一级图标虚化，子项自动避开手指内侧向外展开并保留母项安全缓冲带，继续滑向子项松手即可触发，停在母项或空白处松手则取消。
- **底角快搜**：从底角起滑时，轮盘随滑动距离渐显。松手时若未选中图标，且距离起点超过 30 dp、不足 175 dp，则打开悬浮快搜。
- **直接手势**：不显示轮盘，可分别设置侧边短内滑、长内滑、上滑、下滑和底角斜滑的动作。

开启「触发区预览」可查看实际范围。系统导航手势仍可能优先响应底边滑动。

## 屏幕取词与文字识别

从轮盘或系统快捷设置磁贴可以启动以下两项功能：

- **屏幕取词**：通过无障碍服务读取其他应用提供的界面文字，按段落选取或合并后分词。
- **截屏 OCR**：在「设置 → 识屏与扫码 → 截屏方式」支持三种单帧截屏方式，互不自动回退：
  - **无障碍**（默认）：通过无障碍服务单帧截屏，免逐次系统确认弹窗；未开启无障碍时会引导开启或改选其他方式。
  - **录屏**：通过 Android 屏幕共享（MediaProjection）逐次确认，由前台服务取一帧后立即停止共享，无需无障碍服务。
  - **Root**（仅内置「PP-OCRv6 离线」可用）：手动触发识屏时通过 Root 读取一张全屏画面（可能包括通知），仅在本机离线识别，不能切换到在线引擎，且仅保存在本机。

<p align="center">
  <a href="docs/screenshots/ocr-selection.jpg"><img src="docs/screenshots/ocr-selection.jpg" width="38%" alt="截屏 OCR 中按选择顺序编号的五段文字"></a>
  <a href="docs/screenshots/ocr-segmentation.jpg"><img src="docs/screenshots/ocr-segmentation.jpg" width="38%" alt="从识别结果中选取词组并拼接公司名称"></a>
</p>

### 文字选取与分词

OCR 结果可在截取的静态画面或相册原图上标注，也可按列表显示。点选或框选多个文字块时，应用按选取顺序合并文字。未选中任何文字块时，默认处理全部识别结果。

点击「分词」后，可按词组或单字选取内容，再复制、搜索、翻译或分享。左图选中了五段文字，右图只保留其中的收款方名称。

### 识别引擎

内置 PP-OCRv6 在本机运行。百度和讯飞 OCR 需要自行配置服务凭据，并将图片发送给相应服务。另可安装 [CopyEVO](copyevo/) 独立插件（应用 ID `com.jwg.copyevo`），经系统授权后由插件截屏、识别并返回结果；Release 同时提供其 `tiny` 和 `full` 版本。

## 工具与设置

<p align="center">
  <a href="docs/screenshots/tools.jpg"><img src="docs/screenshots/tools.jpg" width="38%" alt="效率工具页的扫码、图片识字和文本分词"></a>
  <a href="docs/screenshots/appearance-settings.jpg"><img src="docs/screenshots/appearance-settings.jpg" width="38%" alt="设置页外观（旧版截图）"></a>
</p>

### 效率工具

- **扫码**：使用相机或从相册选图识别二维码、条形码。内置扫码器使用 ZXing，也可在设置中选择优先使用小米扫码。
- **图片识字**：从系统图片选择器选取图片，识别后可在原图上选取文字。
- **文本分词**：输入或粘贴文本，在本机按词组或单字拆分。可复制全文、复制选中内容，或使用指定引擎搜索。

### 外观与数据

- **显示设置**：窄屏使用底部导航，宽屏可展开侧边导航栏。可调整主题、首页应用列数和数量、引擎栏样式。「设置 → 外观 → 玻璃效果」统一控制界面材质。Android 13 及以上版本中，导航栏、弹窗、悬浮快搜和 OCR 根据组件类型与主题自动使用 Miuix 预设；无法采样背景时使用纯色。扇形轮盘使用 Android 12 及以上版本的系统窗口模糊，实际效果取决于设备支持。
- **内置图标库与换图标**：搜索引擎、应用捷径及轮盘一级/二级槽位均支持统一换图标，支持「相册选图」和内置图标库；图标库完整内置 **Miuix Icons（0.9.5-rc07 全量 920 个）** 与 **Lucide 1.92.0（全量 2,197 个）**，支持异步加载、中英文搜索与 11 种单层圆角渐变/无底透明风格（Lucide 描边已与 Miuix 粗细对齐），内置操作图标也已全部迁移至 Miuix 符号。
- **搜索联想**：默认在输入时向 Google 请求联想词。选择 Google 或必应时，若未取得结果，可能再请求百度。选择「仅本地」可关闭在线联想，不影响主动发起的网页搜索、在线翻译和在线 OCR。
- **备份与恢复**：可导出设置、引擎、捷径、轮盘和自定义图标，也可导入原版 SearchEVO 的 `.evoBak` 备份。备份未加密，可能包含搜索历史和服务密钥。

## 版本与构建

项目使用 Kotlin、Compose 和 Miuix。各版本差异见上方「下载与安装」。配置 JDK 21 和 Android SDK 后，在仓库根目录执行以下命令构建并安装 Tiny 调试版：

```sh
./gradlew :app:assembleTinyDebug
adb install -r app/build/outputs/apk/tiny/debug/app-tiny-debug.apk
```

主应用和 CopyEVO 的 Release 构建默认不签名。推送 `v*` 标签或手动运行 Release workflow 会自动构建并发布上述 5 个签名 APK，详见[构建指南](docs/building.md)。

## 许可

本项目自有代码采用 [Apache License 2.0](LICENSE)。第三方代码、模型和词典适用各自的许可，详见[第三方声明](THIRD_PARTY_NOTICES.md)。

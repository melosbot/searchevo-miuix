# 第三方声明

[项目许可](LICENSE)适用于本项目自有代码。下列第三方内容各自保留原有许可和版权，网站、应用名称、商标及在线服务条款不在本项目授权范围内。

## 随源码分发

### PaddleOCR Android SDK 与 PP-OCRv6

- 上游：[PaddlePaddle/PaddleOCR · Android SDK](https://github.com/PaddlePaddle/PaddleOCR/tree/77ddbafccdee5020368c16c6960e6ff51e40b971/deploy/ppocr-android/ppocr-sdk)。版权归 PaddlePaddle Authors 所有，适用 [Apache-2.0，含上游版权声明](ppocr-sdk/src/main/assets/licenses/PaddleOCR.txt)。
- `ppocr-sdk/` 为修改版。保留源文件头，修改处涉及 Gradle 构建、模型文件读取、推理线程与 NNAPI 配置、图像预处理、检测统计和识别分批。上游的 [Android 部署说明](https://github.com/PaddlePaddle/PaddleOCR/blob/77ddbafccdee5020368c16c6960e6ff51e40b971/docs/version3.x/inference_deployment/cross_platform/android_deployment.en.md) 列出了对应 ONNX 模型。
- 下表为内置模型的官方发布版本，均标注 Apache-2.0。每组包含 `det/inference.onnx`、`rec/inference.onnx` 和 `rec/inference.yml`；CopyEVO 与主应用共享这些文件。

| 目录 | 检测模型 | 识别模型与配置 |
| --- | --- | --- |
| `app/src/ocrTiny/assets/models/lite/` | [PP-OCRv6_tiny_det_onnx](https://huggingface.co/PaddlePaddle/PP-OCRv6_tiny_det_onnx/tree/2ba1506c0380b8f0b03dd142459aac66d4421f6c) | [PP-OCRv6_tiny_rec_onnx](https://huggingface.co/PaddlePaddle/PP-OCRv6_tiny_rec_onnx/tree/2612ab37152ae0a677521bae4e1e3d4fb4cf7c30) |
| `app/src/ocrSmall/assets/models/` | [PP-OCRv6_small_det_onnx](https://huggingface.co/PaddlePaddle/PP-OCRv6_small_det_onnx/tree/28fe5895c24fd108c19eb3e8479f4ab385fbfc62) | [PP-OCRv6_small_rec_onnx](https://huggingface.co/PaddlePaddle/PP-OCRv6_small_rec_onnx/tree/b8f84f0b80c529de40b4fbb3544b84fa7233a513) |

### Jieba 词典

`app/src/main/assets/jieba_dict.txt` 来自 [fxsjy/jieba 的 dict.txt](https://github.com/fxsjy/jieba/blob/7cc7e70843843a4f4e10b2b3f364252f134b8054/jieba/dict.txt)，Copyright (c) 2013 Sun Junyi，适用 [MIT 许可](app/src/main/assets/licenses/jieba.txt)。项目使用 Kotlin 分词实现，不打包 Python 运行时。

[生成脚本](tools/generate_jieba_dict.py)校验源文件 SHA-256，按词频降序稳定排序，同频保留上游顺序，取前 60,000 行，按 UTF-8、LF 写回。生成结果 SHA-256 为 `cb2d5495aa6a37872011b3f2e9141ed8566b6e2d8fda991c437cd77737e9f8d3`。

### 拼音字词表

`app/src/main/resources/searchevo/pinyin.txt` 提取自 [pypinyin 0.56.0](https://pypi.org/project/pypinyin/0.56.0/) 的单字和词组数据，Copyright (c) 2016 mozillazg, 闲耘，适用 [MIT 许可](app/src/main/assets/licenses/pypinyin.txt)。[生成脚本](tools/generate_pinyin_dict.py) 校验上游 wheel 的 SHA-256，去除声调，按默认拼音合并单字，保留与逐字读音不同的词组。应用仅离线读取字词表，不依赖 Python 运行时。

### Lucide Icons

`app/src/main/assets/lucide_icons.tsv` 转换自 [lucide-icons/lucide](https://github.com/lucide-icons/lucide/tree/1.92.0) `1.92.0` 的全部 2,197 个官方 SVG 图标路径与元数据，Copyright (c) for portions of Lucide are held by Cole Bemis 2013-2026 as part of Feather (MIT), all other copyright (c) for Lucide are held by Lucide Contributors 2026，适用 ISC 许可。

### Gradle Wrapper

`gradlew`、`gradlew.bat` 和 `gradle/wrapper/gradle-wrapper.jar` 来自 [Gradle](https://github.com/gradle/gradle/tree/v9.9.3)，适用 [Apache-2.0](https://github.com/gradle/gradle/blob/v9.9.3/LICENSE)。官方提供[发行包和 Wrapper 校验值](https://gradle.org/release-checksums/)。

## 构建时解析的依赖

实际版本以[版本目录](gradle/libs.versions.toml)和各模块的 Gradle 依赖图为准。主要直接依赖包括：

- [AndroidX / Compose](https://developer.android.com/jetpack/androidx)、[Miuix](https://github.com/compose-miuix-ui/miuix)、Kotlin、协程、序列化和 [OpenCV](https://opencv.org/license/) 主要采用 Apache-2.0。CameraX Core 的发布元数据另列 BSD 许可。
- [ONNX Runtime](https://github.com/microsoft/onnxruntime/blob/v1.21.1/LICENSE) 使用 MIT 许可；[ZXing](https://github.com/zxing/zxing/blob/zxing-3.5.3/LICENSE) 使用 Apache-2.0 并附有第三方条款。
- [Shizuku API](https://github.com/RikkaApps/Shizuku-API/tree/v13.1.5)（`dev.rikka.shizuku:api/provider:13.1.5`）使用 Apache-2.0；项目仅在用户安装并授权 Shizuku 时调用其 UserService。
- [AndroidHiddenApiBypass](https://github.com/LSPosed/AndroidHiddenApiBypass)（`org.lsposed.hiddenapibypass:hiddenapibypass:6.2`）使用 Apache-2.0；仅在小米 MIUI / HyperOS 设备上请求原生小窗启动参数时按需启用。
- 测试使用 JUnit 4（EPL-1.0）和 Robolectric（MIT）。

以上是源码来源说明，不是完整的二进制依赖清单。分发 APK 时还应按具体变体核对传递依赖、原生库和相应的许可、版权与通知要求。

# 构建、测试与签名

## 环境

- JDK 21，Java 源码与目标字节码级别为 17。
- Android SDK Platform `37.2`、Build Tools `36.0.0`。最低 API 26，目标 API 37。
- 使用仓库内的 Gradle Wrapper（9.9.3）和 [版本目录](../gradle/libs.versions.toml)，无需单独安装 Gradle。Windows 下将 `./gradlew` 换成 `gradlew.bat`。

可在 Android Studio 的 SDK Manager 中安装组件，或在已配置 Android 命令行工具的环境运行：

```sh
sdkmanager "platforms;android-37.2" "build-tools;36.0.0" "platform-tools"
```

设置 `ANDROID_HOME`，或在项目根目录创建仅本机使用的 `local.properties` 并填写 `sdk.dir`。首次构建需要下载 Gradle 和 Maven 依赖，首次运行 Robolectric 测试也可能下载 Android 运行时。模型和词典已包含在源码中。

## 调试与测试

从仓库根目录按需选择任务：

```sh
./gradlew :app:assembleNoModelDebug
./gradlew :app:assembleTinyDebug
./gradlew :app:assembleFullDebug
./gradlew :copyevo:assembleTinyDebug
./gradlew :copyevo:assembleFullDebug

./gradlew :ppocr-sdk:testDebugUnitTest :app:testTinyDebugUnitTest :copyevo:testTinyDebugUnitTest
```

主应用的 Debug ID 是 `com.searchevo.miuix.debug`，可以与正式版并存。CopyEVO 的 Debug 和 Release 均使用 `com.jwg.copyevo`，不同证书的版本不能直接互相覆盖。需要本机识字时，主应用的 Tiny 和 Full 已内置 OCR，无须另外安装插件。

```sh
adb install -r app/build/outputs/apk/tiny/debug/app-tiny-debug.apk
```

JVM 测试报告位于各模块的 `build/reports/tests/`。系统手势冲突、无障碍授权、相机和本地 OCR 推理仍需在目标设备验证。

## 发布版本

```sh
./gradlew :app:assembleTinyRelease :copyevo:assembleTinyRelease
```

产物位于 `<模块>/build/outputs/apk/tiny/release/`，两个模块都开启了代码与资源压缩，**默认生成未签名 APK**。用 Android Studio 的 Generate Signed Bundle / APK 向导，或使用 Android SDK Build Tools 在仓库外签名。下面的示例使用已有密钥库，由工具交互式询问密码：

```sh
# 先将 KEYSTORE、KEY_ALIAS 和 OUT 设置为自己的密钥库路径、别名与输出目录。
: "${ANDROID_HOME:?}" "${KEYSTORE:?}" "${KEY_ALIAS:?}" "${OUT:?}"
TOOLS="$ANDROID_HOME/build-tools/36.0.0"
APK=app/build/outputs/apk/tiny/release/app-tiny-release-unsigned.apk
mkdir -p "$OUT"
"$TOOLS/zipalign" -c -P 16 4 "$APK"
"$TOOLS/apksigner" sign --ks "$KEYSTORE" --ks-key-alias "$KEY_ALIAS" \
  --out "$OUT/app-tiny-release.apk" "$APK"
"$TOOLS/apksigner" verify --verbose --print-certs "$OUT/app-tiny-release.apk"
```

请为每次发布选择新的输出目录，勿提交密钥库、密码、签名配置或构建产物。后续升级需保持签名身份一致并递增 `versionCode`。由调试证书签名的旧构建通常无法直接升级到正式证书签名的同包名构建，切换前请先妥善备份数据。

## GitHub Actions 自动发布

`.github/workflows/release.yml` 会在推送 `v*` 标签或手动运行 Release workflow 时执行：运行主应用和 CopyEVO 的 Tiny 单元测试，构建主应用 `tiny`、`full`、`noModel` 和 CopyEVO `tiny`、`full` 共 5 个 Release 变体，使用 Secrets 中的证书签名并校验对齐与签名，最后创建或更新对应的 GitHub Release，上传 APK 和 `SHA256SUMS.txt`。

在仓库的 Settings → Secrets and variables → Actions 中配置以下 Secrets：

| Secret | 内容 |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | 密钥库文件的 Base64，例如 `base64 -w0 your-release.keystore` |
| `ANDROID_KEYSTORE_PASSWORD` | 密钥库密码 |
| `ANDROID_KEY_ALIAS` | 签名密钥别名 |
| `ANDROID_KEY_PASSWORD` | 签名密钥密码 |

请勿把密钥库、密码或 Base64 内容提交到仓库。当前发布沿用既有证书以保持覆盖升级；如更换签名证书，需要同步告知旧版本用户备份并重新安装。

发布 APK 前还需核对该变体的实际依赖和[第三方声明](../THIRD_PARTY_NOTICES.md)：

```sh
./gradlew :app:dependencies --configuration tinyReleaseRuntimeClasspath
./gradlew :copyevo:dependencies --configuration tinyReleaseRuntimeClasspath
```

## 重新生成中文词典

日常构建不需要此步骤。维护词典时，使用 Python 3 运行以下命令，从固定版本的上游生成词频最高的 6 万条记录。脚本只依赖标准库，会联网并重写仓库中的词典文件。

```sh
python3 tools/generate_jieba_dict.py
git diff -- app/src/main/assets/jieba_dict.txt
```

更换上游或词数时，请同步检查许可、校验值和 `JiebaSegmenter` 的读取上限。

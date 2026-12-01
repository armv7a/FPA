# FPA 编译说明

本文说明如何从源码编译并打包 FPA。项目使用 Gradle 构建，Android 端为多模块工程，最终会由根工程的打包任务把各模块产物重新组装成完整 APK。

## 初始化源码

首次构建和切换版本后，按 [Hook 依赖说明](docs/hook-submodules.md) 的两条命令初始化官方源码及编译所需的嵌套依赖。GitHub 源码 ZIP 不包含这些内容。

## 环境要求

- JDK 17
- Android SDK
  - `compileSdkVersion`：36（AppManager）、34（core、hook、stub、wrapper）
  - `minSdkVersion`：30（AppManager）、29（core、loader）
  - NDK：`26.2.11394342`（core）、`29.0.14206865`（lsplant）
  - CMake：`3.22.1`（AppManager、core）、`3.30.0`（lsplant）
- 可访问 Maven Central、Google Maven 与 JitPack 的网络环境

> 如果本机只安装了其它 3.30.x 版本的 CMake，可以通过 `-PfpaCmakeVersion=3.30.5` 覆盖 lsplant 使用的 CMake 版本。

### 配置 Android SDK

请在本机设置 Android SDK 路径，二选一：

1. 设置环境变量 `ANDROID_HOME` 或 `ANDROID_SDK_ROOT`。
2. 在工程根目录创建 `local.properties`（该文件已被 `.gitignore` 忽略，不会提交）：

```properties
sdk.dir=/path/to/Android/Sdk
```

Windows 下路径写成：

```properties
sdk.dir=C\:\\Android\\Sdk
```

## 构建未签名 APK

在工程根目录执行：

```bash
# Linux / macOS
./gradlew packageFpaReleaseUnsigned

# Windows
gradlew.bat packageFpaReleaseUnsigned
```

默认输出：

```text
release/~FPAApp-unsigned.Apk
```

## 构建签名 APK

### 使用自己的签名

```bash
./gradlew packageFpaRelease \
  -PfpaKeystore=/path/to/your-keystore.jks \
  -PfpaKeyAlias=your-alias \
  -PfpaKeyPassword=your-password
```

Windows 下：

```powershell
.\gradlew.bat packageFpaRelease -PfpaKeystore=C:\path\your-keystore.jks -PfpaKeyAlias=your-alias -PfpaKeyPassword=your-password
```

也可以把配置写进 `gradle.properties`（注意不要提交真实密码）：

```properties
fpa.signing.keystore=/path/to/your-keystore.jks
fpa.signing.alias=your-alias
fpa.signing.password=your-password
```

### 未配置签名时使用内置调试签名

当没有提供完整的 `keystore`、`alias`、`password` 时，打包任务会自动改用仓库内置的调试签名：

- 文件：`gradle/fpa_debug.keystore`
- 别名：`androiddebugkey`
- 密码：`android`

此调试签名仅用于本地测试与调试，请勿用于正式发布。

默认输出：

```text
release/~FPAApp.Apk
```

## 目标 APK 签名

应用内的重打包签名仅作用于目标 APK。默认项使用独立生成的公开 RSA 测试密钥：

- 资源：`AppManager/src/main/assets/target-signing/public-test.p12`（PKCS12），别名 `fpa-target-test`，库密码和条目密码均为 `public-test`。
- 证书 SHA-256：`59:B4:FB:69:54:D4:1A:70:AE:0D:FC:9E:43:B7:4A:13:E9:50:F7:36:B2:A1:EC:75:AA:5E:C0:3F:B8:5F:AD:D6`。
- PKCS12 的密钥和证书袋使用 SHA-1/3DES PBE，MAC 使用 SHA-1，以兼容较旧的 Android PKCS12 实现。该保护仅用于格式兼容；私钥和密码都是公开的。

任何人都能以此身份签发更新。不要用它签名管理器、框架或正式发行包。需要私有更新身份时，在签名管理中导入自己的密钥，在补丁配置页选择，并妥善保留原始私钥。已安装应用的更新通常要求签名身份保持一致。

## 运行时签名校验

`libfpacore.so` 在编译时会把当前签名配置的**证书 SHA-256** 写入二进制。目标 App 启动时会校验已安装的 `fun.fpa` 管理器签名证书，不一致会直接终止进程。

因此：

- 构建时使用的签名配置必须与最终安装的 FPA 管理器签名一致。
- 不要构建完成后再用其它 key 重新签名，否则目标 App 启动会失败。
- 使用内置调试签名构建时，会自动写入调试证书指纹；使用自定义签名时，会自动写入对应证书指纹，无需手动修改任何常量。

## 打包工具

仓库不附带 `android.jar`、`d8.jar`、`apksigner.jar`、`zipalign.exe` 等第三方构建工具。打包前请通过以下属性指向本机 Android SDK 中的对应文件：

- `-Pfpa.tools.d8=...` 或 `-PfpaD8=...`
- `-Pfpa.tools.androidJar=...` 或 `-PfpaAndroidJar=...`
- `-Pfpa.tools.zipalign=...` 或 `-PfpaZipalign=...`
- `-Pfpa.tools.apksigner=...` 或 `-PfpaApksigner=...`

也可以直接把这些文件放到工程根目录（文件名保持 `d8.jar`、`android.jar`、`zipalign.exe`、`apksigner.jar`），它们已被 `.gitignore` 忽略。

## 校验打包内容

```bash
./gradlew verifyFpaPackaging
```

该任务会检查最终 APK 是否包含运行所需的 `extra/*.dex` 与 `extra/*.so`。

## 清理构建产物

```bash
./gradlew clean
rm -rf release
```

Windows 下删除 `release` 目录即可。

## 常见问题

### 提示缺少工具文件

说明没有找到 `d8.jar`、`android.jar`、`zipalign.exe` 或 `apksigner.jar`。请通过 `-Pfpa.tools.*` 指定路径，或按上一节放到工程根目录。

### 找不到 Android SDK

请设置 `ANDROID_HOME`，或创建 `local.properties` 并填写 `sdk.dir`。

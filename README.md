> **Upstream notice**
>
> The original source code of this application was published on Telegram at
> <https://t.me/QToolCI/663>.
>
> A backup of that original code is kept in this repository's `origin` branch.

# FPA
 FPA 免root xposed框架
开源仅供参考,BUG反馈请移步FunBox群组
 https://t.me/QToolC

详细编译与打包说明见 [BUILD.md](./BUILD.md)。

## 获取 Hook 依赖

普通克隆后，按 [Hook 依赖说明](docs/hook-submodules.md) 初始化两个子模块及 LSPlant 的编译依赖，再运行 Gradle。无需下载上游测试工程。

## Gradle 打包

现在完整编译与打包流程已经整合到根工程，可直接在项目根目录执行：

### 生成未签名 APK

```powershell
.\gradlew.bat packageFpaReleaseUnsigned
```

输出文件默认位于：`release/~FPAApp-unsigned.Apk`

### 生成签名 APK

下列参数用于签名 FPA 管理器。正式发布请自行准备并保管 keystore：

```powershell
.\gradlew.bat packageFpaRelease -PfpaKeystore=<path-to-keystore> -PfpaKeyAlias=<alias> -PfpaKeyPassword=<password>
```

输出文件默认位于：`release/~FPAApp.Apk`

重打包目标 APK 时，应用默认使用独立的**公开测试签名**，与管理器及框架证书无关。任何人都可以使用这把测试私钥；需要控制更新来源时，请在签名管理中导入自己的密钥并在补丁配置页选中它。详见 [目标 APK 签名](./BUILD.md#目标-apk-签名)。

### 可选属性

- `-Pfpa.signing.keystore=...` 或 `-PfpaKeystore=...`（必填，无默认值）
- `-Pfpa.output.signed=...` 或 `-PfpaOutput=...`
- `-Pfpa.output.unsigned=...` 或 `-PfpaUnsignedOutput=...`
- `-Pfpa.tools.d8=...` 或 `-PfpaD8=...`
- `-Pfpa.tools.androidJar=...` 或 `-PfpaAndroidJar=...`
- `-Pfpa.tools.zipalign=...` 或 `-PfpaZipalign=...`
- `-Pfpa.tools.apksigner=...` 或 `-PfpaApksigner=...`

### 校验打包内容

```powershell
.\gradlew.bat verifyFpaPackaging
```

## 构建工具

仓库不附带 `android.jar`、`d8.jar`、`apksigner.jar`、`zipalign.exe` 等第三方构建工具。请通过上面的 `-Pfpa.tools.*` 属性指向本机 Android SDK 中的对应文件，或自行放置到工程根目录。

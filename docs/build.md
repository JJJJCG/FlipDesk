# Windows 构建与测试

使用 Windows、PowerShell 7 和 JDK 21。将 `JAVA_HOME` 设为 JDK 根目录，确认系统中有 `curl.exe` 和 `tar.exe`。以下命令在仓库根目录运行。

## 运行纯 Java 测试

```powershell
.\test.ps1
```

此步骤无需 Android SDK、手机或网络。覆盖分辨率计算、触控板指针速度、点击、拖拽、双指滚动和取消操作。0.4.1 版本含 17 项渲染尺寸检查和 18 项手势检查。

## 构建 APK

```powershell
.\app\prepare.ps1
.\app\build.ps1
```

1. `prepare.ps1` 从 Google 与 Maven Central 获取 Android 35 平台、Build Tools 35.0.0、R8 8.7.18、AndroidX 注解和 Shizuku API 13.1.5 等依赖。脚本校验 SHA-256 后提取所需文件。
2. `build.ps1` 使用 AIDL、AAPT2、javac、D8、zipalign 和 apksigner 构建并检查安装包。
3. 安装包位于 `local-build\FlipDesk.apk`。在设备上安装后，可用[无屏自检](usage.md#测试范围)验证虚拟屏和部分输入功能。

## 签名与本地文件

首次构建时，脚本会在 `local-build` 生成本地测试密钥与密码文件。请妥善保管，不要上传或分享该目录。可用 `-BuildRoot` 指定独立的本地构建目录。仓库未包含发布密钥，使用不同密钥签出的 APK 无法直接覆盖已安装的发布版本。

仓库的 `.gitignore` 已排除下载缓存、生成文件和常见签名文件。提交修改前仍请检查 `git diff --cached`。

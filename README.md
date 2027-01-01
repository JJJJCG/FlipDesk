# FlipDesk · 折屏桌面

在 Galaxy Z Flip6 上创建独立的三星 One UI 桌面，尝试将画面送到 USB-C 或 HDMI 显示器。手机可以作为触控板，也可以调用当前输入法向桌面发送文字。

**当前是实验版。** 已在国行 SM-F7410 的 One UI 9 固件 `F7410ZCU4EZL7` 上验证虚拟屏画面传递与部分输入操作。**尚未验证实体 USB-C / HDMI 出图。** 应用会检查型号和固件，其他版本无法直接使用。

0.5.0 测试版新增系统原生虚拟鼠标、三档兼容指针、三星设置入口和桌面缩放。新版通过了 54 项本地检查，尚未完成实机验证。

[下载 0.5.0 测试版](https://github.com/JJJJCG/FlipDesk/releases/tag/v0.5.0) · [使用与自检](docs/usage.md) · [构建与测试](docs/build.md) · [上一版 0.4.1](https://github.com/JJJJCG/FlipDesk/releases/tag/v0.4.1)

## 使用前

- 启动 [Shizuku](https://github.com/RikkaApps/Shizuku)，打开「折屏桌面」并授予权限。已验证普通 shell 模式，无需为此解锁 Bootloader 或使用 Root。重启手机后需要恢复 Shizuku 服务。
- 没有显示器时，可以先点「预览触控板与键盘」或「自检」。自检使用两块虚拟屏，不代表有线连接成功。
- 有显示器时，先选「自动」，用支持视频输出的线材连接一台私人显示器，点「连接桌面」。切换过程中可能出现手机镜像。

## 主要功能

| 功能 | 说明 |
| --- | --- |
| 桌面 | 使用手机已有的 One UI 副屏主屏和任务栏。没有启用全套官方 DeX 服务。 |
| 分辨率 | 自动、1080p、2K、4K。渲染上限为 3840×2160，实际信号取决于有线显示链路。 |
| 界面缩放 | 85%、100%、115%、125% 调整外屏虚拟桌面的显示密度，下次连接时生效。渲染分辨率保持不变。 |
| 指针模式 | 默认优先使用系统原生鼠标。只想缩小箭头时，选「设置 → 指针模式 → 小号」，再重新进入触控板。 |
| 触控板 | 横屏左侧控制键，右侧大面积触控区。支持相对移动、双击拖拽、双指滚动与右键。 |
| 键盘 | 调用手机当前输入法。中文和较长文本通过剪贴板发送，会替换原有剪贴板内容。 |
| 结束会话 | 支持手动停止。检测到锁屏、息屏、拔线或显示模式变化后自动释放虚拟桌面。 |

## 工作方式与权限

应用通过 Shizuku 启动用户服务，创建可承载应用窗口的虚拟屏，再用系统图层合成接口将结果放到目标显示器上。应用内会区分渲染尺寸、目标屏尺寸和系统报告的显示模式。

清单只申请 Shizuku API 权限。Shizuku 能提供较高的系统权限，请在了解用途后授权。应用不申请联网权限，不保存屏幕图像。请勿通过剪贴板发送密码等敏感信息。

## 目录

| 路径 | 内容 |
| --- | --- |
| [app/java](app/java/cn/flipdesk/wired) | 手机界面、显示服务、输入控制和手势识别 |
| [app/aidl](app/aidl) · [app/res](app/res) | 服务接口、图标和资源 |
| [app/tests](app/tests) · [test.ps1](test.ps1) | 无需手机的分辨率与手势测试 |
| [docs](docs) | 实测范围、操作说明和 Windows 构建流程 |

## 参考与致谢

项目独立开发，与三星无隶属关系。使用 [Shizuku API](https://github.com/RikkaApps/Shizuku-API) 13.1.5，其 MIT 许可证见 [Shizuku-LICENSE.txt](app/Shizuku-LICENSE.txt)。有线显示思路参考 [FlipEx](https://github.com/Vedjamkar/flipex/releases/tag/v0.3.4-alpha)，Android 17 虚拟屏适配参考 [scrcpy 的相关讨论](https://github.com/Genymobile/scrcpy/pull/7055)。

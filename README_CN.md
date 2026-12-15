# PocketTS（中文说明）

一个免费、非官方的 Android 版 TeamSpeak 客户端，面向 TeamSpeak 6 服务器。填上昵称和服务器地址即可加入。

**[在 Google Play 获取](https://play.google.com/store/apps/details?id=io.github.korppujauho.pocketts)**，或从
[GitHub Releases](https://github.com/KorppuJauho/pocketts/releases) 下载 APK。需要 Android 10 或更高版本。

<img src="docs/screenshots/overview.png" alt="PocketTS 界面：频道和频道中的人、频道聊天、频道上方的视频、设置">

## 功能

- **语音**：语音激活或按键说话（PTT）、耳语（whisper），以及回声和噪声消除。熄屏后仍保持连接。
- **视频**：观看他人的屏幕和摄像头直播，可以小窗叠在频道上方，也可以全屏；也能分享自己的摄像头或屏幕。
- **聊天**：频道聊天和私聊，支持图片和戳一戳（poke）。
- **连接信息**：官方客户端（如 PC 版）的人查看你的连接信息时，能看到你的延迟、丢包和带宽等实时数据。
- **频道与文件**：谁在哪个频道，以及每个频道的文件。
- **连接方式**：地址、服务器昵称、TeamSpeak 链接或邀请链接，收藏服务器可分文件夹管理。
- **管理功能**（可选）：移动、踢出、封禁成员，以及编辑频道。
- **自定义背景图片**：在「设置 › 界面」里选一张手机里的图片作为界面背景。
- **十五种语言**：见 [TRANSLATIONS.md](TRANSLATIONS.md)，欢迎指正。

你的 TeamSpeak 身份和保存的密码在手机上加密存储。没有账号、没有广告、没有追踪（见
[隐私政策](PRIVACY.md)）。GitHub 版本每天向 GitHub 查询一次是否有新版本（可在设置中关闭）。

**状态**：项目还比较年轻，2026 年 11 月起在 Google Play 公开发布。更新记录见
[CHANGELOG.md](CHANGELOG.md)，计划中的事项见 [issues](https://github.com/KorppuJauho/pocketts/issues)。
问题、想法和经验欢迎到 [discussions](https://github.com/KorppuJauho/pocketts/discussions) 交流；缺陷请提到
issues，附上一份调试日志（设置 › 高级 › 调试日志，已去掉名称和地址）对难以复现的问题帮助很大。
安全问题请私下报告，见 [SECURITY.md](SECURITY.md)。

## 安装

PocketTS 需要 Android 10 或更高版本。

### Google Play

从 [Google Play 安装 PocketTS](https://play.google.com/store/apps/details?id=io.github.korppujauho.pocketts)，
之后由 Play 负责更新。如果之前装的是 GitHub 版本，Play 版本会覆盖安装并保留设置。

### GitHub

从 [Releases](https://github.com/KorppuJauho/pocketts/releases) 下载 APK，在手机上打开即可。Android 会询问一次
是否允许从浏览器安装应用。

## 已知限制

- **没有 myTeamSpeak 功能。** PocketTS 不使用 myTeamSpeak（TeamSpeak 的账号服务），因此经由它的功能不可用：
  一对一语音通话、群聊，以及 TeamSpeak 官方客户端通过 myTeamSpeak 分享的图片。
- **图片走服务器自身的文件。** PocketTS 无法把图片上传到 TeamSpeak 的图片服务，发出的图片保存在该频道在服务器
  上的文件里（文件传输），所以你需要在该频道有上传文件的权限。使用官方 TeamSpeak 客户端的人可以正常看到。

## 背景图片是怎么做的

选好图片后，会出现一个与当前屏幕同比例的选框：图片完整显示，拖动选框、拉伸四角调整区域，框外压暗；框内的部分就是最终背景，确认后保存。更换图片会立即刷新背景。
图片会缩放到最长边 2048 像素、压缩成 JPEG，保存在应用私有目录里（不占相册，也不需要存储权限）。
界面上的面板保留大部分自身颜色、略微透明，图片本身再压暗一层，这样文字对比度仍然足够阅读。换图片或移除图片
立即生效，不需要重启应用。

局限：图片是整屏绘制的纹理（约 16 MB），在低内存设备上会占用一部分内存；没有做模糊效果，因为模糊需要 Android 12
（API 31）的 `RenderEffect`，而本项目最低支持 Android 10。

## 自行构建与贡献

构建、测试和发版见 [DEVELOPING.md](DEVELOPING.md)；提交 PR 之前请先读 [CONTRIBUTING.md](CONTRIBUTING.md)。

### 在 Windows 上本地构建（不使用 Docker）

项目默认在 Docker 里构建，用 Windows 直接构建也可以：

```powershell
# 需要 JDK 17+、Android SDK（platform 37.2、NDK 29.0.14206865、CMake 3.31.5）
$env:JAVA_HOME = 'D:\Code\jdk-17.0.21.1+2'
$env:ANDROID_HOME = 'D:\Code\Android\Sdk'
$env:GRADLE_OPTS = '-Djavax.net.ssl.trustStoreType=WINDOWS-ROOT'   # 网络经过代理/证书拦截时需要
.\gradlew.bat :app:assembleDebug
```

`local.properties` 里的 `sdk.dir` 指向 SDK 目录。产物在 `app/build/outputs/apk/debug/app-debug.apk`。
测试命令：`.\gradlew.bat :app:testDebugUnitTest`。

## 致谢

参与贡献的人见 [CREDITS.md](CREDITS.md)。

## 许可

[GNU General Public License v3.0](LICENSE)。欢迎 fork、修改并分享你的版本，只需以相同许可证公开源码。

PocketTS 这个名称和图标归作者所有。如果你要把自己的版本作为应用发布（上架应用商店或自行分发），请换一个名称和
图标，以免被误认为 PocketTS。

PocketTS 与 TeamSpeak Systems GmbH 无隶属关系，也未获其背书。TeamSpeak 是其商标。

如果想表示感谢，可以[请作者喝杯咖啡](https://buymeacoffee.com/jauho)。

---

本文件是 [README.md](README.md) 的中文版，内容以英文原版为准；新增功能的英文说明同步更新在 README.md 与
CHANGELOG.md 中。

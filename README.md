# SkyRat

SkyRat 是一个面向 **Minecraft 26.4.0** 的 Fabric 客户端模组，当前版本移植了 SigmaClient 的 Jello 界面：现代主界面、ClickGUI（含 Jello 音乐播放器、IRC、Profiles 配置弹层和 BrainFreeze 雪粒子）以及 KeyStrokes 按键显示，并把游戏默认字体统一为当前 Jello 字体。

仓库地址：[M1CK3Y0908/Skyrat](https://github.com/M1CK3Y0908/Skyrat)

## 已移植内容

### 现代主界面

- Jello 分层视差背景、气泡、Logo 和五个图标按钮（单人、多人、Realms、选项、Alt Manager）。
- 左上角 Exit / Changelog / Switch 文字按钮和悬停下划线动画。
- 退出时的告别动画与 2 秒后关闭游戏。
- Changelog 覆盖层：标题、Sigma 版本信息、逐条滑入/淡入的更新日志以及滚动条。
- Sigma 的版权与版本文字，包括 `Jello for Sigma 5.1.1b16 - 1.7.2 to 1.21.11`。

### ClickGUI

- 默认按 **右 Shift** 打开（只在没有打开其他界面的游戏内生效，和 Sigma 一致）。
- 照搬 Jello 的 8 个分类面板和 138 个模块的目录顺序、分类顺序及名称。
- 面板支持拖动、置顶、滚轮滚动和悬停动画。
- 左键切换模块开关；右键打开该模块的设置面板。
- 设置面板支持：
  - 布尔开关（含勾选动画）
  - 数值滑块
  - 模式下拉框
  - 文本输入框
  - HSV 颜色选择器（色块、色相条、圆形预览、彩虹开关）
  - 方块列表选择器（带搜索、方块图标和滚动）
  - 子选项（SubOption）分组
  - 字体设置卡片（界面外观）
- 点击设置面板外部可关闭设置面板；按 Esc 关闭 ClickGUI。
- 窗口宽高均大于 800×600 时，右侧显示源码的 800×600 Jello 音乐播放器：
  - 深色主区、黑色侧栏、`Jello` / `music` 标题、`Open Folder` 文字按钮、Search 页的大搜索框、五个来源标签（Search、Local Music、网易云热歌、网易云新歌、Wuthering Waves）、底部封面、时间、进度条、播放/上一首/下一首、三态重复按钮、音量条和频谱按钮。
  - 可以拖动播放器、切换来源标签、聚焦搜索框输入、切换重复模式、调整音量和频谱开关；搜索与播放不会触发网络或音频。
- 右下角 **IRC** 按钮打开源码样式的 520×360 IRC Chat 面板：标题、连接状态、可关闭按钮、可拖动标题栏、本地历史、消息输入框和 Send 按钮。
- 右下角 **More** 按钮打开源码样式的 Profiles 配置弹层：Add 菜单（Blank / Duplicate）、当前配置标签、配置行、悬停抽屉、内联 Rename / Delete 和创建时的下拉动画。
- 在 **BrainFreeze** 模块开启时，ClickGUI 在分类面板下方绘制源码样式的白色雪粒子层（GUI 缩放坐标 ×2 的粒子位置和尺寸、8–10 秒随机风向切换）。

### KeyStrokes

- 移植 Sigma 的 KeyStrokes HUD 布局、按键文字、按下高亮、阴影和点击涟漪动画。
- 支持 W / A / S / D、左键 / 右键。
- 默认关闭，和 Sigma 一样，需要在 ClickGUI 的 **GUI → KeyStrokes** 中开启。
- 显示时自动避开 F1 隐藏界面和 F3 调试信息。

### 全局字体

- 将 `minecraft:default` 字体替换为当前 Jello 的 Helvetica Neue Light（基础字号 9，匹配原版行高和字号观感）；聊天、F3、HUD、物品名称、菜单、世界内文字等所有使用默认字体的内容都会生效。
- 汉字使用随包附带的 HarmonyOS Sans SC Regular 回退，其他 Helvetica 未覆盖的字符再回退到原版字形。
- 本模组默认随包内置 ModernUI Lumen 3.13.0.14 文本引擎（见下节）；只有在 ModernUI 不可用时才退回以下 AWT 后备路径：Helvetica 字形由 Java2D/AWT 提供器栅格化（灰度抗锯齿、分数步进），按 2 倍过采样烘焙，再由图集 `GL_LINEAR` 线性缩小。
- AWT 后备路径下，中文回退仍使用 Minecraft 自带的 HarmonyOS TrueType 管线和线性过滤。
- AWT 后备路径保留全局默认字体的 GUI 缩放重烘焙逻辑；更换 GUI 缩放时可能短暂显示加载界面。
- 主界面版权/版本文字采用多层低透明度累积形成的软阴影，不再使用单个硬偏移阴影。
- 附魔台银河字母等显式使用 `minecraft:alt` 的特殊装饰字体保持原版。

### ModernUI 文本引擎（内置）

- SkyRat 已在 `META-INF/jars/` 内置 ModernUI Lumen 3.13.0.14（Fabric 26.4 版本），安装 SkyRat 即可获得与之前一致的 ModernUI 抗锯齿文本渲染，无需再单独安装 ModernUI。不要同时启用单独的 ModernUI jar，否则 Fabric Loader 会因重复 mod ID 报错。
- ModernUI 接管字体引擎后会忽略资源包 TTF 的 `size` 与 `oversample`，默认按其 `baseFontSize`（8 GUI 像素）渲染。`UiFont` 检测到内置的 `modernui` 后读取 `TextLayoutProcessor.sBaseFontSize`，按每个 SkyRat 字体的原始字号做姿态缩放与宽度补偿，因此主界面、ClickGUI、设置面板与 KeyStrokes 的字号层级保持不变。
- 文本选项仍由 `config/ModernUI/` 下的 `text.toml`、`client-standard.toml` 控制。内部默认/回退字体由 `[font] firstFontFamily` 和 `fallbackFontFamilyList` 决定；若 `firstFontFamily` 指向不存在的文件，ModernUI 会在日志中报 `failed to load or invalid`。
- 内置的 ModernUI Lumen jar 未做修改，按 LGPL-3.0-or-later 分发。许可文本位于 `LICENSES/ModernUI-Lumen-LGPL-3.0-or-later.txt`，源码见 [ModernUI-MC-Lumen](https://github.com/MOPELotus/ModernUI-MC-Lumen)。

## 操作

| 操作 | 效果 |
| --- | --- |
| 游戏内按右 Shift | 打开 / 关闭 ClickGUI |
| ClickGUI 中左键模块 | 切换模块开关 |
| ClickGUI 中右键模块 | 打开模块设置 |
| 点击设置面板外部 | 关闭设置面板 |
| 鼠标滚轮 | 滚动模块列表、设置或 Changelog |
| 主界面点击 Changelog | 打开更新日志 |
| Changelog 页面按 Esc | 返回主界面 |
| 主界面按 Esc | 不执行操作（和 Sigma 一致） |

## 当前范围与已知限制

本次是 **UI 移植**，没有移植模块的玩法逻辑：

- 只有 **KeyStrokes** 会在游戏内产生实际 HUD 效果；**BrainFreeze** 开启后只会在 ClickGUI 内绘制雪粒子；其余模块的开关和设置只改变界面状态。
- 模块开关、设置值和颜色/彩虹状态目前只保存在本次运行的内存中，重新启动游戏后会恢复默认值。
- 没有建模 Sigma 中按模式条件隐藏设置项的逻辑，因此部分设置面板会显示比原版更多的设置。
- Jello 音乐播放器不接入网易云或 YouTube：来源标签的内容为空，不扫描本地媒体、不显示私藏歌单、不登录网易云，也不进行搜索、封面下载、播放或音频输出。`Open Folder`、搜索框、播放/上一首/下一首、重复模式、音量和频谱按钮只提供源码外观、焦点或界面状态；窗口宽度不大于 800 或高度不大于 600 时播放器按源码逻辑隐藏。
- IRC 面板只提供本地界面，不建立连接。发送消息时沿用源码断线分支：在面板历史与本地聊天栏输出 `[IRC] Not connected to server`。
- Profiles 配置弹层只管理内存中的配置名称列表（Blank、Duplicate、Rename、Delete、选择与关闭）；不读写磁盘，不保存或切换模块/设置状态。
- 没有移植 Sigma 的模块快捷键、配置持久化/模块快照切换、JelloPortal（ViaVersion 版本选择）、Alt Manager 和 Switch 界面。
- 主界面的 Alt Manager 与 Switch 按钮目前只显示占位提示。
- Multiplayer 按钮打开原版多人游戏列表（不是 JelloPortal），Realms 按钮打开原版 Realms 界面。
- 字体设置卡片目前没有实现从自定义字体文件夹导入和切换字体，只保留界面外观；全局字体固定为 Helvetica Neue Light + HarmonyOS Sans SC 回退。
- 字体渲染默认由内置的 ModernUI Lumen 接管；如果 ModernUI 因某种原因不可用，才退回本模组自带的 AWT 实现（Helvetica 使用 AWT 抗锯齿、2 倍超采样、线性过滤和软阴影）。
- 主窗口标题栏仍由 Minecraft 控制，没有改成 Sigma 的窗口标题。

## 环境

| 组件 | 版本 |
| --- | --- |
| Minecraft | 26.4.0 |
| Fabric Loader | 0.20.1+ |
| Fabric API | 0.169.4+26.4 |
| ModernUI Lumen（内置） | 3.13.0.14 |
| Fabric Loom | 1.20.2 |
| Gradle Wrapper | 9.9.4 |
| Java | 25+ |

## 构建

需要先安装 JDK 25，并让 `JAVA_HOME` 指向它。

```powershell
.\gradlew.bat build
```

构建产物位于 `build/libs/skyrat-1.0.0.jar`，其中已包含内置的 ModernUI Lumen，发布 jar 约 34MB。

## 开发运行

```powershell
# 启动客户端
.\gradlew.bat runClient
```

Minecraft 26.1 起游戏不再混淆，因此项目使用官方 Mojang 命名，不需要 Yarn 映射。

## 项目结构

```text
src/
├─ main/
│  ├─ java/com/skyrat/SkyRat.java
│  └─ resources/
│     ├─ fabric.mod.json
│     ├─ skyrat.mixins.json               # 字体图集与字形提供器 mixin
│     ├─ META-INF/jars/                   # 内置 ModernUI Lumen 文本引擎
│     └─ assets/
│        ├─ minecraft/font/default.json   # 全局默认字体覆盖
│        └─ skyrat/
│           ├─ font/                      # Helvetica Neue + HarmonyOS Sans SC
│           ├─ textures/ui/               # 主界面、阴影、滚动条和音乐播放器素材
│           └─ ui/                        # 模块目录与 Changelog
└─ client/
   ├─ java/com/skyrat/client/
   │  ├─ SkyRatClient.java                # 按键、主界面替换、HUD 与字体重建
   │  ├─ font/                            # ModernUI 字号兼容、AWT 字形提供器与像素密度跟踪
   │  ├─ mixin/                           # 字体图集与字形提供器 mixin
   │  ├─ module/                          # 模块目录模型
   │  └─ ui/                              # 主界面、ClickGUI、设置与 HUD
   └─ resources/assets/skyrat/lang/       # 按键名称本地化
```

## 许可与致谢

本项目整体以 **GNU GPL v3** 发布，详见 [LICENSE](LICENSE)。

界面实现、交互参数、模块目录数据、字体与图片素材移植自 [SigmaClient](https://github.com/juzibujiji/SigmaClient)（GPL-3.0）。SigmaClient 的原项目与[上游 SigmaRebase](https://github.com/Sigma-Skidder-Team/SigmaRebase) 的版权归其作者所有。文本渲染默认由随包内置的 [ModernUI Lumen](https://github.com/MOPELotus/ModernUI-MC-Lumen) 3.13.0.14 提供；AWT 后备路径和字号兼容实现参考 [ModernUI](https://github.com/BloCamLimb/ModernUI) 与 ModernUI-MC，内置组件的许可信息见 `LICENSES/ModernUI-Lumen-LGPL-3.0-or-later.txt` 和 `NOTICE`。Helvetica Neue 与 HarmonyOS Sans SC 字体文件来自 SigmaClient 的字体资源，其字体本身的权利归各自权利人所有。

按键点击音效当前使用原版 `ui.button.click`，没有引入 Sigma 自定义的 MP3 点击音效。

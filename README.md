# SkyRat

SkyRat 是一个面向 **Minecraft 26.4.0** 的 Fabric 客户端模组，当前版本移植了 SigmaClient 的 Jello 界面：现代主界面、ClickGUI 以及 KeyStrokes 按键显示，并把游戏默认字体统一为当前 Jello 字体。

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
- 右下角保留 IRC 与设置按钮（当前为占位提示）。

### KeyStrokes

- 移植 Sigma 的 KeyStrokes HUD 布局、按键文字、按下高亮、阴影和点击涟漪动画。
- 支持 W / A / S / D、左键 / 右键。
- 默认关闭，和 Sigma 一样，需要在 ClickGUI 的 **GUI → KeyStrokes** 中开启。
- 显示时自动避开 F1 隐藏界面和 F3 调试信息。

### 全局字体

- 将 `minecraft:default` 字体替换为当前 Jello 的 Helvetica Neue Light（基础字号 9，匹配原版行高和字号观感）；聊天、F3、HUD、物品名称、菜单、世界内文字等所有使用默认字体的内容都会生效。
- 汉字使用随包附带的 HarmonyOS Sans SC Regular 回退，其他 Helvetica 未覆盖的字符再回退到原版字形。
- 字形图集按当前 GUI 缩放烘焙，并把 TrueType 字形步进对齐到整设备像素；避免 Minecraft 使用 NEAREST 采样时因图集缩放或小数步进产生的锯齿、断笔画和粗细不均。
- Jello 界面字体（ClickGUI、主菜单、设置面板与 KeyStrokes）为字形图集启用 **GL_LINEAR 线性过滤**，并以 2 倍过采样烘焙后再线性缩小；这与 Sigma 的 Slick `TrueTypeFont`（Java2D 栅格化 + `GL_LINEAR`，2× DPI 时切换双倍字号字体）以及其 Skija 文本渲染器“高倍烘焙后线性缩小”的思路一致。
- 更换 GUI 缩放时会自动重新烘焙字体并触发一次资源重载，期间可能出现短暂的加载界面。
- 全局默认字体保持“原生像素密度烘焙 + NEAREST 采样”，与 Sigma `CustomFont` 的全局字体方案一致；只有 Jello 界面字体图集使用线性采样。
- Sigma 源码中的 SMAA 抗锯齿只在世界渲染（`mc.world != null`）且未启用光影时生效，标题画面并不使用它；Sigma 主菜单文字看起来更柔和，来自 Slick 字体的 AWT 栅格化和线性采样。
- 附魔台银河字母等显式使用 `minecraft:alt` 的特殊装饰字体保持原版。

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

- 只有 **KeyStrokes** 会在游戏内产生实际渲染效果；其余模块的开关和设置只改变界面状态。
- 模块开关、设置值和颜色/彩虹状态目前只保存在本次运行的内存中，重新启动游戏后会恢复默认值。
- 没有建模 Sigma 中按模式条件隐藏设置项的逻辑，因此部分设置面板会显示比原版更多的设置。
- 没有移植 Sigma 的模块快捷键、配置管理/配置切换、JelloPortal（ViaVersion 版本选择）、音乐播放器、IRC 聊天面板、BrainFreeze 粒子、Alt Manager 和 Switch 界面。
- 主界面的 Alt Manager 与 Switch 按钮、ClickGUI 的 IRC 与设置按钮目前只会显示占位提示。
- Multiplayer 按钮打开原版多人游戏列表（不是 JelloPortal），Realms 按钮打开原版 Realms 界面。
- 字体设置卡片目前没有实现从自定义字体文件夹导入和切换字体，只保留界面外观；全局字体固定为 Helvetica Neue Light + HarmonyOS Sans SC 回退。
- 主窗口标题栏仍由 Minecraft 控制，没有改成 Sigma 的窗口标题。

## 环境

| 组件 | 版本 |
| --- | --- |
| Minecraft | 26.4.0 |
| Fabric Loader | 0.20.1+ |
| Fabric API | 0.169.4+26.4 |
| Fabric Loom | 1.20.2 |
| Gradle Wrapper | 9.9.4 |
| Java | 25+ |

## 构建

需要先安装 JDK 25，并让 `JAVA_HOME` 指向它。

```powershell
.\gradlew.bat build
```

构建产物位于 `build/libs/skyrat-1.0.0.jar`。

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
│     ├─ skyrat.mixins.json               # 字体图集分辨率与字形对齐 mixin
│     └─ assets/
│        ├─ minecraft/font/default.json   # 全局默认字体覆盖
│        └─ skyrat/
│           ├─ font/                      # Helvetica Neue + HarmonyOS Sans SC
│           ├─ textures/ui/               # 主界面、阴影和滚动条素材
│           └─ ui/                        # 模块目录与 Changelog
└─ client/
   ├─ java/com/skyrat/client/
   │  ├─ SkyRatClient.java                # 按键、主界面替换、HUD 与字体重建
   │  ├─ font/                            # 字体像素密度跟踪
   │  ├─ mixin/                           # 字体图集与字形步进 mixin
   │  ├─ module/                          # 模块目录模型
   │  └─ ui/                              # 主界面、ClickGUI、设置与 HUD
   └─ resources/assets/skyrat/lang/       # 按键名称本地化
```

## 许可与致谢

本项目整体以 **GNU GPL v3** 发布，详见 [LICENSE](LICENSE)。

界面实现、交互参数、模块目录数据、字体与图片素材移植自 [SigmaClient](https://github.com/juzibujiji/SigmaClient)（GPL-3.0）。SigmaClient 的原项目与[上游 SigmaRebase](https://github.com/Sigma-Skidder-Team/SigmaRebase) 的版权归其作者所有。字体渲染的按设备像素密度烘焙、NEAREST 图集和整像素字形步进思路参考了 [ModernUI](https://github.com/BloCamLimb/ModernUI) 与 ModernUI-MC；Jello 字体的 Slick AWT 栅格化、`GL_LINEAR` 线性采样、双倍字号/高倍过采样缩小以及模糊阴影字体的思路来自 SigmaClient 源码。Helvetica Neue 与 HarmonyOS Sans SC 字体文件来自 SigmaClient 的字体资源，其字体本身的权利归各自权利人所有。

按键点击音效当前使用原版 `ui.button.click`，没有引入 Sigma 自定义的 MP3 点击音效。

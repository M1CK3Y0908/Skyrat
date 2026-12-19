# SkyRat

SkyRat 是一个精确面向 **Minecraft 26.4.0** 的 Fabric 模组脚手架。当前版本只包含空的入口类，能够正常加载，但还没有任何玩法功能。

仓库地址：[M1CK3Y0908/Skyrat](https://github.com/M1CK3Y0908/Skyrat)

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

# 启动服务端
.\gradlew.bat runServer
```

## 项目结构

```text
src/
├─ main/
│  ├─ java/com/skyrat/SkyRat.java              # 通用入口（当前为空）
│  └─ resources/fabric.mod.json                # 模组元数据
└─ client/
   └─ java/com/skyrat/client/SkyRatClient.java # 客户端入口（当前为空）
```

后续添加功能时，从 `SkyRat.java` 和 `SkyRatClient.java` 开始即可。Minecraft 26.1 起游戏不再混淆，因此项目使用官方 Mojang 命名，不需要 Yarn 映射。

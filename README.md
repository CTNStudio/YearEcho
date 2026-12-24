# 年声送福 · YearEcho

本分支面向 Minecraft 26.1.2 NeoForge，以 `neo/1.21.1_dev` 的 `f6aab22` 为移植基准。包含鞭炮、礼花、引线、火箭椅、节庆装饰、年俗活动、食物和物理交互。

## 构建与验证

Java 编译目标为 JDK 25。在仓库根目录运行 `./gradlew build`，构建会执行 `verifySimulation` 并将模组 JAR 写入 `build/libs/`。单独运行 `./gradlew verifySimulation` 可检查模拟逻辑和资源。

运行游戏需安装与本版本匹配的 ParticleStorm 和 GeckoLib。依赖版本见 `gradle.properties`。

## 版本适配

使用 NeoForge 事件、数据组件与网络载荷。实体存档使用 ValueInput 和 ValueOutput，客户端通过渲染状态提交绘制。

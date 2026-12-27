## Forge 1.20.1 离线构建在 downloadLauncherManifest 失败
- 来源：工程验证
- 背景：启动 Gradle 的 JDK 与模组编译目标不同，依赖准备失败也可能发生在编译前。
- 依据：2026-12-25、27 两次离线构建均在 Minecraft Mavenizer 请求启动器清单时被拒。27 日用 JDK 21 非离线重跑，编译、资源处理与模拟验证通过。
- 失效条件：插件、启动工具链或缓存变化，或实际错误已进入 Java 编译和模拟断言。

先看最早失败的任务。本版 Gradle 使用 JDK 21，Java 工具链目标保留 17。若 Mavenizer 报 `Offline mode is enabled`，先核对 Gradle 用户目录和缓存。获准解析依赖时只对受影响的 Forge 工程重跑，三版脚本可用 `--versions 1.20.1 --online`。仅离线时保留缺口。这个失败不能推出每次都需要联网。

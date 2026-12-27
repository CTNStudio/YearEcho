# 年声送福 · YearEcho

本分支面向 Minecraft 26.1.2 NeoForge。包含鞭炮、礼花、引线、火箭椅、节庆装饰、年俗活动、食物和物理交互。`neo/1.21.1_dev` 的 `f6aab22` 是历史移植起点，当前差异按目标行为核对。

## 构建与验证

在仓库根目录使用 JDK 25 启动 Gradle 和编译。Windows 用 `.\gradlew.bat`，其他平台用 `./gradlew`。加载器、ParticleStorm 和 GeckoLib 版本见 [gradle.properties](gradle.properties)，运行依赖声明见 [neoforge.mods.toml](src/main/templates/META-INF/neoforge.mods.toml)。

- 代码和资源分别用 `compileJava`、`processResources` 核对。`build` 经 `check` 运行 `verifySimulation`。`FixtureChecks` 对[音效](SOUNDS.md)的检查覆盖事件、来源和 Ogg 文件头，未做主版的完整解码。模拟验证不能证明实际加载、画面或听感。
- 验证服务端生成可单跑 `runServerData`，查看 `build/generated/server_data/data/`，不会回写源码目录。更新生成资源用本版 `generateData`。它依赖 `runData` 和 `runServerData`，分别取客户端的 `assets/` 和服务端的 `data/` 写入 `src/generated/resources/`。1.21.1 的转换结果仅供对照。版本专属翻译见 `PortZhCnLanguageProvider` 和 `PortEnUsLanguageProvider`。
- 在 1.21.1 仓库根用 `py -BX utf8 .agents/skills/minecraft-mod-development/scripts/yearecho.py recipe --versions 26.1.2 --id lighter` 可只读核对本版 `src/generated/resources/` 下的配方与解锁引用。若改动定向配方，关注裁掉空白后的 `CraftingInput` 与网络往返。`check` 不覆盖这些行为，`recipe_sync` GameTest 只检查 `sticky_firecracker`、`waxing`、`unwaxing` 的数据包。

## 版本适配

使用 NeoForge 事件、数据组件、网络载荷与 `Identifier`。实体存档使用 `ValueInput` 和 `ValueOutput`。客户端先提取渲染状态，再通过 `SubmitNodeCollector` 提交绘制。第一人称粒子接入点和验证边界见[手部渲染经验](.ai-workflow/docs/records/decisions.md)。

## 发布

[构建脚本](build.gradle)中的 `releaseMod` 只将本版主模组 JAR 复制到 `build/release/`。前置模组另行安装。

# 年声送福 · YearEcho

本分支面向 Minecraft 1.20.1 Forge。包含鞭炮、礼花、引线、火箭椅、节庆装饰、年俗活动、食物和物理交互。`neo/1.21.1_dev` 的 `f6aab22` 是历史移植起点，当前差异按目标行为核对。

## 构建与验证

在仓库根目录用 JDK 21 启动 Gradle，Java 编译目标为 17。Windows 用 `.\gradlew.bat`，其他平台用 `./gradlew`。加载器与构建依赖见 [gradle.properties](gradle.properties) 和 [build.gradle](build.gradle)，运行时 ParticleStorm 和 GeckoLib 的兼容范围见 [mods.toml](src/main/resources/META-INF/mods.toml)。

- 代码和资源分别用 `compileJava`、`processResources` 核对。`build` 经 `check` 运行 `verifySimulation`。本版模拟验证还会读取 `renameJar` 的输出，检查发布类与 Mixin refmap。
- 进度、配方和战利品表使用复数目录。已有主版生成物可单独用 1.21.1 的 `preparePortResources` 转换，挑选本次变化。展示进度核对本版的 `YearEchoCriteriaTriggers`、翻译和条件组。
- 配方和解锁引用在 `src/generated/resources/data/yearecho/` 下的 `recipes/` 与 `advancements/recipes/`。也可在 1.21.1 仓库根用 `py -BX utf8 .agents/skills/minecraft-mod-development/scripts/yearecho.py recipe --versions 1.20.1 --id lighter` 只读查看。核对标签时沿本版 `c` 到 `forge` 的映射检查。若改动 `FixedOrientationRecipe`，静态对照和模拟都不能验证背包与工作台上偏移、镜像及图案外多放物品时的实际匹配。
- `FixtureChecks` 对[音效](SOUNDS.md)的检查覆盖事件、来源和 Ogg 文件头，未做主版的完整解码。模拟验证不能证明实际加载、画面或听感。遇到离线清单报错见[构建经验](.ai-workflow/docs/records/decisions.md)。

## 版本适配

使用 Forge 事件、SimpleChannel、物品 NBT 和 `ResourceLocation`。手持粒子由 `FirecrackerClientEvents` 更新，`ItemInHandRendererMixin` 在手部 `endBatch()` 前通过 `FirstPersonParticleManager` 绘制。手持尺寸与渐隐还要核对 `HandParticle` 和 `FirstPersonParticleRenderer`。

## 发布

`releaseMod` 将 `renameJar` 的主模组 JAR 复制到 `build/release/`。前置模组另行安装。

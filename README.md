# 年声送福 · YearEcho

本分支面向 Minecraft 1.20.1 Forge。包含鞭炮、礼花、引线、火箭椅、节庆装饰、年俗活动、食物和物理交互。`neo/1.21.1_dev` 的 `f6aab22` 是历史移植起点，当前差异按目标行为核对。

## 乡村炉灶与外部烹煮配方

把 [hearth 示例包](examples/hearth) 整个文件夹放入世界的 `datapacks/`，启用后执行 `/reload`。示例仅供数据包作者使用，模组本身不自动加入这道菜。模组作者可把同样的 `data/` 目录放入资源根目录。

示例文件 [fish.json](examples/hearth/data/example/recipes/fish.json) 的资源 ID 是 `example:fish`。把 `example` 换成作者自己的命名空间即可。JSON 的 `type` 填 `c:cooking` 或 `yearecho:cooking`，只需一份，换写法时仅改这一项。两者均由年声送福注册对应的序列化器和同名运行时配方类型，使用相同的字段与烹煮规则。`c:cooking` 是本项目提出的公共约定，尚非加载器内置标准。客户端和服务端都需安装年声送福。外部作者只提供数据，不要重复注册；另一个提供方占用相同注册键可能导致加载失败。

`ingredients` 为 1 至 6 个无序物品 ID 或 `#命名空间:标签` 字符串，每项一件，重复项需重复投料。可选的 `container` 另占一件，写法相同。输入必须恰好匹配，食材与容器均会消耗，按各物品的合成余物规则返还空桶等物品。`result` 为物品 ID，`count` 默认为 1，最大为 99 且不得超过物品堆叠上限。`time` 为 1 至 72000 游戏刻。

空手右击开盖，每次手持一件材料右击投料。示例用一条生鳕鱼、一桶奶和一个碗。空手合盖，用打火石点火，40 刻后开盖，空手逐次取出两条熟鳕鱼和一个空桶。成品和余物取完前不能再投料。开盖或潜行空手熄火会暂停，熄火开盖后潜行空手可逐件退料。拆除会掉出炉内物品。

同资源 ID 按数据包优先级覆盖。不同 ID 同时匹配时，先选 `c:cooking`，再选 `yearecho:cooking`，同类型按完整资源 ID 字符串升序取第一条，每批只结算一次。服务端按当前加载的配方处理，切换类型且内容相同时保留进度。开火合盖后若配方消失或内容变化，清除旧进度，已有成品不重算。

## 构建与验证

在仓库根目录用 JDK 21 启动 Gradle，Java 编译目标为 17。Windows 用 `.\gradlew.bat`，其他平台用 `./gradlew`。加载器与构建依赖见 [gradle.properties](gradle.properties) 和 [build.gradle](build.gradle)，运行时 ParticleStorm 和 GeckoLib 的兼容范围见 [mods.toml](src/main/resources/META-INF/mods.toml)。

- 代码和资源分别用 `compileJava`、`processResources` 核对。`build` 经 `check` 运行 `verifySimulation`。本版模拟验证还会读取 `renameJar` 的输出，检查发布类与 Mixin refmap。
- 进度、配方和战利品表使用复数目录。已有主版生成物可单独用 1.21.1 的 `preparePortResources` 转换，挑选本次变化。展示进度核对本版的 `YearEchoCriteriaTriggers`、翻译和条件组。
- 配方和解锁引用在 `src/generated/resources/data/yearecho/` 下的 `recipes/` 与 `advancements/recipes/`。也可在 1.21.1 仓库根用 `py -BX utf8 .agents/skills/minecraft-mod-development/scripts/yearecho.py recipe --versions 1.20.1 --id lighter` 只读查看。核对标签时沿本版 `c` 到 `forge` 的映射检查。若改动 `FixedOrientationRecipe`，静态对照和模拟都不能验证背包与工作台上偏移、镜像及图案外多放物品时的实际匹配。
- `FixtureChecks` 对[音效](SOUNDS.md)的检查覆盖事件、来源和 Ogg 文件头，未做主版的完整解码。模拟验证不能证明实际加载、画面或听感。遇到离线清单报错见[构建经验](.ai-workflow/docs/records/decisions.md)。

## 版本适配

使用 Forge 事件、SimpleChannel、物品 NBT 和 `ResourceLocation`。手持粒子由 `FirecrackerClientEvents` 更新，`ItemInHandRendererMixin` 在手部 `endBatch()` 前通过 `FirstPersonParticleManager` 绘制。手持尺寸与渐隐还要核对 `HandParticle` 和 `FirstPersonParticleRenderer`。

## 发布

运行 `.\gradlew.bat releaseMod`，在 `build/release/` 生成同名的独立 JAR 和 ZIP，文件名主体为 `1.20.1-Forge-<mod_version>-<yyyyMMdd-HHmmss>`。同时运行模拟检查可用 `.\gradlew.bat build releaseMod`。

独立 JAR 来自生产重映射任务 `renameJar`，使用时需另装前置。ZIP 根目录含[安装注意事项](src/release/安装注意事项.txt)，`mods/` 内仅含同一主包和 Forge 版 ParticleStorm 1.8.2、GeckoLib 4.8.4（CurseForge 文件 8285794）。

`verifyReleaseDependencies` 可单独核对两个 Maven 原始制品的文件名和 SHA-256。升级前置时应核对新制品的加载器和版本，同步更新依赖声明、校验值、安装说明和发行清单。

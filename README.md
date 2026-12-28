# 年声送福 · YearEcho

本分支面向 Minecraft 26.1.2 NeoForge。包含鞭炮、礼花、引线、火箭椅、节庆装饰、年俗活动、食物和物理交互。`neo/1.21.1_dev` 的 `f6aab22` 是历史移植起点，当前差异按目标行为核对。

## 乡村炉灶与外部烹煮配方

把 [hearth 示例包](examples/hearth) 整个文件夹放入世界的 `datapacks/`，启用后执行 `/reload`。示例仅供数据包作者使用，模组本身不自动加入这道菜。模组作者可把同样的 `data/` 目录放入资源根目录。

示例文件 [fish.json](examples/hearth/data/example/recipe/fish.json) 的资源 ID 是 `example:fish`。把 `example` 换成作者自己的命名空间即可。JSON 的 `type` 填 `c:cooking` 或 `yearecho:cooking`，只需一份，换写法时仅改这一项。两者均由年声送福注册对应的序列化器和同名运行时配方类型，使用相同的字段与烹煮规则。`c:cooking` 是本项目提出的公共约定，尚非加载器内置标准。客户端和服务端都需安装年声送福。外部作者只提供数据，不要重复注册；另一个提供方占用相同注册键可能导致加载失败。

`ingredients` 为 1 至 6 个无序物品 ID 或 `#命名空间:标签` 字符串，每项一件，重复项需重复投料。可选的 `container` 另占一件，写法相同。输入必须恰好匹配，食材与容器均会消耗，按各物品的合成余物规则返还空桶等物品。`result` 为物品 ID，`count` 默认为 1，最大为 99 且不得超过物品堆叠上限。`time` 为 1 至 72000 游戏刻。

空手右击开盖，每次手持一件材料右击投料。示例用一条生鳕鱼、一桶奶和一个碗。空手合盖，用打火石点火，40 刻后开盖，空手逐次取出两条熟鳕鱼和一个空桶。成品和余物取完前不能再投料。开盖或潜行空手熄火会暂停，熄火开盖后潜行空手可逐件退料。拆除会掉出炉内物品。

同资源 ID 按数据包优先级覆盖。不同 ID 同时匹配时，先选 `c:cooking`，再选 `yearecho:cooking`，同类型按完整资源 ID 字符串升序取第一条，每批只结算一次。服务端按当前加载的配方处理，切换类型且内容相同时保留进度。开火合盖后若配方消失或内容变化，清除旧进度，已有成品不重算。

## 构建与验证

在仓库根目录使用 JDK 25 启动 Gradle 和编译。Windows 用 `.\gradlew.bat`，其他平台用 `./gradlew`。加载器、ParticleStorm 和 GeckoLib 版本见 [gradle.properties](gradle.properties)，运行依赖声明见 [neoforge.mods.toml](src/main/templates/META-INF/neoforge.mods.toml)。

- 代码和资源分别用 `compileJava`、`processResources` 核对。`build` 经 `check` 运行 `verifySimulation`。`FixtureChecks` 对[音效](SOUNDS.md)的检查覆盖事件、来源和 Ogg 文件头，未做主版的完整解码。模拟验证不能证明实际加载、画面或听感。
- 验证服务端生成可单跑 `runServerData`，查看 `build/generated/server_data/data/`，不会回写源码目录。更新生成资源用本版 `generateData`。它依赖 `runData` 和 `runServerData`，分别取客户端的 `assets/` 和服务端的 `data/` 写入 `src/generated/resources/`。1.21.1 的转换结果仅供对照。版本专属翻译见 `PortZhCnLanguageProvider` 和 `PortEnUsLanguageProvider`。
- 在 1.21.1 仓库根用 `py -BX utf8 .agents/skills/minecraft-mod-development/scripts/yearecho.py recipe --versions 26.1.2 --id lighter` 可只读核对本版 `src/generated/resources/` 下的配方与解锁引用。若改动定向配方，关注裁掉空白后的 `CraftingInput` 与网络往返。`check` 不覆盖这些行为，`recipe_sync` GameTest 检查 `sky_monkey`、`sticky_firecracker`、`waxing`、`unwaxing` 的数据包。

## 版本适配

使用 NeoForge 事件、数据组件、网络载荷与 `Identifier`。实体存档使用 `ValueInput` 和 `ValueOutput`。客户端先提取渲染状态，再通过 `SubmitNodeCollector` 提交绘制。第一人称粒子接入点和验证边界见[手部渲染经验](.ai-workflow/docs/records/decisions.md)。

## 发布

使用 JDK 25 在仓库根目录运行 `.\gradlew.bat releaseMod`（其他平台用 `./gradlew releaseMod`）。[构建脚本](build.gradle)在 `build/release/` 生成同名、同时间戳的独立 JAR 和 ZIP。可用 `-PbuildTimestamp=yyyyMMdd-HHmmss` 指定时间戳。

已有兼容前置时只安装独立 JAR。完整安装请按 [安装注意事项](gradle/安装注意事项.txt) 将 ZIP 中 `mods/` 下的主模组、ParticleStorm 和 GeckoLib 放入游戏模组目录。两个前置来自本版运行依赖，版本见 [gradle.properties](gradle.properties)。

窜天猴由一根木棍和一枚烟花火箭无序合成 4 个，保留飞行时长、烟花星和有效编排。空星使用红黄礼花。模型和贴图作者为小希 Xiris。

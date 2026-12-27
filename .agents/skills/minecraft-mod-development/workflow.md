# 三版 Java 开发与验证

在 1.21.1 仓库根目录执行以下示例。`$tools` 指向 `.agents/skills/minecraft-mod-development/scripts`。脚本用 Python 3.10+ 标准库，按同级目录名和 `gradle.properties` 定位三个独立仓库。它们不处理基岩版。

| 工程 | 启动 Gradle / 编译目标 | 适配依据 |
|---|---|---|
| 1.21.1 NeoForge | 21 / 21 | 共用行为基准，`ResourceLocation`、数据组件、单数数据目录 |
| 1.20.1 Forge | 21 / 17 | Forge 事件、SimpleChannel、NBT、`ResourceLocation`、复数数据目录 |
| 26.1.2 NeoForge | 25 / 25 | `Identifier`、`ValueInput` / `ValueOutput`、渲染状态提取、独立 `generateData` |

## 按影响选验证

选择或追加命令时，结合已有结果和失败后果，判断它能排除的疑点是否值得连带运行、写入或等待。当前产物足以回答的问题无须重跑生成器。若同一输入还可能被别的模块处理，或产物与运行结果矛盾，就追到实际消费者。按需选用下列入口，指定验收、同步共用逻辑后的各端模拟、提交门禁和发布约定仍按原要求执行。

```powershell
$tools = '.agents/skills/minecraft-mod-development/scripts'
py -BX utf8 "$tools/yearecho.py" status
py -BX utf8 "$tools/yearecho.py" advancement --versions 1.21.1 --id mischief --any-of shatter_fragile chest_prank
py -BX utf8 "$tools/yearecho.py" compile --versions 1.20.1 --dry-run
py -BX utf8 "$tools/yearecho.py" data --versions 26.1.2 --dry-run
py -BX utf8 "$tools/yearecho.py" check --versions 1.21.1 --dry-run
py -BX utf8 "$tools/yearecho.py" test --case recipe_sync --dry-run
```

- 默认 `status` 每版最多显示 10 项变更，只在指定源码和文档范围检查相对 HEAD 的空白。交付前另核对各仓实际暂存差异。
- `advancement` 适用于有展示字段的进度，静态核对条件组、`YearEchoCriteriaTriggers` 源码和双语标题及描述。`--any-of` 要求唯一一组“或”条件与参数完全一致。游戏内解锁另需触发证据。
- `compile` 请求 `compileJava`，默认三版并行，单端可指定 `--versions`。资源处理可在目标仓用 `processResources`，它不验证合成行为。
- `data` 默认并行运行两版 NeoForge，写各自的 `src/generated/resources/`。先核对并行任务与未提交内容。1.21.1 的 `runData` 用 `--all`，包括配方、标签、语言和模型。脚本随后运行 `preparePortResources`。已有可信的主版产物时可单独运行后者，重建 `build/port-resources/` 下两版转换结果，不写移植仓。26.1.2 单跑 `runServerData` 可在 `build/generated/server_data/data/` 查看服务端结果，`generateData` 还会运行客户端 `runData`，将两边的 `data/` 和 `assets/` 复制到生成资源目录。
- `check` 需指定版本。`build` 经 `check` 自动运行 `verifySimulation`，同一条件下可复用该结果。直接选模拟仍运行整套 `SimulationChecks`，涵盖物理、音效、Mixin 等，Forge 还使用 `renameJar`。没有逐条合成或网络往返断言，见[验证依据](../../../.ai-workflow/docs/standards/README.md#验证能说明什么)。
- `test` 调用 `runGameTestServer`，与 `check` 分开。26.1.2 可用 `--case` 指定单个不带命名空间的注册 ID。其余版本只能用 `--versions` 选整套，不能把单例请求自动扩大。脚本会分配测试目录，Forge 任务还会生成新测试世界。授权不含建世界时只查看命令。验收时核对隔离目录、实际命中的测试、非零通过数和最终结果。

脚本的 `--dry-run` 预览参数和已知联动，不解析 Gradle 任务图。执行时默认 Gradle 离线，可用 `YEARECHO_JAVA_21`、`YEARECHO_JAVA_25` 指定 JDK。先核对 Wrapper、缓存和工具链。若 Forge 的 Mavenizer 在 `downloadLauncherManifest` 报离线限制，按本版记录核对缓存，只有获准解析依赖时才对受影响版本用 `--online`。日志在各自 `build/yearecho-flow/`。复查本次任务和进程结果，不能仅凭日志存在判定通过。

## 配方与相邻模块

只需核对已生成的配方时，可读指定版本和 ID，不触发 Gradle、跨仓同步或文件写入。

```powershell
py -BX utf8 "$tools/yearecho.py" recipe --versions 1.21.1 --id lighter
py -BX utf8 "$tools/yearecho.py" recipe --versions 1.21.1 1.20.1 26.1.2 --id firecracker_two_stage --id white_fuse
```

`recipe` 读取各仓 `src/generated/resources/`，显示类型、有序布局或保留重复项的无序用料、产物 ID 与数量，核对解锁进度的配方条件和奖励指向。多版时比较这些配方字段。仅支持普通有序、无序及 `fixed_orientation`。三端一致仍可能同错或过期，须对照需求和生成源。标签不展开，解锁时机、实际匹配和网络传输未验证。26.1.2 的 `recipe_sync` GameTest 只检查黏附鞭炮、上蜡和除蜡的数据包，未覆盖定向配方。

只核实某配方的产量是否对齐时，生成源差异和对应产物通常就够了。若改了纸和火药的布局，二踢脚、白色引线和原版火箭可能争用同一组输入，值得用真实匹配器验证背包、工作台中的偏移和镜像。若改了共享序列化路径，追到使用它的配方和网络往返。[当时从 19 条扩到 83 条](../../../.ai-workflow/docs/records/decisions.md#定向配方的镜像与原版烟花火箭冲突)增加了参与匹配与编解码的配方，摆放样本未变。是否扩大取决于哪些配方可能互相影响。

主版 `runData` 曾因语言生成器重复键中断，[共用内容比较](../../../README.md#三个-java-版本共用的代码)曾因工具未识别古筝注册而报错。两处已修正。`sync_shared.py` 即使只传一个目标也涉及多个注册表、共用代码、资源和翻译，不比较配方 JSON。遇到类似报错，区分生成受阻、共享注册不一致和工具误判。能独立核实的部分继续验证，注明受阻的验收项，不顺带改动无关模块。

## 选择移植入口

先区分维护范围和实际写入目标。授权限定单个文件或单端时，不运行会覆盖其他内容的批量写入。

- **已登记的共用文件、方法及资源**按[同步工具与基线](../../../README.md#三个-java-版本共用的代码)核对。只在 1.20.1 与 26.1.2 之间共用的 `pair` 从 Forge 维护。方法重载、旧名称和跨端目录差异见[验证记录](../../../.ai-workflow/docs/records/README.md)。
- **未登记的同构片段**可用 [ports.py](scripts/ports.py)。修改主版前对 Java 根包下的相对路径做 `capture`，修改后用同一路径做 `source`。快照存于主版 `build/yearecho-flow/`，重复采集会更新基线。无快照、目标已变、删除或上下文歧义时按版本人工核对。`adapt` 仍把部分 `YearEcho*` 改成 `Mod*`、把 `YearEcho.id` 改成 `YearEcho.identifier`，可能选错文件或生成错误调用。三版都使用 `YearEchoItems`、`YearEchoCriteriaTriggers` 和 `YearEcho.id`。先核对目标路径、包、签名和调用点。
- **Forge 转换资源**用 `resource` 选单个已有的转换路径，先确认对应主版输入与本次生成结果。转换文件时间早于源文件时会拒绝输出。语言文件需指定精确键。`source` 和 `resource` 仅输出补丁，审查完整差异后在三仓公共父目录按授权应用，不直接把输出交给命令解释器。

```powershell
py -BX utf8 "$tools/ports.py" capture client/decoration/SparklerHand.java
# 修改主版后再用 source 检查增量。平台专有渲染调用须单独处理。
py -BX utf8 "$tools/ports.py" source client/decoration/SparklerHand.java --versions 26.1.2
py -BX utf8 "$tools/ports.py" resource data/yearecho/advancements/mischief.json
# 语言转换结果须与生成源同步。仅选择本次变更的键。
py -BX utf8 "$tools/ports.py" resource assets/yearecho/lang/zh_cn.json --keys advancements.yearecho.mischief.title advancements.yearecho.mischief.description
```

## 手写模型和定位器

[Sync-Models.ps1](scripts/Sync-Models.ps1)按当前工作树同时处理两个目标仓。先以 `-WhatIf` 核对源文件和目标路径，再决定哪些变化可以同步。生成模型走数据生成流程，自定义加载器按目标格式处理。

```powershell
& "$tools/Sync-Models.ps1" -Model firework_tube_long -WhatIf
py -BX utf8 "$tools/firework_locators.py" --check
```

- 手写模型路径相对于 `models/`。脚本跟随引用的本模组贴图、`.png.mcmeta` 和手写父模型。GeckoLib 可用 `geo/entity/firework/tube/long` 等路径或脚本列出的别名。`-Texture` 和 `-Animation` 使用各自目录下不带扩展名的路径。`-All` 会枚举全部手写模型。
- 先对照 `ModGeoResources`、实际加载者与 [shared_assets.json](../../../tools/shared_assets.json)。脚本沿用部分旧路径，普通鞭炮仍查 `textures/geo/entity/firecracker/match.png`，主版现为 `textures/entity/firecracker/match.png`。礼花架主版的 `models/block/firework/` 在移植版是 `models/block/`。预览成功也要核实是否遗漏贴图、动画或指向无人加载的新路径，避免整目录覆盖。
- 26.1.2 的 GeckoLib 模型和动画分别进 `geckolib/models/`、`geckolib/animations/`，后缀为 `.json`。转换器仅对带定位点的顶层骨骼加无位移父根，保留原名与绑定，以适配当前 GeckoLib。手工读取的几何文件按实际消费者定位。
- 烟花模型使用 `root` 根骨骼和唯一 `spark`，礼花筒发射口从 `launch_01` 连续编号。挂鞭自下而上按 `layer_01` 分层，`cracker_01` 对应同号 `burst_01`，编号按燃放次序排列。鞭炮与擦炮共用 `firecracker/normal` 几何，贴图独立。保留局部坐标、父级和旋转。
- 修改定位器时，[firework_locators.py](scripts/firework_locators.py)按模型和父级变换生成主版 `firework_locators.json`。`--check` 只比对。模型脚本处理烟花路径时会调用它，实际写入前核对三版目标和本次授权。炮节数量、主体尺寸、朝向或挂点变化时，连同碰撞、渲染、粒子与验证用例复核。

## 腾讯文档同表批处理

遵守[策划表前置约定](../../../AGENTS.md#强制协作约定)。[sheet_batch.py](scripts/sheet_batch.py) 需传入当前会话已核实的腾讯文档同步调用函数，自身不建立连接。没有适配器时直接使用原生 MCP。

`SheetBatch(call).update(sheet, changes)` 默认预览。`changes` 按记录 ID 提供预期身份和字段的新旧文本。仅支持已有行的 Java 平台列和指定规则文本，每批最多 100 个待写记录。核对表、身份、字段类型和旧值后，在授权内用同一实例传 `apply=True`。相同内容不写，更新后分页回读并核对身份、负责人、勾选项及目标值。冲突或异常先复核现状，避免盲目重试或回滚。新增记录、富文本和其他字段另按团队流程处理。

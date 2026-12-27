# 年声送福 · YearEcho

CTNStudio 的 Minecraft 春节模组。本分支 `neo/1.21.1_dev` 面向 Minecraft Java 1.21.1，使用 NeoForge 21.1.268 和 JDK 21。

## 基础鞭炮

在创造栏打开「年声送福」页，首项就是小鞭炮。

一手持鞭炮，另一手持火把，对空使用即可点燃一枚。普通引信持续 100 个游戏刻，物品图标上的条显示余量。按 Q 丢出后可被漏斗吸取；按住使用键蓄力、松手投掷；潜行对方块使用可放置。换手、投出或入箱时沿用点燃时的截止刻。

## 鞭炮碎纸与扫把

鞭炮、擦炮和挂鞭在陆上炸响时，红纸屑会翻滚飘落，落在地面、台阶或地毯上。附近再次爆响能把纸屑掀起。纸屑从首次落地起保留一分钟（1200 游戏刻），再次飘起沿用原来的消失时间。接触火、灵魂火或熔岩时，纸屑会提前消失。

在工作台的上两行各放一根居中的木棍，底行放满三个小麦，合成一把扫把。拿扫把对地面按住使用键左右横扫，潜行向内聚拢。按住 Ctrl 滚轮调整范围。副手拿簸箕可配合扫把，潜行右键可放下簸箕，空手右键取回。碎纸和散料进入簸箕后立即消失。粒子设置为「最少」时跳过碎纸效果。

## 客户端雪沙

主手拿雪沙铲，副手拿雪、沙、沙砾或混凝土粉末作为可重复使用的样本。按住 Ctrl 滚轮调量，长按右键撒料，潜行细撒，左键抛撒。铁盆右键正放，潜行右键倒扣，瞄准鞭炮附近可自动对准。空手右键回正，潜行空手右键拿起。只有实体铁盆能承接散料，拿起后不保留内容物。附近玩家共享操作，客户端模拟散料，返回或中途加入时从区域摘要恢复大致堆形。

## 开发

- Java 根包和 Gradle 发布组均为 `top.ctnstudio.yearecho`，注册和资源命名空间为 `yearecho`。客户端使用 ParticleStorm 播放闪光、火星等特效，并独立模拟碎红纸。开发和可选依赖见[构建脚本](build.gradle)。
- 在仓库根运行 `.\gradlew.bat compileJava` 检查编译，`processResources` 处理资源。macOS 或 Linux 用 `./gradlew`。`check` 会运行 `verifySimulation`，覆盖引信到期索引、组合碰撞、声源资源、手持投影与类路径上的 Mixin 目标等。可选目标缺失会单独提示。实机加载、GameTest、画面和听感需要相应证据，见[工程与验证](.ai-workflow/docs/standards/README.md)。
- `runData` 会同时生成配方、模型、语言、图集等资源。核对现有配方和解锁引用可用[按 ID 只读比较](.agents/skills/minecraft-mod-development/workflow.md#配方与相邻模块)。修改匹配规则或序列化器时，单看 JSON 或运行 `check` 无法验证实际摆放和网络往返。ParticleStorm 粒子定义在 `src/main/resources/assets/yearecho/particle_definitions/` 手写维护。IDEA 遇到 `fml_loader` 重名时见[数据生成与 FML 模块冲突](.ai-workflow/docs/standards/README.md#数据生成与-fml-模块冲突)。
- 需要移植生成资源时，用 `preparePortResources` 将当前生成结果转换至 `build/port-resources/1.20.1` 和 `build/port-resources/26.1.2`，只在输出目录清理过期 JSON。Forge 核对后按需同步，26.1.2 使用目标仓的 `generateData`，转换结果仅供对照。转换任务不写其他仓库，也不复制手工模型、贴图或动画。
- [项目协作和发布](AGENTS.md) · [三版工作流](.agents/skills/minecraft-mod-development/workflow.md) · [烟花与鞭炮音效](SOUNDS.md)

### 三个 Java 版本共用的代码

物理求解、碰撞、材质、运动调度、黏附锚点、休眠和爆炸响应以 1.21.1 为准。移植时先检查 `api/physics` 下的 `PhysicsWorld`、`PhysicsEntities` 和 `PhysicsTags`，分别处理世界与爆炸查询、实体交互和存档读写。为减少无效包装，稳定的向量与包围盒运算直接使用 Minecraft 类型。移植时更新旧调用方，不为旧接口保留兼容层。实体生命周期、同步数据和 Mixin 仍需按目标版本检查。三个版本的 `verifySimulation` 都运行共用的 `PhysicsChecks`，覆盖墙角碰撞、复合碰撞体、射线、绳索、休眠判定、挂鞭与大地红。

火箭椅控制与引擎、铁盆倒扣与道具回正、簸箕清除、物品操作提示、引信计时与调度、连锁点燃、爆炸伤害与击退及相关模拟检查，以本分支为维护入口。各分支保留完整源码，可独立构建。按键读取、网络发送、相机事件、碰撞 API、物品数据读写、手持物天气采样、爆炸事件与伤害提交等版本差异留在各自的调用方。

在 1.21.1 仓库根目录运行以下只读比较，可只传一个目标目录。选择目标只缩小版本范围，仍会核对古筝等乐器注册、共用方法、资源和翻译。配方序列化器注册在比较范围内，生成的配方和解锁进度另行核对。默认模式报告待同步差异时返回 1。若报注册不一致、方法缺失或重载，比较可能提前终止，不能据此判断其余文件已对齐。具体限制见[移植排查记录](.ai-workflow/docs/records/README.md)。

```powershell
py -B -X utf8 tools/sync_shared.py ../YearEcho_1.20.1_Forge ../YearEcho_26.1.2_NeoForge
```

先确认各目标对应的共用内容与主版基线一致，用 `$base = git rev-parse HEAD` 记录修改前的主版提交。改动共用文案时同时更新中英文语言生成器和生成资源。`--apply-from` 读取当前工作树，可能涉及清单中的所有差异。只在确认写入范围和授权后执行。

```powershell
py -B -X utf8 tools/sync_shared.py --apply-from $base ../YearEcho_1.20.1_Forge ../YearEcho_26.1.2_NeoForge
```

[tools/shared_assets.json](tools/shared_assets.json) 以 1.21.1 为键，两个目标路径依次对应 1.20.1、26.1.2。新增映射前核对实际内容，已有映射也可能因版本分化而失效，例如[民乐合入后的音效定义](.ai-workflow/docs/records/decisions.md#民乐音效与共用资源清单的版本差异)。中英文按键合并，保留目标独有翻译。26.1.2 的额外条目由 `PortZhCnLanguageProvider` 和 `PortEnUsLanguageProvider` 提供。配方、战利品、进度等格式不同的资源仍经 `preparePortResources` 和目标端 DataGen 处理。

默认只读检查还会比较方块、物品、实体、方块实体、音效和配方序列化器的注册字段与路径，并核对创造栏对物品字段的引用。随方块注册的物品使用对应的方块路径。各端保留自己的注册调用，新增内容后请同步修改这些调用，再运行只读检查。

乐器物品按枚举参数取小写 ID，例如 `instrument(InstrumentType.GUZHENG)` 注册为 `guzheng`。公开的音效列表按 `registerScale` 的音区和音符顺序或 `List.of` 中的注册顺序逐项比较。改动 `InstrumentType.id()` 或音阶生成方式时，同时检查 `tools/sync_shared.py` 和 `tools/test_sync_shared.py`。礼花的私有连发音效列表仍需单独核对。中英文生成器直接声明的翻译键重复时，脚本会报告文件和键名。

`tools/sync_shared.py` 中的 `PAIR` 文件和方法清单中的 `pair` 组只在 1.20.1 与 26.1.2 之间共用，以 1.20.1 为维护入口。传入两个目标即可一起检查。单独分发这组文件时，将 `--apply-from` 换为 `--pair-from`，基线使用 1.20.1 的修改前提交。这不会改动 1.21.1 或其他文件。

[tools/shared_methods.json](tools/shared_methods.json) 用于登记保留平台差异的类中已核对相同的方法。`all` 使用 1.21.1 向两端分发，`1.20.1`、`26.1.2` 只分发给指定版本，`pair` 仅在 1.20.1 和 26.1.2 之间分发。修改名称、重载、注解或导入时，需逐端检查并更新清单。工具按类的第一层、单个制表符缩进和唯一方法名定位声明及方法体，不复制上方的注解、字段或其他平台方法。使用 `py -B -X utf8 tools/test_sync_shared.py` 验证同步工具。

若目标内容已偏离基线，或待写文件有未提交改动，先核对差异。同步共用逻辑后复查各目标的 Git 差异，分别运行 `verifySimulation` 和提交检查。工具不会暂存、提交或推送。

## 许可

秦琼门画、尉迟恭门画贴图作者：壹無贰隨。

旧版金元宝和铜钱物品图标由壹無贰隨、星零大队长制作。现用的铜钱和铁盆物品图标由星零大队长绘制。

本批物品图标由零星大队长、果冻龙、琉雨共同制作，包含鞭炮、大鞭炮、擦炮、摔炮、大地红、挂鞭、二踢脚、窜天猴、礼花、大礼花、长筒礼花、仙女棒、打火机、绿黄红白四色引线、红包（封好与开封）、金元宝和小孩压岁钱。

铁盆模型与 64×64 实体贴图由零星大队长制作。

整鱼模型由小希制作。

项目原创代码采用 MIT 许可，原创美术与音频资源保留所有权利（详见 [LICENSE](LICENSE)）。

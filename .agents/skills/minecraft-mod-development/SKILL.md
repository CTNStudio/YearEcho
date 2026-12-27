---
name: minecraft-mod-development
description: 在年声送福 YearEcho 1.21.1 NeoForge 开发或排查模组、资源、手持粒子和音效，或从该项目对照三个 Java 版。仅处理其他版本时先读目标仓的 AGENTS.md。
---

# 年声送福 · 主版开发

先核对目标分支、[构建参数](../../../gradle.properties)、[构建任务](../../../build.gradle)、[Gradle Wrapper](../../../gradle/wrapper/gradle-wrapper.properties) 和[模组元数据](../../../src/main/templates/META-INF/neoforge.mods.toml)。策划表前置、第一人称粒子四端交付和发布包遵守[项目约定](../../../AGENTS.md)。

## 按任务定位

- 本版加载器问题查 `minecraft-modder-neoforge`，文件与构建查 `mc-mod-operations`，跨 Forge 对照查 `minecraft-modding`。以本版依赖和调用点核实接口。
- [三版工作流](workflow.md#按影响选验证)区分静态核对、生成、模拟与实机的覆盖和代价。[配方示例](workflow.md#配方与相邻模块)说明何时只读指定 ID，何时追到其他模块。共用代码先看[同步清单与基线](../../../README.md#三个-java-版本共用的代码)。目标端独有的事件、渲染和存档适配在目标仓核对。
- 手持粒子、引信声源和画面验收查[工程与验证](../../../.ai-workflow/docs/standards/README.md)。[项目记录](../../../.ai-workflow/docs/records/README.md)保留有条件的排查经验，不新增门禁。
- 事件追注册、触发和接收，资源看生成源与实际加载者。执行前和遇到旁支报错时，判断它能否改变交付结论。按证据复用或扩大已有检查，只有关键疑问仍无合适入口时才考虑补轻量专项。安装、联网、构建、DataGen、IDE 同步和发布按任务授权执行。客户端与 GameTest 须有明确授权，遵守已有授权和当前停点。

## 本版实现约定

- 玩法状态由服务端裁定。按类型和运行边界分包，再按内容族分组，如 `world.block.firecracker`、`common.gameplay.firecracker.fuse`。公共类不得依赖客户端类型。
- 自动订阅按功能域放到 `events`，客户端入口放到 `events.client` 并限定 `Dist.CLIENT`。本版 FML 按事件是否实现 `IModBusEvent` 选择总线，省略 `bus` 参数。同一物理端、总线与事件类型使用唯一入口，业务由入口委托。
- 优先复用 `registry` 下的延迟注册。独立注册项在各自声明处定名，调用方直接用 holder 或注册回调的 ID，避免跨注册类型共用名称常量。块物品从块 holder 的 `getId()` 派生名称，在注册 supplier 内延迟调用 `get()`。
- `YearEcho.MOD_ID` 是命名空间常量。公共资源 ID 按类型放在 `common.resource`，由运行时和 DataGen 共用。网络协议 ID 在对应载荷声明处独立定义。要同步的 `DataComponentType` 显式配置 `networkSynchronized` 和相应 `StreamCodec`。
- `data.ModDataGenerators` 按 `includeClient()`、`includeServer()` 分派生成器。`data.client` 管模型、图集和语言，`data.server` 管配方、战利品、进度和标签。生成物写入 `src/generated/resources/`，排除生成缓存。方块模型的 `element()` 要配置 `allFaces(...)` 或 `face(...)`。手写模型、动画、着色器、粒子定义、贴图、音频、加载器与 Mixin 元数据按实际源文件维护。
- Java 类型用 `import` 引入，可空签名统一用 JetBrains `@Nullable`。需要扩展内部状态和行为时优先普通 `final class`，已有不可变载荷保留合适的 `record` 契约。方块、物品交互按状态是否改变返回结果，避免重复空摆手。带构造参数的方块配套完整 `MapCodec`。

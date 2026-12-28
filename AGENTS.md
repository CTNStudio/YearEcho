# 年声送福 · 1.21.1 NeoForge

开发、维护或排查本版模组和资源时，读[项目技能](.agents/skills/minecraft-mod-development/SKILL.md)。三版 Java 共用行为以本版为基准，版本问题在对应工程核实。过程材料按日期分类，历史交接不继承授权。[项目经验](.ai-workflow/docs/records/README.md)供定位和复核，当前实现或新证据可以推翻旧结论。

选用或追加[验证任务](.agents/skills/minecraft-mod-development/workflow.md#按影响选验证)时，先看哪些结果会改变交付判断。核对配方未必需要连带生成语言、比较乐器注册或运行物理模拟。若共享注册、序列化或输入冲突可能波及其他模块，主动验证受影响的路径。指定验收、同步后的检查和提交门禁照常执行。

## 强制协作约定

《年声送福》已获授权的实施任务涉及玩法机制、模型等资源、物品、方块、实体、配方或进度成就等变更，需同步策划时，默认包含实施前更新直接相关的腾讯策划主表及对应副表并回读核验。移植也先核对，只补缺项、改变化字段，一致不重写。无需另行申请、提醒或例行汇报。只读、讨论、明确免同步时不写表，其他停点照旧。仅遇超范围、实质冲突或阻断时说明并暂停受影响部分。授权不扩展至其他项目、无关表、删除或发布。

## 跨版本第一人称粒子规则

第一人称粒子只在物品和手臂渲染阶段提交，禁止在世界路径重复发射同一效果。第三人称及飞行、爆炸等世界效果保留各自入口。

新增带第一人称粒子的物品须同步交付 1.20.1、1.21.1、26.1.2 与网易基岩版。按授权逐端实施，交付时说明物品、粒子资源、渲染入口、去重和各端验证结果。未覆盖的端单列缺口。

## Java 1.21.1 发布打包约定

获准发布后运行 `.\gradlew.bat build releaseMod --no-daemon`。`build/release/` 下 JAR 与 ZIP 同名同时间戳，文件名主体为 `1.21.1-NeoForge-<mod_version>-<yyyyMMdd-HHmmss>`。单独运行 `verifyReleaseDependencies` 只核对前置依赖。

ZIP 根目录只含 `mods/`，其中恰有主模组 JAR、`ParticleStorm-neoforge-1.21.1-<版本>.jar` 和 `geckolib-neoforge-1.21.1-4.9.6.jar`。版本按 [gradle.properties](gradle.properties) 和实际依赖核对。Minecraft 本体、加载器、说明文件、许可证、源码及缓存均不入包。Curios、JEI、Jade、森罗物语、Sodium、Iris 等开发或可选依赖仅在用户另行指定时纳入。

# 工程与验证

[项目约定](../../../AGENTS.md)规定协作和交付边界。[三版工作流](../../../.agents/skills/minecraft-mod-development/workflow.md)列出操作入口。下面是当前实现和证据范围，改动加载器、资源或渲染顺序后应重新核对。

## 手持与粒子

1.21.1 中，`FirecrackerClientEvents.renderSparklerHand` 经 `HeldItemRenderApi.renderFirstPerson` 进入 `SparklerHand`。可投掷鞭炮的引信还走 `ItemInHandRendererMixin` 的 `renderItem`。`HeldEffects.matchesView` 结合本地玩家、实际相机实体和视角分流，第三人称从 `HeldEffects.thirdPerson` 追到世界效果。

- 挂点错位时，先从模型定位器追到当前帧的 `PoseStack`，再查 `HeldEffects.worldPoint` 的模型视图与相机旋转。手部粒子可在世界坐标模拟，绘制仍沿用手部投影和深度。
- 重复发射时，核对发射器归属。`FirstPersonParticleEmitter.getManager()` 选择手部管理器，`MolangParticleEngineMixin` 负责更新和清理。原版香火和长筒近段火星通过工厂创建后进手部队列。`FirecrackerEffects.tickSparks` 的玩家分支只维持声音，掉落物分支仍发射世界粒子。
- 三版都从 `ItemInHandRendererMixin` 追到 `FirstPersonParticleManager.renderHandParticles`。1.21.1 在 `renderHandsWithItems` 尾部绘制，1.20.1 在 `endBatch` 前绘制，26.1.2 在 `renderAllFeatures` 前提交。移植版另核对 `HandParticle` 与 `FirstPersonParticleRenderer`，尤其是尺寸、颜色和渐隐。

## 音效

沿 `YearEchoSounds`、`assets/yearecho/sounds.json`、实际 Ogg 和 `META-INF/sound-sources.md` 核对事件、变体、文件及来源。礼花的 `ShowItems` 在发射时记录 `YearEchoCue` 并播放 `flight`，`BloomEffects` 在真实绽放时用同一编号取 `burst`。单响和响度取舍见[音效说明](../../../SOUNDS.md)，手持声源见[项目经验](../records/README.md)。

主版民乐从 `PerformanceAudio.playAt` 追到 `InstrumentSoundInstance`。核对 `YearEchoSounds.registerScale` 生成的事件和单独注册的打击乐。跨版移植先查[民乐音效与共用资源清单](../records/decisions.md#民乐音效与共用资源清单的版本差异)。

## 验证能说明什么

- `compileJava` 验证编译，`processResources` 验证资源处理。手写的 `particle_definitions/` 要核对标识符、材质、贴图和实际读取路径。`GeoParticleAtlas` 生成图集条目，不能用 `runData` 成功证明这些粒子已加载。
- `verifySimulation` 经 `SimulationChecks` 运行 `FixtureChecks` 等检查。视角分流、挂点和长筒投影断言不能验证实机遮挡、渐隐或换手时序。Mixin 检查提示可选目标缺失时，该目标的实际加载仍未验证。
- 音效验证有版本差异。1.21.1 的 `FixtureChecks.checkSounds` 按预期事件、变体和来源核对资源。`checkSoundFile` 解码音频并检查单声道、指定采样率和非空帧，部分循环还检查时长。火箭椅音效要求 44.1 kHz。民乐中仅古筝要求 48 kHz，其余乐器要求 44.1 kHz。其他音效要求 48 kHz。另两版对文件本身检查 `OggS` 头。事件和文件校验均不能证明游戏内触发时机与实际响度。
- 画面结论注明版本、视角和触发方式。获准实测时使用原工程已有入口与确认的开发世界，保持后台、不抢焦点、不操作桌面输入，结束后恢复测试状态。客户端单独触发可以验证渲染，不能替代服务端点燃、网络同步或多人联机验证。

## 数据生成与 FML 模块冲突

在 IDEA 中优先使用 Gradle 任务 `runData`。若 Application 配置 `Data` 在启动 `:net.neoforged.devlaunch.Main.main()` 时提示 `Module neoforge.coremods reads more than one module named fml_loader`，先核对 IDEA 和命令行共用的 Gradle 用户目录及 `build/moddev` 类路径。

2026-12-24 的 1.21.1、NeoForge 21.1.268、FML 4.0.45 日志中出现两个缓存根目录。命令行 `runData` 和按 IDEA 用户目录执行的 `prepareDataRun` 成功，当时未复验 Application 配置 `Data`。若现有类路径没有重复模块，应重新定位。通用排查见 `mc-mod-operations` 的「NeoForge 数据生成与 IDEA 共用工作树」。

## NeoForge 26.1.2 第一人称手持粒子的提交时机
- 来源：工程验证
- 背景：从旧版移植手持引信和香火时，物品模型状态的取得和手部粒子的最终提交分属不同调用点。
- 依据：ItemInHandRendererMixin 和 FirstPersonParticleManager 的提交路径，FixtureChecks 的视角、相机旋转及长筒投影检查。3146ffb 对应的 verifySimulation 已通过，未据此确认实机画面。
- 失效条件：物品状态、手部批次提交顺序或手部渲染管理器发生变化。

可投掷鞭炮的引信在 `ItemStackRenderState.submit` 前取当前模型状态。手部队列由 `FirecrackerClientEvents` 更新，双手绘制数据在 `renderHandsWithItems` 内、`FeatureRenderDispatcher.renderAllFeatures` 前提交给 `SubmitNodeCollector`。1.20.1 的 `endBatch` 与 1.21.1 的方法尾部对应各自的渲染时序。排查错位或重复绘制时，分别核对本地相机、左右手、模型变换及队列清理。

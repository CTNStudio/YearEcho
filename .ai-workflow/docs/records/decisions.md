## NeoForge 26.1.2 第一人称手持粒子的提交时机
- 来源：工程验证
- 背景：从旧版移植手持引信和香火时，物品模型状态的取得和手部粒子的最终提交分属不同调用点。
- 依据：ItemInHandRendererMixin 和 FirstPersonParticleManager 的提交路径，FixtureChecks 的视角、相机旋转及长筒投影检查。3146ffb 对应的 verifySimulation 已通过，未据此确认实机画面。
- 失效条件：物品状态、手部批次提交顺序或手部渲染管理器发生变化。

可投掷鞭炮的引信在 `ItemStackRenderState.submit` 前取当前模型状态。手部队列由 `FirecrackerClientEvents` 更新，双手绘制数据在 `renderHandsWithItems` 内、`FeatureRenderDispatcher.renderAllFeatures` 前提交给 `SubmitNodeCollector`。1.20.1 的 `endBatch` 与 1.21.1 的方法尾部对应各自的渲染时序。排查错位或重复绘制时，分别核对本地相机、左右手、模型变换及队列清理。


## 民乐演奏时的快捷栏数字键
- 来源：工程验证
- 背景：演奏时要保留音符输入，并避免数字键切换物品。
- 依据：三版 Minecraft.handleKeybinds 源码和 26.1.2 的 MinecraftMixin。两移植版均已进入开发世界，尚未逐键测试。
- 失效条件：游戏升级或其他模组改变快捷栏循环前 KeyMapping.consumeClick 的调用顺序。

26.1.2 在快捷栏循环前依次处理视角、平滑镜头、界面显隐与旁观者着色器，循环内是第五处调用。1.20.1 和 1.21.1 在循环前只有两处调用。26.1.2 的重定向限定 ordinal = 4，沿用旧版的 2 会拦到界面显隐。升级时重新核对目标调用和前面的分支，确保只命中快捷栏。

## 整鱼八向摆放与七款食品的静态餐具
- 来源：工程验证
- 背景：用户指定整鱼按八向转动鱼身，七款食品分份时盘碗固定，避免容器重复绘制或随食物消失。
- 依据：整鱼 49def9d，七款食品初版 0fad48c，静态餐具 29fedfc。
- 失效条件：餐具需要独立动画、模型的坐标或贴图布局改变，或渲染入口更换。

整鱼的 `WholeFishBlock.ROTATION` 只在 `WholeFishBlockEntityRenderer` 读取渲染状态后按每档 −45° 转鱼身。`block/festival/whole_fish_plate` 由区块绘制，不随鱼转。其他七款只按 `servings` 切换食物，盆菜不在此次拆分范围内。

初版 Geo 自带盘碗。改用原版模型时同步修改 `ModModelProvider` 和生成的方块状态映射，从 `geckolib/models/block/feast` 每档移除容器，保留糕块、酱汁、蒜、半透明醋液和粥面。四款年糕复用瓷盘，腊八蒜和腊八粥复用瓷碗。糖瓜盘外形相同但局部纹理不同，`sugar_melon_plate` 继承瓷盘几何并绑定糖瓜原贴图。判断能否共用时，逐面核对坐标、UV 和透明区域。

本版 31 个状态均核对了餐具烘焙面、裁切层和几何，盘 8 面、碗 22 面。逐份取食、满份与残份掉落及末份留盘碗通过。未截图目视或单独追踪 GPU 调用，拆分前的截图不能证明新画面。

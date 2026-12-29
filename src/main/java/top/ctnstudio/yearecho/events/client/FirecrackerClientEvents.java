package top.ctnstudio.yearecho.events.client;

import top.ctnstudio.yearecho.network.clientbound.WorkbenchRulesPayload;
import top.ctnstudio.yearecho.common.firework.WorkbenchRules;
import top.ctnstudio.yearecho.client.instrument.ClientEventHandler;
import top.ctnstudio.yearecho.world.block.festival.GuzhengStandBlock;
import top.ctnstudio.yearecho.client.instrument.EnsembleScreen;
import top.ctnstudio.yearecho.client.instrument.SheetMusicEditorScreen;
import top.ctnstudio.yearecho.common.item.instrument.EnsembleScoreItem;
import top.ctnstudio.yearecho.common.item.instrument.SheetMusicItem;
import top.ctnstudio.yearecho.client.instrument.ClientEventHandler;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.CalculateDetachedCameraDistanceEvent;
import net.minecraft.ChatFormatting;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;
import top.ctnstudio.yearecho.world.entity.firework.FireworkTubeEntity;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEngine;
import top.ctnstudio.yearecho.world.item.firework.RocketChairItem;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.IItemDecorator;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.client.decoration.BasinHeadwear;
import top.ctnstudio.yearecho.client.decoration.BigRedModel;
import top.ctnstudio.yearecho.client.decoration.FirstPersonParticleManager;
import top.ctnstudio.yearecho.client.decoration.FixtureRenderer;
import top.ctnstudio.yearecho.client.decoration.HeldChainModel;
import top.ctnstudio.yearecho.client.decoration.HeldEffects;
import top.ctnstudio.yearecho.client.decoration.LighterModel;
import top.ctnstudio.yearecho.client.decoration.PaperRenderer;
import top.ctnstudio.yearecho.client.decoration.PyroVisuals;
import top.ctnstudio.yearecho.client.decoration.RocketChairExhaust;
import top.ctnstudio.yearecho.client.decoration.SparklerHand;
import top.ctnstudio.yearecho.client.decoration.SparklerModel;
import top.ctnstudio.yearecho.client.effect.CrossfadeLoopSound;
import top.ctnstudio.yearecho.client.effect.EffectTextures;
import top.ctnstudio.yearecho.client.effect.FuseSound;
import top.ctnstudio.yearecho.client.effect.IgnitionSparks;
import top.ctnstudio.yearecho.client.effect.SparklerSparks;
import top.ctnstudio.yearecho.client.effect.firecracker.FirecrackerEffects;
import top.ctnstudio.yearecho.client.effect.firecracker.PaperDebris;
import top.ctnstudio.yearecho.client.effect.firecracker.PaperDebrisRenderer;
import top.ctnstudio.yearecho.client.effect.firework.FireworkEffects;
import top.ctnstudio.yearecho.client.festival.FestivalBook;
import top.ctnstudio.yearecho.client.firecracker.BigRedFirecrackerControls;
import top.ctnstudio.yearecho.client.firework.BloomEffects;
import top.ctnstudio.yearecho.client.firework.RocketChairClient;
import top.ctnstudio.yearecho.client.gui.hud.BasinOverlay;
import top.ctnstudio.yearecho.client.gui.hud.RocketChairHud;
import top.ctnstudio.yearecho.client.render.blockentity.FuseWireBlockEntityRenderer;
import top.ctnstudio.yearecho.client.render.blockentity.PorcelainPlateBlockEntityRenderer;
import top.ctnstudio.yearecho.client.render.blockentity.WholeFishBlockEntityRenderer;
import top.ctnstudio.yearecho.client.render.blockentity.ServingBlockEntityRenderer;
import top.ctnstudio.yearecho.client.render.entity.BigRedFirecrackerRenderer;
import top.ctnstudio.yearecho.client.render.entity.FirecrackerChainRenderer;
import top.ctnstudio.yearecho.client.render.entity.FireworkTubeRenderer;
import top.ctnstudio.yearecho.client.render.entity.FlyingBasinRenderer;
import top.ctnstudio.yearecho.client.render.entity.LargeFireworkTubeRenderer;
import top.ctnstudio.yearecho.client.render.entity.NianBeastRenderer;
import top.ctnstudio.yearecho.client.render.entity.PhysicsItemRenderer;
import top.ctnstudio.yearecho.client.render.entity.RocketChairRenderer;
import top.ctnstudio.yearecho.client.render.entity.ThrownFirecrackerRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import top.ctnstudio.yearecho.client.render.entity.TwoStageFirecrackerRenderer;
import top.ctnstudio.yearecho.client.render.geo.CaishenRenderer;
import top.ctnstudio.yearecho.client.render.granular.GranularPass;
import top.ctnstudio.yearecho.client.render.item.FirecrackerFuseBar;
import top.ctnstudio.yearecho.client.render.placement.PropPlacementPreview;
import top.ctnstudio.yearecho.client.render.trajectory.FirecrackerTrajectoryPreview;
import top.ctnstudio.yearecho.common.firework.ShowItems;
import top.ctnstudio.yearecho.common.gameplay.granular.GrainMessage;
import top.ctnstudio.yearecho.common.gameplay.granular.GrainSync;
import top.ctnstudio.yearecho.events.FirecrackerWorldEvents;
import top.ctnstudio.yearecho.events.PlayerInteractionEvents;
import top.ctnstudio.yearecho.network.clientbound.FirecrackerBurstPayload;
import top.ctnstudio.yearecho.network.clientbound.FireworkBurstPayload;
import top.ctnstudio.yearecho.network.clientbound.GuidePayload;
import top.ctnstudio.yearecho.network.clientbound.HeldTubeLaunchPayload;
import top.ctnstudio.yearecho.network.clientbound.RocketChairBloomPayload;
import top.ctnstudio.yearecho.network.clientbound.TwoStageBurstPayload;
import top.ctnstudio.yearecho.network.serverbound.RocketChairInputPayload;
import top.ctnstudio.yearecho.registry.YearEchoBlockEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerChainItem;
import top.ctnstudio.yearecho.world.entity.firecracker.BigRedFirecracker;
import top.ctnstudio.yearecho.world.item.firecracker.BigRedFirecrackerItem;
import top.ctnstudio.yearecho.util.firecracker.FirecrackerWaterproof;
import top.ctnstudio.yearecho.world.block.firecracker.FuseWireBlock;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEntity;
import top.ctnstudio.yearecho.world.entity.physics.PhysicsItemEntity;
import top.ctnstudio.yearecho.world.item.decoration.IncenseItem;
import top.ctnstudio.yearecho.world.item.decoration.PaperItem;

@EventBusSubscriber(modid = YearEcho.MOD_ID, value = Dist.CLIENT)
public class FirecrackerClientEvents {
	@SubscribeEvent
	public static void chairDistance(CalculateDetachedCameraDistanceEvent event) {
		var client = Minecraft.getInstance();
		if (client.player != null && event.getCamera() == client.gameRenderer.getMainCamera()
				&& event.getCamera().entity() == client.player && client.player.getVehicle() instanceof RocketChairEntity chair) {
			float base = Math.max(event.getEntityScalingFactor() * event.getEntityDistance(),
					event.getVehicleEntityScalingFactor() * event.getVehicleEntityDistance());
			if (base > 0) {
				float distance = 7.8F + Math.min(1.8F, chair.boost() * 0.36F);
				event.setDistance(distance * (event.getDistance() / base));
			}
		}
	}

	@SubscribeEvent
	public static void cockpit(ViewportEvent.ComputeCameraAngles event) {
		RocketChairClient.camera(event);
	}

	@SubscribeEvent
	public static void captureFieldOfView(ViewportEvent.ComputeFov event) {
		RocketChairClient.fov(event);
	}

	@SubscribeEvent
	public static void scroll(InputEvent.MouseScrollingEvent event) {
		ClientEventHandler.onScroll(event);
	}

	@SubscribeEvent
	public static void interact(InputEvent.InteractionKeyMappingTriggered event) {
		ClientEventHandler.onInteraction(event);
		if (event.isCanceled()) return;
		BigRedFirecrackerControls.use(event);
	}

	// 先让谷物铲处理左键。掉落物需要能被瞄准以便拾取，但攻击它会被服务端踢出。
	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void preventDropAttack(InputEvent.InteractionKeyMappingTriggered event) {
		if (event.isAttack() && Minecraft.getInstance().hitResult instanceof EntityHitResult hit
				&& hit.getEntity() instanceof PhysicsItemEntity) {
			event.setCanceled(true);
		}
	}

	@SubscribeEvent
	public static void entityTick(EntityTickEvent.Post event) {
		FirecrackerWorldEvents.itemTicked(event);
		FirecrackerEffects.tickSparks(event.getEntity());
		if (event.getEntity() instanceof RocketChairEntity chair) {
			RocketChairExhaust.tick(chair);
		}
		IgnitionSparks.tick(event.getEntity());
		FireworkEffects.tickFlightEffects(event.getEntity());
	}

	@SubscribeEvent
	public static void renderSparklerHand(RenderHandEvent event) {
		var player = net.minecraft.client.Minecraft.getInstance().player;
		if (player != null && GranularPass.worldHeld(player, event.getItemStack())) { event.setCanceled(true); }
		else { SparklerHand.render(event); }
	}

	@SubscribeEvent
	public static void beforeClientTick(ClientTickEvent.Pre event) {
		RocketChairClient.tick();
	}

	@SubscribeEvent
	public static void afterClientTick(ClientTickEvent.Post event) {
		if (net.minecraft.client.Minecraft.getInstance().level == null) { GranularPass.prepare(); }
		ClientEventHandler.onTick(event);
		CrossfadeLoopSound.tick();CrossfadeLoopSound.tick();
		FirstPersonParticleManager.tick();
		SparklerSparks.tick();
		PaperDebris.tick();
	}

	@SubscribeEvent
	public static void clearPlacementPreview(ClientPlayerNetworkEvent.LoggingOut event) {
		ClientEventHandler.onLogout(event);
		GranularPass.clear();
		FirstPersonParticleManager.clear();
		SparklerSparks.clear();
		CrossfadeLoopSound.clear();
		PaperDebris.clear();
		PropPlacementPreview.clear();
	}

	@SubscribeEvent
	public static void granularPass(RenderLevelStageEvent.AfterOpaqueFeatures event) {
		GranularPass.finish(event);
	}

	@SubscribeEvent
	public static void renderPreviews(SubmitCustomGeometryEvent event) {
		GranularPass.submit(event);
		FixtureRenderer.preview(event);
		PaperRenderer.preview(event);
		PropPlacementPreview.render(event);
		FirecrackerTrajectoryPreview.render(event);
		PaperDebrisRenderer.render(event);
	}

	@SubscribeEvent
	public static void registerPayload(RegisterPayloadHandlersEvent event) {
		RocketChairInputPayload.register(event);
		RocketChairBloomPayload.register(event, (payload, context) -> RocketChairClient.bloom(payload));
		GrainSync.register(event, (packet, context) -> GranularPass.snapshot(context.player().level(), packet));
		GrainMessage.Action.register(event, (packet, context) -> GranularPass.action(context.player().level(), packet));
		WorkbenchRulesPayload.register(event, (packet, context) -> WorkbenchRules.receive(packet.data()));
		GuidePayload.register(event, (payload, context) -> FestivalBook.open(payload));
		HeldTubeLaunchPayload.register(event, (payload, context) -> HeldEffects.launchTube(payload));
		FirecrackerBurstPayload.register(event, (payload, context) ->
				FirecrackerEffects.burst(context.player().level(), payload.position(), payload.style(), payload.appearance()));
		FireworkBurstPayload.register(event, (payload, context) ->
				FireworkEffects.burst(context.player().level(), payload.position(), payload.large(), payload.explosions()));
		TwoStageBurstPayload.register(event, (payload, context) ->
				FireworkEffects.twoStageBurst(context.player().level(), payload.position(), payload.aerial(), payload.explosions()));
	}

	@SubscribeEvent
	public static void registerDecorations(RegisterItemDecorationsEvent event) {
		IItemDecorator fuseBar = (graphics, font, stack, itemX, itemY) -> {
			FirecrackerFuseBar.draw(graphics, stack, itemX + 2, itemY + 13);
			return false;
		};
		event.register(YearEchoItems.FIRECRACKER_NORMAL.get(), fuseBar);
		event.register(YearEchoItems.FIRECRACKER_MATCH.get(), fuseBar);
		event.register(YearEchoItems.FIRECRACKER_LARGE.get(), fuseBar);
		event.register(YearEchoItems.FIRECRACKER_CHAIN.get(), fuseBar);
		event.register(YearEchoItems.FIREWORK_TUBE_LONG.get(), fuseBar);
		YearEchoItems.SPARKLERS.values().forEach(entry -> event.register(entry.get(), fuseBar));
	}

	@SubscribeEvent
	public static void itemTooltip(ItemTooltipEvent event) {
		appendBurnInfo(event);
		appendItemState(event);
		var stack = event.getItemStack();
		OperationHints.append(stack, event.getToolTip(), stack.has(YearEchoDataComponents.FUSE.get()), FirecrackerClientEvents::detailsHeld);
	}

	private static boolean detailsHeld() {
		var window = Minecraft.getInstance().getWindow();
		return InputConstants.isKeyDown(window, GLFW.GLFW_KEY_LEFT_SHIFT)
				|| InputConstants.isKeyDown(window, GLFW.GLFW_KEY_RIGHT_SHIFT);
	}

	private static void appendItemState(ItemTooltipEvent event) {
		var stack = event.getItemStack();
		if (stack.getItem() instanceof RocketChairItem) {
			float fuel = stack.getOrDefault(YearEchoDataComponents.ROCKET_CHAIR_FUEL.get(), 50F);
			int capacity = RocketChairEngine.CAPACITY_SECONDS;
			event.getToolTip().add(Component.translatable("tooltip.yearecho.rocket_chair.fuel", (int) Math.ceil(fuel * capacity / 100), capacity));
		}
		if (IncenseItem.isLit(stack)) {
			event.getToolTip().add(Component.translatable("tooltip.yearecho.incense_lit").withStyle(ChatFormatting.GOLD));
		}
		if (stack.getItem() instanceof PaperItem && !PaperItem.read(stack).isEmpty()) {
			event.getToolTip().add(Component.translatable("tooltip.yearecho.drawn").withStyle(ChatFormatting.GOLD));
		}
		if (FirecrackerWaterproof.canCoat(stack)) {
			if (FirecrackerWaterproof.hasCoating(stack)) {
				event.getToolTip().add(Component.translatable(FirecrackerWaterproof.COATED_TOOLTIP)
						.withStyle(ChatFormatting.AQUA));
			} else {
				event.getToolTip().add(Component.translatable(FirecrackerWaterproof.COATING_HINT)
						.withStyle(ChatFormatting.GRAY));
			}
		}
	}

	private static void appendBurnInfo(ItemTooltipEvent event) {
		var stack = event.getItemStack();
		if (stack.getItem() instanceof BlockItem item && item.getBlock() instanceof FuseWireBlock wire) {
			event.getToolTip().add(Component.translatable("tooltip.yearecho.fuse_speed", wire.tier().burnTicks())
					.withStyle(ChatFormatting.GRAY));
		}
		if (stack.is(YearEchoItems.BIG_RED_FIRECRACKER.get())) {
			event.getToolTip().add(Component.translatable("tooltip.yearecho.big_red",
							BigRedFirecrackerItem.remaining(stack), BigRedFirecracker.CAPACITY)
					.withStyle(ChatFormatting.GRAY));
		}
		if (stack.is(YearEchoItems.FIRECRACKER_CHAIN.get())) {
			event.getToolTip().add(Component.translatable("tooltip.yearecho.firecracker_chain",
							FirecrackerChainItem.remaining(stack), FirecrackerChainItem.capacity())
					.withStyle(ChatFormatting.GRAY));
		}
		if (ShowItems.isSpentTube(stack)) {
			event.getToolTip().add(Component.translatable("tooltip.yearecho.empty_tube").withStyle(ChatFormatting.GRAY));
		}
	}

	@SubscribeEvent
	public static void registerGuiLayers(RegisterGuiLayersEvent event) {
		event.registerAboveAll(YearEcho.id("rocket_chair"), (graphics, delta) -> RocketChairHud.render(graphics));
		event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS,
				YearEcho.id("basin_overlay"),
				BasinOverlay::render);
	}

	@SubscribeEvent
	public static void bakeHeldModels(EntityRenderersEvent.AddLayers event) {
		var resources = Minecraft.getInstance().getResourceManager();
		EffectTextures.reload();
		BasinHeadwear.reload(resources);
		SparklerModel.reload(resources);
		PyroVisuals.reload(resources);
		FirstPersonParticleManager.reload(resources);
		BigRedModel.reload(resources);
		HeldChainModel.reload(resources);
		RocketChairExhaust.reload(resources);
		LighterModel.reload(resources);
	}

	@SubscribeEvent
	public static void headwearState(RegisterRenderStateModifiersEvent event) {
		BasinHeadwear.register(event);
	}

	@SubscribeEvent
	public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
		FireworkTubeEntity.setRocketBloom(BloomEffects::physical);
		FuseWireBlock.registerClientTicker(FuseSound::tickWire);
		GuzhengStandBlock.setPerformanceHandler(ClientEventHandler::startStand);
			SheetMusicItem.setEditor(SheetMusicEditorScreen::open);
			EnsembleScoreItem.setEditor(EnsembleScreen::open);
			PlayerInteractionEvents.setPaperEditor(PaperRenderer::open);
		event.registerEntityRenderer(YearEchoEntityTypes.ROCKET_CHAIR.get(), RocketChairRenderer::new);
		event.registerEntityRenderer(YearEchoEntityTypes.BIG_RED_FIRECRACKER.get(), BigRedFirecrackerRenderer::new);
		FestivalGiftClient.renderers(event);
		CaishenRenderer.register(event);
		event.registerEntityRenderer(YearEchoEntityTypes.FIRECRACKER_NORMAL.get(), ThrownFirecrackerRenderer::new);
		event.registerEntityRenderer(YearEchoEntityTypes.FIRECRACKER_LARGE.get(), context -> new ThrownFirecrackerRenderer<>(context, true));
		event.registerEntityRenderer(YearEchoEntityTypes.FIRECRACKER_SNAP.get(), ThrownItemRenderer::new);
		event.registerEntityRenderer(YearEchoEntityTypes.FIREWORK_TUBE_NORMAL.get(), FireworkTubeRenderer::new);
		event.registerEntityRenderer(YearEchoEntityTypes.FIREWORK_TUBE_LONG.get(), context -> new FireworkTubeRenderer<>(context, "firework_tube_long"));
		event.registerEntityRenderer(YearEchoEntityTypes.SKY_MONKEY.get(), context -> new FireworkTubeRenderer<>(context, "sky_rocket"));
		event.registerEntityRenderer(YearEchoEntityTypes.FIREWORK_ROCKET.get(), context -> new FireworkTubeRenderer<>(context, "firework_rocket"));
		event.registerEntityRenderer(YearEchoEntityTypes.FIRECRACKER_TWO_STAGE.get(), TwoStageFirecrackerRenderer::new);
		event.registerEntityRenderer(YearEchoEntityTypes.FIRECRACKER_CHAIN.get(),
				context -> new FirecrackerChainRenderer(context));
		event.registerEntityRenderer(YearEchoEntityTypes.FIREWORK_TUBE_LARGE.get(), LargeFireworkTubeRenderer::new);
		event.registerEntityRenderer(YearEchoEntityTypes.FLYING_BASIN.get(), FlyingBasinRenderer::new);
		event.registerEntityRenderer(YearEchoEntityTypes.NIAN_BEAST.get(), NianBeastRenderer::new);
		event.registerEntityRenderer(YearEchoEntityTypes.PHYSICS_ITEM.get(), PhysicsItemRenderer::new);
		event.registerBlockEntityRenderer(YearEchoBlockEntityTypes.PORCELAIN_PLATE.get(), PorcelainPlateBlockEntityRenderer::new);
		event.registerBlockEntityRenderer(YearEchoBlockEntityTypes.WHOLE_FISH.get(), WholeFishBlockEntityRenderer::new);
		event.registerBlockEntityRenderer(YearEchoBlockEntityTypes.SERVING.get(), ServingBlockEntityRenderer::new);
		event.registerBlockEntityRenderer(YearEchoBlockEntityTypes.FUSE_WIRE.get(), FuseWireBlockEntityRenderer::new);
		event.registerBlockEntityRenderer(YearEchoBlockEntityTypes.PAPER.get(), context -> new PaperRenderer());
		event.registerBlockEntityRenderer(YearEchoBlockEntityTypes.FESTIVAL_FIXTURE.get(), context -> new FixtureRenderer());
	}
}

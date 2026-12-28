package top.ctnstudio.yearecho.events.client;

import top.ctnstudio.yearecho.client.instrument.ClientEventHandler;
import top.ctnstudio.yearecho.world.block.festival.GuzhengStandBlock;
import top.ctnstudio.yearecho.client.instrument.EnsembleScreen;
import top.ctnstudio.yearecho.client.instrument.SheetMusicEditorScreen;
import top.ctnstudio.yearecho.common.item.instrument.EnsembleScoreItem;
import top.ctnstudio.yearecho.common.item.instrument.SheetMusicItem;
import top.ctnstudio.yearecho.client.instrument.ClientEventHandler;
import net.minecraftforge.client.event.MovementInputUpdateEvent;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.IItemDecorator;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterItemDecorationsEvent;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.client.decoration.BasinHeadwear;
import top.ctnstudio.yearecho.client.decoration.BigRedModel;
import top.ctnstudio.yearecho.client.decoration.FirstPersonParticleManager;
import top.ctnstudio.yearecho.client.effect.SparklerSparks;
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
import top.ctnstudio.yearecho.client.effect.FuseSound;
import top.ctnstudio.yearecho.client.effect.IgnitionSparks;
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
import top.ctnstudio.yearecho.common.gameplay.firework.Fireworks;
import top.ctnstudio.yearecho.common.gameplay.granular.GrainMessage;
import top.ctnstudio.yearecho.common.gameplay.granular.GrainSync;
import top.ctnstudio.yearecho.events.PlayerInteractionEvents;
import top.ctnstudio.yearecho.network.clientbound.FirecrackerBurstPayload;
import top.ctnstudio.yearecho.network.clientbound.FireworkBurstPayload;
import top.ctnstudio.yearecho.network.clientbound.GuidePayload;
import top.ctnstudio.yearecho.network.clientbound.HeldTubeLaunchPayload;
import top.ctnstudio.yearecho.network.clientbound.TwoStageBurstPayload;
import top.ctnstudio.yearecho.registry.YearEchoBlockEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoItemTags;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerChainItem;
import top.ctnstudio.yearecho.world.entity.firecracker.BigRedFirecracker;
import top.ctnstudio.yearecho.world.item.firecracker.BigRedFirecrackerItem;
import top.ctnstudio.yearecho.util.firecracker.FirecrackerWaterproof;
import top.ctnstudio.yearecho.world.block.firecracker.FuseWireBlock;
import top.ctnstudio.yearecho.world.entity.firework.FireworkTubeEntity;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEntity;
import top.ctnstudio.yearecho.world.entity.physics.PhysicsItemEntity;
import top.ctnstudio.yearecho.world.item.decoration.IncenseItem;
import top.ctnstudio.yearecho.world.item.decoration.PaperItem;
import top.ctnstudio.yearecho.world.item.firecracker.SparklerItem;

@EventBusSubscriber(modid = YearEcho.MOD_ID, value = Dist.CLIENT)
public class FirecrackerClientEvents {
	public static void entityTick(Entity entity) {
		FirecrackerEffects.tickSparks(entity);
		if (entity instanceof RocketChairEntity chair) {
			RocketChairExhaust.tick(chair);
		}
		IgnitionSparks.tick(entity);
		FireworkEffects.tickFlightEffects(entity);
	}

	@SubscribeEvent
	public static void scroll(InputEvent.MouseScrollingEvent event) {
		ClientEventHandler.onScroll(event);
	}

	@SubscribeEvent
	public static void keyInput(InputEvent.Key event) {
		ClientEventHandler.onKeyInput(event);
	}

	@SubscribeEvent
	public static void mouseInput(InputEvent.MouseButton.Pre event) {
		ClientEventHandler.onMouseButton(event);
	}

	@SubscribeEvent
	public static void movement(MovementInputUpdateEvent event) {
		ClientEventHandler.onMovement(event);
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
	public static void cockpit(ViewportEvent.ComputeCameraAngles event) {
		RocketChairClient.camera(event);
	}

	@SubscribeEvent(priority = EventPriority.LOWEST)
	public static void captureFieldOfView(ViewportEvent.ComputeFov event) {
		RocketChairClient.fov(event);
	}

	@SubscribeEvent
	public static void renderSparklerHand(RenderHandEvent event) {
		var player = net.minecraft.client.Minecraft.getInstance().player;
		if (player != null && GranularPass.worldHeld(player, event.getItemStack())) { event.setCanceled(true); }
		else { SparklerHand.render(event); }
	}

	@SubscribeEvent
	public static void clientTick(TickEvent.ClientTickEvent event) {
		if (event.phase == TickEvent.Phase.START) {
			RocketChairClient.tick();
			return;
		}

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
	public static void granularPass(RenderLevelStageEvent event) {
		GranularPass.finish(event);
	}

	@SubscribeEvent
	public static void renderPreviews(RenderLevelStageEvent event) {
		FixtureRenderer.preview(event);
		PaperRenderer.preview(event);
		PropPlacementPreview.render(event);
		FirecrackerTrajectoryPreview.render(event);
		PaperDebrisRenderer.render(event);
	}

	public static void playEffect(Object effect) {
		var level = Minecraft.getInstance().level;
		if (level == null) return;
		if (effect instanceof GuidePayload guide) {
			FestivalBook.open(guide);
			return;
		}
		if (effect instanceof HeldTubeLaunchPayload packet) {
			HeldEffects.launchTube(packet);
			return;
		}
		if (effect instanceof FirecrackerBurstPayload packet) {
			FirecrackerEffects.burst(level, packet.position(), packet.style(), packet.appearance());
			return;
		}
		if (effect instanceof FireworkBurstPayload packet) {
			FireworkEffects.burst(level, packet.position(), packet.large(), packet.explosions());
			return;
		}
		if (effect instanceof TwoStageBurstPayload packet) {
			FireworkEffects.twoStageBurst(level, packet.position(), packet.aerial(), packet.explosions());
			return;
		}
	}

	@SubscribeEvent
	public static void itemTooltip(ItemTooltipEvent event) {
		appendBurnInfo(event);
		appendItemState(event);
		var stack = event.getItemStack();
		OperationHints.append(stack, event.getToolTip(), YearEchoDataComponents.FUSE.has(stack), Screen::hasShiftDown);
	}

	private static void appendItemState(ItemTooltipEvent event) {
		var stack = event.getItemStack();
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
		if (stack.is(YearEchoItemTags.FIREWORK_TUBES) || stack.is(YearEchoItems.SKY_MONKEY.get())) {
			Fireworks fireworks = YearEchoDataComponents.FIREWORKS.get(stack);
			if (fireworks != null) {
				var preview = new ItemStack(Items.FIREWORK_ROCKET);
				YearEchoDataComponents.FIREWORKS.set(preview, fireworks);
				Items.FIREWORK_ROCKET.appendHoverText(preview, Minecraft.getInstance().level, event.getToolTip(), event.getFlags());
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

	@EventBusSubscriber(modid = YearEcho.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
	public static final class Registration {
		@SubscribeEvent
		public static void clientSetup(FMLClientSetupEvent event) {
			FestivalGiftClient.setup(event);
			event.enqueueWork(GranularPass::prepare);
			event.enqueueWork(() -> YearEchoItems.SPARKLERS.values().forEach(item -> ItemProperties.register(
					item.get(),
					YearEcho.id("lit"),
					(stack, level, entity, seed) -> SparklerItem.isLit(stack) ? 1.0F : 0.0F)));
			event.enqueueWork(() -> ItemProperties.register(
					YearEchoItems.INCENSE.get(),
					YearEcho.id("lit"),
					(stack, level, entity, seed) -> IncenseItem.isLit(stack) ? 1.0F : 0.0F));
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
			YearEchoItems.SPARKLERS.values().forEach(item -> event.register(item.get(), fuseBar));
		}

		@SubscribeEvent
		public static void registerGuiLayers(RegisterGuiOverlaysEvent event) {
			event.registerAboveAll("rocket_chair", (gui, graphics, delta, width, height) -> RocketChairHud.render(graphics));
			event.registerAbove(VanillaGuiOverlay.HELMET.id(), "basin_overlay",
					(gui, graphics, partialTick, width, height) -> BasinOverlay.render(graphics, partialTick));
		}

		@SubscribeEvent
		public static void bakeHeldModels(EntityRenderersEvent.AddLayers event) {
			var resources = Minecraft.getInstance().getResourceManager();
			BasinHeadwear.reload(resources);
			SparklerModel.reload(resources);
		PyroVisuals.reload(resources);
		SparklerSparks.clear();
		FirstPersonParticleManager.reload(resources);
		BigRedModel.reload(resources);
		HeldChainModel.reload(resources);
		RocketChairExhaust.reload(resources);
		LighterModel.reload(resources);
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
			CaishenRenderer.register(event);
			FestivalGiftClient.renderers(event);
			event.registerEntityRenderer(YearEchoEntityTypes.FIRECRACKER_NORMAL.get(), ThrownFirecrackerRenderer::new);
			event.registerEntityRenderer(YearEchoEntityTypes.FIRECRACKER_LARGE.get(), context -> new ThrownFirecrackerRenderer(context, true));
			event.registerEntityRenderer(YearEchoEntityTypes.FIRECRACKER_SNAP.get(), ThrownItemRenderer::new);
			event.registerEntityRenderer(YearEchoEntityTypes.FIREWORK_TUBE_NORMAL.get(), FireworkTubeRenderer::new);
			event.registerEntityRenderer(YearEchoEntityTypes.FIREWORK_TUBE_LONG.get(), context -> new FireworkTubeRenderer(context, "firework_tube_long"));
			event.registerEntityRenderer(YearEchoEntityTypes.SKY_MONKEY.get(), context -> new FireworkTubeRenderer(context, "sky_rocket"));
			event.registerEntityRenderer(YearEchoEntityTypes.FIREWORK_ROCKET.get(), context -> new FireworkTubeRenderer(context, "firework_rocket"));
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

	public static void receive(GrainMessage.Action action) {
		GranularPass.action(net.minecraft.client.Minecraft.getInstance().level, action);
	}

	public static void receive(GrainSync packet) {
		if (packet.kind() == GrainSync.DATA || packet.kind() == GrainSync.ACK || packet.kind() == GrainSync.CLEAR) {
			GranularPass.snapshot(net.minecraft.client.Minecraft.getInstance().level, packet);
		}
	}
}

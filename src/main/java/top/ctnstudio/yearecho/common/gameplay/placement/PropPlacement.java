package top.ctnstudio.yearecho.common.gameplay.placement;

import top.ctnstudio.yearecho.common.gameplay.firecracker.fuse.FuseState;
import top.ctnstudio.yearecho.common.gameplay.placement.PlacementSearch.Obstacle;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import top.ctnstudio.yearecho.world.entity.firework.FirecrackerChainEntity;
import top.ctnstudio.yearecho.server.firecracker.PyroProgress;
import net.minecraft.world.entity.LivingEntity;
import top.ctnstudio.yearecho.world.entity.firework.FireworkCarrierEntity;
import top.ctnstudio.yearecho.util.server.firecracker.FuseStackUtil;
import top.ctnstudio.yearecho.util.firecracker.FirecrackerAdhesion;
import top.ctnstudio.yearecho.registry.ModCommonItemTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;

import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import top.ctnstudio.yearecho.world.entity.firecracker.FlyingBasinEntity;
import top.ctnstudio.yearecho.world.entity.firework.FireworkTubeEntity;
import top.ctnstudio.yearecho.world.entity.firework.LargeFireworkTubeEntity;
import top.ctnstudio.yearecho.world.entity.firework.TwoStageFirecrackerEntity;
import top.ctnstudio.yearecho.world.entity.physics.PhysicsPropEntity;
import top.ctnstudio.yearecho.world.entity.projectile.firecracker.ThrownFirecracker;
import top.ctnstudio.yearecho.world.item.firecracker.FirecrackerItem;
import top.ctnstudio.yearecho.registry.YearEchoBlocks;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;
import top.ctnstudio.yearecho.registry.YearEchoItemTags;
import top.ctnstudio.yearecho.registry.YearEchoItems;
import top.ctnstudio.yearecho.util.collision.EntityContactBoxes;
import top.ctnstudio.yearecho.common.collision.OrientedBox;
import top.ctnstudio.yearecho.util.firecracker.FirecrackerWaterproof;
import top.ctnstudio.yearecho.util.firecracker.FuseIgnitionUtil;

import java.util.ArrayList;
import java.util.List;

@SuppressWarnings("deprecation")
public final class PropPlacement {
	static final Vec3 WORLD_UP = new Vec3(0, 1, 0);

	public static InteractionResult tryStandUpright(PhysicsPropEntity prop, Player player, InteractionHand hand) {
		return PlacementAssist.tryStandUpright(prop, player, hand);
	}

	public static InteractionResult place(Player player, InteractionHand hand, HitResult hit) {
		if (hand != InteractionHand.MAIN_HAND && !player.getItemInHand(hand).is(YearEchoItems.IRON_BASIN.get())) {
			return InteractionResult.PASS;
		}
		ItemStack stack = player.getItemInHand(hand);
		Contact original = findContact(player, stack, hit, 1.0F);
		if (original == null) {
			return InteractionResult.PASS;
		}
		PhysicsPropEntity prop = create(player, stack);
		Contact contact = resolve(player, stack, prop, original, 1.0F);
		if (contact == null) {
			return InteractionResult.FAIL;
		}
		if (!(player.level() instanceof ServerLevel server)) {
			return InteractionResult.SUCCESS;
		}

		boolean joining = prop instanceof FirecrackerChainEntity && contact.support instanceof FirecrackerChainEntity;
		boolean slime = !joining && player.getOffhandItem().is(ModCommonItemTags.SLIME_BALLS);
		boolean sticky = FirecrackerAdhesion.isSticky(stack);
		if (!attach(server, prop, contact, joining || sticky || slime || naturalHang(stack, contact))) {
			return InteractionResult.FAIL;
		}
		var activeFuse = FuseStackUtil.explosiveFuse(stack);
		ignitePlaced(server, player, stack, prop, activeFuse);
		// 实体加入世界且未被事件移除后，才能扣除物品并移交点火记录。
		if (!server.addFreshEntity(prop) || prop.isRemoved()) {
			return InteractionResult.FAIL;
		}
		consumePlaced(player, stack);
		if (slime) { markSlimePlacement(player, prop, contact); }
		if (activeFuse != null && (prop instanceof FireworkCarrierEntity || prop instanceof FirecrackerChainEntity)) {
			PyroProgress.transferred(server, prop, activeFuse);
		}
		if (slime && !sticky && !player.getAbilities().instabuild) {
			player.getOffhandItem().shrink(1);
		}
		server.playSound(null, contact.point.x, contact.point.y, contact.point.z,
				prop instanceof FlyingBasinEntity ? SoundEvents.LANTERN_PLACE
						: SoundEvents.WOOL_PLACE,
				SoundSource.BLOCKS, 0.85F, 1.0F);
		if (prop instanceof ThrownFirecracker cracker) {
			cracker.checkFuse(server);
		}
		return InteractionResult.CONSUME;
	}

	private static boolean attach(ServerLevel server, PhysicsPropEntity prop, Contact contact, boolean hanging) {
		if (hanging) {
			return contact.support == null
					? prop.attachToBlock(contact.block, contact.point, contact.blockFace())
					: prop.attachToEntity(contact.support, contact.point);
		}
		if (prop instanceof FlyingBasinEntity basin && contact.support instanceof PrimedTnt tnt && contact.normal.y > 0.99) {
			return basin.trySupportOnTnt(server, tnt);
		}
		return true;
	}

	private static void ignitePlaced(ServerLevel server, Player player, ItemStack stack, PhysicsPropEntity prop,
			@Nullable FuseState activeFuse) {
		if (YearEchoDataComponents.FUSE.has(stack)) {
			if (prop instanceof FireworkTubeEntity firework) {
				firework.ignite(player.getUUID());
			}
			if (prop instanceof TwoStageFirecrackerEntity cracker) {
				cracker.ignite(player.getUUID());
			}
			if (prop instanceof LargeFireworkTubeEntity rideable) {
				rideable.ignite(player.getUUID());
			}
			if (prop instanceof FirecrackerChainEntity chain && activeFuse != null) {
				chain.resume(server, activeFuse);
			}
		}
	}

	private static void consumePlaced(Player player, ItemStack stack) {
		if (!player.getAbilities().instabuild || YearEchoDataComponents.FUSE.has(stack)) {
			stack.shrink(1);
		}
	}

	private static void markSlimePlacement(Player player, PhysicsPropEntity prop, Contact contact) {
		if (prop instanceof TwoStageFirecrackerEntity stage && contact.support instanceof LivingEntity) {
			stage.markSlimePlacement(player.getUUID());
		}
		if (prop instanceof FirecrackerChainEntity chain && contact.support == null && contact.blockFace() != Direction.UP) {
			chain.markSlimePlacement(player.getUUID());
		}
	}

	public static PhysicsPropEntity createPreview(Player player, ItemStack stack) {
		return create(player, stack);
	}

	public static @Nullable Boolean updatePreview(
			Player player,
			ItemStack stack,
			HitResult hit,
			PhysicsPropEntity prop,
			float partialTick) {
		if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK && !isBasin(stack)
				&& !player.isShiftKeyDown() && !player.getOffhandItem().is(ModCommonItemTags.SLIME_BALLS)
				&& usesBlockFirst(player.level(), block.getBlockPos())) {
			return null;
		}
		Contact contact = findContact(player, stack, hit, partialTick);
		if (contact == null) {
			return null;
		}

		return resolve(player, stack, prop, contact, partialTick) != null;
	}

	private static boolean usesBlockFirst(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getMenuProvider(level, pos) != null
				|| state.is(BlockTags.BUTTONS)
				|| state.is(Blocks.LEVER)
				|| state.is(BlockTags.FENCE_GATES)
				|| state.getBlock() instanceof DoorBlock door
				&& door.type().canOpenByHand()
				|| state.is(BlockTags.TRAPDOORS)
				&& !state.is(Blocks.IRON_TRAPDOOR);
	}

	private static @Nullable Contact findContact(Player player, ItemStack stack, HitResult hit, float partialTick) {
		if (!canPlace(player, stack) || player.isSpectator() || !player.mayBuild() || player.isUsingItem()) {
			return null;
		}
		Level level = player.level();

		if (prefersIgnition(player, stack)) return null;

		Vec3 eye = player.getEyePosition(partialTick);
		Vec3 view = player.getViewVector(partialTick);
		if (stack.is(Items.BUCKET)) {
			BlockHitResult fluidHit = level.clip(new ClipContext(eye, eye.add(view.scale(player.getBlockReach())),
					ClipContext.Block.OUTLINE, ClipContext.Fluid.SOURCE_ONLY, player));
			if (fluidHit.getType() == HitResult.Type.BLOCK && (hit.getType() == HitResult.Type.MISS
					|| eye.distanceToSqr(fluidHit.getLocation()) <= eye.distanceToSqr(hit.getLocation()) + PlacementSearch.SEPARATION)) {
				BlockPos pos = fluidHit.getBlockPos();
				var state = level.getBlockState(pos);
				var fluid = level.getFluidState(pos);
				if (state.getBlock() instanceof BucketPickup
						&& (fluid.isSource() || state.is(Blocks.POWDER_SNOW))) {
					return null;
				}
			}
		}
		if (hit.getType() == HitResult.Type.BLOCK && hit instanceof BlockHitResult block) {
			BlockPos pos = block.getBlockPos();
			var state = level.getBlockState(pos);
			if (!player.isShiftKeyDown() && (state.is(YearEchoBlocks.PORCELAIN_PLATE.get())
					|| state.is(Blocks.DECORATED_POT) && stack.is(YearEchoItemTags.FIRECRACKERS))) {
				return null;
			}
			if (stack.is(YearEchoItems.IRON_BASIN.get()) && state.is(YearEchoBlocks.TRASH_BIN.get())) {
				return null;
			}
			if (stack.is(Items.BUCKET) && (state.getBlock() instanceof AbstractCauldronBlock || state.is(Blocks.POWDER_SNOW))) {
				return null;
			}
			return new Contact(pos, block.getLocation(), Vec3.atLowerCornerOf(block.getDirection().getNormal()), null);
		}
		if (!(hit instanceof EntityHitResult entityHit)) {
			return null;
		}
		Entity support = entityHit.getEntity();
		if (!isSupportEntity(support)) {
			return null;
		}

		Vec3 end = eye.add(view.scale(entityReach(player)));
		BlockHitResult obstacle = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
				ClipContext.Fluid.NONE, player));
		var surface = EntityContactBoxes.clip(EntityContactBoxes.at(support, partialTick), eye,
				obstacle.getType() == HitResult.Type.MISS ? end : obstacle.getLocation());
		return surface.map(face -> new Contact(BlockPos.containing(face.position()), face.position(), face.normal(),
				support)).orElse(null);
	}

	private static boolean prefersIgnition(Player player, ItemStack stack) {
		boolean slime = player.getOffhandItem().is(ModCommonItemTags.SLIME_BALLS);
		return (FirecrackerItem.canLight(stack) || stack.is(YearEchoItems.FIREWORK_TUBE_LONG.get()))
				&& !player.isShiftKeyDown() && !slime
				&& (YearEchoDataComponents.FUSE.has(stack) || FuseIgnitionUtil.canIgnite(stack, player.getOffhandItem()));
	}

	private static @Nullable Contact joinChain(Player player, FirecrackerChainEntity child,
			FirecrackerChainEntity parent, float partialTick) {
		var pose = parent.pose(partialTick);
		Vec3 joint = pose.end(FirecrackerChainEntity.SECTIONS);
		Level level = player.level();
		Quaternionf rotation = pose.angle(FirecrackerChainEntity.SECTIONS - 1);
		OrientedBox body = alignChain(child, joint, rotation);
		if (parent.isBurning() || parent.endOccupied()) {
			return null;
		}

		AABB area = new AABB(joint, joint).inflate(child.modelHeight() + child.getBbWidth());
		List<Obstacle> obstacles = obstacles(level, child, parent, area, partialTick);
		if (!fits(level, body, obstacles)) {
			// 上一挂靠向墙面时绕接头转成竖直，保持绳头不动。
			if (rotation.transformPositiveY(new Vector3f()).y <= 0.5) {
				return null;
			}
			body = alignChain(child, joint, new Quaternionf());
			if (!fits(level, body, obstacles)) {
				body = alignChain(child, joint, new Quaternionf().rotationY((float) Math.PI).mul(rotation));
				if (!fits(level, body, obstacles)) {
					return null;
				}
			}
		}
		BlockPos block = BlockPos.containing(joint);
		double reach = entityReach(player);
		if (joint.distanceToSqr(player.getEyePosition(partialTick)) > reach * reach
				|| !level.hasChunkAt(block) || !level.mayInteract(player, block)) {
			return null;
		}
		return new Contact(block, joint, body.axisY().scale(-1), parent);
	}

	private static OrientedBox alignChain(FirecrackerChainEntity child, Vec3 joint, Quaternionf rotation) {
		child.setPhysicsRotation(rotation);
		Vec3 position = joint.subtract(EntityContactBoxes.localToWorldPosition(child, child.localTop(), 1)
				.subtract(child.position()));
		child.setPos(position.x, position.y, position.z);
		child.setOldPosAndRot();
		return EntityContactBoxes.at(child);
	}

	private static boolean naturalHang(ItemStack stack, Contact contact) {
		return stack.is(YearEchoItems.FIRECRACKER_CHAIN.get()) && contact.support == null && contact.normal.y < 0.5;
	}

	private static @Nullable Contact resolve(Player player, ItemStack stack, PhysicsPropEntity prop, Contact contact,
	                                         float partialTick) {
		if (prop instanceof FirecrackerChainEntity child && contact.support instanceof FirecrackerChainEntity parent) {
			return joinChain(player, child, parent, partialTick);
		}
		Level level = player.level();
		Vec3 eye = player.getEyePosition(partialTick);
		OrientedBox originalBody = positionProp(prop, contact, player, stack, eye);
		if (!level.hasChunkAt(contact.block)
				|| !level.mayInteract(player, contact.block)
				|| contact.support == null
				&& !player.mayUseItemAt(contact.block, contact.blockFace(), stack)) {
			return null;
		}
		if (contact.support instanceof PrimedTnt tnt && isBasin(stack) && contact.normal.y > 0.99
				&& !player.getOffhandItem().is(ModCommonItemTags.SLIME_BALLS) && FlyingBasinEntity.hasTntBasin(level, tnt)) {
			return null;
		}
		boolean requiresGlue = FirecrackerAdhesion.isSticky(stack) || player.getOffhandItem().is(ModCommonItemTags.SLIME_BALLS)
				|| naturalHang(stack, contact);
		Contact cover = requiresGlue ? null : PlacementAssist.tryCover(player, stack, prop, contact, partialTick);
		if (cover != null) {
			return cover;
		}

		OrientedBox support = contact.support == null ? null : EntityContactBoxes.at(contact.support, partialTick);
		if (onSurface(level, contact, support, requiresGlue)
				&& fits(level, originalBody, obstacles(level, prop, contact.support, originalBody.bounds(), partialTick))) {
			return contact;
		}

		double searchRadius = PlacementSearch.RADIUS + 2 * originalBody.halfExtents().length() + PlacementSearch.SEPARATION;
		AABB region = new AABB(contact.point, contact.point).inflate(searchRadius);
		List<Obstacle> obstacles = obstacles(level, prop, contact.support, region, partialTick);
		Vec3 tangent = Math.abs(contact.normal.y) < 0.9 ? WORLD_UP.cross(contact.normal).normalize()
				: new Vec3(0, 0, 1).cross(contact.normal).normalize();
		Vec3 bitangent = contact.normal.cross(tangent);
		double reach = contact.support == null ? player.getBlockReach() : entityReach(player);
		for (Vec3 offset : PlacementSearch.candidateOffsets(originalBody, obstacles, contact.normal, tangent, bitangent)) {
			Vec3 point = contact.point.add(tangent.scale(offset.x)).add(bitangent.scale(offset.y));
			Contact candidate = contact.at(point);
			if (point.distanceToSqr(eye) > reach * reach || !onSurface(level, candidate, support, requiresGlue)
					|| !candidate.block.equals(contact.block) && !level.mayInteract(player, candidate.block)) {
				continue;
			}
			if (fits(level, positionProp(prop, candidate, player, stack, eye), obstacles)) {
				return candidate;
			}
		}
		positionProp(prop, contact, player, stack, eye);
		return null;
	}

	static double entityReach(Player player) {
		return player.getEntityReach();
	}

	static boolean isSupportEntity(Entity support) {
		if (!support.isAlive() || support.isSpectator()) {
			return false;
		}
		if (support instanceof PhysicsPropEntity other) {
			return other.participatesInObbContact();
		}
		return support instanceof PrimedTnt || support.canBeCollidedWith() || support.isPickable();
	}

	private static boolean onSurface(Level level, Contact contact, @Nullable OrientedBox support, boolean requiresGlue) {
		if (support == null) {
			if (PhysicsPropEntity.hasGlueSurface(level, contact.block, contact.point, contact.blockFace())) {
				return true;
			}
			return !requiresGlue && level.hasChunkAt(contact.block)
					&& level.getBlockState(contact.block).getCollisionShape(level, contact.block).isEmpty();
		}
		Vec3 probe = contact.normal.scale(0.002);
		return EntityContactBoxes.clip(support, contact.point.add(probe), contact.point.subtract(probe))
				.filter(hit -> hit.normal().dot(contact.normal) > 0.999 && hit.position().distanceToSqr(contact.point) < 1.0E-8)
				.isPresent();
	}

	static OrientedBox positionProp(
			PhysicsPropEntity prop,
			Contact contact,
			Player player,
			ItemStack stack,
			Vec3 eye) {
		boolean hanging = naturalHang(stack, contact);
		prop.setPhysicsRotation(PlacementSearch.orientation(contact.normal, contact.point, player, isBasin(stack), eye, hanging));
		OrientedBox body = EntityContactBoxes.at(prop, Vec3.ZERO, 1.0F);
		Vec3 normal = contact.normal;
		Vec3 anchor = body.deepestContactPoint(normal);
		anchor = anchor.add(normal.scale(body.center().subtract(anchor).dot(normal) - body.projectedRadius(normal)));
		if (hanging && !player.isShiftKeyDown() && Math.abs(normal.y) < 0.5) {
			anchor = anchor.add(0, body.bounds().maxY - anchor.y, 0);
		}
		Vec3 position = contact.point.subtract(anchor).add(normal.scale(PlacementSearch.SEPARATION));
		prop.setPos(position.x, position.y, position.z);
		prop.setOldPosAndRot();
		return body.move(position);
	}

	private static List<Obstacle> obstacles(
			Level level,
			PhysicsPropEntity prop,
			@Nullable Entity support,
			AABB region, float partialTick) {
		List<Obstacle> obstacles = new ArrayList<>();
		for (VoxelShape collision : level.getBlockCollisions(prop, region)) {
			for (AABB box : collision.toAabbs()) {
				obstacles.add(new Obstacle(OrientedBox.fromAabb(box), box));
			}
		}
		for (Entity other : level.getEntities(prop, region.inflate(EntityContactBoxes.BROAD_PHASE_MARGIN),
				entity -> entity != support && !entity.isSpectator() && (entity instanceof PhysicsPropEntity otherProp
						? otherProp.participatesInObbContact() : entity.canBeCollidedWith()))) {
			OrientedBox shape = EntityContactBoxes.at(other, partialTick);
			obstacles.add(new Obstacle(shape, shape.bounds()));
		}
		return obstacles;
	}

	static boolean fitsAt(Level level, PhysicsPropEntity prop, OrientedBox body, float partialTick) {
		return fits(level, body, obstacles(level, prop, null, body.bounds(), partialTick));
	}

	private static boolean fits(Level level, OrientedBox body, List<Obstacle> obstacles) {
		AABB bounds = body.bounds();
		if (!level.getWorldBorder().isWithinBounds(bounds) || bounds.minY < level.getMinBuildHeight()
				|| bounds.maxY > level.getMaxBuildHeight()) {
			return false;
		}
		for (Obstacle obstacle : obstacles) {
			if (bounds.intersects(obstacle.bounds()) && body.minimumTranslationVector(obstacle.shape()) != null) {
				return false;
			}
		}
		return true;
	}

	private static boolean isBasin(ItemStack stack) {
		return stack.is(YearEchoItems.IRON_BASIN.get()) || stack.is(Items.BUCKET);
	}

	public static boolean canPlace(Player player, ItemStack stack) {
		return isPlaceable(stack) && (player.isShiftKeyDown() || !stack.is(Items.FIREWORK_ROCKET));
	}

	public static boolean isPlaceable(ItemStack stack) {
		return isBasin(stack)
				|| stack.is(YearEchoItems.SKY_MONKEY.get())
				|| stack.is(Items.FIREWORK_ROCKET)
				|| FirecrackerItem.canLight(stack)
				|| stack.is(YearEchoItems.FIREWORK_TUBE_LONG.get())
				|| stack.is(YearEchoItems.FIREWORK_TUBE_NORMAL.get())
				|| stack.is(YearEchoItems.FIRECRACKER_TWO_STAGE.get())
				|| stack.is(YearEchoItems.FIREWORK_TUBE_LARGE.get());
	}

	private static PhysicsPropEntity create(Player player, ItemStack stack) {
		return create(player.level(), stack, player);
	}

	public static PhysicsPropEntity create(Level level, ItemStack stack, @Nullable Player player) {
		if (!isPlaceable(stack)) {
			throw new IllegalArgumentException("Not a physical prop: " + stack);
		}
		if (isBasin(stack)) {
			FlyingBasinEntity basin = new FlyingBasinEntity(YearEchoEntityTypes.FLYING_BASIN.get(), level);
			basin.setBucket(stack.is(Items.BUCKET));
			return basin;
		}
		if (FirecrackerItem.isThrowable(stack)) {
			ThrownFirecracker cracker = new ThrownFirecracker(FirecrackerItem.projectileType(stack), level);
			cracker.setOwner(player);
			cracker.setItem(stack.copyWithCount(1));
			return cracker;
		}
		if (stack.is(YearEchoItems.FIRECRACKER_CHAIN.get())) {
			return FirecrackerChainEntity.create(level, stack);
		}
		FireworkCarrierEntity carrier;
		boolean monkey = stack.is(YearEchoItems.SKY_MONKEY.get());
		boolean rocket = stack.is(Items.FIREWORK_ROCKET);
		boolean tube = stack.is(YearEchoItems.FIREWORK_TUBE_LONG.get());
		if (monkey || rocket || tube || stack.is(YearEchoItems.FIREWORK_TUBE_NORMAL.get())) {
			var type = monkey ? YearEchoEntityTypes.SKY_MONKEY : tube ? YearEchoEntityTypes.FIREWORK_TUBE_LONG : rocket ? YearEchoEntityTypes.FIREWORK_ROCKET : YearEchoEntityTypes.FIREWORK_TUBE_NORMAL;
			FireworkTubeEntity firework = new FireworkTubeEntity(type.get(), level);
			firework.setIgnited(false);
			firework.setFuseTicks(0);
			carrier = firework;
		} else {
			if (stack.is(YearEchoItems.FIRECRACKER_TWO_STAGE.get())) {
				TwoStageFirecrackerEntity cracker = new TwoStageFirecrackerEntity(YearEchoEntityTypes.FIRECRACKER_TWO_STAGE.get(), level);
				cracker.setIgnited(false);
				cracker.setFuseTicks(0);
				carrier = cracker;
			} else {
				carrier = new LargeFireworkTubeEntity(YearEchoEntityTypes.FIREWORK_TUBE_LARGE.get(), level);
			}
		}
		carrier.setWaterproof(FirecrackerWaterproof.hasCoating(stack));
		carrier.loadProgram(stack);
		return carrier;
	}


	record Contact(BlockPos block, Vec3 point, Vec3 normal, @Nullable Entity support) {

		Direction blockFace() {
			return Direction.getNearest(normal.x, normal.y, normal.z);
		}

		Contact at(Vec3 position) {
			return new Contact(support == null ? block : BlockPos.containing(position), position, normal, support);
		}
	}
}

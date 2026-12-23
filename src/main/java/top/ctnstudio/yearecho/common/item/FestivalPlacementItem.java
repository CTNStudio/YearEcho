package top.ctnstudio.yearecho.common.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;
import top.ctnstudio.yearecho.common.entity.firework.BigRedFirecracker;
import top.ctnstudio.yearecho.common.entity.firework.FestivalGeoEntity;
import top.ctnstudio.yearecho.common.entity.firework.RocketChairEntity;
import top.ctnstudio.yearecho.registry.ModEntityTypes;
import top.ctnstudio.yearecho.registry.ModItems;

public class FestivalPlacementItem extends Item {
	public FestivalPlacementItem(Properties properties) {
		super(properties.stacksTo(1));
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Player player = context.getPlayer();
		if (player == null) return InteractionResult.PASS;
		if (!(context.getLevel() instanceof ServerLevel server)) return InteractionResult.SUCCESS;

		Vec3 point = context.getClickLocation().add(0, 0.01, 0);
		FestivalGeoEntity entity;
		if (this == ModItems.BIG_RED_FIRECRACKER.get()) {
			BigRedFirecracker line = new BigRedFirecracker(ModEntityTypes.BIG_RED_FIRECRACKER.get(), server);
			line.begin(player);
			entity = line;
		} else {
			boolean bamboo = this == ModItems.BAMBOO_ROCKET_CHAIR.get();
			entity = new RocketChairEntity(bamboo ? ModEntityTypes.BAMBOO_ROCKET_CHAIR.get() : ModEntityTypes.OAK_ROCKET_CHAIR.get(), server);
		}
		entity.setPos(point);
		entity.setYRot(player.getYRot());
		if (!server.noCollision(entity) || !server.addFreshEntity(entity)) return InteractionResult.FAIL;
		if (!player.isCreative()) {
			context.getItemInHand().shrink(1);
		}
		return InteractionResult.SUCCESS;
	}
}

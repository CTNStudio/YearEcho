package top.ctnstudio.yearecho.world.item.firecracker;

import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;
import top.ctnstudio.yearecho.util.firecracker.FuseIgnitionUtil;
import top.ctnstudio.yearecho.world.entity.projectile.firecracker.ThrownSnapCracker;

public class SnapCrackerItem extends Item implements ProjectileItem {
	private static final float THROW_SPEED = 1.5F;
	private static final float THROW_INACCURACY = 1.0F;

	public SnapCrackerItem(Item.Properties properties) {
		super(properties);
	}

	@Override
	public @NotNull InteractionResult use(Level level, Player player, @NotNull InteractionHand hand) {
		player.startUsingItem(hand);
		return InteractionResult.CONSUME;
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity user) {
		return FirecrackerItem.USE_TICKS;
	}

	@Override
	public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int timeLeft) {
		if (level.isClientSide() || !(user instanceof Player player) || player.getUseItem() != stack) {
			return false;
		}

		ThrownSnapCracker projectile = new ThrownSnapCracker(level, player, stack.copyWithCount(1));
		projectile.thrownByHand();
		float ticks = net.minecraft.util.Mth.clamp(FirecrackerItem.USE_TICKS - timeLeft, 0, FirecrackerItem.FULL_CHARGE_TICKS);
		float speed = THROW_SPEED * (1 + ticks / (2 * FirecrackerItem.FULL_CHARGE_TICKS));
		projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, speed, THROW_INACCURACY);
		if (!level.addFreshEntity(projectile)) return false;

		level.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.SNOWBALL_THROW, SoundSource.NEUTRAL,
				0.5F, 0.4F / (level.getRandom().nextFloat() * 0.4F + 0.8F));
		FuseIgnitionUtil.consumeLaunched(player, stack);
		player.awardStat(Stats.ITEM_USED.get(this));
		return true;
	}

	@Override
	public @NotNull Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction direction) {
		return new ThrownSnapCracker(level, pos.x(), pos.y(), pos.z(), stack);
	}
}

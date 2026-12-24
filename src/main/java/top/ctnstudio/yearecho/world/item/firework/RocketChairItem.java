package top.ctnstudio.yearecho.world.item.firework;

import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEntity;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;

public class RocketChairItem extends Item {
	private final boolean bamboo;

	public RocketChairItem(Properties properties, boolean bamboo) {
		super(properties.stacksTo(1));
		this.bamboo = bamboo;
	}

	private static float fuel(ItemStack stack) {
		return stack.getOrDefault(YearEchoDataComponents.ROCKET_CHAIR_FUEL.get(), 0F);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		var level = context.getLevel();
		var stack = context.getItemInHand();
		var point = context.getClickLocation();
		var chair = new RocketChairEntity(bamboo ? YearEchoEntityTypes.BAMBOO_ROCKET_CHAIR.get() : YearEchoEntityTypes.OAK_ROCKET_CHAIR.get(), level);
		chair.snapTo(point.x, point.y, point.z, context.getRotation(), 0);
		if (!level.noCollision(chair) || !level.isUnobstructed(chair)) return InteractionResult.FAIL;
		if (!level.isClientSide()) {
			chair.place(bamboo, fuel(stack));
			if (!level.addFreshEntity(chair)) return InteractionResult.FAIL;
			stack.consume(1, context.getPlayer());
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return fuel(stack) < 100;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Mth.ceil(13 * fuel(stack) / 100);
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return 0xffbc39;
	}

}

package top.ctnstudio.yearecho.world.item.firework;

import com.geckolib.animatable.client.GeoRenderProvider;
import com.geckolib.animatable.GeoItem;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import top.ctnstudio.yearecho.client.render.item.RocketChairItemRenderer;
import java.util.function.Consumer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import top.ctnstudio.yearecho.world.entity.firework.RocketChairEntity;
import top.ctnstudio.yearecho.registry.YearEchoDataComponents;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;

public class RocketChairItem extends Item implements GeoItem {
	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private final boolean bamboo;

	public RocketChairItem(Properties properties, boolean bamboo) {
		super(properties.stacksTo(1));
		this.bamboo = bamboo;
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

	@Override
	public void createGeoRenderer(Consumer<GeoRenderProvider> consumer) {
		consumer.accept(new RocketChairItemRenderer(bamboo));
	}

	private static float fuel(ItemStack stack) {
		return stack.getOrDefault(YearEchoDataComponents.ROCKET_CHAIR_FUEL.get(), 50F);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		var level = context.getLevel();
		var stack = context.getItemInHand();
		var point = context.getClickLocation();
		var chair = new RocketChairEntity(YearEchoEntityTypes.ROCKET_CHAIR.get(), level);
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

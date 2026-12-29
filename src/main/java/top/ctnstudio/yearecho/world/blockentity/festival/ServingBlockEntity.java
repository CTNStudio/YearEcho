package top.ctnstudio.yearecho.world.blockentity.festival;

import com.geckolib.animatable.GeoBlockEntity;
import com.geckolib.animatable.instance.AnimatableInstanceCache;
import com.geckolib.animatable.manager.AnimatableManager;
import com.geckolib.util.GeckoLibUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import top.ctnstudio.yearecho.registry.YearEchoBlockEntityTypes;

public class ServingBlockEntity extends BlockEntity implements GeoBlockEntity {
	private ItemStack serving = ItemStack.EMPTY;
	private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

	public ServingBlockEntity(BlockPos pos, BlockState state) {
		super(YearEchoBlockEntityTypes.SERVING.get(), pos, state);
	}

	public ItemStack serving() {
		return serving.copy();
	}

	public void remember(ItemStack stack) {
		serving = stack.copyWithCount(1);
		setChanged();
	}

	@Override
	protected void saveAdditional(ValueOutput tag) {
		super.saveAdditional(tag);
		tag.store("Serving", ItemStack.OPTIONAL_CODEC, serving);
	}

	@Override
	protected void loadAdditional(ValueInput tag) {
		super.loadAdditional(tag);
		serving = tag.read("Serving", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		// 外观只需要方块状态里的份数，服务端的馅料与分食记录不能进入区块同步。
		return new CompoundTag();
	}

	@Override
	public AnimatableInstanceCache getAnimatableInstanceCache() {
		return cache;
	}

	@Override
	public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}
}

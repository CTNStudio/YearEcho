package top.ctnstudio.yearecho.mixin.client.creative;

import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.ItemPickerMenu;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import top.ctnstudio.yearecho.api.creative.CreativeTabLayout;
import top.ctnstudio.yearecho.client.creative.CreativeTabScreenState;

import java.util.Collection;

@Mixin(value = CreativeModeInventoryScreen.class, priority = 900)
public abstract class CreativeInventoryScreenMixin implements CreativeTabScreenState.Access {
	@Shadow
	private static CreativeModeTab selectedTab;
	@Unique
	private final CreativeTabScreenState yearEcho$creativeState = new CreativeTabScreenState();
	@Shadow
	private float scrollOffs;

	@Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
	private void yearEcho$ignoreBannerClick(@Nullable Slot slot, int index, int button, ClickType click, CallbackInfo callback) {
		if (slot != null && yearEcho$creativeState.isBannerSlot(slot.index, scrollOffs)) {
			callback.cancel();
		}
	}

	@Inject(method = "selectTab", at = @At("HEAD"))
	private void yearEcho$clearCreativeLayout(CreativeModeTab tab, CallbackInfo callback) {
		yearEcho$creativeState.clear();
	}

	@Inject(method = "selectTab", at = @At("TAIL"))
	private void yearEcho$activateCreativeLayout(CreativeModeTab tab, CallbackInfo callback) {
		if (!tab.hasSearchBar()) {
			yearEcho$refreshCreativeLayout();
		}
	}

	@Inject(method = "refreshCurrentTabContents", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen$ItemPickerMenu;getScrollForRowIndex(I)F"))
	private void yearEcho$refreshCreativeTabContents(Collection<ItemStack> items, CallbackInfo callback) {
		if (!selectedTab.hasSearchBar()) {
			yearEcho$refreshCreativeLayout();
		}
	}

	@Inject(method = "refreshSearchResults", at = @At("TAIL"))
	private void yearEcho$refreshCreativeSearch(CallbackInfo callback) {
		yearEcho$refreshCreativeLayout();
	}

	@Unique
	private void yearEcho$refreshCreativeLayout() {
		CreativeTabLayout layout = yearEcho$findLayout();
		if (layout == null) {
			yearEcho$creativeState.clear();
			return;
		}

		var menu = yearEcho$menu();
		yearEcho$creativeState.apply(layout, menu.items);
		if (!menu.canScroll()) {
			scrollOffs = 0;
		}
		menu.scrollTo(scrollOffs);
	}

	@ModifyArg(method = {"refreshCurrentTabContents", "resize"}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen$ItemPickerMenu;scrollTo(F)V"), index = 0)
	private float yearEcho$normalizeScroll(float offset) {
		if (yearEcho$findLayout() != null && !yearEcho$menu().canScroll()) {
			scrollOffs = 0.0F;
			return 0.0F;
		}
		return offset;
	}

	@Override
	public CreativeTabScreenState yearEcho$creativeState() {
		return yearEcho$creativeState;
	}

	@Override
	public float yearEcho$scroll() {
		return scrollOffs;
	}

	@Unique
	private @Nullable CreativeTabLayout yearEcho$findLayout() {
		return selectedTab.getType() == CreativeModeTab.Type.CATEGORY
				? CreativeTabLayout.find(selectedTab) : null;
	}

	@Unique
	private ItemPickerMenu yearEcho$menu() {
		return ((CreativeModeInventoryScreen) (Object) this).getMenu();
	}
}

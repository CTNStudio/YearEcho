package top.ctnstudio.yearecho.mixin.client;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ItemStackRenderState.class)
public interface ItemStackStateAccessor {
	@Invoker("firstLayer")
	ItemStackRenderState.LayerRenderState yearEcho$firstLayer();
}

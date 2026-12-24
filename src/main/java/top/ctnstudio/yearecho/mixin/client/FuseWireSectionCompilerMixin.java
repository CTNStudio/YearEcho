package top.ctnstudio.yearecho.mixin.client;

import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import top.ctnstudio.yearecho.world.block.firecracker.FuseWireBlock;

@Mixin(targets = "net.minecraft.client.renderer.chunk.ChunkRenderDispatcher$RenderChunk$RebuildTask")
public abstract class FuseWireSectionCompilerMixin {
	@Redirect(method = "compile", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/state/BlockState;hasBlockEntity()Z"))
	private boolean yearEcho$includeWireRenderer(BlockState state) {
		return FuseWireBlock.includeInMesh(state, state.hasBlockEntity());
	}
}

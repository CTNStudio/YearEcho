package top.ctnstudio.yearecho.events.client;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.minecraft.client.resources.model.cuboid.CuboidModel;
import net.neoforged.neoforge.client.model.UnbakedModelLoader;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.client.decoration.FixtureElements;

@EventBusSubscriber(modid = YearEcho.MOD_ID, value = Dist.CLIENT)
public final class FixtureModelLoader {
	private FixtureModelLoader() {}

	@SubscribeEvent
	public static void register(ModelEvent.RegisterLoaders event) {
		UnbakedModelLoader<CuboidModel> loader = (route, context) -> {
			var model = FixtureElements.resolve(route, Minecraft.getInstance().getResourceManager());
			return context.deserialize(model, CuboidModel.class);
		};
		event.register(YearEcho.id("fixture"), loader);
	}
}

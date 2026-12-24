package top.ctnstudio.yearecho.events;

import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.world.entity.festival.NianBeast;
import top.ctnstudio.yearecho.registry.YearEchoEntityTypes;

@EventBusSubscriber(modid = YearEcho.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class NianAttributes {
	private NianAttributes() {}

	@SubscribeEvent
	public static void register(EntityAttributeCreationEvent event) {
		event.put(YearEchoEntityTypes.NIAN_BEAST.get(), NianBeast.attributes().build());
	}
}

package top.ctnstudio.yearecho.world.item.festival;

import net.minecraft.world.item.Item;

import java.util.List;

/** 仅为旧存档保留物品和旧载荷的页码顺序。新版制作引导由原版配方书提供。 */
public class FestivalGuideItem extends Item {
	public static final List<String> PAGES = List.of("prepare", "offer", "decorate", "ward", "feast", "visit", "finale", "reunion");

	/** 旧物品不再发起主线引导或向客户端发送翻页请求。 */
	public FestivalGuideItem(Properties properties) {
		super(properties);
	}
}

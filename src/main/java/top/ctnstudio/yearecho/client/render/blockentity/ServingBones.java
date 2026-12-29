package top.ctnstudio.yearecho.client.render.blockentity;

import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.RenderPassInfo;
import net.minecraft.world.level.block.state.BlockState;
import top.ctnstudio.yearecho.client.decoration.FixtureElements;
import top.ctnstudio.yearecho.world.block.festival.FeastBlock;
import top.ctnstudio.yearecho.world.block.festival.WholeFishBlock;

final class ServingBones {
	private ServingBones() {}

	static void apply(BlockState block, RenderPassInfo<?> pass, BoneSnapshots snapshots) {
		FeastBlock dishBlock = (FeastBlock) block.getBlock();
		int count = FixtureElements.servingStage(dishBlock instanceof WholeFishBlock, block.getValue(dishBlock.portions()));
		for (var bone : pass.model().topLevelBones()) {
			snapshots.get(bone).skipRender(hidden(bone.name(), count));
		}
	}

	// Portions accumulate. A changing liquid surface has one exact level per serving count.
	private static boolean hidden(String name, int count) {
		if (name.startsWith("portion_")) {
			// Interleaved details stay in their original translucent draw order.
			int end = name.indexOf('.', 8);
			return count < Integer.parseInt(name, 8, end < 0 ? name.length() : end, 10);
		}
		if (name.startsWith("level_")) return count != Integer.parseInt(name.substring(6));
		return false;
	}

	static String geometry(String dish) {
		return switch (dish) {
			case "chong_tea_set", "wanhua_tea_set" -> "babao_tea_set";
			case "guifeng_soup", "lanman", "xueguan_soup" -> "gexi";
			case "sauce_dish_with_vinegar" -> "sauce_dish_with_sauce";
			case "sticky_bean_bun_set" -> "pitier_mangda_set";
			case "youxiang_set" -> "sanzi_set";
			case "fried_rice_cake" -> "rice_cake";
			case "fried_rice_cake_with_sauce" -> "rice_cake_with_sauce";
			default -> dish;
		};
	}
}

package top.ctnstudio.yearecho.data.client.lang;

import net.minecraft.data.PackOutput;

/** 只补充该端独有的筛选器和驾驶界面文案。 */
public class PortZhCnLanguageProvider extends ZhCnLanguageProvider {
	public PortZhCnLanguageProvider(PackOutput output) {
		super(output);
	}

	@Override
	protected void addTranslations() {
		super.addTranslations();
		add("creative.yearecho.filter.decoration", "装饰");
		add("creative.yearecho.filter.fireworks", "烟花");
		add("creative.yearecho.filter.food", "食物");
		add("creative.yearecho.filter.next_page", "下一组筛选");
		add("creative.yearecho.filter.previous_page", "上一组筛选");
		add("creative.yearecho.group.firecrackers", "爆竹类");
		add("creative.yearecho.group.fireworks", "烟花");
		add("creative.yearecho.group.lanterns", "灯笼");
		add("creative.yearecho.group.tubes", "礼花类");
		add("hud.yearecho.rocket_chair", "燃料 %s%%   温度 %s%%");
	}
}

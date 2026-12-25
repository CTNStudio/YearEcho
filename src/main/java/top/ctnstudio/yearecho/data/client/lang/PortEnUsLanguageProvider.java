package top.ctnstudio.yearecho.data.client.lang;

import net.minecraft.data.PackOutput;

/** 只补充该端独有的筛选器和驾驶界面文案。 */
public class PortEnUsLanguageProvider extends EnUsLanguageProvider {
	public PortEnUsLanguageProvider(PackOutput output) {
		super(output);
	}

	@Override
	protected void addTranslations() {
		super.addTranslations();
		add("creative.yearecho.filter.decoration", "Decor");
		add("creative.yearecho.filter.fireworks", "Fireworks");
		add("creative.yearecho.filter.food", "Food");
		add("creative.yearecho.filter.next_page", "Next filters");
		add("creative.yearecho.filter.previous_page", "Previous filters");
		add("creative.yearecho.group.firecrackers", "Firecrackers");
		add("creative.yearecho.group.fireworks", "Fireworks");
		add("creative.yearecho.group.lanterns", "Lanterns");
		add("creative.yearecho.group.tubes", "Aerial Salutes");
		add("hud.yearecho.rocket_chair", "Fuel %s%%   Heat %s%%");
	}
}

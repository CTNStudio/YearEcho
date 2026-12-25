package top.ctnstudio.yearecho.data.client.lang;

import net.minecraft.data.PackOutput;

/** 只补充该端独有的驾驶界面文案。 */
public class PortZhCnLanguageProvider extends ZhCnLanguageProvider {
	public PortZhCnLanguageProvider(PackOutput output) {
		super(output);
	}

	@Override
	protected void addTranslations() {
		super.addTranslations();
		add("hud.yearecho.rocket_chair", "燃料 %s%%   温度 %s%%");
	}
}

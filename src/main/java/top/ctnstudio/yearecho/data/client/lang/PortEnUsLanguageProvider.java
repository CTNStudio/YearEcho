package top.ctnstudio.yearecho.data.client.lang;

import net.minecraft.data.PackOutput;

/** 只补充该端独有的驾驶界面文案。 */
public class PortEnUsLanguageProvider extends EnUsLanguageProvider {
	public PortEnUsLanguageProvider(PackOutput output) {
		super(output);
	}

	@Override
	protected void addTranslations() {
		super.addTranslations();
		add("hud.yearecho.rocket_chair", "Fuel %s%%   Heat %s%%");
	}
}

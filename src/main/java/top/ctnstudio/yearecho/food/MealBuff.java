package top.ctnstudio.yearecho.food;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import top.ctnstudio.yearecho.YearEcho;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class MealBuff extends MobEffect {
	public static final DeferredRegister<MobEffect> TYPES = DeferredRegister.create(Registries.MOB_EFFECT, YearEcho.MOD_ID);
	public static final DeferredHolder<MobEffect, MobEffect> WARM = TYPES.register("meal_warm", () -> new MealBuff("warm"));
	public static final DeferredHolder<MobEffect, MobEffect> FORTUNE = TYPES.register("meal_fortune", () -> new MealBuff("fortune"));
	public static final DeferredHolder<MobEffect, MobEffect> WINDOW = TYPES.register("meal_window", () -> new MealBuff("window"));
	public static final DeferredHolder<MobEffect, MobEffect> BAN = TYPES.register("meal_ban", () -> new MealBuff("ban"));
	public static final DeferredHolder<MobEffect, MobEffect> WOOL = TYPES.register("meal_wool", () -> new MealBuff("wool"));
	public static final DeferredHolder<MobEffect, MobEffect> PIERCE = TYPES.register("meal_pierce", () -> new MealBuff("pierce"));
	public static final DeferredHolder<MobEffect, MobEffect> DELAY = TYPES.register("meal_delay", () -> new MealBuff("delay"));
	public static final DeferredHolder<MobEffect, MobEffect> HEART = TYPES.register("meal_heart", () -> new MealBuff("heart"));
	public static final DeferredHolder<MobEffect, MobEffect> TEA = TYPES.register("meal_tea", () -> new MealBuff("tea"));
	public static final DeferredHolder<MobEffect, MobEffect> BLOOD = TYPES.register("meal_blood", () -> new MealBuff("blood"));
	public static final DeferredHolder<MobEffect, MobEffect> CHILI = TYPES.register("meal_chili", () -> new MealBuff("chili"));
	public static final DeferredHolder<MobEffect, MobEffect> GOLD = TYPES.register("meal_gold", () -> new MealBuff("gold"));
	public static final DeferredHolder<MobEffect, MobEffect> SLOW = TYPES.register("meal_slow", () -> new MealBuff("slow"));
	public static final DeferredHolder<MobEffect, MobEffect> FASTING = TYPES.register("meal_fasting", () -> new MealBuff("fasting"));
	public static final DeferredHolder<MobEffect, MobEffect> FISH = TYPES.register("meal_fish", () -> new MealBuff("fish"));
	public static final DeferredHolder<MobEffect, MobEffect> TIDE = TYPES.register("meal_tide", () -> new MealBuff("tide"));
	public static final DeferredHolder<MobEffect, MobEffect> POWER = TYPES.register("meal_power", () -> new MealBuff("power"));

	public static final DeferredHolder<MobEffect, MobEffect> SPRING = TYPES.register("meal_spring", () -> new MealBuff("spring"));

	private MealBuff(String key) {
		super(key.equals("ban") ? MobEffectCategory.HARMFUL : key.equals("window")
				? MobEffectCategory.NEUTRAL : MobEffectCategory.BENEFICIAL, 0xe4a051);
		if (key.equals("heart")) {
			addAttributeModifier(Attributes.MAX_HEALTH, YearEcho.id("meal_heart"), 6, AttributeModifier.Operation.ADD_VALUE);
		}
		if (key.equals("fortune")) {
			addAttributeModifier(Attributes.ARMOR_TOUGHNESS, YearEcho.id("meal_fortune"), 1, AttributeModifier.Operation.ADD_VALUE);
		}
		if (key.equals("power")) {
			addAttributeModifier(Attributes.ATTACK_DAMAGE, YearEcho.id("meal_power"), 3, AttributeModifier.Operation.ADD_VALUE);
		}
	}
}

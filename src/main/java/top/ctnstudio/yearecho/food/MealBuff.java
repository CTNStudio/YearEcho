package top.ctnstudio.yearecho.food;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import top.ctnstudio.yearecho.YearEcho;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class MealBuff extends MobEffect {
	public static final DeferredRegister<MobEffect> TYPES = DeferredRegister.create(Registries.MOB_EFFECT, YearEcho.MOD_ID);
	public static final RegistryObject<MobEffect> WARM = TYPES.register("meal_warm", () -> new MealBuff("warm"));
	public static final RegistryObject<MobEffect> FORTUNE = TYPES.register("meal_fortune", () -> new MealBuff("fortune"));
	public static final RegistryObject<MobEffect> WINDOW = TYPES.register("meal_window", () -> new MealBuff("window"));
	public static final RegistryObject<MobEffect> BAN = TYPES.register("meal_ban", () -> new MealBuff("ban"));
	public static final RegistryObject<MobEffect> WOOL = TYPES.register("meal_wool", () -> new MealBuff("wool"));
	public static final RegistryObject<MobEffect> PIERCE = TYPES.register("meal_pierce", () -> new MealBuff("pierce"));
	public static final RegistryObject<MobEffect> DELAY = TYPES.register("meal_delay", () -> new MealBuff("delay"));
	public static final RegistryObject<MobEffect> HEART = TYPES.register("meal_heart", () -> new MealBuff("heart"));
	public static final RegistryObject<MobEffect> TEA = TYPES.register("meal_tea", () -> new MealBuff("tea"));
	public static final RegistryObject<MobEffect> BLOOD = TYPES.register("meal_blood", () -> new MealBuff("blood"));
	public static final RegistryObject<MobEffect> CHILI = TYPES.register("meal_chili", () -> new MealBuff("chili"));
	public static final RegistryObject<MobEffect> GOLD = TYPES.register("meal_gold", () -> new MealBuff("gold"));
	public static final RegistryObject<MobEffect> SLOW = TYPES.register("meal_slow", () -> new MealBuff("slow"));
	public static final RegistryObject<MobEffect> FASTING = TYPES.register("meal_fasting", () -> new MealBuff("fasting"));
	public static final RegistryObject<MobEffect> FISH = TYPES.register("meal_fish", () -> new MealBuff("fish"));
	public static final RegistryObject<MobEffect> TIDE = TYPES.register("meal_tide", () -> new MealBuff("tide"));
	public static final RegistryObject<MobEffect> POWER = TYPES.register("meal_power", () -> new MealBuff("power"));

	public static final RegistryObject<MobEffect> SPRING = TYPES.register("meal_spring", () -> new MealBuff("spring"));

	private MealBuff(String key) {
		super(key.equals("ban") ? MobEffectCategory.HARMFUL : key.equals("window")
				? MobEffectCategory.NEUTRAL : MobEffectCategory.BENEFICIAL, 0xe4a051);
		if (key.equals("heart")) {
			addAttributeModifier(Attributes.MAX_HEALTH, "721fa6b7-72a4-42de-a501-233292806106", 6, AttributeModifier.Operation.ADDITION);
		}
		if (key.equals("fortune")) {
			addAttributeModifier(Attributes.ARMOR_TOUGHNESS, "721fa6b7-72a4-42de-a501-233292806101", 1, AttributeModifier.Operation.ADDITION);
		}
		if (key.equals("power")) {
			addAttributeModifier(Attributes.ATTACK_DAMAGE, "721fa6b7-72a4-42de-a501-233292806103", 3, AttributeModifier.Operation.ADDITION);
		}
	}

	@Override
	public void removeAttributeModifiers(net.minecraft.world.entity.LivingEntity entity,
			net.minecraft.world.entity.ai.attributes.AttributeMap attributes, int amplifier) {
		boolean heart = this == HEART.get();
		if (heart) {
			entity.getPersistentData().remove("yearecho_meal_floor");
		}
		super.removeAttributeModifiers(entity, attributes, amplifier);
		if (heart && entity.getHealth() > entity.getMaxHealth()) {
			entity.setHealth(entity.getMaxHealth());
		}
	}
}

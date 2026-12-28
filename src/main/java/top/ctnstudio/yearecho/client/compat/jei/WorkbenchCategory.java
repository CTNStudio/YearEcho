package top.ctnstudio.yearecho.client.compat.jei;

import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.NotNull;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.api.firework.FireworkProgram;
import top.ctnstudio.yearecho.api.firework.FireworkProgram.Action;
import top.ctnstudio.yearecho.api.firework.FireworkProgram.Shape;
import top.ctnstudio.yearecho.api.firework.FireworkProgram.Shot;
import top.ctnstudio.yearecho.common.firework.CrackerProgram;
import top.ctnstudio.yearecho.common.firework.WorkbenchOrder;
import top.ctnstudio.yearecho.common.firework.ShowItems;
import top.ctnstudio.yearecho.common.firework.WorkbenchRules;
import top.ctnstudio.yearecho.registry.YearEchoItems;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class WorkbenchCategory extends AbstractRecipeCategory<WorkbenchCategory.Example> {
	public static final RecipeType<Example> TYPE = RecipeType.create(YearEcho.MOD_ID, "firework_workbench", Example.class);

	public WorkbenchCategory(IGuiHelper gui) {
		super(TYPE, Component.translatable("show.yearecho.category"),
				gui.createDrawableItemStack(new ItemStack(YearEchoItems.FIREWORK_WORKBENCH.get())), 156, 78);
	}

	public static List<Example> examples() {
		List<Example> examples = new ArrayList<>();
		for (Item item : List.of(Items.FIREWORK_ROCKET, YearEchoItems.FIREWORK_TUBE_NORMAL.get(),
				YearEchoItems.FIREWORK_TUBE_LONG.get(), YearEchoItems.FIREWORK_TUBE_LARGE.get())) {
			ItemStack input = new ItemStack(item);
			var original = WorkbenchOrder.original(input);
			for (Shape shape : Shape.values()) {
				var shots = new ArrayList<>(original.shots());
				var base = shots.get(0);
				if (base.shape() == shape) continue;

				shots.set(0, new Shot(shape, base.primary(), base.secondary(), base.fade(), base.trail(), base.flicker(),
						base.flight(), base.speed(), base.size(), base.density(), base.duration(), base.trigger(), base.action(), base.pattern()));
				add(examples, input, new FireworkProgram(original.fuse(), original.interval(), shots).encode(),
						"shape." + shape.name().toLowerCase(Locale.ROOT));
			}
		}
		addRocketExamples(examples);
		for (Item item : List.of(YearEchoItems.FIRECRACKER_NORMAL.get(), YearEchoItems.FIRECRACKER_SNAP.get(),
				YearEchoItems.FIRECRACKER_CHAIN.get(), YearEchoItems.FIRECRACKER_LARGE.get(), YearEchoItems.FIRECRACKER_MATCH.get(),
				YearEchoItems.FIRECRACKER_TWO_STAGE.get(), YearEchoItems.SKY_MONKEY.get(), YearEchoItems.BIG_RED_FIRECRACKER.get())) {
			ItemStack input = new ItemStack(item);
			var base = CrackerProgram.original(input);
			for (int color = 1; color <= 16; color++) {
				add(examples, input, base.change(0, color).encode(), "cracker0");
			}
			for (int effect = 1; effect <= 3; effect++) {
				add(examples, input, base.change(0, effect << 5).encode(), "effect" + effect);
			}
			if (item == YearEchoItems.FIRECRACKER_LARGE.get()) {
				add(examples, input, new CrackerProgram(1, base.sequence()).encode(), "power");
			}
		}
		return List.copyOf(examples);
	}

	private static void addRocketExamples(List<Example> examples) {
		ItemStack input = new ItemStack(Items.FIREWORK_ROCKET);
		Shot base = Shot.festival();
		Shot plain = new Shot(Shape.SMALL_BALL, base.primary(), base.secondary(), -1, false, false, 1,
				10, 10, 96, 40, base.trigger(), Action.BLOOM, base.pattern());
		ShowItems.apply(input, new FireworkProgram(1, 20, List.of(plain)));
		for (String key : List.of("shape.large_ball", "trail", "twinkle", "action1", "action2", "fade")) {
			var next = new Shot(key.startsWith("shape") ? Shape.LARGE_BALL : plain.shape(), plain.primary(), plain.secondary(),
					key.equals("fade") ? FireworkProgram.GOLD : -1, key.equals("trail"), key.equals("twinkle"), 1, 10, 10,
					96, 40, plain.trigger(), key.equals("action1") ? Action.SPLIT : key.equals("action2") ? Action.ECHO : Action.BLOOM,
					plain.pattern());
			add(examples, input, new FireworkProgram(1, 20, List.of(next)).encode(), key);
		}
	}

	private static void add(List<Example> examples, ItemStack input, String encoded, String label) {
		var order = WorkbenchOrder.quote(input, encoded, WorkbenchRules.client());
		if (order == null) throw new IllegalStateException(label);

		examples.add(new Example(input, order, label));
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, Example recipe, @NotNull IFocusGroup focuses) {
		builder.addInputSlot(5, 5).setStandardSlotBackground().addItemStack(recipe.input());
		int x = 41;
		for (var entry : recipe.order().price().entrySet()) {
			builder.addInputSlot(x, 5).setStandardSlotBackground().addItemStack(new ItemStack(entry.getKey(), entry.getValue()));
			x += 19;
		}
		// JEI distinguishes vanilla rocket components. Index its base stack without changing the displayed result.
		if (recipe.input().is(Items.FIREWORK_ROCKET)) {
			builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStack(new ItemStack(Items.FIREWORK_ROCKET));
		}
		builder.addOutputSlot(132, 5).setOutputSlotBackground().addItemStack(recipe.order().result());
	}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, Example recipe, @NotNull IFocusGroup focuses) {
		builder.addRecipePlusSign().setPosition(25, 7);
		builder.addRecipeArrow().setPosition(98, 5);
		builder.addText(Component.translatable("show.yearecho." + recipe.label()), 148, 12).setPosition(4, 29).setColor(0xff333333);
		builder.addText(Component.translatable("show.yearecho.recipeNote"), 148, 32).setPosition(4, 42).setColor(0xff555555);
	}

	public record Example(ItemStack input, WorkbenchOrder order, String label) {
	}
}

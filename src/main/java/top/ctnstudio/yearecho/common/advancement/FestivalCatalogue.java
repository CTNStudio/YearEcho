package top.ctnstudio.yearecho.common.advancement;

import net.minecraft.world.item.Item;
import top.ctnstudio.yearecho.YearEcho;
import top.ctnstudio.yearecho.registry.YearEchoItems;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/** 策划序号只供服务端事件路由，存档始终使用稳定的独立路径。 */
public class FestivalCatalogue {
	public static final String CRITERION = "completed";
	public static final List<Group> GROUPS = List.of(
			new Group("ignition", "点火与投掷", "Ignition and Throws"),
			new Group("relay", "接力与巧用", "Chains and Tricks"),
			new Group("basins", "盆桶与水花", "Basins and Splashes"),
			new Group("fireworks", "烟花与飞行", "Fireworks and Flight"),
			new Group("traditions", "布置与年俗", "Decorations and Customs"),
			new Group("dinner", "年饭与赠礼", "Feasts and Gifts"));
	public static final List<Entry> ENTRIES = List.of(
			new Entry(1, GROUPS.get(0), "first_bang", YearEchoItems.FIRECRACKER_NORMAL,
					"开门红", "亲手点燃一枚普通鞭炮，等它炸响。",
					"A Good Start", "Light a regular firecracker yourself and wait for it to go off."),
			new Entry(2, GROUPS.get(0), "perfect_timing", YearEchoItems.FIRECRACKER_MATCH,
					"分秒不差", "让擦炮落地后 0.2 秒内炸响。",
					"Perfect Timing", "Have a match cracker explode within 0.2 seconds of landing."),
			new Entry(3, GROUPS.get(0), "first_snap", YearEchoItems.FIRECRACKER_SNAP,
					"一摔即响", "第一次扔响摔炮。",
					"Snap!", "Throw a snap cracker and make it pop."),
			new Entry(4, GROUPS.get(0), "long_shot", YearEchoItems.FIRECRACKER_SNAP,
					"百步穿杨", "手投摔炮直接命中水平距离至少 16 格的生物。",
					"Bullseye", "Hit a living target directly with a hand-thrown snap cracker from at least 16 horizontal blocks away."),
			new Entry(5, GROUPS.get(0), "bow_bang", YearEchoItems.FIRECRACKER_NORMAL,
					"弦外之响", "让用弓射出的鞭炮炸响。",
					"After the Twang", "Make a firecracker shot from a bow explode."),
			new Entry(6, GROUPS.get(0), "three_in_air", YearEchoItems.FIRECRACKER_TWO_STAGE,
					"三响凌空", "在 3 秒内让三枚二踢脚都在空中炸出第二响。",
					"Triple Salute", "Set off the second bursts of three different two-stage crackers in midair within three seconds."),
			new Entry(7, GROUPS.get(0), "side_impact", YearEchoItems.FIRECRACKER_TWO_STAGE,
					"横冲直撞", "让横飞的二踢脚撞到生物，炸出第二响。",
					"Broadside", "Trigger the second burst by hitting a living target with a sideways two-stage cracker."),
			new Entry(8, GROUPS.get(1), "string_relay", YearEchoItems.FIRECRACKER_CHAIN,
					"接二连三", "点一次火，让至少三挂挂鞭接力响完。",
					"Chain Reaction", "Light once and let at least three strings of firecrackers finish in succession."),
			new Entry(9, GROUPS.get(1), "roll_relay", YearEchoItems.BIG_RED_FIRECRACKER,
					"遍地开花", "让一段大地红引燃另一段。",
					"Spreading Red", "Have one roll of ground firecrackers ignite another."),
			new Entry(10, GROUPS.get(1), "four_branches", YearEchoItems.RED_FUSE,
					"四通八达", "只点一次引线，让四条支路各点响一枚鞭炮。",
					"Four Corners", "Light one fuse and set off a firecracker on each of four branches."),
			new Entry(11, GROUPS.get(1), "stuck", YearEchoItems.FIRECRACKER_NORMAL,
					"如影随形", "让黏性鞭炮粘在生物身上炸响。",
					"Clinging On", "Have a sticky firecracker explode while attached to a living creature."),
			new Entry(12, GROUPS.get(1), "escape", YearEchoItems.FIRECRACKER_NORMAL,
					"金蝉脱壳", "跳进水里，甩掉身上已点燃的黏性鞭炮。",
					"Slippery Escape", "Jump into water to shake off a lit sticky firecracker."),
			new Entry(13, GROUPS.get(1), "rainproof", YearEchoItems.LIGHTER,
					"风雨无阻", "在露天雨中成功燃放上蜡的鞭炮或烟花。",
					"Rain or Shine", "Set off a waxed firecracker or firework in the open rain."),
			new Entry(14, GROUPS.get(1), "chest", YearEchoItems.FIRECRACKER_NORMAL,
					"开箱有喜", "让鞭炮在箱子里炸响。",
					"Surprise Inside", "Set off a firecracker inside a chest."),
			new Entry(15, GROUPS.get(1), "hopper", YearEchoItems.FIRECRACKER_NORMAL,
					"烫手山芋", "让点燃的鞭炮经漏斗进入另一个容器后炸响。",
					"Hot Potato", "Let a hopper move a lit firecracker into another container before it explodes."),
			new Entry(16, GROUPS.get(2), "lid", YearEchoItems.IRON_BASIN,
					"掀锅盖", "炸飞倒扣的铁盆或空铁桶。",
					"Off Comes the Lid", "Blast an upside-down iron basin or empty bucket into the air."),
			new Entry(17, GROUPS.get(2), "lift_off", YearEchoItems.IRON_BASIN,
					"平地起飞", "站在铁盆或空铁桶上，连人带盆或桶被炸飞。",
					"Going Up", "Ride a standing iron basin or empty bucket into the air in a blast."),
			new Entry(18, GROUPS.get(2), "headgear", YearEchoItems.IRON_BASIN,
					"盆从天降", "让落下的铁盆或空铁桶自动扣在头上。",
					"Hats Off", "Catch a falling iron basin or empty bucket on your head."),
			new Entry(19, GROUPS.get(2), "fish", YearEchoItems.WHOLE_FISH,
					"年年有鱼", "把鱼炸出水面。当场炸出的鱼掉落物也算，放置者和点火者共享。",
					"A Bountiful Year", "Blast a fish out of the water. Immediate fish drops count. Both placer and igniter earn this."),
			new Entry(20, GROUPS.get(3), "sparkler", YearEchoItems.FIREWORK_SPARKLER,
					"星火点点", "亲手点燃一根仙女棒。",
					"Little Sparks", "Light a sparkler yourself."),
			new Entry(21, GROUPS.get(3), "sky_monkey", YearEchoItems.SKY_MONKEY,
					"一飞冲天", "首次成功发射窜天猴。",
					"Sky High", "Successfully launch a sky monkey."),
			new Entry(22, GROUPS.get(3), "two_hands", YearEchoItems.FIREWORK_TUBE_LONG,
					"左右开弓", "双手各持一筒长筒礼花，同一秒内各发射一次。",
					"Ambidextrous", "Hold a long firework tube in each hand and fire both within one second."),
			new Entry(23, GROUPS.get(3), "racks", YearEchoItems.FIREWORK_RACK,
					"万箭齐发", "用一次红石信号让至少三座烟花架同时点火。",
					"Volley", "Ignite three different firework racks simultaneously with one redstone signal."),
			new Entry(24, GROUPS.get(3), "remix", YearEchoItems.FIREWORK_WORKBENCH,
					"独家配方", "亲手燃放改过花型或编排的烟火。",
					"Signature Show", "Personally set off a firework with a modified pattern or sequence."),
			new Entry(25, GROUPS.get(3), "artist", YearEchoItems.FIREWORK_WORKBENCH,
					"妙笔生花", "亲手燃放自己绘制或输入文字的烟花。",
					"Skywriting", "Set off a firework featuring your own drawing or text."),
			new Entry(26, GROUPS.get(3), "chair", YearEchoItems.OAK_ROCKET_CHAIR,
					"万户烟花", "火箭椅过热后保持乘坐，直至旋转 1.2 秒后绽放烟花。",
					"Wan Hu's Flight", "Stay aboard an overheated rocket chair through its 1.2-second spin until the fireworks burst."),
			new Entry(27, GROUPS.get(4), "incense_bang", YearEchoItems.INCENSE,
					"一炷迎新", "用燃香点响鞭炮。",
					"A Fragrant Start", "Light a firecracker with burning incense."),
			new Entry(28, GROUPS.get(4), "incense_relay", YearEchoItems.INCENSE,
					"香火相传", "用燃香点燃另一支香。",
					"Passing the Flame", "Light one incense stick with another."),
			new Entry(29, GROUPS.get(4), "three_sticks", YearEchoItems.INCENSE_BURNER,
					"三炷清香", "让同一炉三支香同时点亮。",
					"Three Sticks", "Have three sticks burning in the same incense burner at once."),
			new Entry(31, GROUPS.get(4), "painting", YearEchoItems.WRITING_BRUSH,
					"挥毫迎春", "第一次用毛笔写好并保存字画。",
					"A Fresh Stroke", "Write and save your first calligraphy or painting with a brush."),
			new Entry(32, GROUPS.get(4), "couplets", YearEchoItems.VERTICAL_COUPLET,
					"对联成双", "在同一扇门两侧贴好写过的竖联，门楣上贴好写过的横批。",
					"A Perfect Pair", "Place written vertical couplets on both sides of one door and a written banner above it."),
			new Entry(33, GROUPS.get(4), "fortune", YearEchoItems.FU,
					"福到了", "亲手把福字倒贴在门上。",
					"Fortune Arrives", "Place a Fu character upside down on a door yourself."),
			new Entry(34, GROUPS.get(4), "paper_cut", YearEchoItems.PAPER_CUT,
					"剪纸迎春", "把亲手合成的窗花贴到玻璃上。",
					"Spring in the Window", "Place a paper cutting you crafted on glass."),
			new Entry(35, GROUPS.get(4), "ward", YearEchoItems.QIN_QIONG_PRINT,
					"镇宅平安", "让自己贴的门神首次驱退敌怪。两人合贴，双方解锁。",
					"Guardians", "Have your door guardians repel a hostile mob. Both partners earn this when placed together."),
			new Entry(36, GROUPS.get(4), "lantern", YearEchoItems.RED_LANTERN,
					"张灯结彩", "亲手挂起并点亮第一盏红灯笼。",
					"Light the Night", "Hang and light your first red lantern yourself."),
			new Entry(37, GROUPS.get(4), "riddle", YearEchoItems.LANTERN_RIDDLE,
					"妙笔藏谜", "亲手出一道灯谜，挂到亮着的灯笼下。",
					"Riddle Me This", "Hang your own riddle under a lit lantern."),
			new Entry(38, GROUPS.get(5), "meal", YearEchoItems.RURAL_HEARTH,
					"开锅大吉", "首次从乡村炉灶取出熟食，谁点火都算。",
					"Dinner Is Served", "Take cooked food from a rural hearth, regardless of who lit the fire."),
			new Entry(39, GROUPS.get(5), "coin", YearEchoItems.DUMPLING,
					"团圆彩头", "自己包的铜钱饺子被另一位玩家吃到，双方解锁。",
					"Lucky Bite", "Have another player eat your coin dumpling. Both players earn this."),
			new Entry(40, GROUPS.get(5), "bowl", YearEchoItems.TANGYUAN_BOWL,
					"团团圆圆", "两名玩家分吃同一碗元宵或汤圆，双方解锁。",
					"Together Again", "Share one bowl of yuanxiao or tangyuan with another player. Both earn this."),
			new Entry(41, GROUPS.get(5), "gift", YearEchoItems.RED_ENVELOPE,
					"恭喜发财", "首次拆开别人封的红包。",
					"Good Fortune", "Open a red envelope sealed by another player."));

	private static final Map<Integer, Entry> BY_NUMBER = ENTRIES.stream()
			.collect(Collectors.toUnmodifiableMap(Entry::number, Function.identity()));

	/** 序号是持久化位号，退役项留下空位，不按列表下标推导。 */
	public static Entry entry(int number) {
		Entry entry = BY_NUMBER.get(number);
		if (entry == null) throw new IllegalArgumentException("Unknown achievement " + number);
		return entry;
	}

	/** 双语生成器共用同一份分组与成就文案。 */
	public static void translations(BiConsumer<String, String> add, boolean chinese) {
		for (Group group : GROUPS) {
			add.accept(key(group.path(), "title"), chinese ? group.chinese() : group.english());
			add.accept(key(group.path(), "description"), chinese ? "年声送福 · 制作方法见配方书，各项均可独立完成。"
					: "Year Echo · See the recipe book for crafting. Complete these in any order.");
		}
		for (Entry entry : ENTRIES) {
			add.accept(key(entry.path(), "title"), chinese ? entry.title() : entry.englishTitle());
			add.accept(key(entry.path(), "description"), chinese ? entry.description() : entry.englishDescription());
		}
	}

	/** 生成语言键，不把资源路径中的斜杠写入语言文件。 */
	public static String key(String path, String suffix) {
		return "advancements." + YearEcho.MOD_ID + "." + path.replace('/', '.') + "." + suffix;
	}

	/** 原版界面所需的静默分组页，无前置条件或奖励。 */
	public record Group(String id, String chinese, String english) {
		/** 返回分组页 ID 的路径。 */
		public String path() {
			return "festival/groups/" + id;
		}
	}

	/** 物品图标延迟到数据生成时解析。 */
	public record Entry(int number, Group group, String id, Supplier<? extends Item> icon, String title,
						String description, String englishTitle, String englishDescription) {
		/** 返回与旧版完全分离的进度路径。 */
		public String path() {
			return "festival/" + id;
		}
	}
}

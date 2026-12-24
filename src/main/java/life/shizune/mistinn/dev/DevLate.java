package life.shizune.mistinn.dev;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.UnaryOperator;
import life.shizune.mistinn.awakening.Awakening;
import life.shizune.mistinn.awakening.Trait;
import life.shizune.mistinn.hunt.Frenzy;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.HuntSpawns;
import life.shizune.mistinn.hunt.RunRecord;
import life.shizune.mistinn.hunt.Writ;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.work.Work;
import life.shizune.mistinn.work.WorkService;
import life.shizune.mistinn.work.WorksPostBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The late game without the way there: records and levels, writs, the great works a stage at a time, and what a weapon is awakened to. */
final class DevLate {
	/** How far a beast or a stake is looked for. */
	private static final double REACH = 96.0;
	private static final int SALT = 50000;
	/** A kill that earns nothing by its time alone, and one that does, in ticks. */
	private static final int SLOW = 9000;
	private static final int SWIFT = 3000;

	private DevLate() {
	}

	static void fill() {
		DevCatalog.page(DevCatalog.LATE, DevLate::late);
	}

	private static void late(final MinecraftServer server, final DevCatalog.Page page) {
		page.add("late_kit", (player, count) -> {
			SaltService.add(player, SALT);
			HuntItems.RAGEHEARTS.forEach(heart -> DevContent.give(player, new ItemStack(heart, 16)));
			DevContent.give(player, new ItemStack(HuntItems.CORE_SHARD, 64));
			parts(player, HuntItems.HIDES);
			parts(player, HuntItems.INNARDS);
			DevContent.give(player, new ItemStack(HuntItems.HUNTERS_LEDGER));
			DevContent.give(player, new ItemStack(HuntItems.UNBINDING_STAND));
			DevContent.give(player, new ItemStack(HuntItems.WORKS_POST, Work.values().length));
			return null;
		});
		page.add("beasts_known", (player, count) -> records(player, line -> new HuntLog.Line(Math.max(line.largest(), 1.0F), line.smallest() <= 0.0F ? 1.0F : line.smallest(),
			line.quickest() <= 0 ? SLOW : line.quickest(), line.alone(), line.unhurt(), Math.min(count, Frenzy.MOST), SLOW)));
		page.add("beasts_marked", (player, count) -> records(player, line -> new HuntLog.Line(GreatBeast.LARGEST, GreatBeast.SMALLEST, SWIFT, SWIFT, 1, line.frenzy(), line.frenzied())));
		page.add("beasts_forgotten", (player, count) -> {
			player.removeAttached(HuntLog.LOG);
			player.removeAttached(RunRecord.BEST);
			return null;
		});
		page.add("writ_beast", (player, count) -> {
			GreatBeast beast = player.level().getEntitiesOfClass(GreatBeast.class, player.getBoundingBox().inflate(REACH), GreatBeast::isAlive)
				.stream().min(Comparator.comparingDouble(player::distanceToSqr)).orElse(null);
			if (beast == null) {
				return DevCatalog.failed("no_beast_near");
			}
			Writ writ = Writ.of(Writ.now() + count - 1);
			writ.put(beast);
			return writ.twist().told();
		});
		page.add("writs_again", (player, count) -> {
			player.removeAttached(Writ.DONE);
			return null;
		});
		page.add("work_next", (player, count) -> {
			WorksPostBlockEntity post = WorksPostBlockEntity.nearest(player.level(), player.blockPosition(), WorkService.REACH);
			if (post == null || post.site() == null || post.site().whole()) {
				return DevCatalog.failed("no_stake");
			}
			return WorkService.next(player, post) ? null : DevCatalog.failed("no_room");
		});
		for (Work work : Work.values()) {
			page.add("work_" + work.name().toLowerCase(Locale.ROOT), Component.translatable("dev.mistinn.work", work.title()), (player, count) -> whole(player, work));
		}
		for (Trait trait : Trait.values()) {
			page.turn("trait_" + trait.id(), Component.translatable("dev.mistinn.trait", trait.step, trait.title()),
				player -> Awakening.traits(player.getMainHandItem()).contains(trait), (player, count) -> turn(player, trait));
		}
	}

	private static void parts(final ServerPlayer player, final TagKey<Item> of) {
		for (Holder<Item> part : BuiltInRegistries.ITEM.getTagOrEmpty(of)) {
			DevContent.give(player, new ItemStack(part, 8));
		}
	}

	/** Writes every kind's line of the hunter's log anew. */
	private static Component records(final ServerPlayer player, final UnaryOperator<HuntLog.Line> to) {
		HuntLog.Log log = HuntLog.get(player);
		Map<String, HuntLog.Line> lines = new HashMap<>(log.lines());
		for (HuntSpawns.Rule rule : HuntSpawns.rules()) {
			String kind = DevContent.id(rule.type()).getPath();
			lines.put(kind, to.apply(log.line(kind)));
		}
		player.setAttached(HuntLog.LOG, new HuntLog.Log(lines));
		return null;
	}

	/** Puts a stake where the developer looks and builds the whole work on it. */
	private static Component whole(final ServerPlayer player, final Work work) {
		BlockPos at = DevContent.spot(player);
		player.level().setBlockAndUpdate(at, HuntBlocks.WORKS_POST.defaultBlockState());
		if (!(player.level().getBlockEntity(at) instanceof WorksPostBlockEntity post)
			|| WorkService.act(player, post, WorkService.Act.CHOOSE, work) != WorkService.Result.DONE) {
			player.level().removeBlock(at, false);
			return DevCatalog.failed("no_room");
		}
		for (int stage = 0; stage < Work.STAGES; stage++) {
			if (!WorkService.next(player, post)) {
				return DevCatalog.failed("no_room");
			}
		}
		return DevCatalog.said("built", work.title());
	}

	/** Awakens the weapon in hand to this trait, and to the first of each step before it that is still closed; or takes it and all after it off again. */
	private static Component turn(final ServerPlayer player, final Trait trait) {
		ItemStack weapon = player.getItemInHand(InteractionHand.MAIN_HAND);
		if (!Awakening.takes(weapon)) {
			return DevCatalog.failed("no_weapon");
		}
		List<Trait> traits = new ArrayList<>(Awakening.traits(weapon));
		if (traits.contains(trait)) {
			weapon.set(MistinnComponents.AWAKENING, List.copyOf(traits.subList(0, trait.step - 1)));
			return null;
		}
		for (int step = traits.size() + 1; step < trait.step; step++) {
			Awakening.choose(weapon, Trait.at(step).getFirst());
		}
		Awakening.choose(weapon, trait);
		return null;
	}
}

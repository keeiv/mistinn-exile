package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.bestiary.Bestiary;
import life.shizune.mistinn.bestiary.BestiaryService;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.VisitChecks;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.rouge.RougeHand;
import life.shizune.mistinn.rouge.RougeHollow;
import life.shizune.mistinn.rouge.RougeMove;
import life.shizune.mistinn.rouge.Rougeveil;
import life.shizune.mistinn.story.WorldMode;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The rougeveil in a hunt that is not its own: it goes to and fro, there are three of it, and somebody is to find out which of them is there. */
public final class MistinnRougeIntrusionTest {
	private static final int WIDE = 58;

	/** One hunt with one of them in it, on ground of its own. */
	private static final class Hunt {
		private final ServerLevel level;
		private final BlockPos middle;
		private final GreatBeast quarry;
		private final ServerPlayer hunter;
		private final Rougeveil rouge;
		/** What it has been about, one after another, and how many moves it had made at each. */
		private final List<String> about = new ArrayList<>();
		private final List<Integer> acts = new ArrayList<>();
		private int tick;
		private int since;
		private long struck;
		/** How often it struck somebody it was not coming for. */
		private int unwarned;
		private boolean great;
		private float left;

		Hunt(final ServerLevel level, final int nth) {
			this.level = level;
			this.middle = new BlockPos(-800 + 200 * nth, 200, -54000);
			MockHunter.force(level, this.middle, WIDE + 6, true);
			for (BlockPos each : BlockPos.betweenClosed(this.middle.offset(-WIDE, -1, -WIDE), this.middle.offset(WIDE, -1, WIDE))) {
				level.setBlock(each, Blocks.BEDROCK.defaultBlockState(), 2);
			}
			level.getEntitiesOfClass(Mob.class, new AABB(this.middle).inflate(90.0)).forEach(Mob::discard);
			this.quarry = HuntEntities.CINDERBACK.create(level, EntitySpawnReason.COMMAND);
			this.quarry.snapTo(this.middle.getX() + 0.5, this.middle.getY(), this.middle.getZ() + 0.5, 0.0F, 0.0F);
			this.quarry.setNoAi(true);
			level.addFreshEntity(this.quarry);
			this.hunter = MockHunter.in(level, GameType.SURVIVAL);
			this.puts(0.0, 7.0);
			this.rouge = (Rougeveil) VisitChecks.comes(level, List.of(this.hunter), this.quarry, "rougeveil");
		}

		void puts(final double x, final double z) {
			this.hunter.teleportTo(this.level, this.middle.getX() + 0.5 + x, this.middle.getY(), this.middle.getZ() + 0.5 + z, Set.of(), 180.0F, 0.0F, true);
			this.hunter.setDeltaMovement(Vec3.ZERO);
		}

		void hits(final GreatBeast what, final float hard) {
			what.damageCooldownTime = 0;
			what.hurtServer(this.level, this.level.damageSources().playerAttack(this.hunter), hard);
		}

		/** How long it has been about what it is about, if that is this; less than nothing if it is not. */
		int been(final String what) {
			return !this.about.isEmpty() && this.about.getLast().equals(what) ? this.tick - this.since : -1;
		}

		long times(final String what) {
			return this.about.stream().filter(what::equals).count();
		}

		void step() {
			this.tick++;
			if (this.rouge.isRemoved()) {
				return;
			}
			String now = RougeHand.minds(this.rouge);
			if (this.about.isEmpty() || !this.about.getLast().equals(now)) {
				this.about.add(now);
				this.acts.add(RougeHand.acts(this.rouge));
				this.since = this.tick;
			}
			RougeMove doing = this.rouge.doing();
			this.great |= doing == RougeMove.OPEN || doing == RougeMove.NINE;
			long struck = RougeHand.struckAt(this.rouge, this.hunter);
			if (struck > this.struck && this.struck > 0L && !now.equals("COMES") && this.been("DANCES") > 30) {
				this.unwarned++;
			}
			this.struck = Math.max(this.struck, struck);
			this.hunter.setHealth(this.hunter.getMaxHealth());
		}

		/** The most moves it has made at one coming. */
		int most() {
			int most = 0;
			for (int i = 0; i < this.about.size(); i++) {
				if (this.about.get(i).equals("COMES")) {
					most = Math.max(most, (i + 1 < this.acts.size() ? this.acts.get(i + 1) : RougeHand.acts(this.rouge)) - this.acts.get(i));
				}
			}
			return most;
		}

		void over(final String name) {
			this.left = this.quarry.getHealth() / this.quarry.getMaxHealth();
			Mistinn.LOGGER.info("[rouge hunt] {}: {} ticks, {} {}, found {}, {} of the beast left", name, this.tick, this.about, this.acts, RougeHand.found(this.rouge), this.left);
			RougeHand.others(this.rouge).forEach(Mob::discard);
			this.rouge.discard();
			this.quarry.discard();
			this.level.getServer().getPlayerList().remove(this.hunter);
		}
	}

	private static void hunts(final GameTestHelper helper, final int nth, final int lasts, final Consumer<Hunt> each, final Consumer<Hunt> then) {
		Hunt[] on = {null};
		boolean[] over = {false};
		ServerLevel level = helper.getLevel();
		WorldMode was = WorldMode.of(level.getServer());
		level.getServer().overworld().setAttached(WorldMode.ATTACHMENT, WorldMode.STORY);
		on[0] = new Hunt(level, nth);
		level.getServer().overworld().setAttached(WorldMode.ATTACHMENT, was);
		helper.assertTrue(on[0].rouge != null, "it does not come");
		helper.onEachTick(() -> {
			if (over[0]) {
				return;
			}
			each.accept(on[0]);
			on[0].step();
			if (on[0].tick >= lasts || on[0].rouge.isRemoved()) {
				over[0] = true;
				on[0].over("hunt " + nth);
				then.accept(on[0]);
				helper.succeed();
			}
		});
	}

	/** There are three of it, well apart and none of them in the beast; whoever lays a hand on the right one three times has had all there is to be had of it. */
	@GameTest(maxTicks = 3000)
	public void itLikesToBeFound(final GameTestHelper helper) {
		String[] wrong = {null};
		Set<Long> places = new java.util.HashSet<>();
		hunts(helper, 0, 2800, hunt -> {
			hunt.puts(0.0, 7.0);
			if (hunt.been("STANDS") != 80) {
				return;
			}
			List<RougeHollow> others = RougeHand.others(hunt.rouge);
			List<Vec3> all = new ArrayList<>(others.stream().map(RougeHollow::position).toList());
			all.add(hunt.rouge.position());
			places.add(Math.round(Math.toDegrees(Math.atan2(hunt.rouge.getX() - hunt.hunter.getX(), hunt.rouge.getZ() - hunt.hunter.getZ())) / 30.0));
			for (int i = 0; i < all.size(); i++) {
				for (int j = 0; j < i; j++) {
					wrong[0] = all.get(i).distanceTo(all.get(j)) < 20.0 ? "two of them stand together: " + all : wrong[0];
				}
				wrong[0] = all.get(i).subtract(hunt.quarry.position()).horizontalDistance() < 8.0 ? "one of them stands in the beast: " + all : wrong[0];
			}
			wrong[0] = all.size() != 3 ? "there are " + all.size() + " of it" : wrong[0];
			wrong[0] = others.stream().anyMatch(each -> each.shade() > 0.0F || !each.isSilent()) || hunt.rouge.shade() <= 0.0F ? "there is no telling them apart" : wrong[0];
			hunt.hits(hunt.rouge, 4.0F);
		}, hunt -> {
			helper.assertTrue(wrong[0] == null, String.valueOf(wrong[0]));
			helper.assertTrue(RougeHand.found(hunt.rouge) == 3 && hunt.rouge.isRemoved() && !hunt.rouge.repulsed() && hunt.rouge.parting().equals("pleased"),
				"found " + RougeHand.found(hunt.rouge) + " times it is not done: " + hunt.about);
			helper.assertTrue(places.size() > 1, "it is always in the one place");
			helper.assertTrue(!hunt.great && hunt.times("COMES") == 0 && hunt.unwarned == 0, "it has gone for somebody who found it: " + hunt.about);
			helper.assertTrue(hunt.left > 0.99F, "the beast was none of its business, and has " + hunt.left + " left");
		});
	}

	/** Whoever strikes the wrong one is come for, out of where it really was, and it does not stay. */
	@GameTest(maxTicks = 2200)
	public void itComesForWhoeverIsTakenIn(final GameTestHelper helper) {
		hunts(helper, 1, 2000, hunt -> {
			hunt.puts(0.0, 7.0);
			List<RougeHollow> others = hunt.been("STANDS") == 60 ? RougeHand.others(hunt.rouge) : List.of();
			if (!others.isEmpty()) {
				hunt.hits(others.getFirst(), 4.0F);
			}
		}, hunt -> {
			helper.assertTrue(hunt.times("COMES") >= 3 && RougeHand.found(hunt.rouge) == 0, "it does not come for them: " + hunt.about);
			helper.assertTrue(hunt.most() <= 2 && hunt.most() >= 1, "it makes " + hunt.most() + " moves at a time");
			helper.assertTrue(!hunt.great && hunt.unwarned == 0, "it does not hold back, and strikes them unwarned " + hunt.unwarned + " times");
		});
	}

	/** Where nobody will play it does not wait for ever, and it does not stay for longer than for anybody else. */
	@GameTest(maxTicks = 2200)
	public void itComesAllTheSame(final GameTestHelper helper) {
		hunts(helper, 2, 2000, hunt -> hunt.puts(0.0, 7.0), hunt -> {
			helper.assertTrue(hunt.times("STANDS") >= 3 && hunt.times("COMES") >= 3, "it waits for ever: " + hunt.about);
			helper.assertTrue(hunt.times("SINGS") == 1, "it sings " + hunt.times("SINGS") + " times");
			helper.assertTrue(hunt.most() <= 2 && !hunt.great && hunt.unwarned == 0, "it makes " + hunt.most() + " moves at a time, and strikes them unwarned " + hunt.unwarned + " times");
			helper.assertTrue(hunt.struck > 0L, "it never comes near them");
		});
	}

	/** One blow is nothing to it while it goes to and fro; the third is, and then it means it for a while. */
	@GameTest(maxTicks = 500)
	public void itAnswersTheThirdBlow(final GameTestHelper helper) {
		boolean[] answered = new boolean[2];
		hunts(helper, 3, 400, hunt -> {
			hunt.puts(0.0, 7.0);
			if (hunt.tick == 100 || hunt.tick == 120 || hunt.tick == 140) {
				answered[0] |= RougeHand.minds(hunt.rouge).equals("ANSWERS");
				hunt.hits(hunt.rouge, 5.0F);
			}
			answered[1] |= hunt.tick > 140 && RougeHand.minds(hunt.rouge).equals("ANSWERS");
		}, hunt -> {
			helper.assertTrue(!answered[0], "it is put out by one blow");
			helper.assertTrue(answered[1], "it never answers");
		});
	}

	/** Nobody can bring one down that nobody has sent them after: it goes, and leaves nothing behind. */
	@GameTest(maxTicks = 500)
	public void itIsDrivenOffAndNotKilled(final GameTestHelper helper) {
		float[] left = {0.0F};
		hunts(helper, 4, 400, hunt -> {
			hunt.puts(0.0, 7.0);
			if (hunt.tick == 120) {
				hunt.hits(hunt.rouge, 100000.0F);
				left[0] = hunt.rouge.getHealth() / hunt.rouge.getMaxHealth();
			}
		}, hunt -> {
			helper.assertTrue(Math.abs(left[0] - 0.75F) < 0.01F, "it is left with " + left[0]);
			helper.assertTrue(hunt.rouge.repulsed() && hunt.rouge.isRemoved() && !hunt.rouge.isDeadOrDying() && hunt.tick < 300 && hunt.rouge.parting().equals("repelled"), "it does not go");
			helper.assertTrue(RougeHand.others(hunt.rouge).isEmpty(), "the others of it are still there");
		});
	}

	/** With the beast down there is nobody left to be looked at by. */
	@GameTest(maxTicks = 900)
	public void itGoesWhenTheBeastIsDown(final GameTestHelper helper) {
		hunts(helper, 5, 800, hunt -> {
			hunt.puts(0.0, 7.0);
			if (hunt.been("STANDS") == 30) {
				hunt.quarry.kill(hunt.level);
			}
		}, hunt -> helper.assertTrue(hunt.rouge.isRemoved() && !hunt.rouge.repulsed() && hunt.times("STANDS") == 1 && RougeHand.others(hunt.rouge).isEmpty(), "it is still there: " + hunt.about));
	}

	/** As often as the other two, never two of them, and never on a hunt after one of their own. */
	@GameTest(maxTicks = 40)
	public void itComesAsOftenAsTheOthers(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		WorldMode was = WorldMode.of(level.getServer());
		level.getServer().overworld().setAttached(WorldMode.ATTACHMENT, WorldMode.STORY);
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Map<String, Integer> come = VisitChecks.rolls(level, hunter, HuntEntities.CINDERBACK.create(level, EntitySpawnReason.LOAD), 5000);
		Map<String, Integer> own = VisitChecks.rolls(level, hunter, HuntEntities.ROUGEVEIL.create(level, EntitySpawnReason.LOAD), 500);
		level.getServer().overworld().setAttached(WorldMode.ATTACHMENT, was);
		level.getServer().getPlayerList().remove(hunter);
		helper.assertTrue(come.size() == 3 && come.values().stream().allMatch(many -> many > 900 && many < 1100), "one in five each: " + come);
		helper.assertTrue(own.isEmpty(), "on a hunt of their own " + own);
		helper.succeed();
	}

	/** The guide lists none of them until one has been seen, and never says more of it than that. */
	@GameTest(maxTicks = 40)
	public void theGuideKnowsNothingOfThem(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		int before = Bestiary.shown(BestiaryService.get(hunter)).size();
		Rougeveil rouge = HuntEntities.ROUGEVEIL.create(helper.getLevel(), EntitySpawnReason.LOAD);
		BestiaryService.met(hunter, rouge);
		Bestiary.Record seen = BestiaryService.get(hunter);
		Bestiary.Record slain = seen.with(Bestiary.of(HuntEntities.ROUGEVEIL).id(), 3);
		helper.getLevel().getServer().getPlayerList().remove(hunter);
		helper.assertTrue(before == Bestiary.ENTRIES.size() && Bestiary.shown(seen).size() == before + 1, "the guide lists " + before + " and then " + Bestiary.shown(seen).size());
		helper.assertTrue(Bestiary.FIRSTBORN.stream().noneMatch(Bestiary.ENTRIES::contains), "they are needed for the whole of the guide");
		helper.assertTrue(Bestiary.knows(slain, Bestiary.of(HuntEntities.ROUGEVEIL), Bestiary.Detail.NAME)
			&& !Bestiary.knows(slain, Bestiary.of(HuntEntities.ROUGEVEIL), Bestiary.Detail.WEAK), "somebody has found something out about it");
		helper.succeed();
	}

	/** Whoever the letter sent after it can bring it down, and has a flower for it; to anybody else it is not there to be hurt, nor are they to it. */
	@GameTest(maxTicks = 500)
	public void onlyWhoeverItsLetterSentBringsItDown(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = new BlockPos(-800 + 200 * 6, 200, -54000);
		MockHunter.force(level, middle, 50, true);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-44, -1, -44), middle.offset(44, -1, 44))) {
			level.setBlock(each, Blocks.BEDROCK.defaultBlockState(), 2);
		}
		ServerPlayer signed = MockHunter.in(level, GameType.SURVIVAL);
		ServerPlayer other = MockHunter.in(level, GameType.SURVIVAL);
		signed.teleportTo(level, middle.getX() + 30.5, middle.getY(), middle.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
		other.teleportTo(level, middle.getX() + 0.5, middle.getY(), middle.getZ() + 22.5, Set.of(), 180.0F, 0.0F, true);
		Rougeveil rouge = HuntEntities.ROUGEVEIL.create(level, EntitySpawnReason.COMMAND);
		rouge.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
		VisitChecks.commissions(rouge, List.of(signed));
		level.addFreshEntity(rouge);
		@Nullable String[] wrong = {null};
		helper.runAfterDelay(100, () -> {
			if (RougeHand.knows(rouge, other) || !RougeHand.knows(rouge, signed)) {
				wrong[0] = "it minds somebody who has no business with it, or not the one who has";
			}
			if (rouge.hurtServer(level, level.damageSources().playerAttack(other), 50.0F) || rouge.getHealth() < rouge.getMaxHealth()) {
				wrong[0] = "somebody without the letter hurts it";
			}
			rouge.hurtServer(level, level.damageSources().playerAttack(signed), 100000.0F);
		});
		helper.runAfterDelay(110, () -> {
			boolean has = GridService.get(signed).pockets().stream().anyMatch(slot -> slot.stack().is(HuntItems.UNFADING_BLOOM)) || signed.getInventory().countItem(HuntItems.UNFADING_BLOOM) == 1;
			boolean fell = rouge.isDeadOrDying();
			rouge.discard();
			level.getServer().getPlayerList().remove(signed);
			level.getServer().getPlayerList().remove(other);
			helper.assertTrue(wrong[0] == null, String.valueOf(wrong[0]));
			helper.assertTrue(fell, "the one it was commissioned by cannot bring it down");
			helper.assertTrue(has, "there is no flower");
			helper.succeed();
		});
	}
}

package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.dawn.DawnHand;
import life.shizune.mistinn.dawn.DawnMove;
import life.shizune.mistinn.dawn.Dawnmane;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.VisitChecks;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.registry.HuntItems;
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

/** A dawnmane in somebody else's hunt: how it goes round them, whom it picks, how it lets them know, and when it has had enough; and one that a letter has sent somebody after. */
public final class MistinnDawnIntrusionTest {
	private static final int SETTLES = 70;
	private static final int WIDE = 72;

	/** One time it went in among them. */
	private static final class Entry {
		private final int warned;
		private int struck = -1;
		private int moves;
		private boolean told;

		Entry(final int warned) {
			this.warned = warned;
		}

		@Override
		public String toString() {
			return "warned at " + this.warned + ", struck " + (this.struck < 0 ? "at nothing" : this.struck - this.warned + " later") + ", " + this.moves + (this.told ? " told" : " in vain");
		}
	}

	/** One hunt with one of them in it, on ground of its own. */
	private static final class Hunt {
		private final ServerLevel level;
		private final BlockPos middle;
		private final GreatBeast quarry;
		private final ServerPlayer hunter;
		private final Dawnmane dawn;
		private final List<Entry> entries = new ArrayList<>();
		/** How far off it was at the most while it went round them, before it first came in and after every time it had. */
		private final List<Double> off = new ArrayList<>();
		private int tick;
		private int times;
		private long struck;
		/** How often it struck somebody it had not first stood and looked at. */
		private int unwarned;
		private boolean fallen;
		private boolean great;
		/** What was left of the beast when it was over. */
		private float left;

		Hunt(final ServerLevel level, final int nth) {
			this.level = level;
			this.middle = new BlockPos(-800 + 200 * nth, 200, -34000);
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
			this.dawn = (Dawnmane) VisitChecks.comes(level, List.of(this.hunter), this.quarry, "dawnmane");
		}

		void puts(final double x, final double z) {
			this.hunter.teleportTo(this.level, this.middle.getX() + 0.5 + x, this.middle.getY(), this.middle.getZ() + 0.5 + z, Set.of(), 180.0F, 0.0F, true);
			this.hunter.setDeltaMovement(Vec3.ZERO);
		}

		void step() {
			this.tick++;
			if (this.dawn.isRemoved()) {
				return;
			}
			DawnMove doing = this.dawn.doing();
			boolean begun = this.dawn.times() != this.times;
			this.times = this.dawn.times();
			if (begun && doing == DawnMove.MARKS) {
				this.entries.add(new Entry(this.tick));
			}
			this.fallen &= !begun;
			this.great |= doing == DawnMove.PACK || doing == DawnMove.IGNITE || doing == DawnMove.DAYBREAK_RISE;
			if (!this.fallen && doing.strikes() && doing != DawnMove.TREAD && !this.entries.isEmpty() && this.dawn.moment() >= doing.when()[0]) {
				// one it thought better of before it fell does not count
				this.fallen = true;
				this.entries.getLast().moves++;
			}
			long struck = DawnHand.struckAt(this.dawn, this.hunter);
			boolean hurt = struck > this.struck;
			this.struck = Math.max(this.struck, struck);
			if (hurt && this.tick > SETTLES) {
				Entry last = this.entries.isEmpty() ? null : this.entries.getLast();
				if (last == null || this.tick - last.warned < 20) {
					this.unwarned++;
				} else {
					last.struck = last.struck < 0 ? this.tick : last.struck;
					last.told = true;
				}
			}
			this.hunter.setHealth(this.hunter.getMaxHealth());
			if (this.tick > 120 && doing == DawnMove.NONE && DawnHand.minds(this.dawn).equals("ROUND")) {
				while (this.off.size() <= this.entries.size()) {
					this.off.add(0.0);
				}
				this.off.set(this.entries.size(), Math.max(this.off.getLast(), this.dawn.position().subtract(this.hunter.position()).horizontalDistance()));
			}
		}

		void over(final String name) {
			this.left = this.quarry.getHealth() / this.quarry.getMaxHealth();
			Mistinn.LOGGER.info("[dawn hunt] {}: {} ticks, {}; off {}, {} of the beast left", name, this.tick, this.entries,
				this.off.stream().map(each -> String.valueOf(Math.round(each))).toList(), this.left);
			this.dawn.discard();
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
		helper.assertTrue(on[0].dawn != null, "it does not come");
		helper.onEachTick(() -> {
			if (over[0]) {
				return;
			}
			each.accept(on[0]);
			on[0].step();
			if (on[0].tick >= lasts || on[0].dawn.isRemoved()) {
				over[0] = true;
				on[0].over("hunt " + nth);
				then.accept(on[0]);
				helper.succeed();
			}
		});
	}

	/** It goes round somebody who is doing well, and comes for them all the same in the end; they are told each time before it does, and it does not stay. */
	@GameTest(maxTicks = 2100)
	public void itGoesRoundThemAndIsInAndOut(final GameTestHelper helper) {
		hunts(helper, 0, 1900, hunt -> hunt.puts(0.0, 7.0), hunt -> {
			helper.assertTrue(hunt.entries.size() >= 4, "it comes in no more than " + hunt.entries.size() + " times");
			helper.assertTrue(hunt.entries.getFirst().warned > 150, "it gives them no time: " + hunt.entries.getFirst());
			helper.assertTrue(hunt.entries.getFirst().moves <= 1, "the first time is no mere warning: " + hunt.entries.getFirst());
			helper.assertTrue(hunt.entries.stream().allMatch(each -> each.moves <= 3), "it stays: " + hunt.entries);
			helper.assertTrue(!hunt.great, "it does not hold back: it has called, or burned, with nobody having laid a hand on it");
			helper.assertTrue(hunt.unwarned == 0, "it strikes them unwarned " + hunt.unwarned + " times");
			helper.assertTrue(hunt.entries.stream().filter(each -> each.struck >= 0).allMatch(each -> each.struck - each.warned >= 40), "the warning is too short: " + hunt.entries);
			helper.assertTrue(hunt.off.size() >= 4 && hunt.off.get(0) > hunt.off.get(1) && hunt.off.get(1) > hunt.off.get(2) && hunt.off.get(0) > hunt.off.get(3) + 3.0,
				"the ring does not close: " + hunt.off);
			helper.assertTrue(hunt.left > 0.5F, "the beast was none of its business, and has " + hunt.left + " left");
		});
	}

	/** One blow is nothing to it; the third is, and then it minds nobody else for a while. */
	@GameTest(maxTicks = 700)
	public void itAnswersTheThirdBlow(final GameTestHelper helper) {
		boolean[] answered = new boolean[2];
		hunts(helper, 1, 600, hunt -> {
			hunt.puts(0.0, 7.0);
			if (hunt.tick == 120 || hunt.tick == 140 || hunt.tick == 160) {
				answered[0] |= DawnHand.minds(hunt.dawn).equals("ANSWERS");
				hunt.dawn.hurtServer(hunt.level, hunt.level.damageSources().playerAttack(hunt.hunter), 5.0F);
			}
			answered[1] |= hunt.tick > 160 && DawnHand.minds(hunt.dawn).equals("ANSWERS");
		}, hunt -> {
			helper.assertTrue(!answered[0], "it is put out by one blow");
			helper.assertTrue(answered[1], "it never answers");
		});
	}

	/** Nobody can bring one down that nobody has sent them after: it goes, and leaves nothing behind. */
	@GameTest(maxTicks = 500)
	public void itIsDrivenOffAndNotKilled(final GameTestHelper helper) {
		float[] left = {0.0F};
		hunts(helper, 2, 400, hunt -> {
			hunt.puts(0.0, 7.0);
			if (hunt.tick == 120) {
				hunt.dawn.hurtServer(hunt.level, hunt.level.damageSources().playerAttack(hunt.hunter), 100000.0F);
				left[0] = hunt.dawn.getHealth() / hunt.dawn.getMaxHealth();
			}
		}, hunt -> {
			helper.assertTrue(Math.abs(left[0] - 0.75F) < 0.01F, "it is left with " + left[0]);
			helper.assertTrue(hunt.dawn.repulsed() && hunt.dawn.isRemoved() && !hunt.dawn.isDeadOrDying() && hunt.tick < 300, "it does not go");
			helper.assertTrue(DawnHand.prints(hunt.dawn).isEmpty(), "its prints are still there");
		});
	}

	/** With the beast down there is nothing to go round any more. */
	@GameTest(maxTicks = 700)
	public void itGoesWhenTheBeastIsDown(final GameTestHelper helper) {
		hunts(helper, 3, 600, hunt -> {
			hunt.puts(0.0, 7.0);
			if (hunt.tick == 200) {
				hunt.quarry.kill(hunt.level);
			}
		}, hunt -> helper.assertTrue(hunt.dawn.isRemoved() && !hunt.dawn.repulsed(), "it is still there"));
	}

	/** As often as the thorncrown, never both, and never on a hunt after one of their own. */
	@GameTest(maxTicks = 40)
	public void itComesAsOftenAsTheOther(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		WorldMode was = WorldMode.of(level.getServer());
		level.getServer().overworld().setAttached(WorldMode.ATTACHMENT, WorldMode.STORY);
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Map<String, Integer> come = VisitChecks.rolls(level, hunter, HuntEntities.CINDERBACK.create(level, EntitySpawnReason.LOAD), 5000);
		Map<String, Integer> own = VisitChecks.rolls(level, hunter, HuntEntities.DAWNMANE.create(level, EntitySpawnReason.LOAD), 500);
		level.getServer().overworld().setAttached(WorldMode.ATTACHMENT, WorldMode.FREE);
		Map<String, Integer> free = VisitChecks.rolls(level, hunter, HuntEntities.CINDERBACK.create(level, EntitySpawnReason.LOAD), 500);
		level.getServer().overworld().setAttached(WorldMode.ATTACHMENT, was);
		level.getServer().getPlayerList().remove(hunter);
		helper.assertTrue(come.size() == 2 && come.values().stream().allMatch(many -> many > 900 && many < 1100), "one in five each: " + come);
		helper.assertTrue(own.isEmpty() && free.isEmpty(), "on a hunt of their own " + own + ", and outside the story " + free);
		helper.succeed();
	}

	/** Whoever the letter sent after it can bring it down, and has a flower for it; to anybody else it is not there to be hurt, nor are they to it. */
	@GameTest(maxTicks = 500)
	public void onlyWhoeverItsLetterSentBringsItDown(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = new BlockPos(-800 + 200 * 4, 200, -34000);
		MockHunter.force(level, middle, 50, true);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-44, -1, -44), middle.offset(44, -1, 44))) {
			level.setBlock(each, Blocks.BEDROCK.defaultBlockState(), 2);
		}
		ServerPlayer signed = MockHunter.in(level, GameType.SURVIVAL);
		ServerPlayer other = MockHunter.in(level, GameType.SURVIVAL);
		signed.teleportTo(level, middle.getX() + 30.5, middle.getY(), middle.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
		other.teleportTo(level, middle.getX() + 0.5, middle.getY(), middle.getZ() + 22.5, Set.of(), 180.0F, 0.0F, true);
		Dawnmane dawn = HuntEntities.DAWNMANE.create(level, EntitySpawnReason.COMMAND);
		dawn.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
		VisitChecks.commissions(dawn, List.of(signed));
		level.addFreshEntity(dawn);
		@Nullable String[] wrong = {null};
		helper.runAfterDelay(100, () -> {
			if (DawnHand.knows(dawn, other) || !DawnHand.knows(dawn, signed)) {
				wrong[0] = "it minds somebody who has no business with it, or not the one who has";
			}
			if (dawn.hurtServer(level, level.damageSources().playerAttack(other), 50.0F) || dawn.getHealth() < dawn.getMaxHealth()) {
				wrong[0] = "somebody without the letter hurts it";
			}
			dawn.hurtServer(level, level.damageSources().playerAttack(signed), 100000.0F);
		});
		helper.runAfterDelay(110, () -> {
			boolean has = GridService.get(signed).pockets().stream().anyMatch(slot -> slot.stack().is(HuntItems.AZURE_BLOOM)) || signed.getInventory().countItem(HuntItems.AZURE_BLOOM) == 1;
			boolean fell = dawn.isDeadOrDying();
			dawn.discard();
			level.getServer().getPlayerList().remove(signed);
			level.getServer().getPlayerList().remove(other);
			helper.assertTrue(wrong[0] == null, String.valueOf(wrong[0]));
			helper.assertTrue(fell, "the one it was commissioned by cannot bring it down");
			helper.assertTrue(has, "there is no flower");
			helper.succeed();
		});
	}
}

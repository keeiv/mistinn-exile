package life.shizune.mistinn.test;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.hunt.Departure;
import life.shizune.mistinn.hunt.Frenzy;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.HuntSpawns;
import life.shizune.mistinn.hunt.Writ;
import life.shizune.mistinn.hunt.WritTwist;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.registry.HuntItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;

/** 獵令: weeks by the calendar, every kind in its turn, how hard one is, what is unlike about its quarry, and that it pays once. */
public final class MistinnWritTest {
	@GameTest(maxTicks = 20)
	public void aWeekBeginsOnMonday(final GameTestHelper helper) {
		int sunday = Writ.week(LocalDate.of(2026, 12, 20).toEpochDay());
		int monday = Writ.week(LocalDate.of(2026, 12, 21).toEpochDay());
		helper.assertTrue(monday == sunday + 1 && Writ.week(LocalDate.of(2026, 12, 27).toEpochDay()) == monday, "Monday to Sunday: " + sunday + ", " + monday);
		helper.assertTrue(Writ.of(monday).equals(Writ.of(monday)), "the same whoever asks");
		int kinds = HuntSpawns.rules().size();
		Set<EntityType<?>> seen = new HashSet<>();
		Set<WritTwist> twists = new HashSet<>();
		int first = Math.floorDiv(monday, kinds) * kinds;
		for (int week = first; week < first + kinds; week++) {
			seen.add(Writ.of(week).quarry().type());
			twists.add(Writ.of(week).twist());
		}
		helper.assertTrue(seen.size() == kinds && twists.size() == WritTwist.values().length, "every kind once: " + seen.size() + " of " + kinds + ", with " + twists);
		helper.succeed();
	}

	/** As far as the hunter has gone, and never under the first level; only this week's and last week's may be gone after. */
	@GameTest(maxTicks = 20)
	public void howHardItIs(final GameTestHelper helper) {
		Writ writ = Writ.of(Writ.now());
		String kind = EntityType.getKey(writ.quarry().type()).getPath();
		helper.assertTrue(writ.level(HuntLog.Log.EMPTY) == 1, "the first for someone new");
		helper.assertTrue(writ.level(new HuntLog.Log(Map.of(kind, line(6)))) == 7, "their next one of its kind");
		helper.assertTrue(writ.level(new HuntLog.Log(Map.of(kind, line(Frenzy.MOST)))) == Frenzy.MOST, "and no further than the last");
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		helper.assertTrue(Writ.ask(hunter, hunter.blockPosition(), Writ.now() + 1) == Departure.Result.UNKNOWN
			&& Writ.ask(hunter, hunter.blockPosition(), Writ.now() - 2) == Departure.Result.UNKNOWN, "neither next week's nor an older one");
		hunter.setAttached(Writ.DONE, new Writ.Done(java.util.List.of(Writ.now()), 1));
		helper.assertTrue(Writ.ask(hunter, hunter.blockPosition(), Writ.now()) == Departure.Result.UNKNOWN, "nor one done");
		helper.succeed();
	}

	@GameTest(maxTicks = 40)
	public void itsQuarryIsUnlikeTheRestAndPaysOnce(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.setAttached(HuntLog.LOG, new HuntLog.Log(Map.of("cinderback", line(Frenzy.MOST))));
		int week = Writ.now();
		while (Writ.of(week).twist() != WritTwist.GIANT) {
			week--;
		}
		int shards = 0;
		for (int time = 0; time < 2; time++) {
			GreatBeast beast = helper.spawn(HuntEntities.CINDERBACK, new BlockPos(3, 2, 3));
			beast.setNoAi(true);
			float health = beast.getMaxHealth();
			String plain = beast.getName().getString();
			Writ.of(week).put(beast);
			helper.assertTrue("gold_large".equals(beast.crown()) && Math.abs(beast.getMaxHealth() - health * (1.0 + WritTwist.BULK)) < 0.5, "a giant: " + beast.size() + ", " + beast.getMaxHealth());
			helper.assertFalse(beast.getName().getString().equals(plain), "with a name of its own: " + beast.getName().getString());
			beast.hurtServer(helper.getLevel(), hunter.damageSources().playerAttack(hunter), 50000.0F);
			int now = Carried.count(hunter, HuntItems.CORE_SHARD);
			helper.assertTrue(now - shards == (time == 0 ? Writ.SHARDS : 0), "paid the first time and not the second: " + (now - shards));
			shards = now;
		}
		helper.assertTrue(Writ.done(hunter, week) && hunter.getAttachedOrElse(Writ.DONE, Writ.Done.NONE).count() == 1, "and it is kept that it was");
		helper.succeed();
	}

	/** The same blow does less to a hard-hided one than to another while its parts are whole, and more once they are broken. */
	@GameTest(maxTicks = 40)
	public void aHardHideIsHardUntilAPartBreaks(final GameTestHelper helper) {
		int week = Writ.now();
		while (Writ.of(week).twist() != WritTwist.HARDENED) {
			week--;
		}
		float plain = this.blow(helper, -1, false);
		float whole = this.blow(helper, week, false);
		float broken = this.blow(helper, week, true);
		helper.assertTrue(plain > 0.0F && Math.abs(whole - plain * WritTwist.HIDE) < 0.05F, "less while they are whole: " + whole + " of " + plain);
		helper.assertTrue(Math.abs(broken - plain * WritTwist.SEAM) < 0.05F, "and more where one is broken: " + broken);
		helper.succeed();
	}

	/** Worn down, any other of its kind makes for its lair; this one does not, and rests less and less. */
	@GameTest(maxTicks = 140)
	public void anUnyieldingOneNeverLimpsHome(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1000, 4, false, false));
		int week = Writ.now();
		while (Writ.of(week).twist() != WritTwist.UNYIELDING) {
			week--;
		}
		GreatBeast beast = helper.spawn(HuntEntities.CINDERBACK, new BlockPos(3, 2, 3));
		GreatBeast plain = helper.spawn(HuntEntities.CINDERBACK, new BlockPos(3, 2, 3));
		Writ.of(week).put(beast);
		// a hunter just come into the world is nobody's prey yet
		helper.runAfterDelay(70, () -> {
			for (GreatBeast each : List.of(beast, plain)) {
				each.setTarget(hunter);
				each.setHealth(each.getMaxHealth() * 0.1F);
			}
		});
		helper.runAfterDelay(90, () -> {
			// already at its lair, the plain one may lie down in it at once
			helper.assertTrue(plain.limping() || plain.sleeping(), "the plain one makes for its lair");
			helper.assertFalse(beast.limping() || beast.sleeping(), "the other does not");
			helper.assertTrue(WritTwist.hurry(0.8F) == 1.0F && WritTwist.hurry(0.25F) == (1.0F + WritTwist.LAST) / 2.0F && WritTwist.hurry(0.0F) == WritTwist.LAST, "faster to the end");
			helper.succeed();
		});
	}

	/** What a blow does to one that is the quarry of this week's writ, or of none, its parts whole or all broken. */
	private float blow(final GameTestHelper helper, final int week, final boolean broken) {
		GreatBeast beast = helper.spawn(HuntEntities.CINDERBACK, new BlockPos(3, 2, 3));
		beast.setNoAi(true);
		if (week > 0) {
			Writ.of(week).put(beast);
		}
		for (int i = 0; broken && i < beast.boxes().size(); i++) {
			beast.breakPart(helper.getLevel(), i);
		}
		float before = beast.getHealth();
		beast.hurtServer(helper.getLevel(), beast.damageSources().magic(), 10.0F);
		float done = before - beast.getHealth();
		beast.discard();
		return done;
	}

	@GameTest(maxTicks = 20)
	public void tenAreRemembered(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.setAttached(HuntLog.LOG, new HuntLog.Log(Map.of("cinderback", line(Frenzy.MOST))));
		hunter.setAttached(Writ.DONE, new Writ.Done(java.util.List.of(), Writ.MANY - 2));
		for (int time = 0; time < 2; time++) {
			helper.assertFalse(AchievementService.has(hunter, Achievement.WRIT_TEN), "not before the tenth");
			GreatBeast beast = helper.spawn(HuntEntities.CINDERBACK, new BlockPos(3, 2, 3));
			beast.setNoAi(true);
			Writ.of(Writ.now() - time).put(beast);
			beast.hurtServer(helper.getLevel(), hunter.damageSources().playerAttack(hunter), 50000.0F);
			helper.assertTrue(AchievementService.has(hunter, Achievement.WRIT_DONE), "the first is remembered");
		}
		helper.assertTrue(AchievementService.has(hunter, Achievement.WRIT_TEN), "and the tenth");
		helper.succeed();
	}

	private static HuntLog.Line line(final int frenzy) {
		return new HuntLog.Line(1.0F, 1.0F, 4000, 4000, 1, frenzy, 4000);
	}
}

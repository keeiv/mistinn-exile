package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.dragon.DragonFalls;
import life.shizune.mistinn.dragon.DragonHall;
import life.shizune.mistinn.dragon.DragonMove;
import life.shizune.mistinn.dragon.DragonPhase;
import life.shizune.mistinn.dragon.DragonPlace;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.registry.DragonEntities;
import life.shizune.mistinn.team.DownService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** The course of the fight with the white dragon: how often a hunter may get up from it, and what its ground is good for. */
public final class MistinnDragonHuntTest {
	private static final int SETTLES = 70;

	private static int grounds;

	private static synchronized BlockPos ground(final ServerLevel level) {
		BlockPos middle = new BlockPos(-800 + 160 * grounds++, 200, -11000);
		MockHunter.force(level, middle, 64, true);
		DragonPlace.build(level, middle);
		return middle;
	}

	private static WhiteDragon dragon(final ServerLevel level, final Vec3 at, final float yaw) {
		WhiteDragon dragon = DragonEntities.WHITE_DRAGON.create(level, EntitySpawnReason.COMMAND);
		dragon.snapTo(at.x, at.y, at.z, yaw, 0.0F);
		level.addFreshEntity(dragon);
		dragon.fate(DragonPhase.WHITE);
		dragon.light(DragonPhase.WHITE.lamps);
		return dragon;
	}

	private static ServerPlayer hunter(final ServerLevel level, final Vec3 at) {
		ServerPlayer hunter = MockHunter.in(level, GameType.SURVIVAL);
		hunter.teleportTo(level, at.x, at.y, at.z, Set.of(), 180.0F, 0.0F, true);
		return hunter;
	}

	/** Four times a hunter gets up again, with some of them mended and nothing on them bleeding; the fifth is the end of it. */
	@GameTest(maxTicks = 900)
	public void fourTimesUpAndNoMore(final GameTestHelper helper) {
		ServerPlayer hunter = helper.makeMockServerPlayerInLevel();
		hunter.setGameMode(GameType.SURVIVAL);
		BodyService.restoreAll(hunter);
		double pace = hunter.getAttributeValue(Attributes.MOVEMENT_SPEED);
		DragonHall.begins(hunter);
		int[] lay = {0};
		int[] falls = {0};
		helper.onEachTick(() -> {
			if (falls[0] > DragonFalls.MAY) {
				return;
			}
			if (!DragonFalls.of(hunter).down()) {
				if (falls[0] > 0) {
					helper.assertTrue(lay[0] == DragonFalls.ALONE, "up again after " + lay[0] + " ticks");
					helper.assertTrue(!DownService.isDown(hunter), "still lies there");
					helper.assertTrue(!WoundService.bleeding(hunter), "gets up bleeding");
					helper.assertTrue(DragonFalls.safe(hunter), "is open to a blow as they get up");
					helper.assertTrue(BodyService.get(hunter).get(BodyPart.HEAD) >= BodyService.max(hunter) * 0.34F, "gets up with too little left");
					helper.assertTrue(Math.abs(hunter.getAttributeValue(Attributes.MOVEMENT_SPEED) - pace) < 1.0E-4, "never gets their pace back");
				}
				lay[0] = 0;
				WoundService.inflict(hunter, BodyPart.LEFT_ARM, false, true);
				boolean may = DragonHall.falls(hunter);
				falls[0]++;
				helper.assertTrue(may == falls[0] <= DragonFalls.MAY, "the " + falls[0] + "th time: " + may);
				helper.assertTrue(DownService.isDown(hunter) && hunter.isAlive(), "does not lie down");
				Body low = BodyService.get(hunter);
				helper.assertTrue(!low.lethal(), "is dead of it");
				helper.assertTrue(hunter.getAttributeValue(Attributes.MOVEMENT_SPEED) < pace * 0.4 && hunter.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.0, "cannot crawl");
				// whatever goes on hurting them counts for nothing more
				helper.assertTrue(DragonHall.falls(hunter) == may && DragonFalls.of(hunter).falls() == falls[0], "one fall is counted twice");
				if (falls[0] > DragonFalls.MAY) {
					helper.runAfterDelay(DragonFalls.ALONE + 20, () -> {
						helper.assertTrue(DownService.isDown(hunter), "gets up a fifth time");
						DragonHall.clear(hunter);
						helper.assertTrue(!DownService.isDown(hunter) && !DragonFalls.keeps(hunter), "takes it with them out of the fight");
						hunter.discard();
						helper.succeed();
					});
				}
				return;
			}
			lay[0]++;
			DragonHall.lies(hunter);
		});
	}

	/** With another's hands on them they are up in a moment, and the better for it. */
	@GameTest(maxTicks = 120)
	public void anotherGetsThemUpSooner(final GameTestHelper helper) {
		ServerPlayer hunter = helper.makeMockServerPlayerInLevel();
		hunter.setGameMode(GameType.SURVIVAL);
		BodyService.restoreAll(hunter);
		// on the test's own ground, and staying at their height: one who drops out of reach helps nobody
		Vec3 lies = helper.absoluteVec(new Vec3(1.5, 2.0, 1.5));
		hunter.snapTo(lies.x, lies.y, lies.z, 0.0F, 0.0F);
		ArmorStand friend = new ArmorStand(helper.getLevel(), lies.x + 1.0, lies.y, lies.z);
		friend.setNoGravity(true);
		helper.getLevel().addFreshEntity(friend);
		DragonHall.begins(hunter);
		DragonHall.falls(hunter);
		DragonHall.helps(hunter, friend);
		int[] lay = {0};
		helper.onEachTick(() -> {
			if (lay[0] < 0) {
				return;
			}
			if (DragonFalls.of(hunter).down()) {
				lay[0]++;
				DragonHall.lies(hunter);
				return;
			}
			helper.assertTrue(lay[0] <= DragonFalls.HELPED + 1, "took " + lay[0] + " ticks");
			helper.assertTrue(BodyService.get(hunter).get(BodyPart.TORSO) >= BodyService.max(hunter) * 0.49F, "is no better for the help");
			lay[0] = -1;
			DragonHall.clear(hunter);
			friend.discard();
			hunter.discard();
			helper.succeed();
		});
	}

	/** A warm lamp keeps two of its own from it for a while; there is only the one at a time, and not again at once. */
	@GameTest(maxTicks = 700)
	public void aWarmLampKeepsTwoOfItsOwn(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = ground(level);
		Vec3 pillar = DragonHall.pillar(middle, 0);
		WhiteDragon dragon = dragon(level, pillar.add(-9.0, 0.0, 0.0), -90.0F);
		DragonHall hall = DragonHall.of(level, middle, dragon);
		ServerPlayer hunter = hunter(level, pillar.add(-3.0, 0.0, 3.0));
		int[] at = {0};
		int[] most = {0};
		helper.onEachTick(() -> {
			int tick = at[0]++;
			if (tick < 40) {
				return;
			}
			hall.tick(hunter);
			if (tick == 40) {
				helper.assertTrue(hall.free() == DragonPhase.WHITE.lamps, "has no more than " + hall.free() + " to let go");
				hall.touch(hunter, 0);
				helper.assertTrue(hall.lit(0), "does not burn");
				hall.touch(hunter, 1);
				helper.assertTrue(!hall.lit(1), "two burn at once");
			} else if (tick < 135) {
				most[0] = Math.max(most[0], hall.keeps());
				helper.assertTrue(hall.free() == DragonPhase.WHITE.lamps - hall.keeps(), "lets go one that is kept from it");
			} else if (tick == 160) {
				helper.assertTrue(most[0] == 2, "kept no more than " + most[0]);
				helper.assertTrue(!hall.lit(0) && hall.keeps() == 0 && hall.free() == DragonPhase.WHITE.lamps, "keeps them for good");
				hall.touch(hunter, 1);
				helper.assertTrue(!hall.lit(1), "burns again at once");
			} else if (tick == 420) {
				hall.touch(hunter, 1);
				helper.assertTrue(hall.lit(1), "never burns again");
				dragon.discard();
				hunter.discard();
				helper.succeed();
			}
		});
	}

	/** What it runs into comes down, leaves enough to stand behind, and it runs into no other. */
	@GameTest(maxTicks = 200)
	public void aPillarItRunsIntoComesDown(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = ground(level);
		Vec3 pillar = DragonHall.pillar(middle, 0);
		WhiteDragon dragon = dragon(level, pillar.add(-24.0, 0.0, 0.0), -90.0F);
		DragonHall hall = DragonHall.of(level, middle, dragon);
		ServerPlayer hunter = hunter(level, pillar.add(-20.0, 0.0, 16.0));
		helper.runAfterDelay(30, () -> dragon.perform(DragonMove.CHARGE));
		helper.onEachTick(() -> hall.tick(hunter));
		helper.runAfterDelay(30 + DragonMove.CHARGE.ticks(), () -> {
			helper.assertTrue(hall.felled(0) && !hall.felled(1), "stands as it did");
			helper.assertTrue(!level.getBlockState(BlockPos.containing(pillar.add(0.0, 1.0, 0.0))).isAir(), "nothing is left to stand behind");
			helper.assertTrue(hall.wary(), "learns nothing by it");
			dragon.discard();
			hunter.discard();
			helper.succeed();
		});
	}
}

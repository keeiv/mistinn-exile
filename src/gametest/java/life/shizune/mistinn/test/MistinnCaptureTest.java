package life.shizune.mistinn.test;

import life.shizune.mistinn.gear.Hushsmoke;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.hunt.Capture;
import life.shizune.mistinn.hunt.Frenzy;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.hunt.HuntLog;
import life.shizune.mistinn.hunt.HuntRewards;
import life.shizune.mistinn.hunt.Trap;
import life.shizune.mistinn.registry.GearBlocks;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.registry.HuntItems;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** A great beast is taken alive when it is worn down, has the smoke in it and is held, and is paid for in its own way. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnCaptureTest {
	private static final BlockPos MIDDLE = new BlockPos(4, 2, 4);

	private static GreatBeast beast(final GameTestHelper helper, final EntityType<? extends GreatBeast> type, final float life) {
		BlockPos.betweenClosed(0, 1, 0, 7, 1, 7).forEach(pos -> helper.setBlock(pos, Blocks.DIRT));
		GreatBeast beast = type.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		beast.snapTo(Vec3.atBottomCenterOf(helper.absolutePos(MIDDLE)));
		beast.setSize(1.0F);
		beast.setHealth(beast.getMaxHealth() * life);
		helper.getLevel().addFreshEntity(beast);
		return beast;
	}

	private static ServerPlayer hunter(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.snapTo(helper.absoluteVec(new Vec3(1.0, 2.0, 1.0)));
		return hunter;
	}

	private static void smoke(final GreatBeast beast, final ServerPlayer hunter) {
		Hushsmoke.burst(hunter.level(), beast.position().add(0.0, 1.0, 0.0), hunter);
	}

	/** Held, then smoked twice: it is asleep past waking, paid for, in the records by its size alone, and soon gone. */
	@GameTest(maxTicks = 260)
	public void heldAndSmokedItIsTaken(final GameTestHelper helper) {
		GreatBeast beast = beast(helper, HuntEntities.CINDERBACK, 0.5F);
		ServerPlayer hunter = hunter(helper);
		helper.runAfterDelay(5, () -> helper.setBlock(MIDDLE, GearBlocks.SINKSTAKE));
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(Trap.holding(beast) == Trap.SINKSTAKE, "in the ground");
			beast.setHealth(beast.getMaxHealth() * 0.15F);
			smoke(beast, hunter);
			helper.assertFalse(Capture.taken(beast), "one is not enough");
			smoke(beast, hunter);
			helper.assertTrue(Capture.taken(beast) && beast.sleeping() && Trap.holding(beast) == null, "two are, and it lies on the ground");
			int hides = Carried.count(hunter, HuntItems.CINDER_SCALE);
			helper.assertTrue(hides >= HuntRewards.HIDES, "its hide for sure: " + hides);
			HuntLog.Line line = HuntLog.get(hunter).line(beast.kind());
			helper.assertTrue(line.largest() == 1.0F && line.smallest() == 1.0F && line.quickest() == 0 && line.unhurt() == 0, "and only its size is written down: " + line);
			float life = beast.getHealth();
			beast.hurtServer(helper.getLevel(), hunter.damageSources().playerAttack(hunter), 500.0F);
			helper.assertTrue(beast.getHealth() == life && beast.sleeping(), "no blow reaches it");
			smoke(beast, hunter);
			helper.assertTrue(Carried.count(hunter, HuntItems.CINDER_SCALE) == hides, "and it is paid for once");
		});
		helper.runAfterDelay(30 + Capture.LIES - 10, () -> helper.assertTrue(beast.sleeping() && !beast.isRemoved(), "it lies there a while"));
		helper.runAfterDelay(30 + Capture.LIES + 10, () -> {
			hunter.level().getServer().getPlayerList().remove(hunter);
			helper.assertTrue(beast.isRemoved(), "and is gone");
			helper.succeed();
		});
	}

	/** With too much life in it, nothing tells. Worn down and asleep in its lair, it can be smoked there, and is taken as it is woken onto a trap. */
	@GameTest(maxTicks = 120)
	public void theSmokeMayComeFirst(final GameTestHelper helper) {
		GreatBeast beast = beast(helper, HuntEntities.CINDERBACK, 0.5F);
		ServerPlayer hunter = hunter(helper);
		smoke(beast, hunter);
		smoke(beast, hunter);
		beast.setHealth(beast.getMaxHealth() * 0.15F);
		helper.runAfterDelay(10, () -> {
			helper.assertTrue(beast.sleeping(), "worn down at its own door, it lies down");
			helper.assertTrue(beast.ailments().capture().breathe(helper.getLevel(), hunter) == Capture.Breath.ONE, "what it breathed while it was hale is not counted");
			helper.assertTrue(beast.ailments().capture().breathe(helper.getLevel(), hunter) == Capture.Breath.LOOSE, "two in it, and nothing to hold it");
			helper.setBlock(MIDDLE, GearBlocks.STORMWIRE);
		});
		helper.runAfterDelay(30, () -> {
			helper.assertTrue(beast.sleeping() && !Capture.taken(beast), "the wire is under it, and it sleeps on");
			beast.hurtServer(helper.getLevel(), hunter.damageSources().playerAttack(hunter), 1.0F);
			helper.assertFalse(beast.sleeping(), "a blow, and it is up");
		});
		helper.runAfterDelay(60, () -> {
			boolean taken = Capture.taken(beast);
			beast.discard();
			hunter.level().getServer().getPlayerList().remove(hunter);
			helper.assertTrue(taken, "taken as it trod on the wire");
			helper.succeed();
		});
	}

	/** What no trap can hold, no smoke can take. */
	@GameTest
	public void someAreNeverTaken(final GameTestHelper helper) {
		GreatBeast riven = beast(helper, HuntEntities.CINDERBACK, 0.15F);
		Frenzy.drive(riven, 3);
		riven.setHealth(riven.getMaxHealth() * 0.1F);
		GreatBeast elder = beast(helper, HuntKinds.byId("mistcrown").type(), 0.1F);
		for (GreatBeast one : new GreatBeast[] {riven, elder}) {
			helper.assertTrue(one.ailments().capture().breathe(helper.getLevel(), null) == Capture.Breath.NEVER, one.kind() + " is past any smoke");
			one.discard();
		}
		helper.succeed();
	}
}

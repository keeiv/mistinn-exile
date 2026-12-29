package life.shizune.mistinn.test;

import java.util.List;
import java.util.function.BiConsumer;
import life.shizune.mistinn.dragon.DragonMove;
import life.shizune.mistinn.dragon.DragonPhase;
import life.shizune.mistinn.dragon.DragonQuarter;
import life.shizune.mistinn.dragon.GhostFire;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.registry.DragonEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** The salt burns whoever stands on what was seen to crack, and nobody else; and the white dragon's lamps come and go as they should. */
public final class MistinnDragonSaltTest {
	private static int fields;

	/** A dragon on a floor of its own with cattle standing about it, which have the sense of cattle. */
	private record Field(ServerLevel level, WhiteDragon dragon) {
		LivingEntity stands(final double x, final double z) {
			LivingEntity cow = EntityTypes.IRON_GOLEM.create(this.level, EntitySpawnReason.COMMAND);
			((Mob) cow).setNoAi(true);
			cow.snapTo(this.dragon.getX() + x, this.dragon.getY(), this.dragon.getZ() + z, 0.0F, 0.0F);
			this.level.addFreshEntity(cow);
			return cow;
		}

		List<GhostFire> fires(final GhostFire.State state) {
			return this.level.getEntitiesOfClass(GhostFire.class, this.dragon.getBoundingBox().inflate(60.0), fire -> fire.state() == state);
		}

		void over() {
			this.level.getEntitiesOfClass(LivingEntity.class, this.dragon.getBoundingBox().inflate(60.0), each -> !(each instanceof ServerPlayer)).forEach(LivingEntity::discard);
			MockHunter.force(this.level, this.dragon.blockPosition(), 64, false);
		}
	}

	private static synchronized Field field(final GameTestHelper helper, final int lamps) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = new BlockPos(-800 + 160 * fields++, 200, -9000);
		MockHunter.force(level, middle, 64, true);
		for (BlockPos each : BlockPos.betweenClosed(middle.offset(-40, -1, -40), middle.offset(40, -1, 40))) {
			level.setBlock(each, Blocks.STONE.defaultBlockState(), 2);
		}
		// the world is kept from run to run, and the pillar one test puts up is in the next one's way
		pillar(level, middle, Blocks.AIR);
		WhiteDragon dragon = DragonEntities.WHITE_DRAGON.create(level, EntitySpawnReason.COMMAND);
		dragon.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
		dragon.setNoAi(false);
		level.addFreshEntity(dragon);
		dragon.light(lamps);
		return new Field(level, dragon);
	}

	private static void pillar(final ServerLevel level, final BlockPos middle, final Block of) {
		BlockPos foot = middle.offset(0, 0, 24);
		for (BlockPos each : BlockPos.betweenClosed(foot.offset(-2, 0, -1), foot.offset(2, 5, 0))) {
			level.setBlock(each, of.defaultBlockState(), 2);
		}
	}

	private static void hurt(final GameTestHelper helper, final LivingEntity who, final boolean should, final String where) {
		helper.assertTrue(who.getHealth() < who.getMaxHealth() == should, where + (should ? " should have burnt" : " should not have") + ": " + who.getHealth() + " of " + who.getMaxHealth() + " by "
			+ (who.getLastDamageSource() == null ? "nothing" : who.getLastDamageSource().getMsgId() + " " + who.getLastDamageSource().getEntity()));
	}

	/** 俯首: all before it burns out to twenty-two blocks but for the one lane, and nothing burns before its time. */
	@GameTest(maxTicks = 260)
	public void theBowLeavesOneLane(final GameTestHelper helper) {
		Field field = field(helper, 5);
		LivingEntity[] stand = new LivingEntity[4];
		helper.runAfterDelay(40, () -> {
			// it is meant for the first of these, which is nearest, so the lane goes by seven blocks to one side of that
			stand[0] = field.stands(0.0, 24.0);
			stand[1] = field.stands(12.0, 28.0);
			stand[2] = field.stands(-12.0, 28.0);
			stand[3] = field.stands(0.0, 39.0);
			field.dragon.perform(DragonMove.BOW);
		});
		helper.runAfterDelay(112, () -> {
			for (LivingEntity each : stand) {
				hurt(helper, each, false, "before its time, one at " + each.position());
			}
		});
		helper.runAfterDelay(150, () -> {
			hurt(helper, stand[0], true, "the one it was meant for");
			helper.assertTrue(stand[1].getHealth() < stand[1].getMaxHealth() != stand[2].getHealth() < stand[2].getMaxHealth(), "one of the two to the sides stands in the lane, the other not: "
				+ stand[1].getHealth() + " and " + stand[2].getHealth());
			hurt(helper, stand[3], false, "one further out than it goes");
			field.over();
			helper.succeed();
		});
	}

	/** 照海: what the light lay on burns, and what a pillar kept the light from does not. */
	@GameTest(maxTicks = 320)
	public void aPillarKeepsTheSaltCold(final GameTestHelper helper) {
		Field field = field(helper, 5);
		LivingEntity[] stand = new LivingEntity[3];
		pillar(field.level, field.dragon.blockPosition(), Blocks.STONE);
		helper.runAfterDelay(40, () -> {
			stand[0] = field.stands(0.0, 26.5);
			stand[1] = field.stands(7.0, 27.0);
			stand[2] = field.stands(-20.0, -6.0);
			field.dragon.perform(DragonMove.LIGHT_LEFT);
		});
		helper.runAfterDelay(210, () -> {
			hurt(helper, stand[0], false, "the one behind the pillar");
			hurt(helper, stand[1], true, "the one in the open");
			hurt(helper, stand[2], false, "the one behind the dragon");
			field.over();
			helper.succeed();
		});
	}

	/** Struck down with the salt cracked, it burns nobody: the cracks go cold. */
	@GameTest(maxTicks = 240)
	public void struckDownItNeverBurns(final GameTestHelper helper) {
		Field field = field(helper, 5);
		LivingEntity[] stand = new LivingEntity[1];
		helper.runAfterDelay(40, () -> {
			stand[0] = field.stands(0.0, 24.0);
			field.dragon.perform(DragonMove.BOW);
		});
		helper.runAfterDelay(105, () -> field.dragon.perform(DragonMove.STAGGER));
		helper.runAfterDelay(150, () -> {
			hurt(helper, stand[0], false, "after it was struck down, one");
			field.over();
			helper.succeed();
		});
	}

	/** Lamps shaken off lie in wait, two and no more, and burst on whoever comes near; one struck goes back. */
	@GameTest(maxTicks = 400)
	public void laidLampsWait(final GameTestHelper helper) {
		Field field = field(helper, 9);
		LivingEntity[] stand = new LivingEntity[1];
		field.dragon.fate(DragonPhase.LIT);
		helper.runAfterDelay(40, () -> {
			stand[0] = field.stands(0.0, 22.0);
			field.dragon.perform(DragonMove.SHAKE);
		});
		helper.runAfterDelay(110, () -> {
			List<GhostFire> laid = field.fires(GhostFire.State.LAID);
			helper.assertTrue(laid.size() == 2, "two lie in wait: " + laid.size());
			helper.assertTrue(laid.stream().allMatch(GhostFire::awake), "they are awake by now");
			hurt(helper, stand[0], false, "nobody came near, and one");
			stand[0].snapTo(laid.getFirst().getX() + 1.0, laid.getFirst().getY(), laid.getFirst().getZ(), 0.0F, 0.0F);
		});
		helper.runAfterDelay(135, () -> {
			hurt(helper, stand[0], true, "the one that came near");
			helper.assertTrue(field.fires(GhostFire.State.LAID).size() == 1, "the other waits on: " + field.fires(GhostFire.State.LAID).size());
			field.over();
			helper.succeed();
		});
	}

	/** With the last of its lamps out it goes down, and comes up with four; the second time it is left with none it only staggers. */
	@GameTest(maxTicks = 700)
	public void leftWithNoneItGoesDown(final GameTestHelper helper) {
		Field field = field(helper, 2);
		ServerPlayer hunter = MockHunter.in(helper, GameType.CREATIVE);
		// a thing to be done is kept by what it is, so the same one twice has to be two
		BiConsumer<Integer, Runnable> later = (tick, what) -> helper.runAfterDelay(tick, () -> what.run());
		Runnable out = () -> {
			for (DragonQuarter quarter : DragonQuarter.values()) {
				while (field.dragon.fires().loosen(quarter)) {
					helper.assertTrue(field.dragon.isAlive(), "it is there");
				}
			}
		};
		Runnable strike = () -> field.fires(GhostFire.State.LOST).forEach(fire -> helper.assertTrue(
			fire.hurtServer(field.level, field.level.damageSources().playerAttack(hunter), 3.0F), "a lost one is struck: " + fire.state() + " " + fire.dragon()));
		later.accept(40, out);
		later.accept(60, strike);
		later.accept(75, () -> helper.assertTrue(field.dragon.doing() == DragonMove.EMPTY, "it goes down: " + field.dragon.doing()));
		later.accept(240, () -> {
			helper.assertTrue(field.dragon.lampsLeft() == 4, "it rises with four: " + field.dragon.lampsLeft());
			out.run();
		});
		later.accept(262, strike);
		later.accept(275, () -> helper.assertTrue(field.dragon.doing() == DragonMove.STAGGER, "it only staggers: " + field.dragon.doing()));
		later.accept(330, () -> {
			helper.assertTrue(field.dragon.lampsLeft() == 2, "and has two again: " + field.dragon.lampsLeft());
			field.over();
			field.level.getServer().getPlayerList().remove(hunter);
			helper.succeed();
		});
	}
}

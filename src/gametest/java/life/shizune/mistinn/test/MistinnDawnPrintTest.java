package life.shizune.mistinn.test;

import java.util.Set;
import java.util.function.BiConsumer;
import life.shizune.mistinn.dawn.DawnHand;
import life.shizune.mistinn.dawn.DawnMove;
import life.shizune.mistinn.dawn.DawnPart;
import life.shizune.mistinn.dawn.DawnPrint;
import life.shizune.mistinn.dawn.DawnShade;
import life.shizune.mistinn.dawn.Dawnmane;
import life.shizune.mistinn.registry.HuntEntities;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The dawnmane's light: the prints it leaves, going back to them, being caught at that, and burning until there is nothing left. */
public final class MistinnDawnPrintTest {
	/** Sets one down on ground of its own, {@code nth} of them, to do no more than it is told; and tells of every tick after that. */
	private static void with(final GameTestHelper helper, final int nth, final BiConsumer<Dawnmane, Integer> each) {
		ServerLevel level = helper.getLevel();
		BlockPos middle = MistinnDawnmaneTest.ground(level, 20 + nth);
		Dawnmane[] dawn = {null};
		int[] at = {0};
		helper.onEachTick(() -> {
			if (dawn[0] == null) {
				if (!MistinnDawnmaneTest.ready(level, middle)) {
					return;
				}
				level.getEntitiesOfClass(Entity.class, new AABB(middle).inflate(80.0), one -> !(one instanceof ServerPlayer)).forEach(Entity::discard);
				dawn[0] = HuntEntities.DAWNMANE.create(level, EntitySpawnReason.COMMAND);
				dawn[0].snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
				level.addFreshEntity(dawn[0]);
				DawnHand.bides(dawn[0], true);
			}
			each.accept(dawn[0], at[0]++);
		});
	}

	private static ServerPlayer hunter(final Dawnmane dawn, final Vec3 off) {
		ServerLevel level = (ServerLevel) dawn.level();
		ServerPlayer hunter = MockHunter.in(level, GameType.SURVIVAL);
		hunter.teleportTo(level, dawn.getX() + off.x, dawn.getY() + off.y, dawn.getZ() + off.z, Set.of(), 180.0F, 0.0F, true);
		return hunter;
	}

	private static void ends(final GameTestHelper helper, final Dawnmane dawn, final ServerPlayer hunter) {
		dawn.discard();
		if (hunter != null) {
			helper.getLevel().getServer().getPlayerList().remove(hunter);
		}
		helper.succeed();
	}

	/** It is in its own print a second after that lights up, and the print is used up by it. */
	@GameTest(maxTicks = 4000)
	public void itGoesBackToItsPrint(final GameTestHelper helper) {
		Vec3[] there = {null};
		with(helper, 0, (dawn, tick) -> {
			if (tick == 20) {
				DawnHand.light(dawn, 4.0F);
				there[0] = dawn.position().add(16.0, 0.0, -14.0);
				helper.assertTrue(DawnHand.lays(dawn, there[0], 0.0F), "it leaves a print where it is told to");
				DawnHand.sendsBack(dawn, 0);
			}
			if (tick == 34) {
				helper.assertTrue(DawnHand.prints(dawn).getFirst().state() == DawnPrint.State.FLARES, "the print it means to be in shows it");
				helper.assertTrue(dawn.position().distanceTo(there[0]) > 18.0, "and it has not gone yet");
			}
			if (tick == 50) {
				double off = dawn.position().subtract(there[0]).horizontalDistance();
				helper.assertTrue(off < 4.0, "it is " + off + " from the print it went back to");
				helper.assertTrue(DawnHand.prints(dawn).stream().noneMatch(each -> each.position().subtract(there[0]).horizontalDistance() < 1.0), "and the print is still there");
				ends(helper, dawn, null);
			}
		});
	}

	/** Whoever puts the print out under it has it go sprawling, open to anything. */
	@GameTest(maxTicks = 4000)
	public void aPrintPutOutUnderIt(final GameTestHelper helper) {
		ServerPlayer[] who = {null};
		with(helper, 1, (dawn, tick) -> {
			ServerLevel level = helper.getLevel();
			if (tick == 5) {
				who[0] = hunter(dawn, new Vec3(16.0, 0.0, 12.0));
			}
			if (tick == 20) {
				DawnHand.light(dawn, 4.0F);
				DawnHand.lays(dawn, dawn.position().add(16.0, 0.0, 14.0), 0.0F);
				DawnHand.sendsBack(dawn, 0);
			}
			if (tick == 28) {
				DawnPrint print = DawnHand.prints(dawn).getFirst();
				print.hurtServer(level, level.damageSources().generic(), 100.0F);
				helper.assertTrue(!print.isRemoved(), "nothing but a hunter puts one out");
				print.hurtServer(level, level.damageSources().playerAttack(who[0]), 6.0F);
				helper.assertTrue(!print.isRemoved(), "one light blow does not do it");
				print.hurtServer(level, level.damageSources().playerAttack(who[0]), 6.0F);
				helper.assertTrue(print.isRemoved(), "two do");
			}
			if (tick == 31) {
				helper.assertTrue(dawn.doing() == DawnMove.TRIP, "it has nothing to be in, and is at " + dawn.doing());
				ends(helper, dawn, who[0]);
			}
		});
	}

	/** Full of light it burns with the ring closed; and once it has thrown all of that at somebody it lies there without any. */
	@GameTest(maxTicks = 4000)
	public void itBurnsAndIsSpent(final GameTestHelper helper) {
		with(helper, 2, (dawn, tick) -> {
			if (tick == 10) {
				DawnHand.light(dawn, 6.0F);
				dawn.perform(DawnMove.IGNITE);
			}
			if (tick == 50) {
				helper.assertTrue(dawn.burning() && dawn.light() > 5.0F, "it burns with all it has: " + dawn.light());
				dawn.perform(DawnMove.DAYBREAK_RISE);
			}
			if (tick == 50 + 56) {
				helper.assertTrue(dawn.high() > 20.0F, "it goes up out of sight, and is at " + dawn.high());
			}
			if (tick == 50 + 58 + 30) {
				helper.assertTrue(dawn.high() < 0.5F && !dawn.burning() && dawn.light() < 0.1F, "it is down, and dark: " + dawn.high() + ", " + dawn.light());
			}
			if (tick == 50 + 58 + 60) {
				helper.assertTrue(dawn.doing() == DawnMove.SPENT, "and there is nothing left in it: " + dawn.doing());
				ends(helper, dawn, null);
			}
		});
	}

	/** With a horn gone the ring does not close any more, and there is no holding all of it. */
	@GameTest(maxTicks = 4000)
	public void withoutAHornItDoesNotBurn(final GameTestHelper helper) {
		with(helper, 3, (dawn, tick) -> {
			if (tick == 10) {
				DawnHand.light(dawn, 6.0F);
				DawnHand.ignite(dawn);
			}
			if (tick == 12) {
				helper.assertTrue(dawn.burning(), "it burns");
				dawn.breaks(DawnPart.HORN_LEFT);
			}
			if (tick == 15) {
				helper.assertTrue(!dawn.burning() && dawn.light() <= 4.0F, "the light goes out with the ring: " + dawn.light());
				helper.assertTrue(dawn.doing() == DawnMove.HORN_LEFT, "and it feels that: " + dawn.doing());
				DawnHand.ignite(dawn);
			}
			if (tick == 18) {
				helper.assertTrue(!dawn.burning(), "nor does it come back");
				ends(helper, dawn, null);
			}
		});
	}

	/** Out of its prints something gets up, one after another, strikes and is gone; and there is nothing of it to be struck. */
	@GameTest(maxTicks = 4000)
	public void thePackGetsUp(final GameTestHelper helper) {
		ServerPlayer[] who = {null};
		int[] seen = {0};
		with(helper, 4, (dawn, tick) -> {
			ServerLevel level = helper.getLevel();
			if (tick == 5) {
				who[0] = hunter(dawn, new Vec3(0.0, 0.0, 18.0));
			}
			if (who[0] != null) {
				who[0].setHealth(who[0].getMaxHealth());
			}
			if (tick == 90) {
				DawnHand.light(dawn, 5.0F);
				for (int i = 0; i < 4; i++) {
					double turn = Math.toRadians(40.0 + 80.0 * i);
					DawnHand.lays(dawn, who[0].position().add(Math.sin(turn) * 15.0, 0.0, Math.cos(turn) * 15.0), 0.0F);
				}
				dawn.perform(DawnMove.PACK);
			}
			if (tick > 90) {
				for (DawnShade shade : level.getEntitiesOfClass(DawnShade.class, dawn.getBoundingBox().inflate(70.0))) {
					seen[0] = Math.max(seen[0], shade.getId());
					helper.assertTrue(!shade.hurtServer(level, level.damageSources().playerAttack(who[0]), 50.0F), "a blow finds something in it");
				}
			}
			if (tick == 260) {
				helper.assertTrue(seen[0] > 0, "nothing got up");
				helper.assertTrue(DawnHand.prints(dawn).isEmpty() && !DawnHand.calls(dawn), "there are " + DawnHand.prints(dawn).size() + " left that did not");
				helper.assertTrue(level.getEntitiesOfClass(DawnShade.class, dawn.getBoundingBox().inflate(90.0)).isEmpty(), "one of them has stayed");
				ends(helper, dawn, who[0]);
			}
		});
	}

	/** It goes over water as over land. */
	@GameTest(maxTicks = 4000)
	public void waterBearsIt(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		with(helper, 5, (dawn, tick) -> {
			BlockPos under = BlockPos.containing(dawn.getX(), dawn.getY() - 0.5, dawn.getZ());
			if (tick == 0) {
				for (BlockPos each : BlockPos.betweenClosed(under.offset(-24, -5, 12), under.offset(24, 0, 50))) {
					boolean edge = each.getY() == under.getY() - 5 || Math.abs(each.getX() - under.getX()) == 24 || each.getZ() == under.getZ() + 12 || each.getZ() == under.getZ() + 50;
					level.setBlock(each, edge ? Blocks.BEDROCK.defaultBlockState() : Blocks.WATER.defaultBlockState(), 2);
				}
			}
			if (tick == 10) {
				dawn.perform(DawnMove.RUSH);
			}
			if (tick >= 20) {
				helper.assertTrue(dawn.getY() > 199.0, "it goes under at " + tick + ": " + dawn.getY());
			}
			if (tick == 110) {
				helper.assertTrue(level.getFluidState(dawn.blockPosition().below()).isSource() || level.getFluidState(dawn.blockPosition()).isSource(), "it never got to the water: "
					+ dawn.position());
				ends(helper, dawn, null);
			}
		});
	}

	/** It goes down through the water after somebody, and comes up out of it when they have. */
	@GameTest(maxTicks = 4000)
	public void itGoesDownAfterThemAndComesUpAgain(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer[] who = {null};
		BlockPos[] middle = {null};
		int[] down = {-1, 0};
		with(helper, 14, (dawn, tick) -> {
			if (tick == 0) {
				middle[0] = dawn.blockPosition();
				for (BlockPos each : BlockPos.betweenClosed(middle[0].offset(-40, -13, 14), middle[0].offset(40, -1, 54))) {
					BlockPos off = each.subtract(middle[0]);
					boolean edge = off.getY() == -13 || off.getZ() == 14 || off.getZ() == 54 || Math.abs(off.getX()) == 40;
					level.setBlock(each, edge ? Blocks.BEDROCK.defaultBlockState() : Blocks.WATER.defaultBlockState(), 2);
				}
				who[0] = hunter(dawn, new Vec3(0.0, -11.9, 34.0));
				DawnHand.bides(dawn, false);
			}
			double over = dawn.getY() - middle[0].getY();
			down[0] = down[0] < 0 && over < -11.0 ? tick : down[0];
			Vec3 there = Vec3.atBottomCenterOf(middle[0]).add(0.0, down[0] < 0 || tick < down[0] + 200 ? -11.9 : 0.0, down[0] < 0 || tick < down[0] + 200 ? 34.0 : -12.0);
			who[0].snapTo(there.x, there.y, there.z, 180.0F, 0.0F);
			who[0].setDeltaMovement(Vec3.ZERO);
			who[0].setHealth(who[0].getMaxHealth());
			helper.assertTrue(tick < 1100 || down[0] >= 0, "it never goes down after them, and is at " + dawn.position());
			if (down[0] >= 0 && tick > down[0] + 200) {
				// it may still go through the top of it on its way from the air
				down[1] = over > -0.7 ? down[1] + 1 : 0;
				helper.assertTrue(tick < down[0] + 700 || down[1] > 0, "it has stayed down there: " + dawn.position());
				if (down[1] > 60) {
					ends(helper, dawn, who[0]);
				}
			}
		});
	}

	/** From the top of its stairs it comes down through the water, and is on the bed of it with the blow. */
	@GameTest(maxTicks = 4000)
	public void itComesDownThroughTheWater(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer[] who = {null};
		BlockPos[] middle = {null};
		with(helper, 16, (dawn, tick) -> {
			if (tick == 0) {
				middle[0] = dawn.blockPosition();
				for (BlockPos each : BlockPos.betweenClosed(middle[0].offset(-40, -13, 6), middle[0].offset(40, -1, 54))) {
					BlockPos off = each.subtract(middle[0]);
					boolean edge = off.getY() == -13 || off.getZ() == 6 || off.getZ() == 54 || Math.abs(off.getX()) == 40;
					level.setBlock(each, edge ? Blocks.BEDROCK.defaultBlockState() : Blocks.WATER.defaultBlockState(), 2);
				}
				who[0] = hunter(dawn, new Vec3(0.0, -11.9, 30.0));
			}
			who[0].snapTo(middle[0].getX() + 0.5, middle[0].getY() - 11.9, middle[0].getZ() + 30.5, 180.0F, 0.0F);
			who[0].setDeltaMovement(Vec3.ZERO);
			if (tick == 70) {
				DawnHand.light(dawn, 4.0F);
				dawn.perform(DawnMove.TREAD);
			}
			if (tick > 70 && dawn.doing() == DawnMove.PLUNGE && dawn.moment() > 1.1F) {
				helper.assertTrue(dawn.getY() - middle[0].getY() < -11.5, "it has not come down to them: " + dawn.position() + " over " + middle[0]);
				helper.assertTrue(who[0].getHealth() < who[0].getMaxHealth(), "and has not struck them");
				ends(helper, dawn, who[0]);
			}
			helper.assertTrue(tick < 220, "it has not come down at all: " + dawn.doing() + " at " + dawn.position());
		});
	}
}

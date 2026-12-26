package life.shizune.mistinn.test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.boss.Response;
import life.shizune.mistinn.hardship.Ferocity;
import life.shizune.mistinn.path.ApostleChoice.Situation;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.ApostleSilk;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * 3412 on the silk. On paper first: a line is taken because of what is at the other end of it, and dropped when the hunter
 * has shown they are never there. Then in the body: each line goes where it says, is paid for with a bug, begins the next
 * blow where it sets them down, and is ended by a blow that finds them on it.
 */
public final class MistinnApostleTowTest {
	private static final ApostleSilk.Means WHOLE = new ApostleSilk.Means(2, 2, 1.0, 1.0, 1.0);
	/** Half the width of the floor each of these is fought on. */
	private static final int HALF = 13;

	// ── On paper ──────────────────────────────────────────────────────

	@GameTest(maxTicks = 20)
	public void aLineIsWorthWhatIsAtTheEndOfIt(final GameTestHelper helper) {
		Situation far = at(8.0, PlayerAction.IDLE, 80.0F);
		double plain = worth(ApostleMove.TOW_IN, far, WHOLE, stands());
		double tending = worth(ApostleMove.TOW_IN, at(8.0, PlayerAction.TREAT, 80.0F), WHOLE, stands());
		double winded = worth(ApostleMove.TOW_IN, at(8.0, PlayerAction.IDLE, 5.0F), WHOLE, stands());
		helper.assertTrue(plain > 0.0 && tending > plain * 1.4 && winded > plain, "hands on a wound and no breath left are both worth going for: " + plain + " " + tending + " " + winded);
		double last = worth(ApostleMove.TOW_IN, far, new ApostleSilk.Means(1, 2, 1.0, 1.0, 1.0), stands());
		double spent = worth(ApostleMove.TOW_IN, far, new ApostleSilk.Means(1, 0, 1.0, 1.0, 1.0), stands());
		double ends = worth(ApostleMove.TOW_IN, far, new ApostleSilk.Means(1, 2, 1.0, 0.1, 1.0), stands());
		helper.assertTrue(last < plain && spent > last && ends > last, "the last bug is kept, unless the hunter has none left or it would end the fight: " + last + " " + spent + " " + ends);
		helper.assertTrue(worth(ApostleMove.TOW_IN, far, new ApostleSilk.Means(0, 2, 1.0, 1.0, 1.0), stands()) == 0.0
			&& worth(ApostleMove.TOW_IN, far, new ApostleSilk.Means(2, 2, 0.0, 1.0, 1.0), stands()) == 0.0, "no bug or no arm, no line");
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void whatTheHunterDoesAboutItChangesWhichIsTaken(final GameTestHelper helper) {
		Situation far = at(7.0, PlayerAction.IDLE, 80.0F);
		Map<Response, Double> swings = always(Response.TRADE);
		helper.assertTrue(worth(ApostleMove.TOW_ROUND, far, WHOLE, swings) > worth(ApostleMove.TOW_IN, far, WHOLE, swings),
			"one who always swings at the line is gone round: " + worth(ApostleMove.TOW_ROUND, far, WHOLE, swings) + " " + worth(ApostleMove.TOW_IN, far, WHOLE, swings));
		Map<Response, Double> backs = always(Response.BACK_OFF);
		Map<Response, Double> rolls = always(Response.ROLL_LEFT);
		helper.assertTrue(worth(ApostleMove.TOW_REEL, far, WHOLE, backs) > 0.0 && worth(ApostleMove.TOW_REEL, far, WHOLE, rolls) == 0.0,
			"one who keeps backing off is hauled in, one who rolls off the line is not tried");
		ApostleSilk.Means one = new ApostleSilk.Means(1, 0, 1.0, 1.0, 1.0);
		helper.assertTrue(worth(ApostleMove.TOW_IN, far, WHOLE, rolls) > worth(ApostleMove.TOW_IN, far, one, rolls), "with a second bug to turn on, a roll is no way out of it");
		helper.assertTrue(worth(ApostleMove.TOW_IN, at(7.0, PlayerAction.TOW, 80.0F), WHOLE, rolls) > worth(ApostleMove.TOW_IN, far, WHOLE, rolls),
			"and one on a line of their own has said where they will be");
		helper.succeed();
	}

	@GameTest(maxTicks = 20)
	public void gettingOutIsForWhenTheLegsWillNot(final GameTestHelper helper) {
		double plain = ApostleSilk.out(WHOLE, false, 1.0, false);
		helper.assertTrue(plain < 0.7, "a common swing is rolled from or turned, not fled: " + plain);
		helper.assertTrue(ApostleSilk.out(WHOLE, true, 1.0, false) >= 1.5 && ApostleSilk.out(WHOLE, false, 0.1, true) > 1.4, "a heavy one, or a wall behind bad legs, is another matter");
		helper.assertTrue(ApostleSilk.along(0.0) == 0.0 && ApostleSilk.along(1.0) == 1.0 && ApostleSilk.along(0.5) > 0.6, "off hard and set down gently");
		for (ApostleMove line : ApostleMove.values()) {
			ApostleSilk.Beat beat = ApostleSilk.beat(line);
			helper.assertTrue(!line.tows() || beat.cast() < beat.bite() && beat.bite() < beat.pull() && beat.pull() < beat.land() && beat.land() < line.length, line.id + " keeps its order");
			helper.assertTrue(line != ApostleMove.TOW_IN && line != ApostleMove.TOW_ROUND || beat.land() - beat.cast() >= 15, line.id + " can be seen coming");
		}
		helper.succeed();
	}

	// ── In the body ───────────────────────────────────────────────────

	@GameTest(maxTicks = 120)
	public void inOnTheLineAndIntoTheBlow(final GameTestHelper helper) {
		Fight fight = new Fight(helper, 30, 8.0);
		fight.apostle.tow.go(ApostleMove.TOW_IN, ApostleMove.CROSS_CUT);
		fight.after(12, () -> helper.assertTrue(fight.apostle.tow.bugs() == 1 && fight.off() > 7.0
			&& fight.apostle.getAttachedOrElse(MistinnAttachments.WORN_CASE, -1) == 1, "the bug is out and one light of the case with it, and they have not moved yet: " + fight.off()));
		helper.succeedWhen(() -> helper.assertTrue(fight.apostle.tow.followed == 1 && fight.off() < 4.0 && fight.apostle.move() != null && fight.apostle.move().blow()
			&& !fight.apostle.isNoGravity(), "set down beside them and cutting: " + fight.off() + " " + fight.apostle.move()));
	}

	@GameTest(maxTicks = 120)
	public void roundBehindThem(final GameTestHelper helper) {
		Fight fight = new Fight(helper, 50, 6.0);
		fight.apostle.tow.go(ApostleMove.TOW_ROUND, ApostleMove.CROSS_CUT);
		helper.succeedWhen(() -> helper.assertTrue(fight.apostle.tow.followed == 1 && fight.apostle.position().subtract(fight.hunter.position())
			.dot(Vec3.directionFromRotation(0.0F, fight.hunter.getYRot())) < -1.0, "set down behind their back: " + fight.off()));
	}

	@GameTest(maxTicks = 120)
	public void aBlowOnTheLineSnapsIt(final GameTestHelper helper) {
		Fight fight = new Fight(helper, 70, 9.0);
		fight.apostle.tow.go(ApostleMove.TOW_IN, ApostleMove.CROSS_CUT);
		fight.after(17, () -> {
			helper.assertTrue(fight.apostle.isNoGravity(), "on the line by now");
			fight.apostle.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(fight.hunter), 6.0F);
			helper.assertTrue(fight.apostle.move() == ApostleMove.TOW_SNAPPED && fight.apostle.tow.cut == 1 && !fight.apostle.isNoGravity(), "out of the air: " + fight.apostle.move());
		});
		fight.after(38, () -> {
			helper.assertTrue(fight.apostle.move() == ApostleMove.TOW_SNAPPED && fight.apostle.onGround(), "and still open a second later");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void nothingLeavesThemHanging(final GameTestHelper helper) {
		Fight treats = new Fight(helper, 130, 9.0);
		Fight ends = new Fight(helper, 150, 9.0);
		Fight alone = new Fight(helper, 170, 9.0);
		for (Fight fight : List.of(treats, ends, alone)) {
			fight.apostle.tow.go(ApostleMove.TOW_IN, ApostleMove.CROSS_CUT);
		}
		treats.after(17, () -> {
			helper.assertTrue(treats.apostle.isNoGravity() && ends.apostle.isNoGravity() && alone.apostle.isNoGravity(), "all three on the line by now");
			treats.apostle.tow.go(ApostleMove.TREAT_BROKEN, null);
			ends.apostle.hurtServer(helper.getLevel(), helper.getLevel().damageSources().playerAttack(ends.hunter), 4000.0F);
			helper.assertTrue(!ends.apostle.isAlive() && !ends.apostle.isNoGravity(), "one brought down in the air falls out of it");
			alone.hunter.discard();
		});
		treats.after(20, () -> helper.assertTrue(!treats.apostle.isNoGravity() && !alone.apostle.isNoGravity(), "nor does another move, or having nobody left to go to, keep them up"));
		treats.after(40, () -> {
			helper.assertTrue(treats.apostle.onGround() && (alone.apostle.onGround() || alone.apostle.isRemoved()), "and they are down");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 700)
	public void theLightsAreTheBugsAtHome(final GameTestHelper helper) {
		Fight fight = new Fight(helper, 190, 2.5);
		fight.apostle.rest(600);
		fight.apostle.tow.go(ApostleMove.TOW_OUT, null);
		fight.after(15, () -> helper.assertTrue(fight.apostle.getAttachedOrElse(MistinnAttachments.WORN_CASE, -1) == 1, "one out, one light"));
		fight.after(SkytowService.BACK_TICKS + 30, () -> {
			helper.assertTrue(fight.apostle.tow.let > 1 || fight.apostle.getAttachedOrElse(MistinnAttachments.WORN_CASE, -1) == SkytowService.BUGS, "home again, and both are lit");
			helper.assertTrue(fight.apostle.getAttachedOrElse(MistinnAttachments.WORN_CASE, -1) == fight.apostle.tow.bugs(), "always as many as are at home");
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void outFromUnderIt(final GameTestHelper helper) {
		Fight fight = new Fight(helper, 90, 2.5);
		fight.apostle.tow.go(ApostleMove.TOW_OUT, null);
		fight.after(15, () -> {
			helper.assertTrue(fight.off() > 7.5 && fight.apostle.tow.bugs() == 1, "well out of reach in under a second: " + fight.off());
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 200)
	public void upAndDownOnThem(final GameTestHelper helper) {
		Fight fight = new Fight(helper, 110, 6.0);
		float whole = fight.hunter.getHealth();
		fight.apostle.tow.go(ApostleMove.TOW_FALL, ApostleMove.TOW_FALL);
		fight.after(23, () -> helper.assertTrue(fight.apostle.getY() > fight.hunter.getY() + 4.0, "held over them: " + (fight.apostle.getY() - fight.hunter.getY())));
		// before anything but the drop could have hurt them
		fight.after(44, () -> {
			helper.assertTrue(fight.hunter.getHealth() < whole && Math.abs(fight.apostle.getY() - fight.hunter.getY()) < 0.6,
				"and down through them: " + fight.hunter.getHealth() + " of " + whole + ", " + (fight.apostle.getY() - fight.hunter.getY()));
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 200)
	public void upOverAndAllRound(final GameTestHelper helper) {
		Fight fight = new Fight(helper, 210, 5.0);
		fight.apostle.tow.go(ApostleMove.TOW_WHEEL, ApostleMove.TOW_WHEEL);
		fight.after(26, () -> helper.assertTrue(fight.apostle.getY() > fight.hunter.getY() + 6.0 && fight.apostle.held() == WeaponStyle.DRAW,
			"held high over them, the long sword in hand: " + (fight.apostle.getY() - fight.hunter.getY()) + " " + fight.apostle.held()));
		float[] left = new float[1];
		fight.after(39, () -> {
			helper.assertTrue(Math.abs(fight.apostle.getY() - fight.hunter.getY()) < 0.6, "down again: " + (fight.apostle.getY() - fight.hunter.getY()));
			// one who was clear of the fall is still not clear of what comes after it, not even behind their back
			Vec3 behind = fight.apostle.position().subtract(Vec3.directionFromRotation(0.0F, fight.apostle.getYRot()).scale(3.0));
			fight.hunter.teleportTo(behind.x, behind.y, behind.z);
			fight.hunter.setHealth(fight.hunter.getMaxHealth());
			left[0] = fight.hunter.getHealth();
		});
		fight.after(54, () -> {
			helper.assertTrue(fight.hunter.getHealth() < left[0] && fight.apostle.move() == ApostleMove.TOW_WHEEL,
				"and round: " + left[0] + " to " + fight.hunter.getHealth() + " in " + fight.apostle.move());
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 200)
	public void pastThemAndBack(final GameTestHelper helper) {
		// over the rails of the bout next door, which reach to 232: one that crosses this floor leaves no way for the line
		Fight fight = new Fight(helper, 250, 5.5);
		float whole = fight.hunter.getHealth();
		double from = fight.apostle.getZ() - fight.hunter.getZ();
		float[] once = new float[1];
		fight.apostle.tow.go(ApostleMove.TOW_PASS, ApostleMove.TOW_PASS);
		fight.after(18, () -> {
			once[0] = fight.hunter.getHealth();
			helper.assertTrue(once[0] < whole && (fight.apostle.getZ() - fight.hunter.getZ()) * from < 0.0,
				"cut in passing, and beyond them: " + once[0] + " " + (fight.apostle.getZ() - fight.hunter.getZ()) + " doing " + fight.apostle.move() + ", " + fight.apostle.tow.let + " let go");
		});
		fight.after(22, () -> helper.assertTrue(fight.apostle.move() == ApostleMove.TOW_RETURN, "with the other bug to come back on: " + fight.apostle.move()));
		fight.after(38, () -> {
			helper.assertTrue(fight.hunter.getHealth() < once[0] && fight.apostle.tow.bugs() == 0 && !fight.apostle.isNoGravity(), "cut again on the way back, and both are out: "
				+ fight.hunter.getHealth() + " " + fight.apostle.tow.bugs());
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 120)
	public void hauledInUnlessTheyCutIt(final GameTestHelper helper) {
		Fight fight = new Fight(helper, 130, 8.0);
		fight.apostle.tow.go(ApostleMove.TOW_REEL, ApostleMove.HILT_CHECK);
		fight.after(12, () -> {
			Vec3 pulled = fight.hunter.getDeltaMovement();
			helper.assertTrue(pulled.dot(fight.apostle.position().subtract(fight.hunter.position())) > 1.0, "the bug has them, and in they come: " + pulled);
			fight.hunter.swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, false);
		});
		fight.after(16, () -> {
			helper.assertTrue(fight.apostle.move() == ApostleMove.TOW_SNAPPED, "a swing goes through the silk: " + fight.apostle.move());
			helper.succeed();
		});
	}

	@GameTest(maxTicks = 400)
	public void theBugsComeHome(final GameTestHelper helper) {
		Fight fight = new Fight(helper, 150, 9.0);
		fight.apostle.tow.go(ApostleMove.TOW_OUT, null);
		fight.after(4, () -> {
			helper.assertTrue(fight.apostle.tow.bugs() == 1, "one out");
		});
		fight.after(8, () -> fight.hunter.setHealth(0.0F));
		fight.after(SkytowService.BACK_TICKS - 20, () -> helper.assertTrue(fight.apostle.tow.bugs() < SkytowService.BUGS, "not home yet"));
		helper.succeedWhen(() -> helper.assertTrue(helper.getTick() > SkytowService.BACK_TICKS && fight.apostle.tow.bugs() == SkytowService.BUGS, "home when a hunter's would be"));
	}

	// ── What they are fought on ───────────────────────────────────────

	/** One of them and a hunter this far apart on a floor of their own in the air, looking at each other. */
	private static final class Fight {
		final GameTestHelper helper;
		final RustApostle apostle;
		final ServerPlayer hunter;

		Fight(final GameTestHelper helper, final int high, final double off) {
			this.helper = helper;
			ServerLevel level = helper.getLevel();
			BlockPos middle = helper.absolutePos(new BlockPos(1, high, 1));
			MockHunter.hold(level, middle, HALF);
			for (BlockPos stone : BlockPos.betweenClosed(middle.offset(-HALF, -1, -HALF), middle.offset(HALF, -1, HALF))) {
				level.setBlockAndUpdate(stone, Blocks.SMOOTH_STONE.defaultBlockState());
			}
			Vec3 at = Vec3.atBottomCenterOf(middle);
			this.hunter = MockHunter.in(helper, net.minecraft.world.level.GameType.SURVIVAL);
			// one still loading the world is not to be hurt, for three seconds
			this.hunter.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
			this.hunter.teleportTo(level, at.x, at.y, at.z - off / 2.0, Set.of(), 0.0F, 0.0F, true);
			this.apostle = MistinnEntities.RUST_APOSTLE.create(level, EntitySpawnReason.COMMAND);
			helper.assertTrue(this.apostle != null, "one of them can be made");
			this.apostle.snapTo(at.x, at.y, at.z + off / 2.0, 180.0F, 0.0F);
			level.addFreshEntity(this.apostle);
			this.apostle.spar(this.hunter, 1.0F, 0.5F, Ferocity.MADE, null, false);
			this.apostle.rest(200);
		}

		/**
		 * Runs {@code check} once the apostle has lived this many ticks. Its ground is only just loaded, and what stands on it
		 * may begin to move some ticks after the test has: counted from the test's own clock, a blow could still be to come.
		 */
		void after(final int ticks, final Runnable check) {
			boolean[] ran = new boolean[1];
			this.helper.onEachTick(() -> {
				if (!ran[0] && this.apostle.tickCount >= ticks) {
					ran[0] = true;
					check.run();
				}
			});
		}

		double off() {
			return this.apostle.position().subtract(this.hunter.position()).horizontalDistance();
		}
	}

	private static Situation at(final double distance, final PlayerAction action, final float stamina) {
		return new Situation(distance, 3.3, true, action, stamina, 60, 12, 0.0, 0, false, 0.9);
	}

	private static Map<Response, Double> stands() {
		return always(Response.STAY);
	}

	private static Map<Response, Double> always(final Response response) {
		Map<Response, Double> answers = new EnumMap<>(Response.class);
		answers.put(response, 1.0);
		return answers;
	}

	private static double worth(final ApostleMove line, final Situation s, final ApostleSilk.Means means, final Map<Response, Double> about) {
		ApostleSilk.Plan plan = ApostleSilk.weigh(line, s, means, about, move -> stands(), 0.5, move -> 0.5, List.of(), move -> true);
		return plan == null ? 0.0 : plan.worth();
	}
}

package life.shizune.mistinn.test;

import java.util.List;
import java.util.Set;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.boss.BossBrain;
import life.shizune.mistinn.boss.BossMove;
import life.shizune.mistinn.boss.HitShape;
import life.shizune.mistinn.boss.MoveRunner;
import life.shizune.mistinn.boss.MoveSet;
import life.shizune.mistinn.boss.PartRule;
import life.shizune.mistinn.keeper.Snuffer;
import life.shizune.mistinn.keeper.SnufferMoves;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnSounds;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The bosses: their moves, the brain that picks them, and that the keeper's old rules still hold. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnBossTest implements FabricClientGameTest {
	private static final String TAG = "mistinn.test_boss";

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		if (Boolean.getBoolean("mistinn.photo") || Boolean.getBoolean("mistinn.animsheet")
			|| Boolean.getBoolean("mistinn.reel") || Boolean.getBoolean("mistinn.medreel") || Boolean.getBoolean("mistinn.bossreel")) {
			return;
		}
		BossBrainChecks.run(context);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("time set noon");
			BlockPos stage = world.getServer().computeOnServer(server -> {
				ServerPlayer player = player(server);
				BlockPos pos = player.blockPosition().above(12).immutable();
				for (BlockPos floor : BlockPos.betweenClosed(pos.offset(-10, -1, -10), pos.offset(10, -1, 10))) {
					player.level().setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
				}
				for (BlockPos air : BlockPos.betweenClosed(pos.offset(-10, 0, -10), pos.offset(10, 8, 10))) {
					player.level().setBlockAndUpdate(air, Blocks.AIR.defaultBlockState());
				}
				return pos;
			});
			context.waitTicks(10);
			sweepHitsInFrontNotBehind(world, stage);
			deathStopsTheMove(context, world, stage);
			grabbedHunterLeavingReleases(context, world, stage);
			feintsNeverHurt(context, world, stage);
			delayHoldsTheBlow(context, world, stage);
			forgetsAfterTheFight(world, stage);
			ignoresNonHunters(context, world, stage);
			dashStopsAtWalls(context, world, stage);
			slideTakesTheLegs(context, world, stage);
			rushClosesTheGap(context, world, stage);
			grabLetsGoOfTheGone(context, world, stage);
			reachesACorneredHunter(context, world, stage);
			lampsAreTheRooms(context, world, stage);
			seesHuntersInTheCorners(context, world, stage);
			interruptedMovesLetGo(context, world, stage);
			mistAmbushHasATell(context, world, stage);
			slamWaveReachesFurther(context, world, stage);
			delayedSlamHangs(context, world, stage);
			hookThrustMeetsThePulled(context, world, stage);
		}
	}

	// ── Moves ─────────────────────────────────────────────────────

	private static void sweepHitsInFrontNotBehind(final TestSingleplayerContext world, final BlockPos stage) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			Snuffer keeper = keeper(server, stage);
			BossMove sweep = keeper.moves().get("sweep");
			player.teleportTo(server.overworld(), stage.getX() + 0.5, stage.getY(), stage.getZ() + 3.5, Set.of(), 180.0F, 0.0F, true);
			check(sweep.strikes().getFirst().shape().hits(keeper, player), "the sweep reaches a hunter three blocks in front");
			player.teleportTo(server.overworld(), stage.getX() + 0.5, stage.getY(), stage.getZ() - 2.5, Set.of(), 0.0F, 0.0F, true);
			check(!sweep.strikes().getFirst().shape().hits(keeper, player), "and not one three blocks behind");
			clear(server, stage);
		});
	}

	/** A keeper that dies in the middle of a move neither strikes nor leaps afterwards. */
	private static void deathStopsTheMove(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.teleportTo(server.overworld(), stage.getX() + 0.5, stage.getY(), stage.getZ() + 3.5, Set.of(), 180.0F, 0.0F, true);
			BodyService.restoreAll(player);
			keeper(server, stage).perform("slam");
		});
		context.waitTicks(10);
		world.getServer().runOnServer(server -> {
			Snuffer keeper = keeper(server, stage);
			keeper.hurtServer(server.overworld(), server.overworld().damageSources().generic(), 10_000.0F);
			check(keeper.isDeadOrDying(), "the keeper is down");
		});
		context.waitTicks(40);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			check(BodyService.get(player).total() == life.shizune.mistinn.body.Body.FULL.total(), "a dead keeper's slam never lands: " + BodyService.get(player));
			server.overworld().getEntitiesOfClass(Snuffer.class, new AABB(stage).inflate(12)).forEach(keeper ->
				check(keeper.isRemoved() || keeper.getY() < stage.getY() + 0.5, "and it never leaps"));
			clear(server, stage);
		});
	}

	/** A hunter hooked and then gone (dead, logged out, sent away) is let go, not dragged back or struck. */
	private static void grabbedHunterLeavingReleases(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.teleportTo(server.overworld(), stage.getX() + 0.5, stage.getY(), stage.getZ() + 6.5, Set.of(), 180.0F, 0.0F, true);
			BodyService.restoreAll(player);
			Snuffer keeper = keeper(server, stage);
			keeper.setTarget(player);
			keeper.perform("hook");
		});
		for (int tick = 0; tick < 60 && world.getServer().computeOnServer(server -> keeper(server, stage).moveTicks() < 16); tick++) {
			context.waitTick();
		}
		// sent to the far corner of the stage, twelve blocks from the keeper and still on the floor
		world.getServer().runOnServer(server -> player(server).teleportTo(server.overworld(), stage.getX() + 8.5, stage.getY(), stage.getZ() - 8.5,
			Set.of(), 0.0F, 0.0F, true));
		context.waitTicks(30);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			check(BodyService.get(player).get(BodyPart.HEAD) == 80.0F, "the hook's blow does not follow a hunter who is gone");
			check(player.distanceToSqr(stage.getX() + 8.5, stage.getY(), stage.getZ() - 8.5) < 9.0, "and the hunter is not dragged back: " + player.position());
			clear(server, stage);
		});
	}

	// ── Feints, delays and signals ────────────────────────────────

	/** A thrust: a lunge forward with the spear, a long narrow band. */
	static final BossMove TEST_THRUST = BossMove.builder("thrust", BossMove.Kind.ATTACK).weight(BossMove.Weight.LIGHT)
		.tell(MistinnSounds.SNUFFER_HOOK, 10).timing(2, 14)
		.strike(10, new HitShape.Capsule(6.0, 0.6, 2.0), PartRule.always(BodyService.Hit.on(BodyPart.TORSO, false)), 6.0F)
		.motion(new BossMove.Motion(List.of(new BossMove.Motion.Key(10, 1.5, 0.0, 0.0)))).range(0.0, 7.0).families("thrust").build();
	/** The sweep's tell, then nothing: it hands over to the thrust. */
	static final BossMove TEST_FAKE_SWEEP = BossMove.builder("fake_sweep", BossMove.Kind.FEINT)
		.tell(MistinnSounds.SNUFFER_SWEEP, 16).timing(0, 8).imitates("sweep").range(0.0, 4.5).families("sweep").build();
	/** The spear spun once in the hand: a thrust is coming. */
	static final BossMove TEST_TWIRL = BossMove.builder("twirl", BossMove.Kind.SIGNAL)
		.tell(MistinnSounds.SNUFFER_HOOK, 0).timing(0, 30).signals("thrust").build();
	static final MoveSet TRICKS = new MoveSet(List.of(SnufferMoves.SWEEP, TEST_FAKE_SWEEP, TEST_THRUST, TEST_TWIRL),
		List.of(new MoveSet.Link("fake_sweep", "thrust", 10, 16)));

	/** A feint can carry no blow, and running one through hurts nobody. */
	private static void feintsNeverHurt(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage) {
		boolean refused = false;
		try {
			BossMove.builder("bad_feint", BossMove.Kind.FEINT).tell(MistinnSounds.SNUFFER_SWEEP, 16).imitates("sweep")
				.strike(16, new HitShape.Circle(3.0, false), PartRule.always(BodyService.Hit.LEGS), 5.0F).build();
		} catch (IllegalStateException expected) {
			refused = true;
		}
		check(refused, "a feint with a blow in it is refused");
		MoveRunner runner = new MoveRunner();
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.teleportTo(server.overworld(), stage.getX() + 0.5, stage.getY(), stage.getZ() + 3.0, Set.of(), 180.0F, 0.0F, true);
			BodyService.restoreAll(player);
			runner.start(keeper(server, stage), TEST_FAKE_SWEEP);
		});
		for (int i = 0; i < TEST_FAKE_SWEEP.length() + 2; i++) {
			world.getServer().runOnServer(server -> runner.tick(server.overworld(), keeper(server, stage), player(server)));
			context.waitTick();
		}
		world.getServer().runOnServer(server -> {
			check(!runner.running(), "the feint runs to its end");
			check(BodyService.get(player(server)).total() == life.shizune.mistinn.body.Body.FULL.total(), "and hurts nobody: " + BodyService.get(player(server)));
			clear(server, stage);
		});
	}

	/** A delayed blow holds at the end of its tell and lands late, after an early roll would be spent. */
	private static void delayHoldsTheBlow(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage) {
		MoveRunner runner = new MoveRunner();
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.teleportTo(server.overworld(), stage.getX() + 0.5, stage.getY(), stage.getZ() + 3.0, Set.of(), 180.0F, 0.0F, true);
			BodyService.restoreAll(player);
			runner.start(keeper(server, stage), SnufferMoves.SWEEP);
			runner.delay(8);
		});
		float[] seen = new float[2];
		for (int i = 0; i < 30; i++) {
			int tick = i;
			world.getServer().runOnServer(server -> {
				runner.tick(server.overworld(), keeper(server, stage), player(server));
				if (tick == 18) {
					seen[0] = BodyService.get(player(server)).total();
				}
				if (tick == 29) {
					seen[1] = BodyService.get(player(server)).total();
				}
			});
			context.waitTick();
		}
		float full = life.shizune.mistinn.body.Body.FULL.total();
		check(seen[0] == full, "eight ticks of delay: nothing has landed when the sweep would have");
		check(seen[1] < full, "and the sweep lands once the delay is over");
		world.getServer().runOnServer(server -> clear(server, stage));
	}

	// ── The brain in the keeper ───────────────────────────────────

	/** Once the room has been empty of hunters for the length of a fight's end, the keeper forgets them; not a tick sooner. */
	private static void forgetsAfterTheFight(final TestSingleplayerContext world, final BlockPos stage) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			Snuffer keeper = keeper(server, stage);
			keeper.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(40.0);
			player.teleportTo(server.overworld(), stage.getX() + 0.5, stage.getY(), stage.getZ() + 3.5, Set.of(), 180.0F, 0.0F, true);
			Vec3 centre = Vec3.atBottomCenterOf(stage);
			keeper.brain().observe(server.overworld(), keeper, centre, 12.0);
			check(keeper.brain().model(player.getUUID()) != null, "a hunter in the room is watched");
			// gone from the room, though not from the world
			player.teleportTo(server.overworld(), stage.getX() + 0.5, stage.getY() + 40, stage.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
			for (int i = 0; i < BossBrain.FIGHT_END - 1; i++) {
				keeper.brain().observe(server.overworld(), keeper, centre, 12.0);
			}
			check(keeper.brain().model(player.getUUID()) != null, "a moment short of the fight's end, it still remembers");
			keeper.brain().observe(server.overworld(), keeper, centre, 12.0);
			check(keeper.brain().model(player.getUUID()) == null, "and then it forgets");
			clear(server, stage);
		});
	}

	/** A player in creative is not a hunter: the keeper neither targets nor watches them, until they are one. */
	private static void ignoresNonHunters(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage) {
		world.getServer().runCommand("gamemode creative @a");
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.teleportTo(server.overworld(), stage.getX() + 0.5, stage.getY(), stage.getZ() + 3.5, Set.of(), 180.0F, 0.0F, true);
			keeper(server, stage).getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(40.0);
		});
		context.waitTicks(10);
		world.getServer().runOnServer(server -> {
			Snuffer keeper = keeper(server, stage);
			check(keeper.getTarget() == null, "a creative player is not targeted: " + keeper.getTarget());
			check(keeper.brain().model(player(server).getUUID()) == null, "nor watched");
		});
		world.getServer().runCommand("gamemode survival @a");
		context.waitTicks(10);
		world.getServer().runOnServer(server -> {
			Snuffer keeper = keeper(server, stage);
			check(keeper.getTarget() == player(server), "a hunter is: " + keeper.getTarget());
			clear(server, stage);
		});
	}

	// ── Slide and rush ────────────────────────────────────────────

	/** Sliding or rushing at a wall, the keeper stops in front of it, never inside it; nor does it rush out of its room. */
	private static void dashStopsAtWalls(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage) {
		for (String move : List.of("slide", "rush")) {
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				// the hunter out of the way: this is about the keeper and the wall
				player(server).teleportTo(level, stage.getX() - 7.5, stage.getY(), stage.getZ() - 7.5, Set.of(), 0.0F, 0.0F, true);
				for (BlockPos wall : BlockPos.betweenClosed(stage.offset(-3, 0, 4), stage.offset(3, 3, 4))) {
					level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
				}
				keeper(server, stage).perform(move);
			});
			context.waitTicks(SnufferMoves.SET.get(move).length() + 2);
			world.getServer().runOnServer(server -> {
				Snuffer keeper = keeper(server, stage);
				check(keeper.getZ() < stage.getZ() + 4.0 - keeper.getBbWidth() / 2.0 + 0.01, move + " stops at the wall: " + keeper.position());
				check(server.overworld().noCollision(keeper), move + " leaves the keeper clear of the blocks: " + keeper.position());
				for (BlockPos wall : BlockPos.betweenClosed(stage.offset(-3, 0, 4), stage.offset(3, 3, 4))) {
					server.overworld().setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
				}
				clear(server, stage);
			});
		}
		// at the edge of its room, facing out: the rush stops at the room's edge
		world.getServer().runOnServer(server -> {
			Snuffer keeper = keeper(server, stage);
			keeper.leash(Vec3.atBottomCenterOf(stage), 6.0);
			keeper.snapTo(stage.getX() + 0.5, stage.getY(), stage.getZ() + 3.5, 0.0F, 0.0F);
			keeper.perform("rush");
		});
		context.waitTicks(SnufferMoves.SET.get("rush").length() + 2);
		world.getServer().runOnServer(server -> {
			Snuffer keeper = keeper(server, stage);
			double out = keeper.position().subtract(Vec3.atBottomCenterOf(stage)).horizontalDistance();
			check(out <= 6.05, "the rush stops at the edge of the room, not " + out + " out");
			clear(server, stage);
		});
	}

	/** The slide runs along the floor and takes the legs, and only the legs. */
	private static void slideTakesTheLegs(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.teleportTo(server.overworld(), stage.getX() + 0.5, stage.getY(), stage.getZ() + 4.5, Set.of(), 180.0F, 0.0F, true);
			BodyService.restoreAll(player);
			keeper(server, stage).perform("slide");
		});
		context.waitTicks(SnufferMoves.SET.get("slide").length() + 2);
		world.getServer().runOnServer(server -> {
			life.shizune.mistinn.body.Body body = BodyService.get(player(server));
			check(body.get(BodyPart.LEFT_LEG) < BodyPart.MAX && body.get(BodyPart.RIGHT_LEG) < BodyPart.MAX, "the slide takes both legs: " + body);
			check(body.get(BodyPart.HEAD) == BodyPart.MAX && body.get(BodyPart.TORSO) == BodyPart.MAX, "and nothing above them: " + body);
			clear(server, stage);
		});
	}

	/** A hunter ten blocks away is reached by the rush and struck in the body within a second of its tell. */
	private static void rushClosesTheGap(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.teleportTo(server.overworld(), stage.getX() + 0.5, stage.getY(), stage.getZ() + 9.5, Set.of(), 180.0F, 0.0F, true);
			BodyService.restoreAll(player);
			keeper(server, stage).perform("rush");
		});
		BossMove rush = SnufferMoves.SET.get("rush");
		context.waitTicks(rush.windup() + 20);
		world.getServer().runOnServer(server -> {
			life.shizune.mistinn.body.Body body = BodyService.get(player(server));
			check(body.get(BodyPart.TORSO) < BodyPart.MAX, "nine blocks away, the rush lands within a second of its tell: " + body);
			clear(server, stage);
		});
	}

	// ── The move set ──────────────────────────────────────────────

	/** A hunter caught by the claws and then gone is let go, not hauled back or slammed. */
	private static void grabLetsGoOfTheGone(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.teleportTo(server.overworld(), stage.getX() + 0.5, stage.getY(), stage.getZ() + 2.0, Set.of(), 180.0F, 0.0F, true);
			Snuffer keeper = keeper(server, stage);
			keeper.setTarget(player);
			keeper.perform("grab_throw");
		});
		for (int tick = 0; tick < 60 && world.getServer().computeOnServer(server -> keeper(server, stage).moveTicks() < 20); tick++) {
			context.waitTick();
		}
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			check(player.getY() > stage.getY() + 0.5, "the claws have the hunter up off the floor: " + player.position());
			player.teleportTo(server.overworld(), stage.getX() + 8.5, stage.getY(), stage.getZ() - 8.5, Set.of(), 0.0F, 0.0F, true);
		});
		context.waitTicks(20);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			check(player.distanceToSqr(stage.getX() + 8.5, stage.getY(), stage.getZ() - 8.5) < 9.0, "a hunter gone from the claws stays gone: " + player.position());
			check(BodyService.get(player).get(BodyPart.TORSO) == BodyPart.MAX, "and is not slammed: " + BodyService.get(player));
			clear(server, stage);
		});
	}

	/** The slam's wave runs out along the floor past where the landing reaches, and takes the legs there. */
	private static void slamWaveReachesFurther(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.teleportTo(server.overworld(), stage.getX() + 0.5, stage.getY(), stage.getZ() + 7.5, Set.of(), 180.0F, 0.0F, true);
			keeper(server, stage).perform("slam_wave");
		});
		// look as soon as the wave is spent: the keeper is free to start another move after it, and that one may land too
		for (int i = 0; i < 70; i++) {
			context.waitTicks(1);
			if (world.getServer().computeOnServer(server -> keeper(server, stage).currentMove() != life.shizune.mistinn.keeper.SnufferMoves.SLAM_WAVE)) {
				break;
			}
		}
		world.getServer().runOnServer(server -> {
			life.shizune.mistinn.body.Body body = BodyService.get(player(server));
			check(body.get(BodyPart.LEFT_LEG) < BodyPart.MAX && body.get(BodyPart.TORSO) == BodyPart.MAX, "seven blocks out, the wave takes the legs: " + body);
			clear(server, stage);
		});
	}

	/** The delayed slam hangs at the top of its leap well past when the slam would have landed, then comes down. */
	private static void delayedSlamHangs(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage) {
		world.getServer().runOnServer(server -> {
			player(server).teleportTo(server.overworld(), stage.getX() - 7.5, stage.getY(), stage.getZ() - 7.5, Set.of(), 0.0F, 0.0F, true);
			keeper(server, stage).perform("delayed_slam");
		});
		context.waitTicks(46);
		world.getServer().runOnServer(server -> check(keeper(server, stage).getY() > stage.getY() + 1.0, "still hanging in the air at tick 46: " + keeper(server, stage).position()));
		context.waitTicks(50);
		world.getServer().runOnServer(server -> {
			Snuffer keeper = keeper(server, stage);
			check(keeper.getY() < stage.getY() + 0.2 && !keeper.isNoGravity(), "and down again afterwards: " + keeper.position());
			clear(server, stage);
		});
	}

	/** Hooked at eight blocks and yanked in, the hunter runs onto the spear. */
	private static void hookThrustMeetsThePulled(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.teleportTo(server.overworld(), stage.getX() + 0.5, stage.getY(), stage.getZ() + 6.5, Set.of(), 180.0F, 0.0F, true);
			Snuffer keeper = keeper(server, stage);
			keeper.setTarget(player);
			keeper.perform("hook_thrust");
		});
		context.waitTicks(30);
		world.getServer().runOnServer(server -> {
			life.shizune.mistinn.body.Body body = BodyService.get(player(server));
			check(body.get(BodyPart.TORSO) < BodyPart.MAX, "the hooked hunter runs onto the spear: " + body + " at " + player(server).position());
			clear(server, stage);
		});
	}

	/** The ambush is announced long before it shows itself: gone, then behind the hunter, then the blow. */
	private static void mistAmbushHasATell(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage) {
		BossMove ambush = SnufferMoves.SET.get("mist_ambush");
		check(ambush.tell() != null && SnufferMoves.AMBUSH_APPEARS >= 14, "its sound comes at least 14 ticks before it reappears");
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.teleportTo(server.overworld(), stage.getX() + 0.5, stage.getY(), stage.getZ() + 6.5, Set.of(), 180.0F, 0.0F, true);
			Snuffer keeper = keeper(server, stage);
			keeper.setTarget(player);
			keeper.perform("mist_ambush");
		});
		context.waitTicks(10);
		world.getServer().runOnServer(server -> check(keeper(server, stage).isInvisible(), "gone into the dark"));
		context.waitTicks(SnufferMoves.AMBUSH_APPEARS - 10 + 2);
		world.getServer().runOnServer(server -> {
			Snuffer keeper = keeper(server, stage);
			ServerPlayer player = player(server);
			Vec3 look = Vec3.directionFromRotation(0.0F, player.getYRot());
			Vec3 to = keeper.position().subtract(player.position());
			check(!keeper.isInvisible(), "back out of the dark");
			check(look.x * to.x + look.z * to.z < 0.0, "behind the hunter: " + keeper.position() + " hunter " + player.position());
		});
		context.waitTicks(12);
		world.getServer().runOnServer(server -> {
			check(BodyService.get(player(server)).get(BodyPart.TORSO) < BodyPart.MAX, "and the blow lands from behind: " + BodyService.get(player(server)));
			clear(server, stage);
		});
	}

	/** Cut off mid-ambush or mid-hang (lit lamps stagger it), the keeper is seen again and falls: nothing outlives the move that did it. */
	private static void interruptedMovesLetGo(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.teleportTo(server.overworld(), stage.getX() + 0.5, stage.getY(), stage.getZ() + 6.5, Set.of(), 180.0F, 0.0F, true);
			Snuffer keeper = keeper(server, stage);
			keeper.setTarget(player);
			keeper.perform("mist_ambush");
		});
		context.waitTicks(10);
		world.getServer().runOnServer(server -> {
			Snuffer keeper = keeper(server, stage);
			check(keeper.isInvisible(), "gone into the dark");
			keeper.perform("stagger");
		});
		context.waitTicks(2);
		world.getServer().runOnServer(server -> check(!keeper(server, stage).isInvisible(), "a staggered keeper is seen, even cut off mid-ambush"));
		world.getServer().runOnServer(server -> clear(server, stage));
		world.getServer().runOnServer(server -> {
			player(server).teleportTo(server.overworld(), stage.getX() - 7.5, stage.getY(), stage.getZ() - 7.5, Set.of(), 0.0F, 0.0F, true);
			keeper(server, stage).perform("delayed_slam");
		});
		context.waitTicks(36);
		world.getServer().runOnServer(server -> {
			Snuffer keeper = keeper(server, stage);
			check(keeper.isNoGravity(), "hanging at the top of the leap");
			keeper.perform("stagger");
		});
		context.waitTicks(40);
		world.getServer().runOnServer(server -> {
			Snuffer keeper = keeper(server, stage);
			check(!keeper.isNoGravity() && keeper.getY() < stage.getY() + 0.2, "and a stagger brings it down: " + keeper.position());
			clear(server, stage);
		});
	}

	/** A hunter backed into a corner of a square room, further from its centre than the room's radius, is still seen and gone after. */
	private static void seesHuntersInTheCorners(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage) {
		BlockPos corner = stage.offset(12, -1, 12);
		world.getServer().runOnServer(server -> {
			server.overworld().setBlockAndUpdate(corner, Blocks.STONE.defaultBlockState());
			ServerPlayer player = player(server);
			player.teleportTo(server.overworld(), corner.getX() + 0.5, stage.getY(), corner.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
			keeper(server, stage).getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(40.0);
		});
		context.waitTicks(10);
		world.getServer().runOnServer(server -> {
			Snuffer keeper = keeper(server, stage);
			check(keeper.getTarget() == player(server), "a hunter in the corner, 17 blocks from the centre, is still the keeper's: " + keeper.getTarget());
			server.overworld().setBlockAndUpdate(corner, Blocks.AIR.defaultBlockState());
			clear(server, stage);
		});
	}

	/** Its four lamps are its room's, wherever in the room it stands: lit while it is off to one side, they still stagger it. */
	private static void lampsAreTheRooms(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage) {
		List<BlockPos> lamps = List.of(stage.offset(-8, 0, -8), stage.offset(8, 0, -8), stage.offset(-8, 0, 8), stage.offset(8, 0, 8));
		world.getServer().runOnServer(server -> {
			for (BlockPos lamp : lamps) {
				server.overworld().setBlockAndUpdate(lamp, life.shizune.mistinn.registry.MistinnBlocks.LAMP_STAND.defaultBlockState());
			}
			keeper(server, stage).setHealth(Snuffer.MAX_HEALTH * 0.4F);
		});
		context.waitTicks(5);
		world.getServer().runOnServer(server -> {
			Snuffer keeper = keeper(server, stage);
			check(keeper.dark(), "below half, the room has gone dark");
			String bar = keeper.barName().getString();
			check(bar.contains("◇◇◇◇"), "in the dark its health bar shows its lamps, none lit: " + bar);
			// off to one side of its room: the far lamps are more than twelve blocks from where it stands
			keeper.teleportTo(stage.getX() + 6.5, stage.getY(), stage.getZ() + 6.5);
			for (BlockPos lamp : lamps) {
				server.overworld().setBlockAndUpdate(lamp, server.overworld().getBlockState(lamp).setValue(life.shizune.mistinn.keeper.LampStandBlock.LIT, true));
			}
		});
		context.waitTicks(3);
		world.getServer().runOnServer(server -> {
			check(keeper(server, stage).staggered(), "four lit lamps stagger it, wherever in its room it stands");
			String bar = keeper(server, stage).barName().getString();
			check(bar.contains("◆◆◆◆"), "and its bar shows all four lit: " + bar);
			for (BlockPos lamp : lamps) {
				server.overworld().setBlockAndUpdate(lamp, Blocks.AIR.defaultBlockState());
			}
			clear(server, stage);
		});
	}

	/** A hunter standing in a far corner of the room is walked down and struck, not thrust at from out of reach. */
	private static void reachesACorneredHunter(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos stage) {
		world.getServer().runOnServer(server -> {
			for (BlockPos floor : BlockPos.betweenClosed(stage.offset(9, -1, 9), stage.offset(14, -1, 14))) {
				server.overworld().setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
			}
			ServerPlayer player = player(server);
			player.teleportTo(server.overworld(), stage.getX() + 12.5, stage.getY(), stage.getZ() + 12.5, Set.of(), 0.0F, 0.0F, true);
			BodyService.restoreAll(player);
			keeper(server, stage).getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(40.0);
		});
		boolean struck = false;
		List<String> moves = new java.util.ArrayList<>();
		for (int i = 0; i < 20 && !struck; i++) {
			context.waitTicks(10);
			struck = world.getServer().computeOnServer(server -> {
				ServerPlayer player = player(server);
				// pinned in the corner: the hunter does not move
				player.teleportTo(server.overworld(), stage.getX() + 12.5, stage.getY(), stage.getZ() + 12.5, Set.of(), player.getYRot(), player.getXRot(), true);
				BossMove move = keeper(server, stage).currentMove();
				moves.add((move == null ? "-" : move.id()) + "@" + String.format("%.1f", keeper(server, stage).distanceTo(player)));
				return BodyService.get(player).total() < life.shizune.mistinn.body.Body.FULL.total();
			});
		}
		check(struck, "a cornered hunter is reached and struck within ten seconds: " + moves);
		world.getServer().runOnServer(server -> {
			for (BlockPos floor : BlockPos.betweenClosed(stage.offset(11, -1, 11), stage.offset(14, -1, 14))) {
				server.overworld().setBlockAndUpdate(floor, Blocks.AIR.defaultBlockState());
			}
			clear(server, stage);
		});
	}

	// ── Helpers ───────────────────────────────────────────────────

	static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	/** The stage's keeper, made if there is none: it faces south (+z) and picks no fights of its own. */
	static Snuffer keeper(final MinecraftServer server, final BlockPos stage) {
		ServerLevel level = server.overworld();
		List<Snuffer> found = level.getEntitiesOfClass(Snuffer.class, new AABB(stage).inflate(12), keeper -> keeper.entityTags().contains(TAG) && keeper.isAlive());
		if (!found.isEmpty()) {
			return found.getFirst();
		}
		Snuffer keeper = MistinnEntities.SNUFFER.create(level, EntitySpawnReason.COMMAND);
		keeper.snapTo(stage.getX() + 0.5, stage.getY(), stage.getZ() + 0.5, 0.0F, 0.0F);
		keeper.setYHeadRot(0.0F);
		keeper.setYBodyRot(0.0F);
		keeper.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(0.0);
		keeper.addTag(TAG);
		level.addFreshEntity(keeper);
		return keeper;
	}

	static void clear(final MinecraftServer server, final BlockPos stage) {
		server.overworld().getEntitiesOfClass(Snuffer.class, new AABB(stage).inflate(40), keeper -> keeper.entityTags().contains(TAG))
			.forEach(net.minecraft.world.entity.Entity::discard);
		BodyService.restoreAll(player(server));
		// a wound left open by one check would go on bleeding into the next
		life.shizune.mistinn.body.WoundService.clearAll(player(server));
	}

	static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}

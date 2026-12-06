package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.boss.PlayerAction;
import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.gear.Flashbang;
import life.shizune.mistinn.gear.SmokeRing;
import life.shizune.mistinn.hardship.Ferocity;
import life.shizune.mistinn.path.ApostleChoice;
import life.shizune.mistinn.path.ApostleEyes;
import life.shizune.mistinn.path.ApostleKit;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.tool.ThrownTool;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * 3412 and the light. A flash in their sight leaves them white-blind as it would a hunter: what they were doing is
 * broken off, they do not turn after one who makes no sound, and a blow tells them where it came from. Behind a
 * raised guard most of it is kept off. A ring of smoke between hides the hunter from them, without the flinch, for
 * as long as it stands between. They throw flashbangs of their own, at one who holds off and looks their way, the
 * canister in the free hand until it leaves it, and their own does not take their sight. They carry no smoke.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnApostleFlashTest implements FabricClientGameTest {
	private static final int DRAWS = 200;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		whenOneIsThrown();
		whatIsSeenAndHeardOfIt();
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamemode creative @a");
			context.waitTicks(10);
			TestServerContext server = world.getServer();

			// a flash in their sight
			server.runOnServer(s -> sparring(s, 6.0));
			context.waitTicks(5);
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				RustApostle apostle = apostle(s);
				check(apostle.eyes.flashes() == ApostleEyes.CARRIED_FAIR, "into a fight between equals they carry what a hunter does: " + apostle.eyes.flashes());
				Vec3 before = apostle.getEyePosition().add(0.0, 0.0, -2.0);
				Flashbang.burst(s.overworld(), before, null, player);
				check(apostle.eyes.dazzled() && apostle.eyes.blind() && apostle.eyes.deaf(), "a flash two blocks before their face takes their sight, and their ears ring");
				check(apostle.move() == ApostleMove.DAZZLED, "and what they were doing is broken off: " + apostle.move());
				// round behind them, and still: no sound to turn to
				player.teleportTo(s.overworld(), apostle.getX(), apostle.getY(), apostle.getZ() + 3.0, Set.of(), 180.0F, 0.0F, true);
			});
			context.waitTicks(50);
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				RustApostle apostle = apostle(s);
				check(apostle.eyes.blind(), "fifty ticks on they are blind yet");
				check(Math.abs(Mth.wrapDegrees(apostle.getYRot() - 180.0F)) < 60.0F, "and have not turned after one who stands behind them making no sound: " + apostle.getYRot());
				Vec3 taken = apostle.eyes.last();
				check(taken != null && taken.distanceTo(player.position()) > 4.0, "they take the hunter to be where they last saw them");
				apostle.hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(player), 4.0F);
				taken = apostle.eyes.last();
				check(taken != null && taken.distanceTo(player.position()) < 0.5, "a blow tells them where it came from");
			});
			context.waitTicks(Flashbang.LONGEST + 10);
			server.runOnServer(s -> check(!apostle(s).eyes.blind() && !apostle(s).eyes.dazzled(), "their sight comes back as a hunter's does"));

			// behind the guard
			server.runOnServer(s -> sparring(s, 6.0));
			context.waitTicks(5);
			server.runOnServer(s -> {
				ServerPlayer player = player(s);
				RustApostle apostle = apostle(s);
				apostle.perform(ApostleMove.GUARD);
				Flashbang.burst(s.overworld(), apostle.getEyePosition().add(0.0, 0.0, -2.0), null, player);
				check(apostle.move() == ApostleMove.GUARD, "behind a raised guard the flash does not break them off: " + apostle.move());
			});
			context.waitTicks(Math.round(Flashbang.LONGEST * Flashbang.GUARDED) + 12);
			server.runOnServer(s -> check(!apostle(s).eyes.dazzled(), "and what got past the weapon arm is soon gone"));

			// smoke between
			server.runOnServer(s -> sparring(s, 10.0));
			context.waitTicks(5);
			server.runOnServer(s -> SmokeRing.risen(s.overworld(), player(s).position()));
			context.waitTicks(10);
			server.runOnServer(s -> {
				RustApostle apostle = apostle(s);
				check(apostle.eyes.blind() && !apostle.eyes.dazzled(), "a ring of smoke round the hunter hides them from 3412");
				check(apostle.move() != ApostleMove.DAZZLED, "with no flinch: it is only not seeing");
				SmokeRing.forgetAll();
			});
			context.waitTicks(10);
			server.runOnServer(s -> check(!apostle(s).eyes.blind(), "the smoke gone, they see again"));

			// one of their own
			server.runOnServer(s -> sparring(s, 9.0));
			context.waitTicks(5);
			server.runOnServer(s -> apostle(s).perform(ApostleMove.FLASH));
			context.waitTicks(ApostleEyes.THROWN - 4);
			server.runOnServer(s -> {
				RustApostle apostle = apostle(s);
				check(apostle.getOffhandItem().is(MistinnItems.FLASHBANG), "the canister is in the free hand before it is thrown");
				check(apostle.eyes.flashes() == ApostleEyes.CARRIED_FAIR, "and not yet counted gone");
			});
			context.waitTicks(6);
			server.runOnServer(s -> {
				RustApostle apostle = apostle(s);
				check(apostle.eyes.flashes() == ApostleEyes.CARRIED_FAIR - 1, "thrown, they have one fewer: " + apostle.eyes.flashes());
				check(apostle.getOffhandItem().isEmpty(), "and the hand is empty");
			});
			boolean flew = false;
			boolean took = false;
			for (int i = 0; i < 40; i++) {
				flew |= server.computeOnServer(s -> !s.overworld().getEntitiesOfClass(ThrownTool.class, player(s).getBoundingBox().inflate(32.0)).isEmpty());
				took |= server.computeOnServer(s -> apostle(s).eyes.struck());
				context.waitTicks(1);
			}
			check(flew, "it flies as a hunter's does");
			check(took, "it goes off in the sight of the hunter it was thrown at, and they know it");
			server.runOnServer(s -> {
				check(!apostle(s).eyes.dazzled(), "their own does not take their sight: the face was turned away behind the weapon arm");
				for (RustApostle old : s.overworld().getEntitiesOfClass(RustApostle.class, player(s).getBoundingBox().inflate(64.0))) {
					old.discard();
				}
			});
		}
	}

	/** The choice to throw, on paper. */
	private static void whenOneIsThrown() {
		int thrown = 0;
		for (long seed = 0; seed < DRAWS; seed++) {
			RandomSource dice = RandomSource.create(seed);
			check(!ApostleChoice.flash(seen(8.0, true, 0.0, PlayerAction.IDLE), 0, 5000, dice), "with none left none is thrown");
			check(!ApostleChoice.flash(seen(8.0, true, 0.0, PlayerAction.IDLE), 2, ApostleChoice.FLASH_EVERY - 1, dice), "nor too soon after the last, or after the fight began");
			check(!ApostleChoice.flash(seen(8.0, false, 0.0, PlayerAction.IDLE), 2, 5000, dice), "nor at a turned back, which it does nothing to");
			check(!ApostleChoice.flash(seen(ApostleChoice.FLASH_NEAR - 0.5, true, 0.0, PlayerAction.IDLE), 2, 5000, dice), "nor at their own feet");
			check(!ApostleChoice.flash(seen(ApostleChoice.FLASH_FAR + 0.5, true, 0.0, PlayerAction.IDLE), 2, 5000, dice), "nor further than it can be thrown");
			check(!ApostleChoice.flash(seen(8.0, true, 0.2, PlayerAction.SPRINT), 2, 5000, dice), "nor at one already coming in");
			if (ApostleChoice.flash(seen(8.0, true, 0.0, PlayerAction.IDLE), 2, 5000, dice)) {
				thrown++;
			}
		}
		check(thrown > 0 && thrown < DRAWS / 4, "at one who holds off and looks their way it is thrown, in its own time: " + thrown + " of " + DRAWS);
	}

	private static ApostleChoice.Situation seen(final double distance, final boolean facing, final double closing, final PlayerAction action) {
		return new ApostleChoice.Situation(distance, 3.0, facing, action, 100.0F, 40, 12, closing, 0, false, 0.6);
	}

	private static void whatIsSeenAndHeardOfIt() {
		for (ApostleMove move : new ApostleMove[] {ApostleMove.FLASH, ApostleMove.DAZZLED}) {
			Clip clip = Clip.find("apostle/" + move.id);
			check(clip != null && clip.number("length", 0.0F) == move.length, move.id + " has its take, as long as the move");
		}
		check(ApostleEyes.THROWN > ApostleMove.FLASH.lock && ApostleEyes.THROWN < ApostleMove.FLASH.length - 8, "the throw comes after the aim is set, with time left to turn the face away");
		check(ApostleKit.heard(ApostleMove.FLASH, 8) != null && ApostleKit.heard(ApostleMove.FLASH, 10) != null, "the pin and the fuse are heard before it is thrown");
		check(ApostleKit.held(ApostleMove.FLASH) == null && !ApostleMove.FLASH.treats() && !ApostleMove.FLASH.blow(), "it is no treatment and no blow");
		for (ApostleMove move : ApostleMove.values()) {
			check(!move.id.contains("smoke"), "they have no move that throws smoke: " + move.id);
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static RustApostle apostle(final MinecraftServer server) {
		return server.overworld().getEntitiesOfClass(RustApostle.class, player(server).getBoundingBox().inflate(64.0)).getFirst();
	}

	/** One of them on a wide flat floor, {@code off} blocks in front of the hunter and facing them, in a fight between equals. */
	private static RustApostle sparring(final MinecraftServer server, final double off) {
		ServerLevel level = server.overworld();
		ServerPlayer player = player(server);
		for (RustApostle old : level.getEntitiesOfClass(RustApostle.class, player.getBoundingBox().inflate(64.0))) {
			old.discard();
		}
		BlockPos floor = new BlockPos(player.getBlockX(), 200, player.getBlockZ());
		for (BlockPos stone : BlockPos.betweenClosed(floor.offset(-14, -1, -14), floor.offset(14, -1, 30))) {
			level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
		}
		player.teleportTo(level, floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
		BodyService.restoreAll(player);
		RustApostle apostle = MistinnEntities.RUST_APOSTLE.create(level, EntitySpawnReason.COMMAND);
		check(apostle != null, "one of them can be made");
		apostle.snapTo(floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5 + off, 180.0F, 0.0F);
		level.addFreshEntity(apostle);
		apostle.spar(player, 1.0F, 0.5F, Ferocity.MADE, null);
		// nothing of their own choosing while this is looked at
		apostle.rest(400);
		return apostle;
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
		System.out.println("[mistinn apostle flash] ok: " + what.split(":")[0]);
	}
}

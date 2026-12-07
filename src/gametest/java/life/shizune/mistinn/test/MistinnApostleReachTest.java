package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.hardship.Ferocity;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;

/**
 * 3412's moves that carry them across the floor, on a flat floor and against one who stands still: the lunge and
 * the leap arrive in reach of where the other stands from every distance they are chosen at, neither short nor
 * through; begun at one out of their length, above them, or behind a wall, they are let go before they are thrown;
 * and the riposte follows a long weapon back along its length. Kept off by a spear, they are inside it and cutting
 * with the blade in hand by about the time it is ready again.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnApostleReachTest implements FabricClientGameTest {
	/** Where a hunter with a spear stands to keep them off: the spear's own length, to the body's middle. */
	private static final double OFF = 5.0;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamemode creative @a");
			context.waitTicks(10);
			TestServerContext server = world.getServer();
			for (double off : new double[] {4.0, 6.5, 8.8}) {
				arrives(context, server, ApostleMove.SPEAR_LUNGE, off, 14, 3.1);
			}
			arrives(context, server, ApostleMove.LEAP_CLEAVE, 8.0, ApostleMove.LEAP_DOWN + 3, 3.5);
			arrives(context, server, ApostleMove.LEAP_CLEAVE, 9.8, ApostleMove.LEAP_DOWN + 3, 3.5);
			arrives(context, server, ApostleMove.RIPOSTE, 5.3, 7, 3.9);
			arrives(context, server, ApostleMove.RIPOSTE, 2.2, 7, 3.9);
			letGo(context, server, ApostleMove.SPEAR_LUNGE, 11.5, 0, false, "out of its length");
			letGo(context, server, ApostleMove.LEAP_CLEAVE, 15.0, 0, false, "out of its length");
			letGo(context, server, ApostleMove.SPEAR_LUNGE, 6.0, 4, false, "standing four blocks above");
			letGo(context, server, ApostleMove.LEAP_CLEAVE, 9.0, 4, false, "standing four blocks above");
			letGo(context, server, ApostleMove.SPEAR_LUNGE, 7.0, 0, true, "behind a wall");
			// a thrust they chose to step back from is their own good answer, and not what is asked here: again, until they did not
			boolean went = false;
			for (int tries = 0; tries < 6 && !went; tries++) {
				went = goesIn(context, server, false);
			}
			check(went, "in six thrusts there is one they did not simply step back from");
		}
	}

	/** Begun {@code off} blocks from one who stands still, the move brings them to within {@code reach} of the other after {@code ticks}, and not past. */
	private static void arrives(final ClientGameTestContext context, final TestServerContext server, final ApostleMove move, final double off, final int ticks,
		final double reach) {
		server.runOnServer(s -> sparring(s, off));
		context.waitTicks(5);
		server.runOnServer(s -> apostle(s).perform(move));
		context.waitTicks(ticks);
		server.runOnServer(s -> {
			double gap = apostle(s).getZ() - player(s).getZ();
			check(gap <= reach && gap >= 0.3, move.id + " from " + off + " blocks ends in reach of them, not short and not through: " + String.format("%.2f", gap));
		});
		context.waitTicks(move.length);
	}

	/** Begun at one it cannot find, the move is let go as it was about to be thrown, and they have gone nowhere. */
	private static void letGo(final ClientGameTestContext context, final TestServerContext server, final ApostleMove move, final double off, final int up,
		final boolean wall, final String why) {
		server.runOnServer(s -> {
			RustApostle apostle = sparring(s, off);
			ServerPlayer player = player(s);
			ServerLevel level = s.overworld();
			if (up > 0) {
				level.setBlockAndUpdate(player.blockPosition().above(up - 1), Blocks.STONE.defaultBlockState());
				player.teleportTo(level, player.getX(), player.getY() + up, player.getZ(), Set.of(), 0.0F, 0.0F, true);
			}
			if (wall) {
				for (BlockPos stone : BlockPos.betweenClosed(player.blockPosition().offset(-2, 0, 3), player.blockPosition().offset(2, 2, 3))) {
					level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
				}
			}
			apostle.perform(move);
		});
		context.waitTicks(move.lock + 2);
		server.runOnServer(s -> {
			RustApostle apostle = apostle(s);
			ServerPlayer player = player(s);
			double gone = off - (apostle.getZ() - player.getZ());
			check(apostle.move() != move && Math.abs(gone) < 1.0, move.id + " at one " + why + " is let go before it is thrown: in " + apostle.move() + ", gone " + String.format("%.2f", gone));
			for (BlockPos stone : BlockPos.betweenClosed(player.blockPosition().offset(-2, -6, 3), player.blockPosition().offset(2, 6, 3))) {
				if (stone.getY() >= 200) {
					s.overworld().setBlockAndUpdate(stone, Blocks.AIR.defaultBlockState());
				}
			}
			s.overworld().setBlockAndUpdate(new BlockPos(player.getBlockX(), 200 + Math.max(up - 1, 0), player.getBlockZ()), Blocks.AIR.defaultBlockState());
		});
		context.waitTicks(5);
	}

	/**
	 * A spear thrust from beyond their quick blows: they come in on foot, and a blow that needs no change of arms is
	 * begun in time. False when they answered the thrust itself (a step back, a roll, the guard) and nothing was learned.
	 */
	private static boolean goesIn(final ClientGameTestContext context, final TestServerContext server, final boolean otherArm) {
		server.runOnServer(s -> {
			sparring(s, OFF);
			// as a hunter is: a spear's own length, not a builder's
			player(s).setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
			player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.MIST_SPEAR));
		});
		if (otherArm) {
			// the great blade in hand: the quick cuts would each want a change of arms
			server.runOnServer(s -> apostle(s).perform(ApostleMove.SPIN_CLEAVE));
			context.waitTicks(ApostleMove.SPIN_CLEAVE.length + 30);
			server.runOnServer(s -> {
				RustApostle apostle = apostle(s);
				apostle.snapTo(player(s).getX(), player(s).getY(), player(s).getZ() + OFF, 180.0F, 0.0F);
				apostle.rest(400);
			});
		}
		context.waitTicks(12);
		// whatever they chose to do meanwhile (a flashbang, at one who holds off) is let finish first
		for (int i = 0; i < 80 && server.computeOnServer(s -> apostle(s).move() != null); i++) {
			context.waitTicks(1);
		}
		server.runOnServer(s -> {
			RustApostle apostle = apostle(s);
			check(apostle.move() == null, "they stand off, in no move, before the thrust: " + apostle.move());
			apostle.snapTo(player(s).getX(), player(s).getY(), player(s).getZ() + OFF, 180.0F, 0.0F);
			apostle.rest(400);
			if (otherArm) {
				// thrust at nothing, back turned: stood there by hand they would take it for a swing coming and answer that instead
				player(s).teleportTo(s.overworld(), player(s).getX(), player(s).getY(), player(s).getZ(), Set.of(), 180.0F, 0.0F, true);
			}
			player(s).swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
		});
		int began = -1;
		double from = 0.0;
		ApostleMove with = null;
		for (int tick = 1; tick <= 26 && began < 0; tick++) {
			context.waitTicks(1);
			ApostleMove now = server.computeOnServer(s -> apostle(s).move());
			double gap = server.computeOnServer(s -> apostle(s).getZ() - player(s).getZ());
			System.out.println("[mistinn apostle reach] in " + (otherArm ? "other arm" : "blade") + " t" + tick + " gap " + String.format("%.2f", gap) + " " + now);
			if (now != null && now.blow()) {
				began = tick;
				from = gap;
				with = now;
			} else if (now != null) {
				context.waitTicks(40);
				return false;
			}
		}
		final int at = began;
		final double gap = from;
		final ApostleMove blow = with;
		check(at > 0 && at <= 15 && gap <= 3.9, "a spear thrust from its own length off is gone in on, " + (otherArm ? "another arm in hand" : "blade in hand") + ": " + blow + " at tick " + at
			+ " from " + String.format("%.2f", gap));
		check(blow.style == null || blow.style == server.computeOnServer(s -> apostle(s).held()), "with no change of arms: " + blow);
		context.waitTicks(40);
		server.runOnServer(s -> {
			player(s).setGameMode(net.minecraft.world.level.GameType.CREATIVE);
			player(s).setHealth(player(s).getMaxHealth());
		});
		return true;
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
		apostle.rest(400);
		return apostle;
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
		System.out.println("[mistinn apostle reach] ok: " + what.split(":")[0]);
	}
}

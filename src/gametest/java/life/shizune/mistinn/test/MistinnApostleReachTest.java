package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.hardship.Ferocity;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;

/**
 * 3412's moves that carry them across the floor, on a flat floor and against one who stands still: the lunge and
 * the leap arrive in reach of where the other stands from every distance they are chosen at, neither short nor
 * through; begun at one out of their length, above them, or behind a wall, they are let go before they are thrown;
 * and the riposte follows a long weapon back along its length.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnApostleReachTest implements FabricClientGameTest {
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

package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.sound.LoadedBlocks;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The creatures hear through the same walls the hunter does. A heavy blow (eighteen blocks of reach) eight blocks from a
 * zombie carries across open ground and through one block of stone, not through three, nor through one of wool; a
 * doorway beside the thick wall lets it round, though a crouched blow's halved reach does not make the bend. A scent
 * drifts through any wall, and so does a golden bell's toll. Lines walked across ground nobody has loaded leave it unloaded. Last, what an ear costs.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnHearingWallsTest implements FabricClientGameTest {
	private static final int Y = 200;
	private static final double HEAVY = 18.0;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 18000");
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				BlockPos p = player.blockPosition().atY(Y);
				fill(level, p, -12, -1, -4, 12, -1, 14, Blocks.STONE);
				fill(level, p, -12, 0, -4, 12, 8, 14, Blocks.AIR);
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
				Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
				zombie.snapTo(p.getX() + 0.5, Y, p.getZ() + 8.5, 180.0F, 0.0F);
				zombie.setPersistenceRequired();
				zombie.setNoAi(true);
				level.addFreshEntity(zombie);

				Vec3 at = new Vec3(p.getX() + 0.5, Y, p.getZ() + 0.5);
				check(NoiseService.carries(level, at, HEAVY, zombie), "across open ground, a heavy blow eight blocks off is heard");
				wall(level, p, 1, Blocks.STONE, false);
				check(NoiseService.carries(level, at, HEAVY, zombie), "through one block of stone, still");
				wall(level, p, 3, Blocks.STONE, false);
				check(!NoiseService.carries(level, at, HEAVY, zombie), "through three, not");
				wall(level, p, 1, Blocks.WOOL.white(), false);
				check(!NoiseService.carries(level, at, HEAVY, zombie), "nor through one block of wool");
				wall(level, p, 3, Blocks.STONE, true);
				check(NoiseService.carries(level, at, HEAVY, zombie), "a doorway beside the thick wall lets it round");
				check(!NoiseService.carries(level, at, HEAVY / 2.0, zombie), "but a crouched blow does not make the bend");

				// a scent is no sound: the creature (awake for this) comes after it through the thick wall
				wall(level, p, 3, Blocks.STONE, false);
				zombie.setNoAi(false);
				check(NoiseService.hear(level, at, HEAVY) == 0, "the creature awake does not hear the blow through three blocks");
				check(NoiseService.smell(level, at, 20.0) == 1, "and smells blood through them");
				NoiseService.forgetAll();
				// a golden bell's toll carries past any wall: it is meant to call the shore from inside a lighthouse
				player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
				NoiseService.emit(player, NoiseService.Noise.BELL);
				check(NoiseService.heard(zombie) != null, "a bell rung behind three blocks of stone is heard");
				player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
				NoiseService.forgetAll();
				zombie.setNoAi(true);

				// ground nobody has loaded stays unloaded
				int far = (p.getX() >> 4) + 4000;
				check(level.getChunkSource().getChunkNow(far, p.getZ() >> 4) == null, "the far ground is not loaded to begin with");
				LoadedBlocks blocks = new LoadedBlocks(level);
				check(blocks.getBlockState(new BlockPos(far << 4, Y, p.getZ())).isAir(), "an unloaded block reads as open air");
				check(level.getChunkSource().getChunkNow(far, p.getZ() >> 4) == null, "and is still not loaded after");

				// what an ear costs: through the wall with a doorway, the worst case
				wall(level, p, 3, Blocks.STONE, true);
				long start = System.nanoTime();
				for (int i = 0; i < 1000; i++) {
					NoiseService.carries(level, at, HEAVY / 2.0, zombie);
				}
				double ms = (System.nanoTime() - start) / 1000.0e6;
				System.out.printf("[mistinn hearing] one ear, the worst case: %.4f ms%n", ms);
				check(ms < 0.5, "an ear is cheap enough for every creature in range");
				zombie.discard();
			});
		}
	}

	/** A wall across the way between the hunter and the zombie, so many blocks thick, with or without a doorway beside. */
	private static void wall(final ServerLevel level, final BlockPos p, final int thick, final Block block, final boolean doorway) {
		fill(level, p, -12, 0, 3, 12, 8, 7, Blocks.AIR);
		fill(level, p, -12, 0, 4, 12, 8, 3 + thick, block);
		if (doorway) {
			fill(level, p, 1, 0, 4, 3, 2, 3 + thick, Blocks.AIR);
		}
	}

	private static void fill(final ServerLevel level, final BlockPos p, final int x0, final int y0, final int z0, final int x1, final int y1,
		final int z1, final Block block) {
		for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
			for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
				for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
					level.setBlock(p.offset(x, y, z), block.defaultBlockState(), 2);
				}
			}
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn hearing] ok: " + what);
	}
}

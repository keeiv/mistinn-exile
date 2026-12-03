package life.shizune.mistinn.test;

import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.wild.MireLeech;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * Blood in the mire. A hunter wading eleven blocks from a leech, unhurt, is too far off for it to feel; once a wound of
 * theirs bleeds, it feels them from there and comes.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnLeechBloodTest implements FabricClientGameTest {
	private static final int Y = 100;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("time set 6000");
			context.waitTicks(20);

			// a long strip of mire, the hunter wading at its west end
			BlockPos[] at = new BlockPos[1];
			UUID[] leech = new UUID[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y).offset(0, 0, 120);
				BlockPos p = at[0];
				for (int x = -4; x <= 16; x++) {
					for (int z = -4; z <= 4; z++) {
						level.setBlock(p.offset(x, -1, z), MistinnBlocks.FEN_MIRE.defaultBlockState(), 2);
						level.setBlock(p.offset(x, -2, z), MistinnBlocks.FEN_PEAT.defaultBlockState(), 2);
						for (int y = 0; y <= 5; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				player.setGameMode(GameType.SURVIVAL);
				player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 6000, 4));
				player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 6000, 2));
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() + 0.5, Set.of(), -90.0F, 20.0F, true);
			});
			context.waitTicks(40);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				MireLeech mob = MistinnEntities.MIRE_LEECH.create(level, EntitySpawnReason.COMMAND);
				mob.snapTo(at[0].getX() + 11.5, Y, at[0].getZ() + 0.5, 90.0F, 0.0F);
				mob.setPersistenceRequired();
				level.addFreshEntity(mob);
				leech[0] = mob.getUUID();
			});

			// unhurt, too far off to be felt
			boolean felt = false;
			for (int i = 0; i < 60 && !felt; i++) {
				context.waitTick();
				felt = world.getServer().computeOnServer(server -> leech(server, leech[0]).getTarget() != null);
			}
			check(!felt, "an unhurt hunter " + (MireLeech.FEELS + 4) + " blocks off is not felt");

			// bleeding, felt from there
			world.getServer().runOnServer(server -> WoundService.inflict(player(server), BodyPart.LEFT_LEG, false, true));
			check(world.getServer().computeOnServer(server -> WoundService.bleeding(player(server))), "the hunter bleeds");
			for (int i = 0; i < 60 && !felt; i++) {
				context.waitTick();
				felt = world.getServer().computeOnServer(server -> leech(server, leech[0]).getTarget() == player(server));
			}
			check(felt, "a bleeding hunter is felt from there, and it comes");
		}
	}

	private static MireLeech leech(final MinecraftServer server, final UUID id) {
		return (MireLeech) server.overworld().getEntity(id);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn leech blood] ok: " + what);
	}
}

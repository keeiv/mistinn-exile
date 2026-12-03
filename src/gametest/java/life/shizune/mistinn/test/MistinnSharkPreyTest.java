package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.terra.JadeAntelope;
import life.shizune.mistinn.terra.LandShark;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * A land shark and a herd of jade antelope on the turf. The shark goes after one of the herd; as its fin comes near, the
 * herd bolts all at once; it comes up out of the turf at one and bites. Picture: the herd scattering (terra-shark-prey.png).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnSharkPreyTest implements FabricClientGameTest {
	private static final int Y = 120;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 6000");
			context.waitTicks(20);

			// a wide floor of jade turf far out, the hunter watching from above in creative
			BlockPos[] at = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y).offset(0, 0, 200);
				BlockPos p = at[0];
				for (int x = -24; x <= 24; x++) {
					for (int z = -24; z <= 24; z++) {
						level.setBlock(p.offset(x, -1, z), MistinnBlocks.JADE_TURF.defaultBlockState(), 2);
						level.setBlock(p.offset(x, -2, z), Blocks.DIRT.defaultBlockState(), 2);
						for (int y = 0; y <= 8; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				player.setGameMode(GameType.CREATIVE);
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
				player.teleportTo(level, p.getX() + 0.5, Y + 10, p.getZ() - 14.5, Set.of(), 0.0F, 30.0F, true);
			});
			context.waitTicks(40);
			world.getConnection().waitForChunksRender();

			// a herd at the middle, a shark under the turf twelve blocks off
			List<UUID> herd = new ArrayList<>();
			UUID[] shark = new UUID[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos p = at[0];
				for (int i = 0; i < 4; i++) {
					JadeAntelope a = MistinnEntities.JADE_ANTELOPE.create(level, EntitySpawnReason.EVENT);
					a.snapTo(p.getX() + 0.5 + (i % 2) * 2.0, Y, p.getZ() + 0.5 + (i / 2) * 2.0, 0.0F, 0.0F);
					a.setPersistenceRequired();
					level.addFreshEntity(a);
					herd.add(a.getUUID());
				}
				LandShark s = MistinnEntities.LAND_SHARK.create(level, EntitySpawnReason.EVENT);
				s.snapTo(p.getX() + 12.5, Y, p.getZ() + 0.5, 90.0F, 0.0F);
				s.setPersistenceRequired();
				level.addFreshEntity(s);
				shark[0] = s.getUUID();
				LandShark.hungry = true;
			});

			// it goes after one of the herd
			boolean after = false;
			for (int i = 0; i < 160 && !after; i++) {
				context.waitTick();
				after = world.getServer().computeOnServer(server -> ((LandShark) entity(server, shark[0])).getTarget() instanceof JadeAntelope);
			}
			check(after, "the shark goes after one of the herd");

			// as its fin comes near, the herd bolts all at once
			boolean bolted = false;
			for (int i = 0; i < 300 && !bolted; i++) {
				context.waitTick();
				bolted = world.getServer().computeOnServer(server -> herd.stream()
					.allMatch(id -> entity(server, id) instanceof JadeAntelope a && a.getLastHurtByMob() instanceof LandShark));
			}
			check(bolted, "as its fin comes near, the whole herd bolts from it");
			context.runOnClient(mc -> mc.gui.hud.toggle());
			context.waitTicks(10);
			context.takeScreenshot(TestScreenshotOptions.of("terra-shark-prey").disableCounterPrefix().withDestinationDir(Path.of("photos")));
			context.runOnClient(mc -> mc.gui.hud.toggle());

			// it comes up at one and bites
			boolean bitten = false;
			for (int i = 0; i < 600 && !bitten; i++) {
				context.waitTick();
				bitten = world.getServer().computeOnServer(server -> herd.stream()
					.anyMatch(id -> !(entity(server, id) instanceof JadeAntelope a) || a.getHealth() < a.getMaxHealth()));
			}
			check(bitten, "it comes up out of the turf at one and bites");
			world.getServer().runOnServer(server -> LandShark.hungry = false);
		}
	}

	private static Entity entity(final MinecraftServer server, final UUID id) {
		return server.overworld().getEntity(id);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn shark prey] ok: " + what);
	}
}

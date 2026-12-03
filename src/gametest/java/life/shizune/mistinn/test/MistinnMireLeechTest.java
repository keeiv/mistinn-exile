package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.wild.MireLeech;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * The mire leech. A hunter in creative is let be; a hunter wading in the mire is felt, gone to, and
 * fastened on: they drag their feet and lose a little blood, and the leech fills a little. Stepping out onto dry peat,
 * it dries and lets go. Back in the mire it fastens on again; struck, it lets go at once. Picture: a leech lying sunk in
 * the mire (wild-mire-leech.png).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnMireLeechTest implements FabricClientGameTest {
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

			// mire to the east, peat to the west, a leech in the mire and the hunter, in creative, beside it
			BlockPos[] at = new BlockPos[1];
			UUID[] leech = new UUID[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y).offset(0, 0, 120);
				BlockPos p = at[0];
				for (int x = -8; x <= 8; x++) {
					for (int z = -8; z <= 8; z++) {
						level.setBlock(p.offset(x, -1, z), (x >= 0 ? MistinnBlocks.FEN_MIRE : MistinnBlocks.FEN_PEAT).defaultBlockState(), 2);
						level.setBlock(p.offset(x, -2, z), MistinnBlocks.FEN_PEAT.defaultBlockState(), 2);
						for (int y = 0; y <= 5; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				player.setGameMode(GameType.CREATIVE);
				player.teleportTo(level, p.getX() + 2.5, Y, p.getZ() + 0.5, Set.of(), -90.0F, 50.0F, true);
			});
			context.waitTicks(40);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				MireLeech mob = MistinnEntities.MIRE_LEECH.create(level, EntitySpawnReason.COMMAND);
				mob.snapTo(at[0].getX() + 4.5, Y, at[0].getZ() + 0.5, 20.0F, 0.0F);
				mob.setPersistenceRequired();
				level.addFreshEntity(mob);
				leech[0] = mob.getUUID();
			});
			context.waitTicks(80);
			world.getConnection().waitForChunksRender();
			check(world.getServer().computeOnServer(server -> leech(server, leech[0]).sunk()), "lying still, it sinks into the mire");
			check(world.getServer().computeOnServer(server -> leech(server, leech[0]).holding() == null), "it lets a hunter in creative be");
			context.runOnClient(mc -> mc.gui.hud.toggle());
			context.waitTicks(2);
			context.takeScreenshot(TestScreenshotOptions.of("wild-mire-leech").disableCounterPrefix().withDestinationDir(Path.of("photos")));
			context.runOnClient(mc -> mc.gui.hud.toggle());

			// a hunter wading: it comes and fastens on
			world.getServer().runOnServer(server -> player(server).setGameMode(GameType.SURVIVAL));
			boolean held = false;
			for (int i = 0; i < 200 && !held; i++) {
				context.waitTick();
				held = world.getServer().computeOnServer(server -> leech(server, leech[0]).holding() != null);
			}
			check(held, "it feels a hunter wading, goes to them and fastens on");
			// a picture from the front: it lies on the hunter's shin, above the mud
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.teleportTo(server.overworld(), player.getX(), player.getY(), player.getZ(), Set.of(), player.getYRot(), -25.0F, true);
			});
			context.runOnClient(mc -> {
				mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
				mc.gui.hud.toggle();
			});
			context.waitTicks(5);
			context.takeScreenshot(TestScreenshotOptions.of("wild-mire-leech-held").disableCounterPrefix().withDestinationDir(Path.of("photos")));
			context.runOnClient(mc -> {
				mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
				mc.gui.hud.toggle();
			});
			check(world.getServer().computeOnServer(server -> leech(server, leech[0]).getY() > at[0].getY()),
				"held in the mire, it lies above the mud's face");
			float before = world.getServer().computeOnServer(server -> player(server).getHealth());
			context.waitTicks(MireLeech.DRAWS + 5);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(player.hasEffect(MobEffects.SLOWNESS), "the hunter drags their feet");
				check(player.getHealth() < before, "it draws a little blood");
			});

			// out onto the peat: it dries and lets go
			world.getServer().runOnServer(server -> player(server).teleportTo(server.overworld(), at[0].getX() - 4.5, Y, at[0].getZ() + 0.5,
				Set.of(), -90.0F, 30.0F, true));
			boolean free = false;
			for (int i = 0; i < MireLeech.DRIES + 20 && !free; i++) {
				context.waitTick();
				free = world.getServer().computeOnServer(server -> leech(server, leech[0]).holding() == null);
			}
			check(free, "on dry ground it dries and lets go");
			check(world.getServer().computeOnServer(server -> leech(server, leech[0]).distanceToSqr(player(server)) < 4.0),
				"it drops off beside the hunter");

			// back in the mire it fastens on again; struck, it lets go
			world.getServer().runOnServer(server -> {
				MireLeech mob = leech(server, leech[0]);
				mob.teleportTo(at[0].getX() + 4.5, Y, at[0].getZ() + 0.5);
				player(server).teleportTo(server.overworld(), at[0].getX() + 2.5, Y, at[0].getZ() + 0.5, Set.of(), -90.0F, 30.0F, true);
			});
			held = false;
			for (int i = 0; i < 300 && !held; i++) {
				context.waitTick();
				held = world.getServer().computeOnServer(server -> leech(server, leech[0]).holding() != null);
			}
			check(held, "back in the mire it fastens on again");
			// the hunter looks down at it and strikes it, as a player would
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				MireLeech mob = leech(server, leech[0]);
				net.minecraft.world.phys.Vec3 to = mob.getBoundingBox().getCenter().subtract(player.getEyePosition());
				float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
				float pitch = (float) Math.toDegrees(-Math.atan2(to.y, to.horizontalDistance()));
				player.teleportTo(server.overworld(), player.getX(), player.getY(), player.getZ(), Set.of(), yaw, pitch, true);
			});
			context.waitTicks(2);
			boolean aimed = context.computeOnClient(mc -> mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit && hit.getEntity() instanceof MireLeech);
			check(aimed, "looking down, the hunter has it under the crosshair");
			context.runOnClient(mc -> mc.mouseHandler.grabMouse());
			context.runOnClient(mc -> net.minecraft.client.KeyMapping.click(
				net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper.getBoundKeyOf(mc.options.keyAttack)));
			context.waitTicks(3);
			check(world.getServer().computeOnServer(server -> leech(server, leech[0]) == null || leech(server, leech[0]).holding() == null),
				"struck, it lets go at once");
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
		System.out.println("[mistinn mire leech] ok: " + what);
	}
}

package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.wild.OchreVulture;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/**
 * The ochre vulture. It comes of itself on the spires' grit under the open sky, not on bare stone. It finds the highest
 * chalk top near it and roosts there. A hunter at full strength it leaves be; over one at under half their strength it
 * gathers, wheeling above them; once they are close to falling it comes down and pecks, and climbs away again. Struck,
 * it flies off and leaves that hunter be. Brought down it leaves feathers. Pictures: perched on its pillar
 * (wild-vulture.png) and wheeling over a hurt hunter, seen from below (wild-vulture-sky.png).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnVultureTest implements FabricClientGameTest {
	private static final int Y = 100;
	private static final int PILLAR = 12;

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
			world.getServer().runCommand("gamerule natural_health_regeneration false");
			world.getServer().runCommand("time set 6000");
			context.waitTicks(20);

			// a floor of grit far out, a chalk pillar on it, a slab of stone
			BlockPos[] at = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y).offset(0, 0, 200);
				BlockPos p = at[0];
				for (int x = -20; x <= 20; x++) {
					for (int z = -20; z <= 20; z++) {
						level.setBlock(p.offset(x, -1, z), MistinnBlocks.OCHRE_GRIT.defaultBlockState(), 2);
						for (int y = 0; y <= 40; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				for (int y = 0; y < PILLAR; y++) {
					for (int x = 5; x <= 6; x++) {
						for (int z = 5; z <= 6; z++) {
							level.setBlock(p.offset(x, y, z), (y % 3 == 0 ? MistinnBlocks.BANDED_CHALK : MistinnBlocks.CHALK_STONE).defaultBlockState(), 2);
						}
					}
				}
				level.setBlock(p.offset(-6, -1, -6), Blocks.STONE.defaultBlockState(), 2);
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() - 8.5, Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(40);
			world.getConnection().waitForChunksRender();

			OchreVulture[] bird = new OchreVulture[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos p = at[0];
				RandomSource random = RandomSource.create(1L);
				check(OchreVulture.checkSpawnRules(MistinnEntities.OCHRE_VULTURE, level, EntitySpawnReason.NATURAL, p.offset(-2, 0, -2), random),
					"a vulture comes of itself on ochre grit under the sky");
				check(!OchreVulture.checkSpawnRules(MistinnEntities.OCHRE_VULTURE, level, EntitySpawnReason.NATURAL, p.offset(-6, 0, -6), random),
					"not on bare stone");
				OchreVulture v = MistinnEntities.OCHRE_VULTURE.create(level, EntitySpawnReason.EVENT);
				v.snapTo(p.getX() - 1.5, Y, p.getZ() + 0.5, 0.0F, 0.0F);
				check(v.findRoost(), "it finds a chalk top to roost on");
				check(v.roost() != null && v.roost().getY() == Y + PILLAR, "the pillar's top: " + v.roost());
				v.settle();
				v.setPersistenceRequired();
				level.addFreshEntity(v);
				check(v.mode() == OchreVulture.Mode.PERCH && v.getY() >= Y + PILLAR - 0.01, "it sits on it: " + v.getY());
				bird[0] = v;
			});
			context.waitTicks(20);
			// a picture of it on its pillar
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				BlockPos p = at[0];
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
				OchreVulture v = bird[0];
				// close beside it, a little above, looking at it side on
				player.teleportTo(server.overworld(), v.getX() - 2.2, v.getY() + 0.2, v.getZ() - 0.6, Set.of(), -75.0F, 12.0F, true);
			});
			context.waitTicks(20);
			world.getConnection().waitForChunksRender();
			context.takeScreenshot(TestScreenshotOptions.of("wild-vulture").disableCounterPrefix().withDestinationDir(Path.of("photos")));

			// a hunter at full strength it leaves be
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				BlockPos p = at[0];
				server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "gamemode survival @a");
				player.teleportTo(server.overworld(), p.getX() - 3.5, Y, p.getZ() - 3.5, Set.of(), 0.0F, 0.0F, true);
				strength(player, 1.0F);
			});
			context.waitTicks(40);
			world.getServer().runOnServer(server -> check(bird[0].quarry() == null, "a hunter at full strength it leaves be: " + bird[0].mode()));

			// at under half, it gathers over them
			world.getServer().runOnServer(server -> strength(player(server), 0.4F));
			boolean over = false;
			for (int i = 0; i < 400 && !over; i++) {
				context.waitTick();
				over = world.getServer().computeOnServer(server -> {
					ServerPlayer player = player(server);
					OchreVulture v = bird[0];
					return v.quarry() == player && v.mode() == OchreVulture.Mode.GATHER && v.getY() > player.getY() + 4.0
						&& Math.hypot(v.getX() - player.getX(), v.getZ() - player.getZ()) < 16.0;
				});
			}
			String seen = world.getServer().computeOnServer(server -> {
				ServerPlayer player = player(server);
				OchreVulture v = bird[0];
				return v.mode() + " quarry " + (v.quarry() == player) + " strength " + OchreVulture.strength(player) + " bright "
					+ server.overworld().isBrightOutside() + " mode " + player.gameMode() + " height " + (v.getY() - player.getY());
			});
			check(over, "over a hunter at under half their strength it gathers, wheeling above: " + seen);
			world.getServer().runOnServer(server -> check(bird[0].pecks() == 0, "but it does not come down at them yet"));

			// a picture from below: the hurt hunter looking up at it as it passes over
			for (int i = 0; i < 200; i++) {
				context.waitTick();
				if (world.getServer().computeOnServer(server -> Math.hypot(bird[0].getX() - player(server).getX(), bird[0].getZ() - player(server).getZ()) < 7.0)) {
					break;
				}
			}
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				OchreVulture v = bird[0];
				double dx = v.getX() - player.getX();
				double dz = v.getZ() - player.getZ();
				double dy = v.getY() - player.getEyeY();
				float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0F;
				float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
				player.teleportTo(server.overworld(), player.getX(), player.getY(), player.getZ(), Set.of(), yaw, pitch, true);
			});
			context.waitTicks(2);
			context.takeScreenshot(TestScreenshotOptions.of("wild-vulture-sky").disableCounterPrefix().withDestinationDir(Path.of("photos")));

			// close to falling, it comes down to peck
			float[] before = new float[1];
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				strength(player, 0.25F);
				before[0] = player.getHealth();
			});
			boolean pecked = false;
			for (int i = 0; i < 400 && !pecked; i++) {
				context.waitTick();
				pecked = world.getServer().computeOnServer(server -> bird[0].pecks() > 0);
			}
			String dove = world.getServer().computeOnServer(server -> bird[0].dives() + " dives, " + bird[0].mode() + ", health "
				+ player(server).getHealth() + ", height " + (bird[0].getY() - player(server).getY()));
			check(pecked, "close to falling, it comes down and pecks: " + dove);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(player.getHealth() < before[0], "the peck hurts: " + player.getHealth() + " from " + before[0]);
				strength(player, 0.25F);
			});
			context.waitTicks(30);
			world.getServer().runOnServer(server -> check(bird[0].getY() > player(server).getY() + 2.0, "and it climbs away again: " + bird[0].getY()));

			// struck, it flies off and leaves that hunter be
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				OchreVulture v = bird[0];
				v.hurtServer(level, level.damageSources().playerAttack(player), 2.0F);
				check(v.mode() == OchreVulture.Mode.FLEE, "struck, it flies off");
				check(v.quarry() == null, "and leaves that hunter be");
			});
			context.waitTicks(30);
			world.getServer().runOnServer(server -> check(bird[0].quarry() == null, "it does not come back to them at once"));

			// brought down, it leaves feathers
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				OchreVulture v = bird[0];
				BlockPos p = at[0];
				v.snapTo(p.getX() - 8.5, Y + 0.5, p.getZ() - 8.5, 0.0F, 0.0F);
				v.hurtServer(level, level.damageSources().playerAttack(player(server)), 100.0F);
			});
			context.waitTicks(10);
			world.getServer().runOnServer(server -> {
				BlockPos p = at[0];
				boolean feathers = server.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(p.offset(-8, 0, -8)).inflate(6.0))
					.stream().anyMatch(e -> e.getItem().is(Items.FEATHER));
				check(feathers, "brought down, it leaves feathers");
				strength(player(server), 1.0F);
			});
		}
	}

	/** Leaves the hunter with this share of their strength, every part of the body alike (health follows the body). */
	private static void strength(final ServerPlayer player, final float share) {
		BodyService.set(player, Body.whole(BodyService.max(player) * share));
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn vulture] ok: " + what);
	}
}

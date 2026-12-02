package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import life.shizune.mistinn.client.ClientSettings;
import life.shizune.mistinn.client.enemy.Pressure;
import life.shizune.mistinn.enemy.Hunted;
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
import net.minecraft.world.level.block.Blocks;

/**
 * Pressure, measured rather than felt (the tests run silent). The numbers first: no one after a hunter in good health
 * is no pressure, three close by is much, one far off is little, and grave wounds alone are some. Then in a world: three
 * creatures that take the hunter as their mark are told to the hunter's client; the pressure rises, the heart is heard,
 * and the world's sounds dull; with the creatures gone it ebbs away; switched off, there is none. Calm music gives way to it,
 * down to a quarter.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnPressureTest implements FabricClientGameTest {
	private static final int Y = 200;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		numbers();
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			// creatures let go of a hunter in creative: this one plays as anyone would, and the creatures never move
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 6000");
			context.runOnClient(mc -> ClientSettings.set(ClientSettings.PRESSURE, true));
			List<Zombie> zombies = new ArrayList<>();
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				BlockPos at = player.blockPosition().atY(Y);
				for (int x = -8; x <= 8; x++) {
					for (int z = -8; z <= 8; z++) {
						level.setBlock(at.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
					}
				}
				player.teleportTo(level, at.getX() + 0.5, Y, at.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(20);
			check(context.computeOnClient(mc -> Pressure.target()) == 0.0F, "on a quiet platform in daylight, no pressure");

			// three creatures with the hunter as their mark
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				for (int i = 0; i < 3; i++) {
					Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
					zombie.setPos(player.getX() + 3 + i, Y, player.getZ() + 2);
					zombie.setNoAi(true);
					zombie.setTarget(player);
					level.addFreshEntity(zombie);
					zombies.add(zombie);
				}
			});
			check(eventually(context, () -> context.computeOnClient(mc -> mc.player.getAttachedOrElse(Hunted.CHASE, Hunted.Chase.NONE).count() == 3), 40),
				"the three after the hunter are told to their client: " + context.computeOnClient(mc -> mc.player.getAttached(Hunted.CHASE)));
			int before = context.computeOnClient(mc -> Pressure.beats());
			check(eventually(context, () -> context.computeOnClient(mc -> Pressure.tension() > 0.6F), 80),
				"the pressure rises: " + context.computeOnClient(mc -> Pressure.tension()));
			check(eventually(context, () -> context.computeOnClient(mc -> Pressure.beats()) > before + 1, 80), "the heart is heard, beat after beat");
			check(context.computeOnClient(mc -> Pressure.dulling()) > 0.0F, "and the world's sounds dull: " + context.computeOnClient(mc -> Pressure.dulling()));

			// they are gone
			world.getServer().runOnServer(server -> zombies.forEach(zombie -> zombie.discard()));
			check(eventually(context, () -> context.computeOnClient(mc -> mc.player.getAttached(Hunted.CHASE) == null), 40), "no one is after the hunter now");
			check(eventually(context, () -> context.computeOnClient(mc -> Pressure.tension() < 0.05F), 200),
				"and the pressure ebbs away: " + context.computeOnClient(mc -> Pressure.tension()));

			// switched off
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
				zombie.setPos(player(server).getX() + 2, Y, player(server).getZ());
				zombie.setNoAi(true);
				zombie.setTarget(player(server));
				level.addFreshEntity(zombie);
			});
			context.runOnClient(mc -> ClientSettings.set(ClientSettings.PRESSURE, false));
			context.waitTicks(40);
			check(context.computeOnClient(mc -> Pressure.tension()) == 0.0F, "switched off, there is none");
			context.runOnClient(mc -> ClientSettings.set(ClientSettings.PRESSURE, true));
		}
	}

	private static void numbers() {
		check(Pressure.of(Hunted.Chase.NONE, 1.0F, 15) == 0.0F, "no one after a hunter in good health: none");
		float three = Pressure.of(new Hunted.Chase(3, 3), 1.0F, 15);
		float far = Pressure.of(new Hunted.Chase(1, 30), 1.0F, 15);
		check(three > 0.6F, "three close by: much: " + three);
		check(far < 0.3F && far > 0.0F, "one far off: a little: " + far);
		check(Pressure.of(new Hunted.Chase(1, 30), 1.0F, 0) > far, "the dark adds to it while something hunts");
		check(Pressure.of(Hunted.Chase.NONE, 1.0F, 0) == 0.0F, "the dark alone is not hunting");
		check(life.shizune.mistinn.client.music.MistinnMusic.share(0.0F) == 1.0F && life.shizune.mistinn.client.music.MistinnMusic.share(0.3F) == 1.0F,
			"calm music plays on untouched until the hunter is hunted");
		check(Math.abs(life.shizune.mistinn.client.music.MistinnMusic.share(1.0F) - 0.25F) < 0.001F, "and gives way to a quarter at the worst");
		check(Pressure.of(Hunted.Chase.NONE, 0.15F, 15) > 0.4F, "grave wounds alone are some: " + Pressure.of(Hunted.Chase.NONE, 0.15F, 15));
	}

	private static boolean eventually(final ClientGameTestContext context, final BooleanSupplier test, final int ticks) {
		for (int i = 0; i < ticks; i++) {
			if (test.getAsBoolean()) {
				return true;
			}
			context.waitTick();
		}
		return test.getAsBoolean();
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn pressure] ok: " + what);
	}
}

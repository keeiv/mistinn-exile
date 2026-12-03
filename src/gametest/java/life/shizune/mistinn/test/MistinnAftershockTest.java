package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.client.wild.AftershockClient;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.rift.Aftershock;
import life.shizune.mistinn.rift.RiftService;
import life.shizune.mistinn.rift.RiftTouched;
import life.shizune.mistinn.wild.WildWeather;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * An aftershock over a rift scar: none comes of itself in a test world; one gathers after dark and breaks; walkers come
 * down near the hunter; red rings light on the ground round them and the rift strikes them, and a hunter who stands in
 * one is hit; the old wound in the sky tears a little way open again; at dawn it passes. Picture: the scar at the height
 * of it (wild-aftershock.png).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnAftershockTest implements FabricClientGameTest {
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
			world.getServer().runCommand("time set 18000");
			context.waitTicks(20);

			// a rift torn and sealed a little way off, and the hunter on its scar
			Domain[] scar = new Domain[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				BlockPos centre = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.blockPosition().offset(0, 0, 60));
				Domain torn = RiftService.tearAt(level, centre);
				RiftService.seal(level, torn);
				scar[0] = torn;
				player.setGameMode(GameType.CREATIVE);
				player.teleportTo(level, centre.getX() + 0.5, centre.getY() + 1.0, centre.getZ() - 6.5, Set.of(), 0.0F, 10.0F, true);
			});
			context.waitTicks(200);
			world.getConnection().waitForChunksRender();
			world.getServer().runOnServer(server -> {
				check(life.shizune.mistinn.domain.DomainService.of(server, Domain.Kind.RIFT).stream()
					.anyMatch(d -> d.id() == scar[0].id() && d.phase() == Domain.Phase.SCAR), "the rift is sealed into a scar");
				check(Aftershock.WEATHER.storm(server, scar[0].id()) == null, "no aftershock comes of itself in a test world");
				ServerPlayer player = player(server);
				BlockPos ground = server.overworld().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.blockPosition());
				player.teleportTo(server.overworld(), player.getX(), ground.getY(), player.getZ(), Set.of(), 0.0F, 10.0F, true);
				player.getAbilities().flying = false;
				player.setGameMode(GameType.SURVIVAL);
				player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 12000, 3));
				player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 12000, 2));
			});
			context.waitTicks(20);

			// it gathers and breaks
			world.getServer().runOnServer(server -> {
				Aftershock.WEATHER.gather(server.overworld(), scar[0], 40);
				check(Aftershock.WEATHER.storm(server, scar[0].id()).coming(), "an aftershock gathers");
			});
			context.waitTicks(25);
			check(world.getServer().computeOnServer(server -> Aftershock.WEATHER.sky(player(server)) == WildWeather.Stage.GATHERING),
				"the hunter is told it gathers");
			for (int i = 0; i < 50 && !world.getServer().computeOnServer(server -> Aftershock.WEATHER.sky(player(server)) == WildWeather.Stage.RAGING); i++) {
				context.waitTick();
			}
			check(world.getServer().computeOnServer(server -> Aftershock.WEATHER.sky(player(server)) == WildWeather.Stage.RAGING), "it breaks");

			// walkers come down near the hunter
			int[] walkers = new int[1];
			for (int i = 0; i < 60 && walkers[0] < Aftershock.FIRST_WALKERS; i++) {
				context.waitTick();
				walkers[0] = world.getServer().computeOnServer(server -> server.overworld().getEntitiesOfClass(Mob.class,
					player(server).getBoundingBox().inflate(32.0), mob -> mob instanceof RiftTouched).size());
			}
			check(walkers[0] >= Aftershock.FIRST_WALKERS, "walkers come down near the hunter: " + walkers[0]);

			// rings light round the hunter, and one under them strikes them
			boolean ringed = false;
			boolean hit = false;
			for (int i = 0; i < 600 && !(ringed && hit); i++) {
				context.waitTick();
				ringed |= world.getServer().computeOnServer(server -> !Aftershock.rings().isEmpty());
				hit |= world.getServer().computeOnServer(server -> {
					ServerPlayer player = player(server);
					return player.getLastDamageSource() != null && player.getLastDamageSource().is(net.minecraft.tags.DamageTypeTags.IS_LIGHTNING);
				});
			}
			check(ringed, "red rings light on the ground round the hunter");
			check(hit, "and a hunter who stands in one is struck");

			// the old wound tears open again
			check(context.computeOnClient(mc -> AftershockClient.tear() > 0.5F), "the old wound in the sky tears a little way open again");
			world.getServer().runOnServer(server -> {
				for (Mob mob : server.overworld().getEntitiesOfClass(Mob.class, player(server).getBoundingBox().inflate(48.0), mob -> mob instanceof RiftTouched)) {
					mob.setNoAi(true);
				}
				ServerPlayer player = player(server);
				player.setGameMode(GameType.CREATIVE);
				// the swirls of the test's own potions would hide the sky
				player.removeAllEffects();
				player.teleportTo(server.overworld(), player.getX(), player.getY() + 3.0, player.getZ() - 40.0, Set.of(), 0.0F, -45.0F, true);
			});
			world.getServer().runCommand("title @a clear");
			context.waitTicks(20);
			context.takeScreenshot(TestScreenshotOptions.of("wild-aftershock").disableCounterPrefix().withDestinationDir(Path.of("photos")));

			// at dawn it passes
			world.getServer().runCommand("time set 1000");
			context.waitTicks(45);
			world.getServer().runOnServer(server -> {
				check(!Aftershock.WEATHER.storm(server, scar[0].id()).coming(), "at dawn the aftershock passes");
				check(Aftershock.WEATHER.sky(player(server)) == WildWeather.Stage.CALM, "the hunter is told it has passed");
			});
			context.waitTicks(140);
			check(context.computeOnClient(mc -> AftershockClient.tear() < 0.1F), "and the wound draws shut again");
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn aftershock] ok: " + what);
	}
}

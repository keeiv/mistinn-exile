package life.shizune.mistinn.test;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.domain.Domain;
import life.shizune.mistinn.gear.NightVision;
import life.shizune.mistinn.grid.GridWear;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.rift.Aftershock;
import life.shizune.mistinn.rift.RiftService;
import life.shizune.mistinn.wild.DustStorm;
import life.shizune.mistinn.wild.WildService;
import life.shizune.mistinn.wild.WildWeather;
import life.shizune.mistinn.wild.WispNight;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.InactivityFpsLimit;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * A measure, not a check (run only when named): how many frames a second the whole game draws, nothing holding it back,
 * with fifty creatures of one kind round the hunter at night, one kind after another, and then in each of the
 * mod's own weathers.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnFrameRateTest implements FabricClientGameTest {
	private static final int MANY = 50;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!Arrays.asList(System.getProperty("mistinn.only", "").split(",")).contains(getClass().getSimpleName())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set midnight");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().invulnerable = true;
				player.onUpdateAbilities();
			});
			context.runOnClient(client -> {
				client.options.enableVsync().set(false);
				client.options.framerateLimit().set(260);
				// the game draws thirty a second once nobody has touched a key for a minute
				client.options.inactivityFpsLimit().set(InactivityFpsLimit.MINIMIZED);
			});
			context.waitTicks(100);
			told(context, "nobody");
			for (EntityType<? extends Mob> kind : List.<EntityType<? extends Mob>>of(EntityTypes.ZOMBIE, MistinnEntities.SALT_CORPSE, MistinnEntities.LAMP_THRALL,
				MistinnEntities.MIST_SHADE, MistinnEntities.PIRATE, MistinnEntities.RIFT_HOUND, MistinnEntities.RIFT_WALKER, EntityTypes.SKELETON)) {
				world.getServer().runOnServer(server -> {
					ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
					ServerLevel level = (ServerLevel) player.level();
					for (int i = 0; i < MANY; i++) {
						double a = i * 2.39996;
						double r = 6 + i % 12;
						Mob mob = kind.create(level, EntitySpawnReason.COMMAND);
						int x = (int) (player.getX() + Math.cos(a) * r);
						int z = (int) (player.getZ() + Math.sin(a) * r);
						mob.snapTo(x + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5, 0.0F, 0.0F);
						mob.setPersistenceRequired();
						level.addFreshEntity(mob);
					}
				});
				context.waitTicks(40);
				told(context, kind.toShortString());
				world.getServer().runCommand("kill @e[type=!player]");
				context.waitTicks(20);
			}
			weathers(context, world);
		}
	}

	/** Each of the mod's own weathers, before it and in the thick of it, on ground of its own. */
	private static void weathers(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runCommand("gamerule spawn_mobs false");
		world.getServer().runCommand("time set 18000");
		int z = 400;
		for (WildWeather weather : List.of(DustStorm.WEATHER, WispNight.WEATHER, Aftershock.WEATHER)) {
			int there = z;
			Domain[] ground = new Domain[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				level.getChunk(0, there >> 4);
				BlockPos at = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(0, 0, there));
				if (weather == Aftershock.WEATHER) {
					ground[0] = RiftService.tearAt(level, at);
					RiftService.seal(level, ground[0]);
				} else {
					ground[0] = WildService.settleAt(level, weather == DustStorm.WEATHER ? Domain.Kind.SPIRES : Domain.Kind.FEN, at, 60);
				}
				player.teleportTo(level, at.getX() + 0.5, at.getY() + 1.0, at.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(240);
			world.getServer().runCommand("kill @e[type=!player]");
			String name = ground[0].kind().name().toLowerCase(java.util.Locale.ROOT);
			told(context, name + ", calm");
			world.getServer().runOnServer(server -> weather.gather(server.overworld(), ground[0], 1));
			context.waitTicks(160);
			told(context, name + ", in its weather (" + world.getServer().computeOnServer(server -> weather.sky(server.getPlayerList().getPlayers().getFirst())) + ")");
			z += 400;
		}
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.containerMenu.setCarried(new ItemStack(MistinnItems.NIGHT_VISION));
			GridWear.maskSlot(player);
		});
		context.waitTicks(10);
		world.getServer().runOnServer(server -> NightVision.flick(server.getPlayerList().getPlayers().getFirst()));
		context.waitTicks(60);
		told(context, "night vision, lit " + context.computeOnClient(client -> NightVision.on(client.player)));
	}

	private static void told(final ClientGameTestContext context, final String what) {
		int[] fps = new int[3];
		for (int i = 0; i < fps.length; i++) {
			context.waitTicks(21);
			fps[i] = context.computeOnClient(client -> client.getFps());
		}
		Mistinn.LOGGER.info("[mistinn frames] {}: {} a second", what, Arrays.toString(fps));
	}
}

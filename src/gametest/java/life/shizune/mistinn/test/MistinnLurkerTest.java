package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.wild.LanternLurker;
import life.shizune.mistinn.wild.LanternToad;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/**
 * The lantern lurker. It comes of itself in a fen pool, never on dry peat. A hunter who keeps well back is left alone; one who
 * steps up to its light on the bank is lunged at, bitten, slowed and dragged toward the water. Left with nothing to hunt on
 * land, it crawls back into its pool. Lantern toads keep well away from it. Brought down, it leaves lantern moss.
 * Pictures: the lurker lying in its pool by day (wild-lurker.png) and at night, only its lure shining
 * (wild-lurker-night.png).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnLurkerTest implements FabricClientGameTest {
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

			BlockPos[] at = new BlockPos[1];
			LanternLurker[] lurker = new LanternLurker[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y).offset(0, 0, 160);
				BlockPos p = at[0];
				// a pool five wide and two deep in a floor of peat
				for (int x = -12; x <= 12; x++) {
					for (int z = -12; z <= 12; z++) {
						boolean pool = Math.abs(x) <= 2 && Math.abs(z) <= 2;
						level.setBlock(p.offset(x, -3, z), MistinnBlocks.FEN_PEAT.defaultBlockState(), 2);
						level.setBlock(p.offset(x, -2, z), pool ? Blocks.WATER.defaultBlockState() : MistinnBlocks.FEN_PEAT.defaultBlockState(), 2);
						level.setBlock(p.offset(x, -1, z), pool ? Blocks.WATER.defaultBlockState() : MistinnBlocks.FEN_PEAT.defaultBlockState(), 2);
						for (int y = 0; y <= 4; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() - 10.5, Set.of(), 0.0F, 20.0F, true);
			});
			context.waitTicks(40);
			world.getConnection().waitForChunksRender();

			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos p = at[0];
				RandomSource random = RandomSource.create(1L);
				check(LanternLurker.checkSpawnRules(MistinnEntities.LANTERN_LURKER, level, EntitySpawnReason.NATURAL, p.below(), random),
					"a lurker comes of itself in a fen pool");
				check(!LanternLurker.checkSpawnRules(MistinnEntities.LANTERN_LURKER, level, EntitySpawnReason.NATURAL, p.offset(6, 0, 0), random),
					"not on dry peat");
				lurker[0] = MistinnEntities.LANTERN_LURKER.create(level, EntitySpawnReason.EVENT);
				lurker[0].snapTo(p.getX() + 0.5, p.getY() - 1.6, p.getZ() + 0.5, 180.0F, 0.0F);
				lurker[0].setPersistenceRequired();
				level.addFreshEntity(lurker[0]);
			});
			context.waitTicks(40);
			picture(context, world, at[0].below(), 5.0, 1.5F, "wild-lurker");

			// a lantern toad keeps well away from it: where the toads are gone, something waits in the water
			LanternToad[] toad = new LanternToad[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos p = at[0];
				toad[0] = MistinnEntities.LANTERN_TOAD.create(level, EntitySpawnReason.EVENT);
				toad[0].snapTo(p.getX() + 4.5, p.getY(), p.getZ() + 0.5, 0.0F, 0.0F);
				toad[0].setPersistenceRequired();
				level.addFreshEntity(toad[0]);
			});
			context.waitTicks(120);
			world.getServer().runOnServer(server -> {
				double away = toad[0].distanceTo(lurker[0]);
				check(away > 6.0, "a lantern toad keeps well away from it: " + away);
				toad[0].discard();
			});

			// a hunter who keeps well back is left alone
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				BlockPos p = at[0];
				player.getAbilities().flying = false;
				player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
				player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 2400, 3));
				player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 2400, 1));
				player.teleportTo(server.overworld(), p.getX() + 0.5, Y, p.getZ() - 8.5, Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(60);
			world.getServer().runOnServer(server -> {
				check(lurker[0].getTarget() == null, "a hunter well back from the light is left alone");
				check(lurker[0].isInWater(), "it lies still in its pool");
				double top = lurker[0].getY() + lurker[0].getBbHeight();
				check(top > at[0].getY() - 0.4 && top < at[0].getY() + 0.5, "with only its back awash: top at " + top);
			});

			// one who steps up to the light on the bank is lunged at, bitten and dragged
			float[] health = new float[1];
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				BlockPos p = at[0];
				player.setHealth(player.getMaxHealth());
				health[0] = player.getHealth();
				player.teleportTo(server.overworld(), p.getX() + 0.5, Y, p.getZ() - 3.5, Set.of(), 0.0F, 0.0F, true);
			});
			boolean warned = false;
			boolean lunged = false;
			boolean bitten = false;
			for (int i = 0; i < 120 && !bitten; i++) {
				context.waitTick();
				boolean before = !lunged;
				warned |= before && world.getServer().computeOnServer(server -> lurker[0].windingUp());
				lunged |= world.getServer().computeOnServer(server -> lurker[0].lunging());
				bitten = world.getServer().computeOnServer(server -> player(server).hasEffect(MobEffects.SLOWNESS));
			}
			check(warned, "before it lunges it holds still, jaws parting, a moment to step back");
			check(lunged, "a hunter at the light is lunged at");
			check(bitten, "and bitten, and slowed");

			// left with nothing to hunt on land, it crawls back into its pool
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				BlockPos p = at[0];
				player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
				player.teleportTo(server.overworld(), p.getX() + 0.5, Y, p.getZ() - 30.5, Set.of(), 0.0F, 0.0F, true);
				LanternLurker l = lurker[0];
				l.setTarget(null);
				l.snapTo(p.getX() + 6.5, Y, p.getZ() + 0.5, 90.0F, 0.0F);
			});
			boolean back = false;
			for (int i = 0; i < 400 && !back; i++) {
				context.waitTick();
				back = world.getServer().computeOnServer(server -> lurker[0].isInWater());
			}
			check(back, "left on the bank, it crawls back into its pool");

			// at night, only its lure shines
			world.getServer().runCommand("time set 18000");
			context.waitTicks(40);
			// and one may come of itself there: nothing about lying in water stops a natural spawn
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos p = at[0];
				LanternLurker fresh = MistinnEntities.LANTERN_LURKER.create(level, EntitySpawnReason.NATURAL);
				fresh.snapTo(p.getX() + 0.5, p.getY() - 1.6, p.getZ() + 1.5, 0.0F, 0.0F);
				check(fresh.checkSpawnRules(level, EntitySpawnReason.NATURAL) && fresh.checkSpawnObstruction(level),
					"at night a lurker may come of itself in the pool (rules " + fresh.checkSpawnRules(level, EntitySpawnReason.NATURAL)
						+ ", room " + fresh.checkSpawnObstruction(level) + ")");
			});
			picture(context, world, lurker[0].blockPosition(), 5.0, 1.5F, "wild-lurker-night");

			// brought down, it leaves lantern moss
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos where = lurker[0].blockPosition();
				lurker[0].kill(level);
				List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, new AABB(where).inflate(4.0));
				check(items.stream().anyMatch(e -> e.getItem().is(MistinnItems.LANTERN_MOSS)), "a lurker brought down leaves lantern moss");
			});
		}
	}

	/** A picture from in front of this spot, a little above, looking down at it. */
	private static void picture(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos target, final double back,
		final float up, final String name) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
			player.getAbilities().flying = true;
			player.onUpdateAbilities();
			double eye = 1.62 + up;
			float pitch = (float) Math.toDegrees(Math.atan2(eye, back));
			player.teleportTo(server.overworld(), target.getX() + 0.5 - back * 0.7, target.getY() + 1 + up, target.getZ() + 0.5 - back * 0.7, Set.of(), -45.0F,
				pitch, true);
		});
		context.waitTicks(20);
		world.getConnection().waitForChunksRender();
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("photos")));
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn lurker] ok: " + what);
	}
}

package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.wild.ChalkScorpion;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/**
 * The chalk scorpion. It comes of itself on the spires' grit, not on grass. Set down on the ground, it walks to a chalk
 * pillar and climbs it to wait. A hunter well away is left alone; one who walks under it hears grit fall first, and only then
 * does it drop, beside them, and fight until its sting has poisoned them. Left with nothing to fight, it climbs back up.
 * Struck on the wall, it drops at once. One stocked into old land is set straight onto a pillar. Brought down, it leaves bone
 * meal. By night it comes down off its pillar to roam, and notices a hunter fourteen blocks off. Pictures: the scorpion
 * waiting on the pillar (wild-scorpion.png), on the ground after its drop (wild-scorpion-ground.png) and roaming at night,
 * its plates glowing (wild-scorpion-night.png).
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnScorpionTest implements FabricClientGameTest {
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
			ChalkScorpion[] scorpion = new ChalkScorpion[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y).offset(0, 0, 160);
				BlockPos p = at[0];
				// a floor of ochre grit with one patch of grass, and a chalk pillar two wide and ten tall
				for (int x = -14; x <= 14; x++) {
					for (int z = -14; z <= 14; z++) {
						boolean grass = x >= 8 && z >= 8;
						level.setBlock(p.offset(x, -2, z), MistinnBlocks.CHALK_STONE.defaultBlockState(), 2);
						level.setBlock(p.offset(x, -1, z), grass ? Blocks.GRASS_BLOCK.defaultBlockState() : MistinnBlocks.OCHRE_GRIT.defaultBlockState(), 2);
						for (int y = 0; y <= 14; y++) {
							boolean pillar = (x == 0 || x == 1) && (z == 4 || z == 5) && y <= 10;
							level.setBlock(p.offset(x, y, z), pillar ? (y % 3 == 1 ? MistinnBlocks.BANDED_CHALK : MistinnBlocks.CHALK_STONE).defaultBlockState()
								: Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				player.setGameMode(GameType.CREATIVE);
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() - 12.5, Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(40);
			world.getConnection().waitForChunksRender();

			// it comes of itself on grit, not on grass
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos p = at[0];
				RandomSource random = RandomSource.create(1L);
				check(ChalkScorpion.checkSpawnRules(MistinnEntities.CHALK_SCORPION, level, EntitySpawnReason.NATURAL, p.offset(-5, 0, -5), random),
					"a scorpion comes of itself on the spires' grit, by day");
				check(!ChalkScorpion.checkSpawnRules(MistinnEntities.CHALK_SCORPION, level, EntitySpawnReason.NATURAL, p.offset(10, 0, 10), random),
					"not on grass");
				scorpion[0] = MistinnEntities.CHALK_SCORPION.create(level, EntitySpawnReason.EVENT);
				scorpion[0].snapTo(p.getX() - 4.5, Y, p.getZ() - 3.5, 0.0F, 0.0F);
				scorpion[0].setPersistenceRequired();
				level.addFreshEntity(scorpion[0]);
			});

			// set down on the ground, it walks to the pillar and climbs it
			boolean up = false;
			for (int i = 0; i < 900 && !up; i++) {
				context.waitTick();
				up = world.getServer().computeOnServer(server -> scorpion[0].clinging() && scorpion[0].getY() >= at[0].getY() + ChalkScorpion.LOWEST - 0.01
					&& Math.abs(scorpion[0].getY() - scorpion[0].yo) < 1.0E-4);
			}
			check(up, "on the ground with nothing to fight, it climbs a pillar to wait (at y " + world.getServer().computeOnServer(
				server -> scorpion[0].getY() - at[0].getY()) + ", clinging " + world.getServer().computeOnServer(server -> scorpion[0].clinging()) + ")");
			world.getServer().runOnServer(server -> {
				ChalkScorpion s = scorpion[0];
				double height = s.getY() - at[0].getY();
				check(height >= ChalkScorpion.LOWEST && height <= ChalkScorpion.HIGHEST + 0.01, "between two and eight blocks up: " + height);
				check(s.wall() != null && ChalkScorpion.chalk(server.overworld().getBlockState(
					s.blockPosition().relative(s.wall()))), "flat against the chalk");
			});
			picture(context, world, scorpion[0].blockPosition(), "wild-scorpion");

			// a hunter well away is left alone
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				BlockPos p = at[0];
				player.getAbilities().flying = false;
				player.setGameMode(GameType.SURVIVAL);
				player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 4800, 3));
				player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 4800, 1));
				player.teleportTo(server.overworld(), scorpion[0].getX(), Y, p.getZ() - 6.5, Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(60);
			world.getServer().runOnServer(server -> {
				check(scorpion[0].clinging() && !scorpion[0].warning(), "a hunter well away from the pillar is left alone");
			});

			// one who walks under it hears the grit first, then it drops beside them
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.teleportTo(server.overworld(), scorpion[0].getX() + 0.6, Y, scorpion[0].getZ() - 1.8, Set.of(), 180.0F, -40.0F, true);
			});
			boolean warned = false;
			boolean dropped = false;
			for (int i = 0; i < 80 && !dropped; i++) {
				context.waitTick();
				warned |= world.getServer().computeOnServer(server -> scorpion[0].warning());
				dropped = world.getServer().computeOnServer(server -> !scorpion[0].clinging());
			}
			check(warned, "grit falls before it lets go: a moment to look up or step away");
			check(dropped, "a hunter under it is dropped on");
			boolean landed = false;
			for (int i = 0; i < 60 && !landed; i++) {
				context.waitTick();
				landed = world.getServer().computeOnServer(server -> scorpion[0].onGround());
			}
			check(landed, "it lands");
			world.getServer().runOnServer(server -> {
				double near = scorpion[0].distanceTo(player(server));
				check(near < 3.0 && near > 0.4, "beside the hunter, not on them: " + near);
			});
			picture(context, world, scorpion[0].blockPosition(), "wild-scorpion-ground");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.setGameMode(GameType.SURVIVAL);
				player.teleportTo(server.overworld(), scorpion[0].getX() + 1.2, Y, scorpion[0].getZ() - 1.2, Set.of(), 0.0F, 0.0F, true);
			});
			boolean poisoned = false;
			for (int i = 0; i < 400 && !poisoned; i++) {
				context.waitTick();
				poisoned = world.getServer().computeOnServer(server -> player(server).hasEffect(MobEffects.POISON));
			}
			check(poisoned, "it fights on the ground, and its sting poisons");

			// left with nothing to fight, it climbs back up
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.setGameMode(GameType.CREATIVE);
				player.teleportTo(server.overworld(), at[0].getX() + 0.5, Y, at[0].getZ() - 30.5, Set.of(), 0.0F, 0.0F, true);
				scorpion[0].setTarget(null);
			});
			boolean back = false;
			for (int i = 0; i < 900 && !back; i++) {
				context.waitTick();
				back = world.getServer().computeOnServer(server -> scorpion[0].clinging() && scorpion[0].getY() >= at[0].getY() + ChalkScorpion.LOWEST - 0.01);
			}
			check(back, "left with nothing to fight, it climbs back up");

			// struck on the wall, it drops at once
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				scorpion[0].hurtServer(level, level.damageSources().playerAttack(player(server)), 1.0F);
				check(!scorpion[0].clinging(), "struck on the wall, it lets go");
			});

			// by night it comes down off its pillar and roams, and notices a hunter from much further off
			world.getServer().runOnServer(server -> {
				scorpion[0].setTarget(null);
				check(scorpion[0].settle(), "set back on its pillar");
				server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set 18000");
			});
			boolean down = false;
			for (int i = 0; i < 400 && !down; i++) {
				context.waitTick();
				down = world.getServer().computeOnServer(server -> !scorpion[0].clinging() && scorpion[0].onGround());
			}
			check(down, "at night it climbs down off its pillar");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				ChalkScorpion s = scorpion[0];
				check(s.prowling() && s.notices() == ChalkScorpion.PROWL, "and roams the grit, watching far round");
				player.getAbilities().flying = false;
				player.setGameMode(GameType.SURVIVAL);
				player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1200, 4));
				player.teleportTo(server.overworld(), s.getX(), Y, s.getZ() - 14.0, Set.of(), 0.0F, 0.0F, true);
			});
			boolean noticed = false;
			for (int i = 0; i < 200 && !noticed; i++) {
				context.waitTick();
				noticed = world.getServer().computeOnServer(server -> scorpion[0].getTarget() == player(server));
			}
			check(noticed, "a hunter fourteen blocks off at night is noticed");
			world.getServer().runOnServer(server -> scorpion[0].setTarget(null));
			picture(context, world, scorpion[0].blockPosition(), "wild-scorpion-night");
			world.getServer().runOnServer(server -> {
				scorpion[0].setTarget(null);
				server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set 6000");
			});

			// one stocked into old land is set straight onto a pillar; brought down, it leaves bone meal
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos p = at[0];
				ChalkScorpion fresh = MistinnEntities.CHALK_SCORPION.create(level, EntitySpawnReason.CHUNK_GENERATION);
				fresh.snapTo(p.getX() + 3.5, Y, p.getZ() + 1.5, 0.0F, 0.0F);
				check(fresh.settle(), "a scorpion stocked near a pillar finds it");
				check(fresh.clinging() && fresh.getY() >= p.getY() + ChalkScorpion.LOWEST, "and is set straight onto its side");
				fresh.discard();
				BlockPos where = scorpion[0].blockPosition();
				scorpion[0].kill(level);
				List<ItemEntity> items = level.getEntitiesOfClass(ItemEntity.class, new AABB(where).inflate(4.0));
				check(items.stream().anyMatch(e -> e.getItem().is(Items.BONE_MEAL)), "a scorpion brought down leaves bone meal");
			});
		}
	}

	/** A picture from out in front of the pillar, a little above the ground, looking at this spot. */
	private static void picture(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos target, final String name) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.setGameMode(GameType.CREATIVE);
			player.getAbilities().flying = true;
			player.onUpdateAbilities();
			double back = 4.5;
			double eyeY = Y + 1.0 + 1.62;
			float pitch = (float) Math.toDegrees(Math.atan2(eyeY - (target.getY() + 0.3), back));
			player.teleportTo(server.overworld(), target.getX() + 0.5 - back * 0.5, Y + 1.0, target.getZ() + 0.5 - back * 0.87, Set.of(), -30.0F,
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
		System.out.println("[mistinn scorpion] ok: " + what);
	}
}

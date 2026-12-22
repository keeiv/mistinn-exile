package life.shizune.mistinn.test;

import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.client.tide.TideClient;
import life.shizune.mistinn.elite.EliteService;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.tide.TideService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The fog tide: a night weighed as a tide night raises it (the hunter there a witness, their client
 * drawing the fog in, elites twice as likely); creatures walk out of the fog round the hunter, but
 * not with mob spawning turned off; at dawn it ebbs and the witness has come through it.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnTideTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("time set midnight");
			world.getServer().runOnServer(server -> {
				player(server).addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100000, 4, false, false));
				TideService.certain = true;
			});
			context.waitTicks(45);

			// the night was weighed and the tide is up, the hunter there a witness
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(TideService.up(server), "the fog tide is up");
				check(TideService.tide(server).witnesses().contains(player.getUUID()), "the hunter was there when it rose");
				check(player.getAttachedOrElse(TideService.FOG, false), "and is under it");
				ServerLevel level = server.overworld();
				float chance = EliteService.chance(level, level.getRespawnData().pos());
				check(Math.abs(chance - 0.10F) < 1.0E-4F, "elites twice as likely by night: " + chance);
			});
			// a bed is no way through it
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				ServerLevel level = server.overworld();
				BlockPos foot = player.blockPosition().relative(Direction.EAST);
				BlockPos head = foot.relative(Direction.EAST);
				BlockState bed = Blocks.BED.pick(DyeColor.WHITE).defaultBlockState().setValue(AbstractBedBlock.FACING, Direction.EAST);
				level.setBlock(foot, bed, Block.UPDATE_CLIENTS);
				level.setBlock(head, bed.setValue(AbstractBedBlock.PART, BedPart.HEAD), Block.UPDATE_ALL);
				level.removeAttached(TideService.TIDE);
				lieDown(level, player, head);
				check(player.isSleeping(), "on a quiet night a hunter sleeps");
				TideService.raise(level);
				check(!player.isSleeping(), "the tide's bell wakes them");
				lieDown(level, player, head);
				check(!player.isSleeping(), "and nobody sleeps while it is up");
				level.setBlock(head, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
				level.setBlock(foot, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
			});
			context.waitTicks(220);
			check(context.computeOnClient(mc -> TideClient.haze() > 0.9F), "the fog has rolled in on the hunter's screen: " + context.computeOnClient(mc -> TideClient.haze()));
			world.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ ~180 0");
			context.waitTicks(5);
			context.takeScreenshot("mistinn-fog-tide");

			// with mob spawning off nothing walks out of it; with it on, creatures do
			int[] crowd = new int[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				crowd[0] = hostile(level, player(server));
				for (int i = 0; i < 5; i++) {
					TideService.waves(level);
				}
				check(hostile(level, player(server)) == crowd[0], "nothing walks out with mob spawning off");
			});
			world.getServer().runCommand("gamerule spawn_mobs true");
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				int before = hostile(level, player(server));
				for (int i = 0; i < 5; i++) {
					TideService.waves(level);
				}
				int after = hostile(level, player(server));
				check(after > before, "creatures walk out of the fog: " + before + " to " + after);
			});
			world.getServer().runCommand("gamerule spawn_mobs false");

			// dawn: the fog ebbs and the witness has come through
			int[] salt = new int[1];
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				// the achievement's own salt is out of the way
				AchievementService.grant(player, Achievement.TIDE);
				salt[0] = SaltService.get(player);
				player.getStats().setValue(player, Stats.CUSTOM.get(Stats.TIME_SINCE_REST), 90000);
			});
			world.getServer().runCommand("time set day");
			context.waitTicks(45);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(!TideService.up(server), "at dawn the tide is down");
				check(!player.getAttachedOrElse(TideService.FOG, false), "and the hunter is out from under it");
				check(AchievementService.has(player, Achievement.TIDE), "having come through the fog tide");
				check(SaltService.get(player) == salt[0] + TideService.SALT, "with the ebb's salt: " + salt[0] + " to " + SaltService.get(player));
				check(player.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST)) < 1000, "and no sleepless night held against them");
				check(player.getAttachedOrThrow(MistinnAttachments.REST).nights().size() == 1, "and every bell sooner");
				TideService.Tide tide = TideService.tide(server);
				check(!TideService.rested(tide, tide.last() + 1) && TideService.rested(tide, tide.last() + 2), "the night after a tide is a quiet one");
			});
			context.waitTicks(40);
			check(context.computeOnClient(mc -> TideClient.haze() < 0.9F), "and the fog ebbs on screen");
		} finally {
			TideService.certain = false;
		}
	}

	private static void lieDown(final ServerLevel level, final ServerPlayer player, final BlockPos head) {
		level.getBlockState(head).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(head), Direction.UP, head, false));
	}

	/** Hostile creatures within 48 blocks of the hunter. */
	private static int hostile(final ServerLevel level, final ServerPlayer player) {
		return level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48.0), mob -> mob instanceof Enemy && mob.isAlive()).size();
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
	}
}

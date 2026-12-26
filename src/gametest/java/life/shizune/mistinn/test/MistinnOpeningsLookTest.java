package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.enemy.Openings;
import life.shizune.mistinn.enemy.StaggerService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/** What a hunter sees of the three that fall when they are caught open: in the air, dropping, and down. */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnOpeningsLookTest implements FabricClientGameTest {
	private static final Path DIR = Path.of("openings");
	private static final int Y = 200;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("time set 14000");
			world.getServer().runCommand("effect give @a night_vision infinite 0 true");
			int[] ids = new int[3];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos p = player.blockPosition().atY(Y);
				for (BlockPos pos : BlockPos.betweenClosed(p.offset(-16, -1, -6), p.offset(16, -1, 24))) {
					level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
				}
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() + 0.5, Set.of(), 0.0F, -8.0F, true);
				ids[0] = put(level, EntityTypes.PHANTOM, p.offset(5, 5, 10));
				ids[1] = put(level, EntityTypes.BLAZE, p.offset(0, 5, 10));
				ids[2] = put(level, EntityTypes.GHAST, p.offset(-8, 6, 15));
			});
			context.waitTicks(3);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				Mob phantom = (Mob) level.getEntity(ids[0]);
				phantom.getGoalSelector().getAvailableGoals().stream().filter(goal -> goal.getGoal() instanceof Openings.Swoop).forEach(goal -> goal.start());
				phantom.hurtServer(level, player.damageSources().playerAttack(player), 1.0F);
				Mob blaze = (Mob) level.getEntity(ids[1]);
				Snowball snow = new Snowball(level, player, new ItemStack(Items.SNOWBALL));
				blaze.hurtServer(level, player.damageSources().thrown(snow, player), 3.0F);
				Ghast ghast = (Ghast) level.getEntity(ids[2]);
				// as it is when it means to spit: the goal shuts its mouth again when it is broken off
				ghast.getGoalSelector().getAvailableGoals().forEach(goal -> goal.start());
				ghast.setCharging(true);
				ghast.hurtServer(level, player.damageSources().playerAttack(player), 1.0F);
			});
			context.waitTicks(4);
			shot(context, "dropping");
			context.waitTicks(14);
			shot(context, "down");
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				for (String name : List.of("0 the phantom", "1 the blaze", "2 the ghast")) {
					Mob mob = (Mob) level.getEntity(ids[name.charAt(0) - '0']);
					check(StaggerService.staggered(mob) && mob.getY() < Y + 0.1, name.substring(2) + " is down on the ground: " + mob.getY());
				}
			});
			context.waitTicks(80);
			shot(context, "up");
			world.getServer().runOnServer(server -> {
				Mob phantom = (Mob) server.overworld().getEntity(ids[0]);
				check(!StaggerService.staggered(phantom) && phantom.getY() > Y + 0.5, "the phantom flies again: " + phantom.getY());
			});
		}
	}

	private static int put(final ServerLevel level, final EntityType<? extends Mob> type, final BlockPos at) {
		Mob mob = type.create(level, EntitySpawnReason.COMMAND);
		mob.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180.0F, 0.0F);
		mob.setPersistenceRequired();
		level.addFreshEntity(mob);
		return mob.getId();
	}

	private static void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(DIR));
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Mistinn.LOGGER.info("[mistinn openings] ok: {}", what);
	}
}

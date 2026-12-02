package life.shizune.mistinn.test;

import java.util.Set;
import java.util.function.BooleanSupplier;
import life.shizune.mistinn.enemy.NoiseService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * Light gives a hunter away and the dark hides them. At midnight on an open platform, with nothing in hand, the hunter is
 * hidden: a zombie twenty blocks off never sets its sights on them, one ten blocks off does. With a lantern in hand they
 * are no longer hidden, and the zombie twenty blocks off comes for them.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnDarkTest implements FabricClientGameTest {
	private static final int Y = 200;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 18000");
			world.getServer().runCommand("effect give @a minecraft:resistance infinite 4 true");
			BlockPos[] at = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				server.setDifficulty(Difficulty.NORMAL, true);
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y);
				for (int x = -24; x <= 24; x++) {
					for (int z = -4; z <= 4; z++) {
						level.setBlock(at[0].offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
					}
				}
				player.teleportTo(level, at[0].getX() + 0.5, Y, at[0].getZ() + 0.5, Set.of(), -90.0F, 0.0F, true);
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			});
			context.waitTicks(20);
			check(world.getServer().computeOnServer(server -> NoiseService.hidden(player(server))), "at midnight in the open with nothing in hand, the dark hides the hunter");

			Zombie far = zombie(world, at[0], 20);
			context.waitTicks(100);
			check(world.getServer().computeOnServer(server -> far.getTarget() == null), "a zombie twenty blocks off never sets its sights on them");
			Zombie near = zombie(world, at[0], 10);
			check(eventually(context, () -> world.getServer().computeOnServer(server -> near.getTarget() != null), 120), "one ten blocks off does");
			world.getServer().runOnServer(server -> near.discard());

			world.getServer().runOnServer(server -> player(server).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LANTERN)));
			context.waitTicks(2);
			check(!world.getServer().computeOnServer(server -> NoiseService.hidden(player(server))), "a lantern in hand, they are no longer hidden");
			check(world.getServer().computeOnServer(server -> NoiseService.seen(player(server))) > 20.0, "and their light is seen from afar");
			check(eventually(context, () -> world.getServer().computeOnServer(server -> far.getTarget() != null || NoiseService.heard(far) != null), 120),
				"the zombie twenty blocks off comes for them");
			world.getServer().runOnServer(server -> far.discard());
		}
	}

	/** A zombie that stands where it is put, a number of blocks east of a point, looking about for a mark. */
	private static Zombie zombie(final TestSingleplayerContext world, final BlockPos at, final int east) {
		return world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
			zombie.snapTo(at.getX() + east + 0.5, Y, at.getZ() + 0.5, 90.0F, 0.0F);
			zombie.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
			zombie.setPersistenceRequired();
			level.addFreshEntity(zombie);
			return zombie;
		});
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

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn dark] ok: " + what);
	}
}

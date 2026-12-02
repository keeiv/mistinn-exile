package life.shizune.mistinn.test;

import java.util.Set;
import java.util.function.BooleanSupplier;
import life.shizune.mistinn.client.view.Breath;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;

/**
 * Breath in the cold. On a snowy plain the hunter and a villager beside them are seen to breathe, and the zombie beside
 * them is not (the dead do not breathe), nor the iron golem (nothing breathless does); on a warm plain by day no one is.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnBreathTest implements FabricClientGameTest {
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
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 6000");
			Mob[] mobs = new Mob[3];
			BlockPos[] at = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y);
				for (int x = -6; x <= 6; x++) {
					for (int z = -6; z <= 6; z++) {
						level.setBlock(at[0].offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
					}
				}
				player.teleportTo(level, at[0].getX() + 0.5, Y, at[0].getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
				mobs[0] = spawn(level, EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND), at[0].offset(2, 0, 3));
				mobs[1] = spawn(level, EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND), at[0].offset(-2, 0, 3));
				mobs[2] = spawn(level, EntityTypes.IRON_GOLEM.create(level, EntitySpawnReason.COMMAND), at[0].offset(0, 0, 5));
			});
			BlockPos p = at[0];
			biome(context, world, p, "minecraft:snowy_plains");
			context.runOnClient(mc -> Breath.forget());
			check(eventually(context, () -> context.computeOnClient(mc -> Breath.seen(mc.player)), 160), "on a snowy plain the hunter's breath is seen");
			check(eventually(context, () -> context.computeOnClient(mc -> Breath.seen(mc.level.getEntity(mobs[0].getId()))), 160),
				"and the villager's");
			check(!context.computeOnClient(mc -> Breath.seen(mc.level.getEntity(mobs[1].getId()))), "but never the zombie's: the dead do not breathe");
			check(!context.computeOnClient(mc -> Breath.seen(mc.level.getEntity(mobs[2].getId()))), "nor the iron golem's: nothing breathless does");
			check(context.computeOnClient(mc -> mc.level.getEntity(mobs[2].getId()).getType().builtInRegistryHolder().is(Breath.BREATHLESS)),
				"the breathless are named in their own tag");

			biome(context, world, p, "minecraft:plains");
			context.runOnClient(mc -> Breath.forget());
			context.waitTicks(160);
			check(!context.computeOnClient(mc -> Breath.seen(mc.player) || Breath.seen(mc.level.getEntity(mobs[0].getId()))),
				"on a warm plain by day no one's breath is seen");
		}
	}

	private static Mob spawn(final ServerLevel level, final Mob mob, final BlockPos at) {
		mob.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
		mob.setNoAi(true);
		mob.setPersistenceRequired();
		level.addFreshEntity(mob);
		return mob;
	}

	private static void biome(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos p, final String biome) {
		world.getServer().runCommand("fillbiome " + (p.getX() - 16) + " " + (p.getY() - 8) + " " + (p.getZ() - 16) + " " + (p.getX() + 16) + " "
			+ (p.getY() + 8) + " " + (p.getZ() + 16) + " " + biome);
		context.waitTicks(20);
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
		System.out.println("[mistinn breath] ok: " + what);
	}
}

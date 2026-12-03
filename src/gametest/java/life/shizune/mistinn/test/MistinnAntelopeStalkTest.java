package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.terra.JadeAntelope;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * Stalking a herd. A hunter who comes crouched gets within three steps of a wild jade antelope and it grazes on; the same
 * hunter standing up there puts the herd to flight. One fed by hand minds a hunter standing beside it no more.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnAntelopeStalkTest implements FabricClientGameTest {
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
			world.getServer().runCommand("time set 6000");
			context.waitTicks(20);

			// a field of jade turf, the hunter crouched at its edge
			BlockPos[] at = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y).offset(0, 0, 120);
				BlockPos p = at[0];
				for (int x = -10; x <= 50; x++) {
					for (int z = -10; z <= 10; z++) {
						level.setBlock(p.offset(x, -1, z), MistinnBlocks.JADE_TURF.defaultBlockState(), 2);
						for (int y = 0; y <= 4; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				player.setGameMode(GameType.SURVIVAL);
				player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 6000, 4));
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() - 8.5, Set.of(), 0.0F, 10.0F, true);
			});
			context.runOnClient(mc -> mc.options.keyShift.setDown(true));
			context.waitTicks(40);
			JadeAntelope[] herd = new JadeAntelope[3];
			JadeAntelope[] tame = new JadeAntelope[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				for (int i = 0; i < 3; i++) {
					herd[i] = antelope(level, at[0].offset(i * 2, 0, 0));
				}
				tame[0] = antelope(level, at[0].offset(40, 0, 0));
			});
			context.waitTicks(20);

			// crouched, three steps off: it grazes on
			world.getServer().runOnServer(server -> player(server).teleportTo(server.overworld(), herd[0].getX(), Y, herd[0].getZ() - 3.0, Set.of(),
				0.0F, 10.0F, true));
			context.waitTicks(40);
			check(world.getServer().computeOnServer(server -> calm(herd)), "a hunter come crouched within three steps does not put the herd up");

			// standing up there: the herd is off
			context.runOnClient(mc -> mc.options.keyShift.setDown(false));
			boolean off = false;
			for (int i = 0; i < 40 && !off; i++) {
				context.waitTick();
				off = world.getServer().computeOnServer(server -> herd[0].getLastHurtByMob() != null && herd[2].getLastHurtByMob() != null);
			}
			check(off, "standing up there, the hunter puts the whole herd to flight");

			// one fed by hand minds the hunter no more
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(!tame[0].isSettled(), "a wild one is not settled");
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.JADE_GRASS));
				player.teleportTo(server.overworld(), tame[0].getX(), Y, tame[0].getZ() - 2.0, Set.of(), 0.0F, 10.0F, true);
				tame[0].mobInteract(player, InteractionHand.MAIN_HAND);
				check(tame[0].isSettled(), "fed by hand, it is settled");
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			});
			context.waitTicks(40);
			check(world.getServer().computeOnServer(server -> tame[0].getLastHurtByMob() == null), "settled, it stays by a hunter standing beside it");
		}
	}

	private static JadeAntelope antelope(final ServerLevel level, final BlockPos pos) {
		JadeAntelope mob = MistinnEntities.JADE_ANTELOPE.create(level, EntitySpawnReason.COMMAND);
		mob.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
		mob.setPersistenceRequired();
		level.addFreshEntity(mob);
		return mob;
	}

	private static boolean calm(final JadeAntelope[] herd) {
		for (JadeAntelope one : herd) {
			if (one.getLastHurtByMob() != null) {
				return false;
			}
		}
		return true;
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn antelope stalk] ok: " + what);
	}
}

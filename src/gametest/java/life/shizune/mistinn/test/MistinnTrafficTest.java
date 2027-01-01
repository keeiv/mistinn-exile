package life.shizune.mistinn.test;

import java.util.Arrays;
import java.util.Comparator;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * A measure, not a check (run only when named): what the server sends one hunter while they stand still, while they
 * run, and while they fight, the mod's own packets by what they carry and how heavy they are.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnTrafficTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!Arrays.asList(System.getProperty("mistinn.only", "").split(",")).contains(getClass().getSimpleName())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("time set midnight");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.getAbilities().invulnerable = true;
				player.onUpdateAbilities();
				player.getInventory().setItem(0, new ItemStack(Items.IRON_SWORD));
				PacketCount.weigh(server.registryAccess());
			});
			context.waitTicks(200);
			PacketCount.start();
			context.waitTicks(200);
			told("standing", 10);
			PacketCount.start();
			context.getInput().holdKey(options -> options.keyUp);
			context.getInput().holdKey(options -> options.keySprint);
			for (int i = 0; i < 20; i++) {
				context.runOnClient(client -> client.player.setYRot(client.player.getYRot() + 20.0F));
				context.waitTicks(10);
			}
			context.getInput().releaseKey(options -> options.keyUp);
			context.getInput().releaseKey(options -> options.keySprint);
			told("running", 10);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				ServerLevel level = (ServerLevel) player.level();
				for (int i = 0; i < 8; i++) {
					Mob mob = (i % 2 == 0 ? EntityTypes.ZOMBIE : EntityTypes.SKELETON).create(level, EntitySpawnReason.COMMAND);
					Vec3 at = player.position().add(Math.cos(i) * 7.0, 1.0, Math.sin(i) * 7.0);
					mob.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
					mob.setPersistenceRequired();
					level.addFreshEntity(mob);
				}
			});
			PacketCount.start();
			for (int i = 0; i < 30; i++) {
				context.runOnClient(client -> {
					Entity near = client.level.getEntities(client.player, client.player.getBoundingBox().inflate(12.0),
						e -> e instanceof LivingEntity).stream().min(Comparator.comparingDouble(e -> e.distanceTo(client.player))).orElse(null);
					if (near != null) {
						client.player.lookAt(EntityAnchorArgument.Anchor.EYES, near.getEyePosition());
					}
				});
				context.getInput().pressKey(options -> options.keyAttack);
				context.waitTicks(13);
			}
			told("fighting", 20);
		}
	}

	private static void told(final String what, final double seconds) {
		String heaviest = PacketCount.heaviest(16, seconds);
		Mistinn.LOGGER.info("[mistinn traffic] {}: {}", what, PacketCount.stop(12, seconds));
		Mistinn.LOGGER.info("[mistinn traffic] {}: the mod's {}", what, heaviest);
	}
}

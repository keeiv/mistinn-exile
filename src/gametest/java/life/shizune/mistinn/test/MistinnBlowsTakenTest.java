package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.body.Blows;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.client.anim.CameraSwing;
import life.shizune.mistinn.expedition.StationGround;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.team.DownService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * A blow taken, in the view. A light hurt leaves it to vanilla's small tilt; a heavy one throws the view back, and it
 * comes back again a moment later. And a blow's aim is spent with it, whether it lands or not.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnBlowsTakenTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("difficulty normal");
			context.waitTicks(20);
			world.getServer().runOnServer(server -> player(server).setGameMode(GameType.SURVIVAL));
			context.waitTicks(10);

			// a light hurt
			world.getServer().runOnServer(server -> hit(server, 1.0F));
			float light = 0.0F;
			for (int i = 0; i < 6; i++) {
				context.waitTick();
				light = Math.max(light, context.computeOnClient(mc -> CameraSwing.struckLeft()));
			}
			check(light == 0.0F, "a light hurt does not throw the view");
			context.waitTicks(30);

			// a heavy one
			float before = world.getServer().computeOnServer(server -> player(server).getHealth());
			world.getServer().runOnServer(server -> hit(server, 14.0F));
			float heavy = 0.0F;
			for (int i = 0; i < 6 && heavy == 0.0F; i++) {
				context.waitTick();
				heavy = context.computeOnClient(mc -> CameraSwing.struckLeft());
			}
			float after = world.getServer().computeOnServer(server -> player(server).getHealth());
			check(heavy > 0.0F, "a heavy blow throws the view back: " + heavy + " (health " + before + " to " + after + ")");
			context.waitTicks(12);
			check(context.computeOnClient(mc -> CameraSwing.struckLeft()) == 0.0F, "and the view comes back");

			world.getServer().runOnServer(MistinnBlowsTakenTest::aimsSpent);
		}
	}

	/** A blow aimed at the legs that a roll passes, or that strikes a hunter already down, is not still aimed when the next one lands. */
	private static void aimsSpent(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		ServerPlayer player = player(server);
		player.setAttached(MistinnAttachments.STAMINA, StaminaService.max(player));
		BlockPos cell = StationGround.CABLES.getFirst().getFirst();
		level.setBlock(cell, Blocks.STONE.defaultBlockState(), 3);
		player.teleportTo(level, cell.getX() + 0.5, cell.getY() + 1.0, cell.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
		player.setInvulnerableTime(0);
		float before = player.getHealth();
		RollService.request(player, 0.0F);
		check(RollService.dodging(player), "rolling over the line");
		StationGround station = new StationGround();
		long now = level.getGameTime();
		station.surgeNow(0, now - StationGround.SURGE_WARN);
		station.tick(level, now);
		check(player.hasEffect(MobEffects.SLOWNESS) && player.getHealth() == before, "the surge passes under the roll");
		check(BodyService.locate(player, level.damageSources().drown()) != BodyService.Hit.LEGS, "and is not still aimed at the legs after it");

		DownService.knockDown(player);
		player.setInvulnerableTime(0);
		Mob brute = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
		Blows.hurt(level, player, level.damageSources().mobAttack(brute), 2.0F, true);
		check(DownService.isDown(player), "struck from the ground while down");
		DownService.revive(player, null);
		check(BodyService.locate(player, level.damageSources().drown()) != BodyService.Hit.LEGS, "and back up, the next blow is not aimed at the legs");
	}

	private static void hit(final MinecraftServer server, final float amount) {
		ServerLevel level = server.overworld();
		ServerPlayer player = player(server);
		Mob zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
		zombie.setNoAi(true);
		zombie.setPos(player.getX() + 1.5, player.getY(), player.getZ());
		level.addFreshEntity(zombie);
		player.hurtServer(level, level.damageSources().mobAttack(zombie), amount);
		zombie.discard();
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn blows taken] ok: " + what);
	}
}

package life.shizune.mistinn.test;

import java.util.function.BooleanSupplier;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.station.StaffRole;
import life.shizune.mistinn.station.StationHand;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Items;

/**
 * The station's staff at work at their posts: the smith takes up a hammer and strikes in bursts, the quartermaster opens
 * a book and turns its pages, and one called together for an occasion stops.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnStationWorkTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			StationHand[] hands = new StationHand[2];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				BlockPos at = server.getPlayerList().getPlayers().getFirst().blockPosition();
				StaffRole[] roles = {StaffRole.SMITH, StaffRole.QUARTERMASTER};
				for (int i = 0; i < roles.length; i++) {
					StationHand hand = MistinnEntities.STATION_HAND.create(level, EntitySpawnReason.COMMAND);
					hand.setRole(roles[i]);
					hand.snapTo(at.getX() + 3.5 + i * 3, at.getY(), at.getZ() + 3.5, 0.0F, 0.0F);
					level.addFreshEntity(hand);
					hands[i] = hand;
				}
			});
			check(eventually(context, () -> world.getServer().computeOnServer(server -> hands[0].getMainHandItem().is(Items.MACE)), 60),
				"the smith takes up a hammer");
			check(eventually(context, () -> world.getServer().computeOnServer(server -> hands[0].isSwinging()), 120), "and strikes");
			// a picture of the smith at work, from the front: the hammer in hand, the arm going
			world.getServer().runOnServer(server -> {
				net.minecraft.server.level.ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.teleportTo(server.overworld(), hands[0].getX(), hands[0].getY(), hands[0].getZ() + 3.0, java.util.Set.of(), 180.0F, 10.0F, true);
			});
			context.waitTicks(10);
			eventually(context, () -> world.getServer().computeOnServer(server -> hands[0].isSwinging()), 120);
			context.waitTicks(2);
			context.takeScreenshot(net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions.of("station-work").disableCounterPrefix()
				.withDestinationDir(java.nio.file.Path.of("station_work")));
			check(eventually(context, () -> world.getServer().computeOnServer(server -> hands[1].getMainHandItem().is(Items.WRITABLE_BOOK)), 60),
				"the quartermaster opens a book");
			check(eventually(context, () -> world.getServer().computeOnServer(server -> hands[1].isSwinging()), 200), "and turns its pages");
			// called together for an occasion, the work stops
			world.getServer().runOnServer(server -> hands[0].addTag(StationHand.GATHERED));
			context.waitTicks(20);
			boolean struck = false;
			for (int i = 0; i < 120 && !struck; i++) {
				context.waitTick();
				struck = world.getServer().computeOnServer(server -> hands[0].isSwinging());
			}
			check(!struck, "called together, the smith's work stops");
		}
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

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn station work] ok: " + what);
	}
}

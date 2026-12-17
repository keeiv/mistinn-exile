package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.hardship.Ferocity;
import life.shizune.mistinn.path.ApostleChoice;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * 3412 against one who steps out at every wind-up and back in after it, for a minute and a half: between blows the feet are never one
 * steady circle (they stop, shift, come in and go out again), and before long a wind-up is shown that is never thrown,
 * with a true blow soon after it.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnApostleGuileTest implements FabricClientGameTest {
	private static final int TICKS = 1800;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamemode creative @a");
			context.waitTicks(10);
			fight(context, world.getServer());
		}
	}

	private static void fight(final ClientGameTestContext context, final TestServerContext server) {
		server.runOnServer(MistinnApostleGuileTest::sparring);
		ApostleMove last = null;
		int ran = 0;
		int blows = 0;
		int feints = 0;
		int answered = 0;
		int sinceFeint = 1000;
		int walked = 0;
		int stood = 0;
		int turns = 0;
		double side = 0.0;
		double nearest = 99.0;
		double farthest = 0.0;
		Vec3 was = null;
		for (int tick = 0; tick < TICKS; tick++) {
			context.waitTick();
			int into = ran;
			Seen seen = server.computeOnServer(s -> step(s, into));
			sinceFeint++;
			if (seen.move() != last) {
				if (last != null && ApostleChoice.BLOWS.contains(last)) {
					boolean crosses = last == ApostleMove.SPEAR_LUNGE || last == ApostleMove.LEAP_CLEAVE;
					if (!crosses && ran <= last.lock + 1 && ran < ApostleChoice.first(last)) {
						feints++;
						sinceFeint = 0;
						System.out.println("[mistinn apostle guile] shown and not thrown: " + last.id + " at tick " + tick);
					} else if (sinceFeint < 80) {
						answered++;
					}
					blows++;
				}
				last = seen.move();
				ran = 0;
			}
			ran++;
			if (seen.move() == null && was != null && seen.distance() < 8.0) {
				Vec3 went = seen.at().subtract(was);
				walked++;
				stood += went.horizontalDistance() < 0.02 ? 1 : 0;
				double across = went.dot(seen.right());
				if (Math.abs(across) > 0.03) {
					turns += side * across < 0.0 ? 1 : 0;
					side = across;
				}
				nearest = Math.min(nearest, seen.distance());
				farthest = Math.max(farthest, seen.distance());
			}
			was = seen.at();
		}
		System.out.println("[mistinn apostle guile] blows " + blows + ", feints " + feints + ", struck after one " + answered + "; on foot " + walked + " ticks, stood "
			+ stood + ", changed sides " + turns + ", from " + String.format("%.1f to %.1f", nearest, farthest));
		check(blows >= 12, "they keep fighting: " + blows);
		check(feints >= 1 && feints <= blows / 2, "a wind-up is shown and not thrown, now and then: " + feints);
		check(answered >= 1, "and a true blow comes after one: " + answered);
		check(turns >= 6, "they change sides often: " + turns);
		check(farthest - nearest > 1.5, "and come in and go out: " + String.format("%.1f to %.1f", nearest, farthest));
	}

	/** Where they are, which way is across, how far off the hunter is, and the move they are in. */
	private record Seen(ApostleMove move, Vec3 at, Vec3 right, double distance) {
	}

	/** One tick of the hunter: turned to them, a step out whenever a blow begins ({@code into} ticks ago), and back in after it. */
	private static Seen step(final MinecraftServer server, final int into) {
		ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
		RustApostle apostle = server.overworld().getEntitiesOfClass(RustApostle.class, player.getBoundingBox().inflate(64.0)).getFirst();
		Vec3 to = apostle.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
		float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
		ApostleMove move = apostle.move();
		Vec3 at = player.position();
		// a fifth of a block a tick, as a hunter walks
		if (move != null && move.blow()) {
			at = into < 12 ? at.subtract(to.normalize().scale(0.2)) : at;
		} else if (to.length() > 3.4) {
			at = at.add(to.normalize().scale(0.2));
		}
		// (and never off the floor)
		at = new Vec3(Math.clamp(at.x, -20.0, 20.0), at.y, Math.clamp(at.z, -20.0, 20.0));
		player.teleportTo(server.overworld(), at.x, 200.0, at.z, Set.of(), yaw, 0.0F, true);
		player.setHealth(player.getMaxHealth());
		apostle.setHealth(apostle.getMaxHealth());
		Vec3 forward = Vec3.directionFromRotation(0.0F, apostle.getYRot());
		return new Seen(move, apostle.position(), new Vec3(-forward.z, 0.0, forward.x), to.length());
	}

	private static void sparring(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
		for (BlockPos stone : BlockPos.betweenClosed(new BlockPos(-30, 199, -30), new BlockPos(30, 199, 30))) {
			level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
		}
		player.teleportTo(level, 0.5, 200.0, 0.5, Set.of(), 0.0F, 0.0F, true);
		BodyService.restoreAll(player);
		RustApostle apostle = MistinnEntities.RUST_APOSTLE.create(level, EntitySpawnReason.COMMAND);
		check(apostle != null, "one of them can be made");
		apostle.snapTo(0.5, 200.0, 5.5, 180.0F, 0.0F);
		level.addFreshEntity(apostle);
		apostle.spar(player, 1.0F, 0.5F, Ferocity.MADE, null, false);
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn apostle guile] ok: " + what);
	}
}

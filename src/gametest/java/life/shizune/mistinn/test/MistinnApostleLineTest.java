package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import life.shizune.mistinn.hardship.Ferocity;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.ApostleSilk;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * 3412 on the silk as it is seen: each line filmed whole from the side, the body never drawn back along the way it has
 * come, and set down where the server has it.
 */
public final class MistinnApostleLineTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.waitTicks(40);
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("time set 6000");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runOnServer(MistinnApostleLineTest::floor);
			context.waitTicks(20);
			film(context, world, ApostleMove.TOW_IN, 8.5, -1);
			film(context, world, ApostleMove.TOW_ROUND, 6.0, -1);
			film(context, world, ApostleMove.TOW_OUT, 2.6, -1);
			film(context, world, ApostleMove.TOW_FALL, 6.0, -1);
			film(context, world, ApostleMove.TOW_REEL, 8.5, -1);
			film(context, world, ApostleMove.TOW_WHEEL, 5.0, -1);
			film(context, world, ApostleMove.TOW_PASS, 5.5, -1);
			film(context, world, ApostleMove.TOW_IN, 9.0, 14);
			ended(context, world, "brought down in the air", server -> apostle(server).hurtServer(server.overworld(), server.overworld().damageSources().genericKill(), 4000.0F));
			ended(context, world, "left with nobody to go to", server -> server.getPlayerList().getPlayers().getFirst().setGameMode(net.minecraft.world.level.GameType.SPECTATOR));
		}
	}

	/** One line from the bug to the blow after it, or to a blow of the hunter's at tick {@code cut}. */
	private static void film(final ClientGameTestContext context, final TestSingleplayerContext world, final ApostleMove line, final double off, final int cut) {
		world.getServer().runOnServer(server -> place(server, off));
		context.waitTicks(15);
		context.runOnClient(mc -> {
			// whoever is hauled in has to look on for themself: a hunter with another's eyes does not tell the server where they are
			mc.options.setCameraType(line == ApostleMove.TOW_REEL ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
			for (Entity each : mc.level.entitiesForRendering()) {
				if (line != ApostleMove.TOW_REEL && each instanceof ArmorStand) {
					mc.setCameraEntity(each);
				}
			}
			if (!mc.gui.hud.isHidden()) {
				mc.gui.hud.toggle();
			}
		});
		world.getServer().runOnServer(server -> apostle(server).tow.go(line, line.falls() ? line : ApostleMove.CROSS_CUT));
		ApostleSilk.Beat beat = ApostleSilk.beat(line);
		String name = cut < 0 ? line.id : "tow_snapped";
		int last = cut < 0 ? line.falls() ? ApostleSilk.down(line) + (line.sworn() ? 32 : 10) : beat.land() + (line.sworn() ? 32 : 12) : cut + 26;
		Vec3 before = null;
		double most = 0.0;
		double nearest = off;
		double astray = Double.MAX_VALUE;
		StringBuilder trace = new StringBuilder();
		for (int tick = 1; tick <= last; tick++) {
			context.waitTicks(1);
			Vec3 at = context.computeOnClient(mc -> drawn(mc.level.entitiesForRendering()));
			Vec3 player = context.computeOnClient(mc -> mc.player.position());
			if (line == ApostleMove.TOW_IN && cut < 0 && before != null && tick <= beat.land() + 4) {
				most = Math.max(most, at.subtract(player).horizontalDistance() - before.subtract(player).horizontalDistance());
			}
			before = at;
			// how near the line itself brings them; the blow after it steps in as it does from anywhere
			nearest = tick <= beat.land() + 1 ? Math.min(nearest, at.distanceTo(player)) : nearest;
			trace.append(String.format(Locale.ROOT, " %.1f", at.distanceTo(player)));
			if (tick == last - 8) {
				// just set down: what they do next is their own, and is seen a few ticks late as anyone's walk is
				astray = at.distanceTo(world.getServer().computeOnServer(server -> apostle(server).position()));
			}
			if (tick == cut) {
				world.getServer().runOnServer(server -> apostle(server).hurtServer(server.overworld(),
					server.overworld().damageSources().playerAttack(server.getPlayerList().getPlayers().getFirst()), 5.0F));
			}
			if (tick % 2 == 0) {
				context.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "%s_%02d", name, tick)).disableCounterPrefix()
					.withDestinationDir(Path.of("photos", "apostle_line")));
			}
		}
		check(line != ApostleMove.TOW_REEL || nearest > 1.3 && nearest < 3.4, name + " brings the hunter in to the length of a blade: " + nearest + " by" + trace);
		check(most < 0.35, name + " is never drawn going back the way it came: " + most);
		check(astray < 1.5, name + " is seen where it is: " + astray);
		context.runOnClient(mc -> mc.setCameraEntity(mc.player));
	}

	/** A line that comes to nothing on the way: they are seen to fall from there, not to go on to where it led. */
	private static void ended(final ClientGameTestContext context, final TestSingleplayerContext world, final String how, final java.util.function.Consumer<MinecraftServer> what) {
		world.getServer().runOnServer(server -> place(server, 9.0));
		context.waitTicks(15);
		world.getServer().runOnServer(server -> apostle(server).tow.go(ApostleMove.TOW_IN, ApostleMove.CROSS_CUT));
		context.waitTicks(ApostleSilk.beat(ApostleMove.TOW_IN).pull() + 2);
		Vec3 last = world.getServer().computeOnServer(server -> {
			check(apostle(server).isNoGravity(), "on the line when " + how);
			what.accept(server);
			return apostle(server).position();
		});
		double most = 0.0;
		for (int tick = 0; tick < 10; tick++) {
			context.waitTick();
			Vec3 at = context.computeOnClient(mc -> drawn(mc.level.entitiesForRendering()));
			most = tick < 3 ? most : Math.max(most, at.subtract(last).horizontalDistance());
		}
		Vec3 there = world.getServer().computeOnServer(server -> apostle(server).position());
		check(most < there.subtract(last).horizontalDistance() + 1.2, how + ", they are drawn where they fall: " + most + " against " + there.subtract(last).horizontalDistance());
	}

	private static Vec3 drawn(final Iterable<Entity> all) {
		for (Entity each : all) {
			if (each instanceof RustApostle) {
				return each.position();
			}
		}
		throw new AssertionError("failed: there is one of them to be seen");
	}

	private static void floor(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		BlockPos floor = middle(server);
		for (BlockPos stone : BlockPos.betweenClosed(floor.offset(-14, -1, -14), floor.offset(14, -1, 14))) {
			level.setBlockAndUpdate(stone, Blocks.SMOOTH_STONE.defaultBlockState());
		}
		// a still eye to the side, level with them
		ArmorStand eye = EntityTypes.ARMOR_STAND.create(level, EntitySpawnReason.COMMAND);
		eye.setInvisible(true);
		eye.setNoGravity(true);
		eye.snapTo(floor.getX() + 10.5, floor.getY() + 1.6, floor.getZ() + 0.5, 90.0F, -4.0F);
		eye.setYHeadRot(90.0F);
		level.addFreshEntity(eye);
	}

	/** One of them and the hunter this far apart, a new one each time. */
	private static void place(final MinecraftServer server, final double off) {
		ServerLevel level = server.overworld();
		ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
		Vec3 at = Vec3.atBottomCenterOf(middle(server));
		player.teleportTo(level, at.x, at.y, at.z - off / 2.0, Set.of(), 0.0F, 0.0F, true);
		// filmed over and over: none of it may be the end of them
		player.setHealth(player.getMaxHealth());
		player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 1200, 4, false, false));
		level.getEntitiesOfClass(RustApostle.class, player.getBoundingBox().inflate(40.0)).forEach(Entity::discard);
		RustApostle apostle = MistinnEntities.RUST_APOSTLE.create(level, EntitySpawnReason.COMMAND);
		apostle.snapTo(at.x, at.y, at.z + off / 2.0, 180.0F, 0.0F);
		level.addFreshEntity(apostle);
		apostle.spar(player, 1.0F, 0.5F, Ferocity.MADE, null, false);
		apostle.rest(400);
	}

	private static BlockPos middle(final MinecraftServer server) {
		BlockPos spawn = server.overworld().getRespawnData().pos();
		return new BlockPos(spawn.getX(), 200, spawn.getZ());
	}

	private static RustApostle apostle(final MinecraftServer server) {
		return server.overworld().getEntitiesOfClass(RustApostle.class, server.getPlayerList().getPlayers().getFirst().getBoundingBox().inflate(40.0)).getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn line] ok: " + what);
	}
}

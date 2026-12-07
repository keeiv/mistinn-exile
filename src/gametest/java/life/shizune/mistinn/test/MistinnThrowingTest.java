package life.shizune.mistinn.test;

import java.util.List;
import java.util.Set;
import life.shizune.mistinn.client.gear.SmokeRingClient;
import life.shizune.mistinn.cunning.Cunning;
import life.shizune.mistinn.cunning.Tell;
import life.shizune.mistinn.gear.Flashbang;
import life.shizune.mistinn.gear.SmokeRing;
import life.shizune.mistinn.client.anim.ThrowClient;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.tool.ThrowService;
import life.shizune.mistinn.tool.ThrowableToolItem;
import life.shizune.mistinn.tool.ThrownTool;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Throwing as a hunter throws a grenade: let go before the pin is out and nothing leaves the hand; the longer the arm is
 * drawn the faster it flies, and crouched it is lobbed slow; held by the use key it is posed in both views and thrown on
 * letting go. A flashbang and a ring of smoke are each held ready in a way of their own, and the body carries on for a
 * moment after either has left the hand. A ring of smoke hides a hunter in its middle from a creature outside, which loses them sooner or later
 * by how much it has learnt; a flash through the wall is dulled; a creature shields its eyes in its own pose.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnThrowingTest implements FabricClientGameTest {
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
			world.getServer().runCommand("time set noon");
			BlockPos[] floor = new BlockPos[1];
			world.getServer().runOnServer(server -> floor[0] = platform(server));
			context.waitTicks(20);
			world.getConnection().waitForChunksRender();

			smokeDispersal(context, world, floor[0]);
			throwsByHolding(world);
			flashbangHeld(context, world);
			heldByTheKey(context, world);
			smokeHides(context, world, floor[0]);
			flashThroughSmoke(world, floor[0]);
			shieldsItsEyes(context, world, floor[0]);
		} finally {
			Cunning.force(null);
			SmokeRing.forgetAll();
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		}
	}

	private static void throwsByHolding(final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			ItemStack stack = new ItemStack(MistinnItems.FLASHBANG, 4);
			player.setItemInHand(InteractionHand.MAIN_HAND, stack);
			// let go with the pin still in
			MistinnItems.FLASHBANG.releaseUsing(stack, level, player, ThrowableToolItem.HELD - (ThrowableToolItem.READY - 2));
			check(stack.getCount() == 4 && thrown(server).isEmpty(), "let go before the pin is out, nothing is thrown");
			check(!player.getCooldowns().isOnCooldown(stack), "and the next is not held back");

			double quick = throwOnce(server, stack, ThrowableToolItem.READY, false);
			player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(stack));
			double full = throwOnce(server, stack, ThrowableToolItem.FULL + 10, false);
			player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(stack));
			double lob = throwOnce(server, stack, ThrowableToolItem.FULL + 10, true);
			check(stack.getCount() == 1, "each throw takes one: " + stack.getCount());
			check(full > quick + 0.4, "drawn all the way it flies faster: " + quick + " -> " + full);
			check(lob < quick, "a lob is slower than any throw: " + lob);
			player.setShiftKeyDown(false);
		});
	}

	/** Throws one after {@code held} ticks and gives back how fast it left the hand. */
	private static double throwOnce(final MinecraftServer server, final ItemStack stack, final int held, final boolean crouched) {
		ServerPlayer player = player(server);
		player.setShiftKeyDown(crouched);
		player.setPose(crouched ? net.minecraft.world.entity.Pose.CROUCHING : net.minecraft.world.entity.Pose.STANDING);
		thrown(server).forEach(net.minecraft.world.entity.Entity::discard);
		MistinnItems.FLASHBANG.releaseUsing(stack, server.overworld(), player, ThrowableToolItem.HELD - held);
		List<ThrownTool> flying = thrown(server);
		check(flying.size() == 1, "one leaves the hand after " + held + " ticks");
		double speed = flying.getFirst().getDeltaMovement().length();
		flying.getFirst().discard();
		return speed;
	}

	/** The pose the hunter is drawn in now, as their own client has it. */
	private static ThrowClient.Pose pose(final ClientGameTestContext context) {
		return context.computeOnClient(mc -> ThrowClient.sample(mc.player, 0.0F));
	}

	private static void flashbangHeld(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(new ItemStack(MistinnItems.FLASHBANG)));
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.FLASHBANG, 3));
			// up and far, so that it goes off well away
			player.teleportTo(server.overworld(), player.getX(), player.getY(), player.getZ(), Set.of(), 0.0F, -35.0F, true);
		});
		context.waitTicks(5);
		check(pose(context) == null, "nothing in hand is being thrown yet");
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(ThrowableToolItem.READY - 2);
		ThrowClient.Pose ring = pose(context);
		check(ring != null && ring.kind() == ThrowService.Kind.FLASHBANG && !ring.thrown() && ring.drawn() == 0.0F, "held, a flashbang is known for one, its ring not yet out");
		context.takeScreenshot("throw-flash-ring");
		context.waitTicks(ThrowableToolItem.FULL);
		ThrowClient.Pose cocked = pose(context);
		check(cocked != null && cocked.drawn() == 1.0F && !cocked.thrown(), "held on, the arm is all the way back");
		context.takeScreenshot("throw-flash-cocked");
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.waitTicks(2);
		context.takeScreenshot("throw-flash-cocked-behind");
		// from behind: from in front the canister itself flies at the lens
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitTicks(4);
		ThrowClient.Pose after = pose(context);
		check(after != null && after.thrown() && after.kind() == ThrowService.Kind.FLASHBANG, "let go, the body carries on: the eyes are covered");
		context.takeScreenshot("throw-flash-covered");
		int left = world.getServer().computeOnServer(server -> player(server).getMainHandItem().getCount());
		check(left == 2, "and it was thrown: " + left + " left");
		context.waitTicks((int) ThrowClient.FOLLOW + 2);
		check(pose(context) == null, "and then it is over");
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		// the white of it out of the eyes before anything else is looked at
		context.waitTicks(Flashbang.LONGEST + 40);
	}

	private static void heldByTheKey(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(new ItemStack(MistinnItems.RING_SMOKE)));
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.RING_SMOKE, 3));
			player.teleportTo(server.overworld(), player.getX(), player.getY(), player.getZ(), Set.of(), 0.0F, 35.0F, true);
		});
		context.waitTicks(5);
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(3);
		context.takeScreenshot("throw-pin");
		context.waitTicks(ThrowableToolItem.FULL);
		boolean primed = world.getServer().computeOnServer(server -> ThrowableToolItem.primed(player(server)));
		check(primed, "held by the key, the pin comes out");
		ThrowClient.Pose swung = pose(context);
		check(swung != null && swung.kind() == ThrowService.Kind.RING_SMOKE && swung.drawn() == 1.0F, "a ring of smoke is known for one, the arm swung all the way back");
		context.takeScreenshot("throw-drawn");
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
		context.waitTicks(2);
		context.takeScreenshot("throw-drawn-outside");
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.waitTicks(2);
		context.takeScreenshot("throw-drawn-behind");
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitTicks(3);
		ThrowClient.Pose bowled = pose(context);
		check(bowled != null && bowled.thrown() && bowled.kind() == ThrowService.Kind.RING_SMOKE, "let go, the arm comes through underneath");
		context.takeScreenshot("throw-smoke-bowled");
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		int left = world.getServer().computeOnServer(server -> player(server).getMainHandItem().getCount());
		check(left == 2, "let go, it is thrown: " + left + " left");
		context.waitTicks(40);
		int standing = world.getServer().computeOnServer(server -> SmokeRing.standing());
		check(standing >= 1, "and where it lands the smoke rises");
		context.waitTicks(30);
		context.takeScreenshot("smoke-ring");
		world.getServer().runOnServer(server -> SmokeRing.forgetAll());
	}

	private static void smokeHides(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor) {
		Vec3 centre = Vec3.atBottomCenterOf(floor);
		int[] ids = world.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			player.teleportTo(level, centre.x, centre.y, centre.z, Set.of(), 0.0F, 0.0F, true);
			Zombie slow = zombie(level, floor.offset(0, 0, 9));
			Zombie quick = zombie(level, floor.offset(0, 0, -9));
			check(slow.hasLineOfSight(player), "before the smoke a creature sees the hunter");
			return new int[] {slow.getId(), quick.getId()};
		});
		// at the start of its learning a creature lets the hunter go quickly; at its height it keeps hunting longer
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			Cunning.force(1);
			SmokeRing.start(level, centre);
			mob(server, ids[0]).setTarget(player(server));
		});
		context.waitTicks(SmokeRing.RISES + 5);
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			Mob slow = mob(server, ids[0]);
			check(SmokeRing.hides(level, slow.getEyePosition(), player(server).getEyePosition()), "the risen wall stands between them");
			check(!slow.hasLineOfSight(player(server)), "and the creature does not see through it");
		});
		context.waitTicks(SmokeRing.memory(0.0F) + 15);
		world.getServer().runOnServer(server -> {
			check(mob(server, ids[0]).getTarget() == null, "one that has learnt little soon lets the hunter go");
			Cunning.force(Cunning.PEAK);
			mob(server, ids[1]).setTarget(player(server));
		});
		context.waitTicks(SmokeRing.memory(0.0F) + 15);
		world.getServer().runOnServer(server -> {
			check(mob(server, ids[1]).getTarget() == player(server), "one at its height keeps after them longer");
			SmokeRing.forgetAll();
			check(mob(server, ids[1]).hasLineOfSight(player(server)), "and once the smoke is gone it sees again");
			mob(server, ids[0]).discard();
			mob(server, ids[1]).discard();
			Cunning.force(null);
		});
	}

	private static void smokeDispersal(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor) {
		Vec3 centre = Vec3.atBottomCenterOf(floor);
		Vec3 farCentre = centre.add(11.0, 0.0, 0.0);
		Vec3 from = centre.add(-6.0, 1.5, 0.0);
		Vec3 toward = farCentre.add(0.0, 1.5, 0.0);
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			SmokeRing.start(level, farCentre);
			SmokeRing.start(level, centre);
		});
		context.waitTicks(SmokeRing.RISES + 5);
		check(context.computeOnClient(mc -> SmokeRingClient.drawing()) == 2, "the client draws both standing rings");
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			check(!SmokeRing.canDisperse(level, from, toward, 1.0), "a smoke wall beyond the sweep's reach does not invite a strike");
			check(!SmokeRing.disperse(level, from, from.add(1.0, 0.0, 0.0), 18.0), "a sweep ends at its stated endpoint");
			Vec3 corner = centre.add(-6.0, 1.5, 4.0);
			check(!SmokeRing.disperse(level, corner, corner.add(2.0, 0.0, 0.0), 18.0), "passing through the corner of a ring's box misses the smoke");
			check(!SmokeRing.disperse(level, centre.add(0.0, 1.5, 0.0), centre.add(1.0, 1.5, 0.0), 18.0), "a sweep inside the hollow misses the wall");
			BlockPos stone = floor.offset(-5, 1, 0);
			level.setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
			try {
				check(!SmokeRing.disperse(level, from, toward, 18.0), "a solid block stops the sweep before it reaches the smoke");
			} finally {
				level.removeBlock(stone, false);
			}
			check(SmokeRing.canDisperse(level, from, toward, 18.0) && SmokeRing.standing() == 2, "checking the reach leaves the smoke standing");
			check(SmokeRing.disperse(level, from, toward, 18.0), "the sweep reaches the first wall");
			check(!SmokeRing.hides(level, from, centre.add(0.0, 1.5, 0.0)), "the near wall stops hiding the hunter as soon as the sweep lands");
			check(SmokeRing.hides(level, centre.add(5.0, 1.5, 0.0), toward), "the farther wall still hides the hunter");
		});
		context.waitTicks(5);
		check(context.computeOnClient(mc -> SmokeRingClient.drawing()) == 1, "the client stops drawing only the wall that was swept away");
		world.getServer().runOnServer(server -> check(SmokeRing.disperse(server.overworld(), from, toward, 18.0), "the next sweep reaches the farther wall"));
		context.waitTicks(5);
		check(context.computeOnClient(mc -> SmokeRingClient.drawing()) == 0, "the client stops drawing the farther wall after its own sweep");
	}

	private static void flashThroughSmoke(final TestSingleplayerContext world, final BlockPos floor) {
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			Vec3 centre = Vec3.atBottomCenterOf(floor);
			Zombie zombie = zombie(level, floor.offset(0, 0, 7));
			Vec3 light = centre.add(0.0, 0.3, 0.0);
			float clear = Flashbang.strength(level, zombie, light, Flashbang.MOB_REACH);
			SmokeRing.risen(level, centre);
			float dulled = Flashbang.strength(level, zombie, light, Flashbang.MOB_REACH);
			SmokeRing.forgetAll();
			check(clear > 0.0F, "a flash in the open reaches the creature: " + clear);
			check(dulled < clear * (Flashbang.THROUGH_SMOKE + 0.05F), "through the wall of smoke it is dulled: " + clear + " -> " + dulled);
			zombie.discard();
		});
	}

	private static void shieldsItsEyes(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos floor) {
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			player.teleportTo(level, floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5, Set.of(), 0.0F, 10.0F, true);
			Zombie zombie = zombie(level, floor.offset(0, 0, 3));
			zombie.snapTo(zombie.getX(), zombie.getY(), zombie.getZ(), 180.0F, 0.0F);
			zombie.setYHeadRot(180.0F);
			Tell.show(zombie, Tell.COVER, 80, 0.0F);
		});
		context.waitTicks(10);
		context.takeScreenshot("cover-eyes");
	}

	private static List<ThrownTool> thrown(final MinecraftServer server) {
		ServerPlayer player = player(server);
		return server.overworld().getEntitiesOfClass(ThrownTool.class, player.getBoundingBox().inflate(6.0));
	}

	/** A stone floor high up, the hunter on it. */
	private static BlockPos platform(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		ServerPlayer player = player(server);
		BlockPos centre = player.blockPosition().above(40).immutable();
		for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-16, -1, -16), centre.offset(16, -1, 16))) {
			level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
		}
		player.teleportTo(level, centre.getX() + 0.5, centre.getY(), centre.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
		player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100000, 4, false, false));
		return centre;
	}

	private static Zombie zombie(final ServerLevel level, final BlockPos at) {
		Zombie zombie = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
		zombie.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
		zombie.setNoAi(true);
		zombie.setPersistenceRequired();
		level.addFreshEntity(zombie);
		return zombie;
	}

	private static Mob mob(final MinecraftServer server, final int id) {
		return (Mob) server.overworld().getEntity(id);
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

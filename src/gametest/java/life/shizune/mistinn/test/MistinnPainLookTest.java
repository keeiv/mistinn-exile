package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.medical.PainkillerItem;
import life.shizune.mistinn.medical.TreatmentService;
import life.shizune.mistinn.stamina.RollService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * 止疼片, as the hunter sees it: with the head, the chest and every limb gone wrong the view darkens and draws in; numb, it is
 * as open as a whole hunter's, and the roll their own game makes carries them as far.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnPainLookTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!getClass().getSimpleName().equals(System.getProperty("mistinn.only"))) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("difficulty peaceful");
			world.getServer().runOnServer(server -> {
				ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
				BlockPos pos = hunter.blockPosition().above(12).immutable();
				for (BlockPos floor : BlockPos.betweenClosed(pos.offset(-20, -1, -20), pos.offset(20, -1, 20))) {
					hunter.level().setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
				}
				hunter.setGameMode(GameType.SURVIVAL);
				hunter.teleportTo(server.overworld(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), 180.0F, 10.0F, true);
			});
			context.waitTicks(30);
			float whole = view(context);
			double far = roll(context, world);
			context.takeScreenshot("pain-1-whole");

			world.getServer().runOnServer(server -> {
				ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
				BodyService.set(hunter, Body.whole(BodyService.max(hunter)).with(BodyPart.HEAD, 0.0F));
				for (BodyPart part : new BodyPart[] {BodyPart.LEFT_ARM, BodyPart.RIGHT_ARM, BodyPart.LEFT_LEG, BodyPart.RIGHT_LEG}) {
					WoundService.inflict(hunter, part, true, false);
				}
			});
			context.waitTicks(20);
			float hurt = view(context);
			context.takeScreenshot("pain-2-hurt");

			world.getServer().runOnServer(server -> TreatmentService.numb(server.getPlayerList().getPlayers().getFirst(), PainkillerItem.NUMB_TICKS));
			context.waitTicks(20);
			float numb = view(context);
			context.takeScreenshot("pain-3-numb");
			double numbFar = roll(context, world);
			world.getServer().runOnServer(server -> {
				ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
				WoundService.clearAll(hunter);
				BodyService.set(hunter, Body.whole(BodyService.max(hunter)));
			});
			context.waitTicks(20);
			double again = roll(context, world);
			System.out.printf("[mistinn-pain] view whole %.3f hurt %.3f numb %.3f; roll whole %.2f and %.2f, numb %.2f%n", whole, hurt, numb, far, again, numbFar);
			check(hurt < whole - 0.05F, "broken legs draw the view in: " + hurt + " of " + whole);
			check(Math.abs(numb - whole) < 0.01F, "numb, the view is as open as ever: " + numb + " of " + whole);
			check(numbFar > again * 0.95, "and the roll goes as far: " + numbFar + " of " + again);
		}
	}

	/** How open the view is, one being the player's own setting. */
	private static float view(final ClientGameTestContext context) {
		return context.computeOnClient(mc -> mc.player.getFieldOfViewModifier(true, 1.0F));
	}

	/** Rolls with the real key, and how far that went. */
	private static double roll(final ClientGameTestContext context, final TestSingleplayerContext world) {
		net.minecraft.world.phys.Vec3 from = context.computeOnClient(mc -> mc.player.position());
		context.getInput().pressKey(options -> java.util.Arrays.stream(options.keyMappings).filter(key -> key.getName().equals("key.mistinn.roll")).findFirst().orElseThrow());
		context.waitTicks(RollService.ROLL_TICKS + 12);
		double far = context.computeOnClient(mc -> mc.player.position()).subtract(from).horizontalDistance();
		// breath back for the next one
		world.getServer().runOnServer(server -> life.shizune.mistinn.stamina.StaminaService.restore(server.getPlayerList().getPlayers().getFirst(), 100.0F));
		context.waitTicks(RollService.COOLDOWN + 4);
		return far;
	}

	private static void check(final boolean right, final String what) {
		if (!right) {
			throw new AssertionError(what);
		}
	}
}

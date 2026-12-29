package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import life.shizune.mistinn.comrade.Comrade;
import life.shizune.mistinn.comrade.ComradeMove;
import life.shizune.mistinn.comrade.ComradeStage;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What those who come along can do, each by itself on a stage in the sky and seen from the side. Which of it is to be shown
 * is asked for in the environment ({@code COMRADE_ACTS=THROUGH_FIRE,RELAY}; {@code all} for the whole of it), and how many
 * ticks lie between two pictures ({@code COMRADE_STEP}). Not a pass or fail: the pictures are the result.
 */
public final class MistinnComradeStageTest implements FabricClientGameTest {
	private static final Path SHOTS = Path.of("stage-shots");

	/** The eye that sees it goes along beside them. */
	private static void follows(final Minecraft mc, final @Nullable Entity one, final double far) {
		if (one != null) {
			Vec3 at = one.position().add(-far, far > 6.0 ? 0.4 : -0.35, far * 0.5);
			mc.player.snapTo(at.x, at.y, at.z, -116.0F, far > 6.0 ? -12.0F : 8.0F);
			mc.player.setOldPosAndRot();
		}
	}

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		String asked = System.getenv("COMRADE_ACTS");
		String apart = System.getenv("COMRADE_STEP");
		int step = apart == null || apart.isBlank() ? 4 : Integer.parseInt(apart);
		List<ComradeStage.Act> acts = ComradeStage.acts(asked == null || asked.isBlank() ? List.of("HORN_DOWN") : asked.equals("all") ? List.of() : List.of(asked.split(",")));
		context.getInput().resizeWindow(854, 480);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set 6000");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("weather clear");
			Vec3 stage = world.getServer().computeOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos floor = player.blockPosition().above(40);
				for (BlockPos stone : BlockPos.betweenClosed(floor.offset(-14, -1, -14), floor.offset(14, -1, 14))) {
					level.setBlockAndUpdate(stone, Blocks.SMOOTH_STONE.defaultBlockState());
				}
				player.setGameMode(GameType.SPECTATOR);
				return new Vec3(floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5);
			});
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			for (ComradeStage.Act act : acts) {
				// they go toward +z; seen from the side the weapon is on, and a little from in front
				int who = world.getServer().computeOnServer(server -> {
					ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
					double far = act.move().high() || act.move().nominal() > 0.0 ? 8.0 : 5.0;
					player.teleportTo(server.overworld(), stage.x - far, stage.y + 0.9, stage.z + 1.4 + far * 0.45, Set.of(), -115.0F, act.move().high() ? -4.0F : 6.0F, true);
					return ComradeStage.enters(server.overworld(), act, stage, 0.0F).getId();
				});
				context.waitTicks(8);
				world.getServer().runOnServer(server -> ComradeStage.does((Comrade) server.overworld().getEntity(who), act.move()));
				context.waitFor(mc -> mc.level.getEntity(who) instanceof Comrade one && one.move() != null, 20);
				for (int at = 0; at < Math.min(act.move().length, 120) + 8; at += step) {
					int now = at;
					context.waitFor(mc -> mc.level.getEntity(who) instanceof Comrade one && (one.move() == null || mc.level.getGameTime() - one.moveStart() >= now), 200);
					context.runOnClient(mc -> follows(mc, mc.level.getEntity(who), act.move().high() ? 6.5 : act.move().kind == ComradeMove.Kind.SHOW ? 4.6 : 3.2));
					context.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "%s-%03d", act.name(), at)).disableCounterPrefix().withDestinationDir(SHOTS));
					if (context.computeOnClient(mc -> mc.level.getEntity(who) instanceof Comrade one && one.move() == null)) {
						break;
					}
				}
				world.getServer().runOnServer(server -> {
					Entity one = server.overworld().getEntity(who);
					one.discard();
				});
				context.waitTicks(2);
			}
		}
	}
}

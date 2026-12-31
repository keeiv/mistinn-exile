package life.shizune.mistinn.test;

import java.io.IOException;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelArena;
import life.shizune.mistinn.duel.DuelGround;
import life.shizune.mistinn.duel.DuelVillage;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.training.TrainingGround;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.FileUtil;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.DataPackConfig;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelResource;

/**
 * A measure, not a check (run only when named): how long the server stands still while the fire's village and the ground
 * of each head-on fight go up, first on land nobody has been to and again over what then stands. Each says with it one
 * number made of every block there, which must not change when the building of them is only made quicker.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnBuildSpeedTest implements FabricClientGameTest {
	private static final int ROUNDS = 2;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!java.util.Arrays.asList(System.getProperty("mistinn.only", "").split(",")).contains(getClass().getSimpleName())) {
			return;
		}
		context.runOnClient(mc -> {
			try {
				String folder = FileUtil.findAvailableName(mc.getLevelSource().getBaseDir(), "Built", "");
				WorldDataConfiguration config = new WorldDataConfiguration(new DataPackConfig(List.of("vanilla", TrainingGround.PACK_ID, DuelGround.PACK_ID), List.of()),
					WorldDataConfiguration.DEFAULT.enabledFeatures());
				LevelSettings settings = new LevelSettings("Built", GameType.SURVIVAL, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), false, config);
				WorldMode.choose(null);
				mc.createWorldOpenFlows().createFreshLevel(folder, settings, WorldOptions.defaultWithRandomSeed(), WorldPresets::createNormalWorldDimensions, mc.gui.screen());
			} catch (IOException error) {
				throw new AssertionError("no world to build in", error);
			}
		});
		context.waitFor(mc -> mc.player != null && mc.level != null, 2400);
		String saved = context.computeOnClient(mc -> mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).normalize().getFileName().toString());
		all(context, "new land");
		leave(context);
		context.runOnClient(mc -> mc.createWorldOpenFlows().openWorld(saved, () -> { }));
		context.waitFor(mc -> mc.player != null && mc.level != null, 2400);
		all(context, "saved land");
		leave(context);
	}

	private static void all(final ClientGameTestContext context, final String land) {
		MistinnDuelTest.onServer(context, server -> {
			ServerLevel ground = server.getLevel(DuelGround.KEY);
			time(ground, land + ", village", DuelVillage.ORIGIN, 160, () -> DuelVillage.build(ground));
			for (Duel duel : Duel.values()) {
				time(ground, land + ", " + duel.id, duel.origin, 64, () -> DuelArena.build(ground, duel));
			}
			return null;
		});
	}

	private static void leave(final ClientGameTestContext context) {
		IntegratedServer server = context.computeOnClient(Minecraft::getSingleplayerServer);
		context.runOnClient(mc -> {
			mc.level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE);
			mc.disconnectWithSavingScreen();
		});
		context.waitFor(mc -> mc.level == null && !server.getRunningThread().isAlive(), 2400);
		context.setScreen(TitleScreen::new);
	}

	private static void time(final ServerLevel level, final String what, final BlockPos middle, final int reach, final Runnable build) {
		for (int round = 1; round <= ROUNDS; round++) {
			long began = System.nanoTime();
			build.run();
			double took = (System.nanoTime() - began) / 1e6;
			Mistinn.LOGGER.info("[mistinn build] {} round {}: {} ms, blocks {}, as far as {}", what, round, String.format("%.0f", took),
				Long.toHexString(sum(level, middle, reach)), far(level, middle, reach));
		}
	}

	/** How far from the middle the outermost block stands. */
	private static int far(final ServerLevel level, final BlockPos middle, final int reach) {
		int far = 0;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = -reach; x <= reach; x++) {
			for (int z = -reach; z <= reach; z++) {
				int out = Math.max(Math.abs(x), Math.abs(z));
				for (int y = -32; y <= 80 && out > far; y++) {
					if (!level.getBlockState(pos.setWithOffset(middle, x, y, z)).isAir()) {
						far = out;
					}
				}
			}
		}
		return far;
	}

	private static long sum(final ServerLevel level, final BlockPos middle, final int reach) {
		long sum = 0xCBF29CE484222325L;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = middle.getX() - reach; x <= middle.getX() + reach; x++) {
			for (int z = middle.getZ() - reach; z <= middle.getZ() + reach; z++) {
				for (int y = middle.getY() - 32; y <= middle.getY() + 80; y++) {
					BlockState state = level.getBlockState(pos.set(x, y, z));
					sum = (sum ^ Block.getId(state)) * 0x100000001B3L;
				}
			}
		}
		return sum;
	}
}

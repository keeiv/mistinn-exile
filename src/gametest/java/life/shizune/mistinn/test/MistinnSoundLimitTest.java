package life.shizune.mistinn.test;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.fix.VanillaFixes;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/**
 * MC-1538: more sounds at once than vanilla's pool holds. Four hundred looping conduit hums are started together, as a
 * player's own build of conduits, lava and armour stands can start them, and the sounds the engine reports playing are
 * counted. Vanilla held about two hundred and fifty and let the rest fall silent; with the mend every one plays. The
 * engine is then reloaded with the mend switched off, which must bring vanilla's pool back. The run is silent: the
 * sounds play as far as the game can tell, at no volume.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnSoundLimitTest implements FabricClientGameTest {
	private static final int SOUNDS = 400;
	private static final Pattern COUNTS = Pattern.compile("Sounds: (\\d+)/(\\d+)");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamerule spawn_mobs false");
			context.waitTicks(20);

			int[] mended = play(context);
			check(mended[1] >= SOUNDS, "with the mend the pool holds at least " + SOUNDS + " (" + mended[1] + ")");
			check(mended[0] >= SOUNDS, "and all " + SOUNDS + " sounds play at once (" + mended[0] + ")");

			VanillaFixes.set(VanillaFixes.SOUND_LIMIT, false);
			try {
				context.runOnClient(mc -> mc.getSoundManager().reload());
				context.waitTicks(20);
				int[] vanilla = play(context);
				check(vanilla[1] < SOUNDS && vanilla[0] <= vanilla[1],
					"with the mend off, vanilla's pool comes back and the rest fall silent (" + vanilla[0] + " of " + SOUNDS + ", pool " + vanilla[1] + ")");
			} finally {
				VanillaFixes.set(VanillaFixes.SOUND_LIMIT, true);
				context.runOnClient(mc -> mc.getSoundManager().reload());
				context.waitTicks(20);
			}
		}
	}

	/** Starts the sounds together and reads back how many play and how many the pool holds, then stops them. */
	private static int[] play(final ClientGameTestContext context) {
		context.runOnClient(mc -> {
			RandomSource random = RandomSource.create(1538L);
			for (int i = 0; i < SOUNDS; i++) {
				mc.getSoundManager().play(new SimpleSoundInstance(SoundEvents.CONDUIT_AMBIENT.location(), SoundSource.BLOCKS, 1.0F, 1.0F, random,
					true, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true));
			}
		});
		context.waitTicks(10);
		String debug = context.computeOnClient(mc -> mc.getSoundManager().getChannelDebugString());
		Mistinn.LOGGER.info("[mistinn sound limit] {}", debug);
		context.runOnClient(mc -> mc.getSoundManager().stop());
		context.waitTicks(10);
		Matcher counts = COUNTS.matcher(debug);
		check(counts.find(), "the engine reports its sounds: " + debug);
		return new int[] {Integer.parseInt(counts.group(1)), Integer.parseInt(counts.group(2))};
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Mistinn.LOGGER.info("[mistinn sound limit] ok: {}", what);
	}
}

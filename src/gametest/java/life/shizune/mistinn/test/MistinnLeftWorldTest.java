package life.shizune.mistinn.test;

import java.lang.ref.WeakReference;
import java.util.concurrent.locks.LockSupport;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;

/**
 * A world that has been left is let go of: nothing keeps its server, with every level and creature in it, in memory
 * until another world is opened.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnLeftWorldTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		WeakReference<MinecraftServer> left = visit(context);
		for (int i = 0; i < 40 && left.get() != null; i++) {
			context.waitTicks(5);
			System.gc();
			LockSupport.parkNanos(50_000_000L);
		}
		if (left.get() != null) {
			throw new AssertionError("the world was closed and something still holds its server: take a heap dump and look for who");
		}
	}

	/** Plays a moment of a world, dies in it and leaves; in a method of its own, so that nothing here holds the server either. */
	private static WeakReference<MinecraftServer> visit(final ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("give @a minecraft:diamond 3");
			context.waitTicks(40);
			world.getServer().runCommand("kill @a");
			context.waitTicks(40);
			return world.getServer().computeOnServer(WeakReference::new);
		}
	}
}

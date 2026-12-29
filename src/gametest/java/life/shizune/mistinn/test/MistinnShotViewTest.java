package life.shizune.mistinn.test;

import static life.shizune.mistinn.test.MistinnDuelTest.check;

import life.shizune.mistinn.client.duel.DuelClient;
import life.shizune.mistinn.client.duel.DuelCutscene;
import life.shizune.mistinn.client.duel.DuelLoadoutStore;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelLevel;
import life.shizune.mistinn.duel.DuelLoadout;
import life.shizune.mistinn.duel.DuelService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;

/**
 * An opening is drawn from where its own eye is: whatever the world leaves out as out of sight is out of sight of the shot,
 * and not of the hunter who stands somewhere else, looking another way.
 */
public final class MistinnShotViewTest implements FabricClientGameTest {
	/** The shots of the first quarter of a minute: a lamp, bones, the hunter from below, a tail, and the whole ground from above. */
	private static final int LASTS = 300;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.runOnClient(DuelClient::createWorld);
		context.waitFor(mc -> mc.player != null && mc.level != null, 2400);
		DuelBoard.list(context);
		context.waitTicks(20);
		context.runOnClient(mc -> ClientPlayNetworking.send(new DuelLoadout.Payload(DuelLoadoutStore.get().told())));
		context.waitTicks(5);
		MistinnDuelTest.onServer(context, server -> {
			DuelService.pick(server.getPlayerList().getPlayers().getFirst(), Duel.WHITE_DRAGON, DuelLevel.SPAR);
			return null;
		});
		context.waitFor(mc -> DuelCutscene.current() != null && DuelCutscene.current().ticks() > 2, 600);
		int seen = 0;
		int blind = 0;
		while (seen < LASTS) {
			blind += context.computeOnClient(MistinnShotViewTest::sees) ? 0 : 1;
			seen++;
			context.waitTick();
		}
		MistinnDuelTest.closeWorld(context);
		check(blind == 0, "what lies before the shot is drawn on every tick of it: left out on " + blind + " of " + seen);
	}

	/** Whether what is right before the eye counts as in view, all the way out, and what is behind it does not. */
	private static boolean sees(final Minecraft mc) {
		Camera camera = mc.gameRenderer.mainCamera();
		Vector3fc forward = camera.forwardVector();
		Vec3 ahead = new Vec3(forward.x(), forward.y(), forward.z());
		for (double far : new double[] {2.0, 8.0, 24.0, 60.0}) {
			if (!camera.getCullFrustum().isVisible(AABB.ofSize(camera.position().add(ahead.scale(far)), 0.5, 0.5, 0.5))) {
				return false;
			}
		}
		return !camera.getCullFrustum().isVisible(AABB.ofSize(camera.position().subtract(ahead.scale(8.0)), 0.5, 0.5, 0.5));
	}
}

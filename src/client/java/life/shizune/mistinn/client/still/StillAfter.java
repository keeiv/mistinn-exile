package life.shizune.mistinn.client.still;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** One of them came back too. It stands a way off behind the hunter, its back turned, until it is looked at. */
final class StillAfter {
	private static final double OFF = 26.0;
	private static final double NEAR = 12.0;
	/** How near the middle of the view it has to come to be looked at, and for how long. */
	private static final double LOOKED = 0.965;
	private static final int GLANCE = 9;
	private static final int STAYS = 20 * 90;

	private static @Nullable Figure figure;
	private static int ticks;
	private static int seen;

	private StillAfter() {
	}

	static void leave(final Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null) {
			return;
		}
		Vec3 behind = player.position().subtract(Vec3.directionFromRotation(0.0F, player.getYRot() + 24.0F).scale(OFF));
		int ground = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(behind.x), (int) Math.floor(behind.z));
		if (Math.abs(ground - player.getY()) > 12.0 || !mc.level.hasChunkAt(BlockPos.containing(behind))) {
			return;
		}
		Vec3 at = new Vec3(behind.x, ground, behind.z);
		Vec3 away = at.subtract(player.position());
		figure = new Figure(at, (float) Math.toDegrees(Math.atan2(-away.x, away.z)), true, 11);
		ticks = 0;
		seen = 0;
	}

	static void tick(final Minecraft mc) {
		if (figure == null) {
			return;
		}
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null || StillClient.plays() || ++ticks > STAYS || !life.shizune.mistinn.client.ContentLevel.scenes()) {
			gone();
			return;
		}
		figure.keep();
		if (ticks == 1) {
			StillWorld.figures().add(figure);
		}
		Vec3 to = figure.at.add(0.0, 1.2, 0.0).subtract(player.getEyePosition());
		boolean looked = to.normalize().dot(player.getViewVector(1.0F)) > LOOKED;
		seen = looked ? seen + 1 : seen;
		if (seen == 1 && figure.does(Motion.STAND)) {
			// it was about to look round
			figure.begin(Motion.LOOK, 2);
		}
		if (seen > GLANCE || to.length() < NEAR) {
			gone();
		}
	}

	private static void gone() {
		StillWorld.figures().remove(figure);
		figure = null;
	}
}

package life.shizune.mistinn.client.anim;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/**
 * A heavy blow taken is felt in the view: when the local hunter loses a good deal of health in one hit, the view is thrown
 * back and to the side away from it ({@link CameraSwing#struck}), harder the more was lost, and comes back. Light hurts
 * keep only vanilla's small tilt. The hurt is seen by the hurt time starting over; the health it cost may come a tick or
 * two after, so the loss is watched for a few ticks.
 */
public final class BlowsTaken {
	/** How much health one blow must take to throw the view, and how much takes it as far as it goes. */
	public static final float HEAVY = 2.0F;
	private static final float HARDEST = 4.0F;
	/** How many ticks after the hurt starts its cost is waited for. */
	private static final int WATCH = 3;

	private static float lastHealth = -1.0F;
	private static int lastHurt;
	private static float before;
	private static int watching;
	private static float side;

	private BlowsTaken() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(BlowsTaken::tick);
	}

	private static void tick(final Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null || mc.isPaused()) {
			lastHealth = -1.0F;
			return;
		}
		float health = player.getHealth();
		if (lastHealth < 0.0F) {
			lastHealth = health;
		}
		if (player.hurtTime > lastHurt) {
			before = Math.max(lastHealth, health);
			watching = WATCH;
			side = Mth.sin(player.getHurtDir() * Mth.DEG_TO_RAD) >= 0.0F ? 1.0F : -1.0F;
		}
		if (watching > 0) {
			float loss = before - health;
			if (loss >= HEAVY) {
				CameraSwing.struck(Math.min(1.0F, loss / HARDEST), side);
				watching = 0;
			} else {
				watching--;
			}
		}
		lastHurt = player.hurtTime;
		lastHealth = health;
	}
}

package life.shizune.mistinn.client.anim;

import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.living.LivingBeast;
import life.shizune.mistinn.terra.CrystalElder;
import life.shizune.mistinn.terra.GateSentry;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.AABB;

/**
 * The ground shakes under great blows nearby: a gate sentry's fists coming down or its charge meeting a wall, a crown
 * elder driven into stone, a bolt striking the ground close by (a rift's or the sky's), a great beast's roar or stamp or
 * landing (each beast says how hard on which tick of a move, {@link GreatBeast#tremor(int, int)}, and how far it is felt, {@link GreatBeast#felt}). Each is
 * seen by its synced move and how long it has gone on (or the bolt's first tick), so nothing more is sent; the nearer, the harder the view shakes
 * ({@link CameraSwing#tremor}), and not at all past {@link #FELT}.
 */
public final class Tremors {
	/** How far off a blow is felt at all, in blocks. */
	public static final double FELT = 16.0;
	/** The farthest any great beast is felt from. */
	private static final double FELT_MOST = 72.0;
	/** The move and its age each great beast near had when last looked at, so each tick of a move is felt once. */
	private static final Map<GreatBeast, Long> SEEN = new WeakHashMap<>();
	/** The most ticks caught up at once, for a beast just come into sight mid-move. */
	private static final int CATCH_UP = 4;

	private Tremors() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(Tremors::tick);
	}

	private static void tick(final Minecraft mc) {
		if (mc.player == null || mc.level == null || mc.isPaused()) {
			return;
		}
		for (GreatBeast beast : mc.level.getEntitiesOfClass(GreatBeast.class, new AABB(mc.player.blockPosition()).inflate(FELT_MOST), e -> true)) {
			int move = beast.move();
			int age = (int) beast.moveAge(0.0F);
			long was = SEEN.getOrDefault(beast, -1L);
			// every tick of the move since last looked at, from its first if it is new (the move is seen a tick or so late)
			int from = was < 0 ? age : (int) (was >> 32) == move ? (int) was + 1 : 0;
			SEEN.put(beast, (long) move << 32 | age & 0xFFFFFFFFL);
			float strength = 0.0F;
			for (int a = from; move != 0 && a <= age && a - from < CATCH_UP; a++) {
				strength = Math.max(strength, beast.tremor(move, a));
			}
			if (beast instanceof LivingBeast living) {
				strength = Math.max(strength, living.quake());
			}
			if (strength > 0.0F) {
				double felt = Math.min(FELT_MOST, beast.felt());
				double near = 1.0 - Math.max(0.0, beast.distanceTo(mc.player) - 3.0) / (felt - 3.0);
				if (near > 0.0) {
					CameraSwing.tremor((float) (strength * near));
				}
			}
		}
		for (Entity entity : mc.level.getEntities(mc.player, new AABB(mc.player.blockPosition()).inflate(FELT),
			e -> e instanceof GateSentry || e instanceof CrystalElder || e instanceof LightningBolt)) {
			float strength = 0.0F;
			if (entity instanceof GateSentry sentry && sentry.moveAge(0.0F) == 0.0F) {
				strength = sentry.move() == GateSentry.Move.SLAM ? 1.0F : sentry.move() == GateSentry.Move.STUCK ? 0.6F : 0.0F;
			} else if (entity instanceof CrystalElder elder && elder.moveAge(0.0F) == 0.0F && elder.move() == CrystalElder.Move.STUNNED) {
				strength = 1.0F;
			} else if (entity instanceof LightningBolt && entity.tickCount == 1) {
				strength = 0.8F;
			}
			if (strength > 0.0F) {
				double near = 1.0 - Math.max(0.0, entity.distanceTo(mc.player) - 3.0) / (FELT - 3.0);
				if (near > 0.0) {
					CameraSwing.tremor((float) (strength * near));
				}
			}
		}
	}
}

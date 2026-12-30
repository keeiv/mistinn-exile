package life.shizune.mistinn.boss;

import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.IronLimbs;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.grid.QuickUse;
import life.shizune.mistinn.medical.TreatmentService;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.flow.FlowService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * One tick of a hunter as a boss sees them: where they are and how fast they go (blocks per tick, from
 * where they were last seen, since a player's own motion is the client's), which way they face, what they
 * are doing, how much stamina is left, whether both legs are gone, and how far their weapon reaches; whether
 * their feet are off the ground, how far into a swing their arm is (hundredths of the swing; {@link #NO_SWING} when it is still), and how
 * much of their health is left.
 */
public record Observation(long time, Vec3 pos, Vec3 velocity, float yaw, PlayerAction action, float stamina, boolean legsGone, double reach,
	boolean airborne, int swing, float health) {
	/** {@link #swing} while the arm is not swinging. */
	public static final int NO_SWING = -9;
	/** Faster than this, flat, is a sprint; slower than {@link #STILL} is standing. */
	private static final double SPRINTING = 0.2;
	private static final double STILL = 0.02;

	/** A hunter on their feet with a still arm and nothing wrong with them. */
	public Observation(final long time, final Vec3 pos, final Vec3 velocity, final float yaw, final PlayerAction action, final float stamina,
		final boolean legsGone, final double reach) {
		this(time, pos, velocity, yaw, action, stamina, legsGone, reach, false, NO_SWING, 1.0F);
	}

	/** Whether a swing began between {@code last} and this sighting: the arm was still, or was further into an older swing. */
	public boolean swingBegan(final @Nullable Observation last) {
		return this.swing != NO_SWING && (last == null || last.swing == NO_SWING || this.swing < last.swing);
	}

	public static Observation of(final ServerPlayer player, final long time, final @Nullable Observation last) {
		Vec3 pos = player.position();
		Vec3 velocity = last == null || time <= last.time() ? Vec3.ZERO : pos.subtract(last.pos()).scale(1.0 / (time - last.time()));
		Body body = IronLimbs.standing(player);
		return new Observation(time, pos, velocity, player.getYRot(), action(player, velocity), StaminaService.get(player),
			body.destroyed(BodyPart.LEFT_LEG) && body.destroyed(BodyPart.RIGHT_LEG), player.entityInteractionRange(),
			!player.onGround() && !player.isInWater() && !player.onClimbable(), swing(player),
			player.getHealth() / Math.max(1.0F, player.getMaxHealth()));
	}

	/** How far through a swing the arm is, in hundredths: the game's own, or a move of the long sword's, which the game takes for none. */
	private static int swing(final ServerPlayer player) {
		int cutting = FlowService.swinging(player);
		return cutting >= 0 ? cutting : player.isSwinging() ? Math.round(player.getSwingAnimation(0.0F) * 100.0F) : NO_SWING;
	}

	/** Whether they are seeing to themselves, and not to anything else. */
	public static boolean treating(final ServerPlayer player) {
		return TreatmentService.active(player) || QuickUse.eating(player);
	}

	private static PlayerAction action(final ServerPlayer player, final Vec3 velocity) {
		if (RollService.dodging(player)) {
			return PlayerAction.ROLL;
		}
		if (SkytowService.towed(player)) {
			return PlayerAction.TOW;
		}
		if (treating(player)) {
			return PlayerAction.TREAT;
		}
		if (player.isSwinging() || FlowService.swinging(player) >= 0) {
			return PlayerAction.SWING;
		}
		double speed = velocity.horizontalDistance();
		if (speed > SPRINTING || player.isSprinting()) {
			return PlayerAction.SPRINT;
		}
		return speed > STILL ? PlayerAction.WALK : PlayerAction.IDLE;
	}
}

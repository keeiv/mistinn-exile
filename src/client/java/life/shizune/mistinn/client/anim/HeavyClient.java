package life.shizune.mistinn.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.client.flow.FlowClient;
import life.shizune.mistinn.client.combat.OffHandTap;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.WeaponItem;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;
import life.shizune.mistinn.weapon.HeavyNumbers;

/**
 * 蓄力重擊, as drawn: while the use key is held the weapon is drawn back into the branch's charge
 * stance ({@code anim/heavy/<branch>_charge.json}, trembling once full); on letting go the strike
 * ({@code anim/heavy/<branch>.json}) plays from as far into that stance as the weapon was drawn. A charge
 * given up (let go too soon, broken by a guard or a stagger) is let down again. The charge is read from the hunter's
 * item use, which every client sees; the strike starts at once for the hunter who let go and on
 * the server's word for everyone watching.
 */
public final class HeavyClient {
	public static final RenderStateDataKey<Pose> KEY = RenderStateDataKey.create(() -> "Mistinn heavy blow");

	/** Drawing the blow back, bringing it down, or letting it down unstruck. */
	public enum Phase {
		CHARGE, STRIKE, LOWER,
		/** A long sword's move, which is a heavy blow in everything but the charge. */
		FLOW
	}

	/**
	 * One frame of a heavy blow: {@code progress} through the stance (charge share, 0..1) or the
	 * strike, {@code charge} how full the blow is, {@code time} in ticks for the tremble.
	 */
	public record Pose(Phase phase, WeaponStyle style, float progress, float charge, float time, FlowClient.@Nullable Flowing flow) {
		public Pose(final Phase phase, final WeaponStyle style, final float progress, final float charge, final float time) {
			this(phase, style, progress, charge, time, null);
		}
	}

	private record Strike(WeaponStyle style, float charge, long start) {
	}

	/** A weapon drawn back, as it was last seen: how far, and when. */
	private record Drawn(WeaponStyle style, float progress, double at) {
	}

	private static final Map<Integer, Strike> STRIKES = new HashMap<>();
	private static final Map<Integer, Drawn> DRAWN = new HashMap<>();

	/** For the frame sheets only: when set, the local hunter and every mannequin are drawn frozen in this pose. */
	public static @Nullable Pose preview;

	private HeavyClient() {
	}

	public static Clip chargeClip(final WeaponStyle style) {
		return Clip.get("heavy/" + style.id + "_charge");
	}

	public static Clip strikeClip(final WeaponStyle style) {
		return Clip.get("heavy/" + style.id);
	}

	/** This frame of a heavy blow as the whole body makes it; one let go half drawn sets out from as far as it was drawn. */
	public static Blow blow(final Pose pose, final int side) {
		if (pose.flow() != null) {
			return pose.flow().blow(side);
		}
		Clip charge = chargeClip(pose.style());
		float full = charge.number("length", pose.style().chargeTicks);
		if (pose.phase() != Phase.STRIKE) {
			float tick = pose.progress() * full;
			return new Blow(charge, tick, null, 0.0F, 1.0F, Blow.smooth(tick / charge.number("blend_in", 1.5F)), false, tremble(pose), side);
		}
		Clip strike = strikeClip(pose.style());
		float tick = pose.progress() * strike.number("length", strikeTicks(pose.style()));
		boolean part = pose.charge() < 1.0F;
		float taken = part ? Blow.smooth(pose.progress() / (strike.number("contact", 0.3F) * 0.7F)) : 1.0F;
		return new Blow(strike, tick, part ? charge : null, pose.charge() * full, taken, 1.0F, true, 0.0F, side);
	}

	public static int strikeTicks(final WeaponStyle style) {
		return HeavyNumbers.shape(style, null).strikeTicks();
	}

	private static long now() {
		Minecraft mc = Minecraft.getInstance();
		return mc.level == null ? 0L : mc.level.getGameTime();
	}

	/** Someone else let a heavy blow go. */
	public static void received(final HeavyService.HeavyAnimPayload payload) {
		WeaponStyle[] styles = WeaponStyle.values();
		if (payload.style() < 0 || payload.style() >= styles.length) {
			return;
		}
		STRIKES.put(payload.entity(), new Strike(styles[payload.style()], payload.charge(), now()));
	}

	/** This hunter let go after {@code held} ticks: strike at once if the server will. */
	public static void released(final Player player, final int held) {
		WeaponStyle style = WeaponStyle.of(player.getMainHandItem());
		if (style == null) {
			return;
		}
		OffHandTap.released(player, held);
		float charge = HeavyNumbers.charge(player, style, held);
		// the same question the server asks; a roll or slide has already ended the charge on both sides
		if (charge < HeavyService.MIN_CHARGE || !HeavyService.canLetGo(player, player.getMainHandItem())) {
			return;
		}
		STRIKES.put(player.getId(), new Strike(style, charge, now()));
		CameraSwing.heavy(style);
	}

	/** Leaving a world: no strike carries over to whoever has the same id in the next. */
	public static void forgetAll() {
		STRIKES.clear();
		DRAWN.clear();
		preview = null;
	}

	/** Test hook: starts a strike on any entity as if its hunter had let go. */
	public static void strike(final int entity, final WeaponStyle style, final float charge) {
		STRIKES.put(entity, new Strike(style, charge, now()));
	}

	/** The heavy blow this entity is in now, or null. */
	public static @Nullable Pose sample(final Entity entity, final float partial) {
		if (preview != null && (entity == Minecraft.getInstance().player || entity instanceof net.minecraft.world.entity.decoration.Mannequin)) {
			return preview;
		}
		long now = now();
		FlowClient.Flowing flow = FlowClient.sample(entity, partial);
		if (flow != null) {
			return new Pose(Phase.FLOW, WeaponStyle.DRAW, flow.tick() / Math.max(1, flow.move().beat.length()), 1.0F, tremor(now, partial), flow);
		}
		Strike strike = STRIKES.get(entity.getId());
		if (strike != null) {
			float t = (now - strike.start() + partial) / strikeTicks(strike.style());
			if (t >= 0.0F && t < 1.0F) {
				// the local hunter's blow catches a moment in what it meets
				DRAWN.remove(entity.getId());
				float drawn = entity == Minecraft.getInstance().player ? HitStop.progress(t) : t;
				return new Pose(Phase.STRIKE, strike.style(), drawn, strike.charge(), tremor(now, partial));
			}
			if (t >= 1.0F || t < 0.0F) {
				STRIKES.remove(entity.getId());
			}
		}
		if (entity instanceof LivingEntity living && living.isUsingItem() && living.getUseItem().getItem() instanceof WeaponItem) {
			WeaponStyle style = WeaponStyle.of(living.getUseItem());
			if (style != null) {
				float held = living.getTicksUsingItem() + partial;
				float charge = entity instanceof Player player ? HeavyNumbers.charge(player, style, held) : Mth.clamp(held / style.chargeTicks, 0.0F, 1.0F);
				DRAWN.put(entity.getId(), new Drawn(style, charge, now + (double) partial));
				return new Pose(Phase.CHARGE, style, charge, charge, tremor(now, partial));
			}
		}
		return lowered(entity, now, partial);
	}

	/** What is left of a charge given up: the stance run back to rest, sooner the less it was drawn; a blow or another weapon in hand ends it. */
	private static @Nullable Pose lowered(final Entity entity, final long now, final float partial) {
		Drawn drawn = DRAWN.get(entity.getId());
		if (drawn == null) {
			return null;
		}
		float t = (float) (now + (double) partial - drawn.at()) / (4.0F + 5.0F * drawn.progress());
		if (t >= 1.0F || t < -1.0F || !(entity instanceof LivingEntity living) || !living.isAlive() || living.isSwinging() || WeaponStyle.of(living.getMainHandItem()) != drawn.style()) {
			DRAWN.remove(entity.getId());
			return null;
		}
		float c = Math.max(0.0F, t);
		float left = drawn.progress() * (1.0F - c * c * (3.0F - 2.0F * c));
		return new Pose(Phase.LOWER, drawn.style(), left, left, tremor(now, partial));
	}

	/** The clock an arm trembles by: within the day, as a world's whole age is too long a number to tell parts of a tick in. */
	private static float tremor(final long now, final float partial) {
		return now % 24000L + partial;
	}

	/** Seconds of tremble once the charge is full: a few hundredths of a radian. */
	private static float tremble(final Pose pose) {
		if (pose.phase() != Phase.CHARGE || pose.progress() < 1.0F) {
			return 0.0F;
		}
		return Mth.sin(pose.time() * 2.7F) * 0.025F;
	}

	/** Moves the weapon in the game's own hand pass, where the body is not drawn. */
	public static void firstPerson(final Pose pose, final PoseStack stack, final int side) {
		blow(pose, side).firstPerson(stack);
		float shake = tremble(pose);
		if (shake != 0.0F) {
			stack.translate(shake * 0.3F, shake * 0.2F, 0.0F);
		}
	}

	public static void camera(final Pose pose, final int side, final float[] out) {
		blow(pose, side).camera(out);
	}
}

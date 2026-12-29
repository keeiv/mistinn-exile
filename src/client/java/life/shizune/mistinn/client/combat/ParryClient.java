package life.shizune.mistinn.client.combat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.client.anim.Blow;
import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.client.anim.InHand;
import life.shizune.mistinn.client.bow.BowStringClient;
import life.shizune.mistinn.client.move.EarlyPress;
import life.shizune.mistinn.client.move.RollClient;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.ParryService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.jspecify.annotations.Nullable;

/**
 * The client half of the guard: reads the key, raises the weapon at once (the server keeps the
 * guard's time), and keeps every visible hunter's guard for the renderer: the weapon across the
 * body, a snap outward when a blow is parried, a jolt when one is only blocked.
 */
public final class ParryClient {
	/**
	 * A guard as the renderer draws it: what it met, how far up it is (0 to 1), the snap of a blow met (1 fading to 0), how
	 * long it has been up, and how long since it met something (below 0 when it has not), both in ticks.
	 */
	public record Pose(int kind, float weight, float kick, float tick, float since) {
	}

	public static final RenderStateDataKey<Pose> KEY = RenderStateDataKey.create(() -> "mistinn:guard");
	/** Ticks the weapon takes to come up, and to come down again after the guard. */
	private static final float UP = 2.0F;
	private static final float DOWN = 6.0F;
	/** Ticks the snap of a met blow lasts. */
	private static final float SNAP = 5.0F;
	/** Ticks the guard takes to give way to what a met blow does to it. */
	private static final float GIVES = 0.6F;

	private record Anim(int kind, long start, long met) {
		float ticks() {
			return (System.nanoTime() - this.start) / 1.0E9F * 20.0F;
		}
	}

	/** For the guard's pictures in the tests only: when set, everyone is drawn in this guard. */
	public static @Nullable Pose preview;

	private static final Map<Integer, Anim> ANIMS = new HashMap<>();
	/** The guard key, pressed and not yet answered. */
	private static final EarlyPress WANTED = new EarlyPress();
	private static long last = Long.MIN_VALUE / 2;

	private ParryClient() {
	}

	public static @Nullable Pose sample(final int entityId) {
		if (preview != null) {
			return preview;
		}
		Anim anim = ANIMS.get(entityId);
		if (anim == null) {
			return null;
		}
		float ticks = anim.ticks();
		if (ticks >= ParryService.GUARD + DOWN) {
			ANIMS.remove(entityId);
			return null;
		}
		return posed(anim.kind(), ticks, anim.met() == 0L ? -1.0F : (System.nanoTime() - anim.met()) / 1.0E9F * 20.0F);
	}

	/** A guard {@code ticks} after it was raised and {@code since} ticks after it met a blow (below 0 when it has not). */
	public static Pose posed(final int kind, final float ticks, final float since) {
		float weight = ticks < UP ? ticks / UP : ticks < ParryService.GUARD ? 1.0F : 1.0F - (ticks - ParryService.GUARD) / DOWN;
		float kick = since >= 0.0F && since < SNAP ? 1.0F - since / SNAP : 0.0F;
		return new Pose(kind, Mth.clamp(weight, 0.0F, 1.0F), kick, ticks, since);
	}

	/** Called every client tick with the guard key. */
	public static void tick(final Minecraft mc, final KeyMapping key) {
		while (key.consumeClick()) {
			WANTED.press();
		}
		LocalPlayer player = mc.player;
		if (player == null || mc.gui.screen() != null) {
			WANTED.forget();
			return;
		}
		WANTED.tick(() -> raise(player));
	}

	private static EarlyPress.Answer raise(final LocalPlayer player) {
		if (life.shizune.mistinn.enemy.ExecutionService.gripped(player)) {
			// the server knows whether there is still time to throw it off
			ClientPlayNetworking.send(new ParryService.RaisePayload());
			return EarlyPress.Answer.SPENT;
		}
		if (BowStringClient.ease(player)) {
			return EarlyPress.Answer.SPENT;
		}
		EarlyPress.Answer out = InHand.answer();
		if (out != null) {
			return out;
		}
		if (WeaponStyle.of(player.getMainHandItem()) == WeaponStyle.DRAW) {
			return life.shizune.mistinn.client.flow.FlowInput.guard(player);
		}
		if (!StaminaService.applies(player) || WeaponStyle.of(player.getMainHandItem()) == null || player.isPassenger()
			|| life.shizune.mistinn.path.Floored.bound(player)) {
			return EarlyPress.Answer.SPENT;
		}
		if (RollClient.busy() || System.nanoTime() - last < ParryService.COOLDOWN * 50_000_000L) {
			return EarlyPress.Answer.LATER;
		}
		if (!life.shizune.mistinn.body.UsableBody.swings(player)) {
			player.sendOverlayMessage(Component.translatable("message.mistinn.no_arms"));
			return EarlyPress.Answer.SPENT;
		}
		if (!StaminaService.has(player, ParryService.COST)) {
			player.sendOverlayMessage(Component.translatable("message.mistinn.no_stamina"));
			return EarlyPress.Answer.SPENT;
		}
		last = System.nanoTime();
		HeavyService.breakCharge(player);
		ParryService.putDown(player);
		ANIMS.put(player.getId(), new Anim(ParryService.RAISED, System.nanoTime(), 0L));
		ClientPlayNetworking.send(new ParryService.RaisePayload());
		return EarlyPress.Answer.SPENT;
	}

	/** Whether this hunter's own guard is up: until it comes down, a held use key does not raise the shield again. */
	public static boolean guarding(final LocalPlayer player) {
		Anim anim = ANIMS.get(player.getId());
		return anim != null && anim.ticks() < ParryService.GUARD;
	}

	/** The server showed a guard: raised (the player's own, or another hunter's), or what it met. */
	public static void received(final ParryService.GuardPayload payload) {
		Anim existing = ANIMS.get(payload.entity());
		if (payload.kind() == ParryService.RAISED) {
			LocalPlayer self = Minecraft.getInstance().player;
			if (self != null && payload.entity() == self.getId() && System.nanoTime() - last < 2_000_000_000L
				|| existing != null && existing.ticks() < ParryService.GUARD / 2.0F) {
				// the hunter's own guard, already up since the key was pressed
				return;
			}
			ANIMS.put(payload.entity(), new Anim(ParryService.RAISED, System.nanoTime(), 0L));
			return;
		}
		if (payload.kind() == ParryService.PUT_DOWN) {
			if (existing != null && existing.ticks() < ParryService.GUARD) {
				// from as far up as it had come
				float up = Math.min(1.0F, existing.ticks() / UP);
				long ago = (long) ((ParryService.GUARD + (1.0F - up) * DOWN) * 50_000_000L);
				ANIMS.put(payload.entity(), new Anim(existing.kind(), System.nanoTime() - ago, 0L));
			}
			return;
		}
		// a blow met: the guard stays where it is and shows it
		long start = existing != null ? existing.start() : System.nanoTime();
		ANIMS.put(payload.entity(), new Anim(payload.kind(), start, System.nanoTime()));
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null && payload.entity() == player.getId()) {
			life.shizune.mistinn.client.anim.CameraSwing.met(payload.kind() == ParryService.PARRIED);
		}
	}

	public static void forgetAll() {
		ANIMS.clear();
		last = Long.MIN_VALUE / 2;
	}

	/**
	 * Seen from outside, each branch is held up in its own way ({@code anim/guard/<branch>.json}); a blow turned aside
	 * ({@code _parried}) carries the weapon out and the hunter in after it, one only stopped ({@code _blocked}) drives them back.
	 */
	public static @Nullable Blow blow(final Pose pose, final HumanoidRenderState state) {
		WeaponStyle style = WeaponStyle.of(state.getMainHandItemStack());
		if (style == null) {
			return null;
		}
		int side = state.mainArm == HumanoidArm.RIGHT ? 1 : -1;
		Clip held = Clip.get("guard/" + style.id);
		float tick = Math.min(pose.tick(), held.number("length", ParryService.GUARD));
		if (pose.since() < 0.0F) {
			return new Blow(held, tick, null, 0.0F, 1.0F, pose.weight(), false, 0.0F, side);
		}
		Clip met = Clip.get("guard/" + style.id + (pose.kind() == ParryService.PARRIED ? "_parried" : "_blocked"));
		float since = Math.min(pose.since(), met.number("length", SNAP));
		return new Blow(met, since, held, Math.max(0.0F, tick - pose.since()), Math.min(1.0F, since / GIVES), pose.weight(), false, 0.0F, side);
	}

	/**
	 * In one's own view, where the body's arms are drawn: the weapon arm comes up and across in front of the chest, the
	 * other arm, if nothing is in its hand (null when something is), braced behind it: a shield brought up there would hide the
	 * foe. A parry snaps the weapon arm out and up.
	 */
	public static void ownArms(final Pose pose, final ModelPart arm, final @Nullable ModelPart other, final int side) {
		float w = pose.weight();
		float snap = pose.kind() == ParryService.PARRIED ? pose.kick() : -0.4F * pose.kick();
		arm.xRot = Mth.lerp(w, arm.xRot, -1.45F - 0.35F * snap);
		arm.yRot = Mth.lerp(w, arm.yRot, -0.55F * side + 0.25F * side * snap);
		arm.zRot = Mth.lerp(w, arm.zRot, 0.0F);
		if (other != null) {
			other.xRot = Mth.lerp(w, other.xRot, -1.15F);
			other.yRot = Mth.lerp(w, other.yRot, 0.6F * side);
			other.zRot = Mth.lerp(w, other.zRot, 0.0F);
		}
	}

	/** In one's own view: the weapon comes up and lies across the view, edge out; a parry knocks it out and up, a block back. */
	public static void firstPerson(final Pose pose, final PoseStack stack, final int side) {
		float w = pose.weight();
		float snap = pose.kind() == ParryService.PARRIED ? pose.kick() : -0.5F * pose.kick();
		stack.translate(-0.10F * side * w, (-0.04F + 0.05F * snap) * w, (-0.06F * snap) * w);
		stack.rotateDegrees(Axis.YP, -25.0F * side * w);
		stack.rotateDegrees(Axis.ZP, (68.0F + 8.0F * snap) * side * w);
	}
}

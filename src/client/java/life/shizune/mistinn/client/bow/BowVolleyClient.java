package life.shizune.mistinn.client.bow;

import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.client.move.RollClient;
import life.shizune.mistinn.weapon.bow.BowDraw;
import life.shizune.mistinn.weapon.bow.BowLeap;
import life.shizune.mistinn.weapon.bow.BowVolley;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Options;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.jspecify.annotations.Nullable;

/**
 * The client half of three arrows abreast ({@link BowVolley}): it takes the key, and shows every body seen doing it. The
 * bow is thrown over on its side as the other hand rakes the string back, both kick as the arrows go, and the arms come
 * down with the weight of it.
 */
public final class BowVolleyClient {
	/** How far along one is, in ticks. */
	public record Pose(float ticks) {
		/** How far the bow is over on its side: 0 upright, 1 flat. */
		public float over() {
			return ease(this.ticks / 2.2F) * (1.0F - ease((this.ticks - BowVolley.NOCK - 3.0F) / 6.0F));
		}

		/** How far the arms are up. */
		float up() {
			return ease(this.ticks / 1.5F) * (1.0F - ease((this.ticks - BowVolley.NOCK - 4.0F) / (BowVolley.ANIM_TICKS - BowVolley.NOCK - 4.0F)));
		}

		/** The string, as if the bow were drawn for so many ticks. */
		public float drawn() {
			return this.ticks >= BowVolley.NOCK ? 0.0F : BowDraw.ticks(BowVolley.LEAST) * Mth.square(this.ticks / BowVolley.NOCK);
		}

		/** The kick as they go: at once, and gone again in a few ticks. */
		public float kick() {
			float since = this.ticks - BowVolley.NOCK;
			return since < 0.0F ? 0.0F : Mth.clamp(since / 0.7F, 0.0F, 1.0F) * (float) Math.exp(-0.45F * since);
		}

		private static float ease(final float x) {
			float in = Mth.clamp(x, 0.0F, 1.0F);
			return in * in * (3.0F - 2.0F * in);
		}
	}

	public static final RenderStateDataKey<Pose> KEY = RenderStateDataKey.create(() -> "mistinn:bow_volley");
	/** The bow laid over, in radians. */
	public static final float FLAT = 1.25F;
	/** How far across the body the hand on the string starts, how far back it rakes, and how far it flies open. */
	private static final float REACH = 0.62F;
	private static final float RAKE = 0.42F;
	private static final float OPEN = 0.75F;
	private static final float KICK = 0.22F;
	/** For stills only: when 0 or more, every one is drawn frozen at this tick. */
	public static float preview = -1.0F;

	private static final Map<Integer, Long> ANIMS = new HashMap<>();
	private static boolean early;

	private BowVolleyClient() {
	}

	public static @Nullable Pose sample(final int entity) {
		Long start = ANIMS.get(entity);
		if (start == null) {
			return null;
		}
		float ticks = preview >= 0.0F ? preview : (System.nanoTime() - start) / 50_000_000.0F;
		if (ticks >= BowVolley.ANIM_TICKS) {
			ANIMS.remove(entity);
			return null;
		}
		return new Pose(ticks);
	}

	/** Somebody else let three go. */
	public static void received(final BowVolley.ShownPayload payload) {
		ANIMS.put(payload.entity(), System.nanoTime());
	}

	/** Before the keys are read: a press in the very tick the string is let go would be lost. */
	public static void read(final LocalPlayer hunter, final Options options) {
		if (BowDraw.drawing(hunter) && !options.keyUse.isDown()) {
			while (options.keyAttack.consumeClick()) {
				early = true;
			}
		} else if (early) {
			early = false;
			press(hunter);
		}
	}

	/** The attack key with a hunting bow in hand; whether it was meant for this. */
	public static boolean press(final LocalPlayer hunter) {
		if (RollClient.busy() || !BowVolley.takes(hunter)) {
			return false;
		}
		if (BowVolley.able(hunter)) {
			ANIMS.put(hunter.getId(), System.nanoTime());
			hunter.getCooldowns().addCooldown(hunter.getMainHandItem(), BowVolley.NOCK + BowVolley.RECOVERY);
			ClientPlayNetworking.send(new BowVolley.AskPayload());
			BowLeap.loosed(hunter);
		}
		return true;
	}

	/** The arms, held as at a bow drawn: the one with it over on its side, the other raking the string back and flying open. */
	public static void limbs(final Pose volley, final HumanoidModel<?> model, final HumanoidRenderState state) {
		boolean right = state.mainArm == HumanoidArm.RIGHT;
		int side = right ? 1 : -1;
		ModelPart bow = right ? model.rightArm : model.leftArm;
		ModelPart string = right ? model.leftArm : model.rightArm;
		float up = volley.up();
		float level = -Mth.HALF_PI + model.head.xRot;
		float kick = volley.kick();
		float back = Mth.square(Math.min(1.0F, volley.ticks() / BowVolley.NOCK));
		bow.xRot = Mth.lerp(up, bow.xRot, level - KICK * kick);
		bow.yRot = Mth.lerp(up, bow.yRot, model.head.yRot - side * 0.1F);
		bow.zRot = Mth.lerp(up, bow.zRot, side * FLAT * volley.over());
		string.xRot = Mth.lerp(up, string.xRot, level + 0.25F * back + 0.35F * kick);
		string.yRot = Mth.lerp(up, string.yRot, model.head.yRot + side * (REACH - RAKE * back - OPEN * kick));
		string.zRot = Mth.lerp(up, string.zRot, 0.0F);
	}

	/** How far the kick throws the body back over its heels, in degrees. */
	public static float lean(final Pose volley) {
		return -5.0F * volley.kick();
	}
}

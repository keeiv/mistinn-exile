package life.shizune.mistinn.client.wild;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.wild.DozeGoal;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * 夜裡臥下, to look at: a beast goes down on its knees first and then its haunches, folds its legs under it, lays its chin on the
 * ground a little to one side, shuts its eyes and breathes slowly. It gets up haunches first, as cattle do, and quicker.
 */
public final class Dozing {
	/** How far down it is, which side it lays its head to, and its age, for the breathing. */
	public record Doze(float down, float side, float age) {
	}

	private static final RenderStateDataKey<Doze> KEY = RenderStateDataKey.create(() -> "Mistinn sleeping beast");
	private static final float LIES_DOWN = 1.0F / 34.0F;
	private static final float GETS_UP = 1.0F / 18.0F;
	/** Its eyes are shut from here on. */
	private static final float SHUT = 0.85F;
	private static final float GROUND = 24.0F;
	/** How much of a folded leg shows beneath the body, and how thick a leg is, in texels. */
	private static final float SHOWS = 3.0F;

	private static final class Going {
		private float down;
		private float at;

		private Going(final float down, final float at) {
			this.down = down;
			this.at = at;
		}
	}

	private static final Map<LivingEntity, Going> GOING = new WeakHashMap<>();
	private static final Map<Identifier, Boolean> KNOWN = new HashMap<>();

	private Dozing() {
	}

	public static void register() {
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (sleeps(type)) {
				helper.register(lids(renderer));
			}
		});
	}

	private static boolean sleeps(final EntityType<?> type) {
		return type == EntityTypes.COW || type == EntityTypes.SHEEP || type == EntityTypes.PIG || type == EntityTypes.CHICKEN;
	}

	/** Works out how far down this one is, for its render state. */
	public static void extract(final LivingEntity beast, final LivingEntityRenderState state, final float partialTicks) {
		if (!sleeps(beast.getType())) {
			return;
		}
		boolean asleep = DozeGoal.asleep(beast) && !beast.isDeadOrDying();
		float now = beast.tickCount + partialTicks;
		Going going = GOING.get(beast);
		if (going == null) {
			if (!asleep) {
				state.setData(KEY, null);
				return;
			}
			// already asleep when it came into sight, unless it has been in sight for a while
			going = new Going(beast.tickCount < 10 ? 1.0F : 0.0F, now);
			GOING.put(beast, going);
		}
		float since = Mth.clamp(now - going.at, 0.0F, 5.0F);
		going.at = now;
		going.down = Mth.clamp(going.down + (asleep ? LIES_DOWN : -GETS_UP) * since, 0.0F, 1.0F);
		if (going.down <= 0.0F && !asleep) {
			GOING.remove(beast);
			state.setData(KEY, null);
			return;
		}
		state.setData(KEY, new Doze(going.down, (beast.getId() & 1) == 0 ? 1.0F : -1.0F, now));
	}

	/** Whether this one's eyes are shut. */
	public static boolean shut(final LivingEntity beast) {
		Going going = GOING.get(beast);
		return going != null && going.down > SHUT;
	}

	private static float ease(final float from, final float to, final float t) {
		float part = Mth.clamp((t - from) / (to - from), 0.0F, 1.0F);
		return part * part * (3.0F - 2.0F * part);
	}

	/** Lays a posed four-legged model down as far as its state says. */
	public static void fold(final ModelPart root, final LivingEntityRenderState state) {
		Doze doze = state.getData(KEY);
		if (doze == null || !root.hasChild("right_front_leg")) {
			return;
		}
		float fore = ease(0.0F, 0.6F, doze.down());
		float hind = ease(0.35F, 1.0F, doze.down());
		float front = root.getChild("right_front_leg").getInitialPose().z();
		float back = root.getChild("right_hind_leg").getInitialPose().z();
		float room = (back - front) * 0.5F - 0.1F;
		float foreDrop = leg(root.getChild("right_front_leg"), fore, room, 1.0F);
		leg(root.getChild("left_front_leg"), fore, room, 1.0F);
		float hindDrop = leg(root.getChild("right_hind_leg"), hind, room, -1.0F);
		leg(root.getChild("left_hind_leg"), hind, room, -1.0F);
		float breath = Mth.sin(doze.age() * 0.075F) * doze.down();
		ModelPart body = root.getChild("body");
		float pitch = (float) Math.atan2(foreDrop - hindDrop, back - front);
		body.y += Mth.lerp((body.z - front) / (back - front), foreDrop, hindDrop);
		body.xRot += pitch;
		// the chest rises: up is the body's own back to front in the grown ones, whose bodies are laid over
		if (Math.abs(body.getInitialPose().xRot()) > 1.0F) {
			body.zScale *= 1.0F + 0.018F * breath;
		} else {
			body.yScale *= 1.0F + 0.018F * breath;
		}
		ModelPart head = root.getChild("head");
		float laid = ease(0.45F, 1.0F, doze.down());
		float chin = chin(head);
		float along = Mth.lerp(ease(0.0F, 0.6F, doze.down()), head.y, head.y + foreDrop + (front - head.z) * Mth.sin(pitch));
		head.y = Mth.lerp(laid, along, GROUND - 0.4F - chin - 0.25F * Math.max(0.0F, breath));
		head.x += doze.side() * 1.2F * laid;
		head.xRot = Mth.lerp(laid, head.xRot, 0.06F);
		head.yRot = Mth.lerp(laid, head.yRot, doze.side() * 0.42F);
		head.zRot += doze.side() * 0.07F * laid;
	}

	/** Folds one leg, forward or back, its foot kept to the ground as the body comes down over it; returns how far that has come. */
	private static float leg(final ModelPart leg, final float down, final float room, final float turn) {
		if (down <= 0.0F) {
			return 0.0F;
		}
		float full = GROUND - leg.getInitialPose().y();
		float shorter = Mth.lerp(down, 1.0F, Math.min(1.0F, room / full));
		float drop = Math.max(0.0F, full - SHOWS) * down;
		float bent = (float) Math.acos(Mth.clamp((full - drop) / (full * shorter), 0.0F, 1.0F));
		leg.y += Math.max(0.0F, full - 2.0F) * down;
		leg.xRot = turn * Mth.lerp(down * down * down, bent, Mth.HALF_PI);
		leg.yScale = shorter;
		// clear of the body's side, which it would else share
		leg.x += Math.signum(leg.x) * 0.35F * down;
		return drop;
	}

	/** Sits a posed hen down on her feet, her head drawn in. */
	public static void roost(final ModelPart root, final LivingEntityRenderState state) {
		Doze doze = state.getData(KEY);
		if (doze == null || !root.hasChild("right_leg")) {
			return;
		}
		float down = ease(0.0F, 0.8F, doze.down());
		ModelPart leg = root.getChild("right_leg");
		float drop = (GROUND - leg.getInitialPose().y() - 0.6F) * down;
		for (String name : new String[] {"head", "body", "right_wing", "left_wing"}) {
			if (root.hasChild(name)) {
				root.getChild(name).y += drop - 0.12F * Math.max(0.0F, Mth.sin(doze.age() * 0.11F)) * down;
			}
		}
		for (String name : new String[] {"right_leg", "left_leg"}) {
			ModelPart foot = root.getChild(name);
			foot.y += drop;
			foot.yScale = 1.0F - 0.88F * down;
			foot.xRot = 0.0F;
		}
		if (root.hasChild("head")) {
			ModelPart head = root.getChild("head");
			float laid = ease(0.5F, 1.0F, doze.down());
			head.y += 1.6F * laid;
			head.z += 1.2F * laid;
			head.xRot = Mth.lerp(laid, head.xRot, 0.3F);
			head.yRot = Mth.lerp(laid, head.yRot, doze.side() * 0.5F);
		}
	}

	/** How far below its joint a head reaches. */
	private static float chin(final ModelPart head) {
		float[] low = {0.0F};
		head.visit(new PoseStack(), (pose, path, index, cube) -> {
			if (path.isEmpty()) {
				low[0] = Math.max(low[0], cube.maxY);
			}
		});
		return low[0];
	}

	@SuppressWarnings("unchecked")
	private static <S extends LivingEntityRenderState, M extends EntityModel<S>> RenderLayer<S, M> lids(final LivingEntityRenderer<?, ?, ?> renderer) {
		LivingEntityRenderer<?, S, M> own = (LivingEntityRenderer<?, S, M>) renderer;
		return new Lids<>(own, own);
	}

	/** Its shut eyes, over whichever of its kind's coats it wears; a coat they were not drawn for keeps its eyes open. */
	private static final class Lids<S extends LivingEntityRenderState, M extends EntityModel<S>> extends RenderLayer<S, M> {
		private final LivingEntityRenderer<?, S, M> renderer;

		private Lids(final RenderLayerParent<S, M> parent, final LivingEntityRenderer<?, S, M> renderer) {
			super(parent);
			this.renderer = renderer;
		}

		private static @Nullable Identifier over(final Identifier coat) {
			String path = coat.getPath();
			Identifier lids = Mistinn.id("textures/entity/lids/" + path.substring(path.lastIndexOf('/') + 1));
			return KNOWN.computeIfAbsent(lids, id -> Minecraft.getInstance().getResourceManager().getResource(id).isPresent()) ? lids : null;
		}

		@Override
		public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int light, final S state, final float yRot, final float xRot) {
			Doze doze = state.getData(KEY);
			if (doze == null || doze.down() <= SHUT || state.isInvisible) {
				return;
			}
			Identifier lids = over(this.renderer.getTextureLocation(state));
			if (lids != null) {
				collector.order(1).submitModel(this.getParentModel(), state, poseStack, RenderTypes.entityCutout(lids), light, LivingEntityRenderer.getOverlayCoords(state, 0.0F),
					-1, null, state.outlineColor);
			}
		}
	}
}

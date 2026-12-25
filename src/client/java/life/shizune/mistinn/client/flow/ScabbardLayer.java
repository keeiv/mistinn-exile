package life.shizune.mistinn.client.flow;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.Blow;
import life.shizune.mistinn.client.anim.Carry;
import life.shizune.mistinn.client.anim.Grasp;
import life.shizune.mistinn.client.anim.HeavyClient;
import life.shizune.mistinn.client.duel.DuelDraw;
import life.shizune.mistinn.client.duel.DuelStage;
import life.shizune.mistinn.client.skytow.SkytowPose;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import life.shizune.mistinn.weapon.Weapons;
import life.shizune.mistinn.weapon.flow.Scabbards;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * 刀鞘: the long sword's scabbard, hung edge up at the hip away from the hand that draws, for as long as the sword is carried.
 * Empty while the blade is out; the hilt stands at its mouth when it is home.
 */
public final class ScabbardLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	/** A scabbard worn: whose metal, whether the blade is in it, how far it is brought round for the hand, and how far the hunter's step has it swinging. */
	public record Worn(WeaponMaterial material, boolean full, float ready, float sway) {
	}

	public static final RenderStateDataKey<Worn> KEY = RenderStateDataKey.create(() -> "mistinn:scabbard");

	/** The size of a pixel of it, in the body's own pixels: as long as the blade that goes in. */
	private static final float PIXEL = 0.84F / 16.0F;
	/** Where its mouth is on the body, in blocks: out from the spine, down from the neck, before the hip. */
	private static final float OUT = 4.9F / 16.0F;
	private static final float DOWN = 10.4F / 16.0F;
	private static final float FRONT = -2.6F / 16.0F;
	/** How far below level it points behind the hunter, and how far out from them, in degrees. */
	private static final float TILT = 24.0F;
	private static final float SPLAY = 6.0F;
	/** The same, brought round before the hip with the hilt where the hand can reach it. */
	private static final float OUT_READY = 3.0F / 16.0F;
	private static final float DOWN_READY = 9.6F / 16.0F;
	private static final float FRONT_READY = -4.6F / 16.0F;
	private static final float TILT_READY = 10.0F;
	private static final float SPLAY_READY = 50.0F;
	/** How far down the crouched body's hips are from the standing one's. */
	private static final float STOOP = 1.0F / 16.0F;
	/** The scabbard bends with the blade: so many lengths of it, each turned a little from the last. */
	private static final int PIECES = 6;
	private static final int LONG = 24;
	private static final float BEND = 2.2F;
	private static final float SHEET = 32.0F;

	public ScabbardLayer(final RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	/** The scabbard this body wears in this frame, or null. The state must have the rest of the body in it already. */
	public static @Nullable Worn worn(final LivingEntity entity, final AvatarRenderState state) {
		DuelStage.Pose staged = state.getData(DuelStage.KEY);
		ItemStack sword = staged == null ? entity.getMainHandItem() : DuelDraw.weapon(entity);
		Weapons.Profile profile = Weapons.profile(sword);
		if (profile == null || profile.style() != WeaponStyle.DRAW || profile.material() == null) {
			return null;
		}
		HeavyClient.Pose pose = state.getData(HeavyClient.KEY);
		boolean full = staged != null ? !staged.blade() : pose != null && FlowClient.sheathed(pose.flow()) || Carry.reaching(state)
			|| Grasp.stowed(state) || state.getData(SkytowPose.KEY) != null && state.rightHandItemState.isEmpty();
		float sway = Mth.sin(state.walkAnimationPos * 0.6662F - 0.5F) * Math.min(1.0F, state.walkAnimationSpeed);
		Blow blow = Blow.of(state);
		float ready = blow != null ? blow.scabbard() : Carry.scabbard(state);
		WeaponMaterial scabbard = entity instanceof Player hunter ? Scabbards.metal(hunter) : profile.material();
		if (scabbard == null) {
			return null;
		}
		return new Worn(scabbard, full, ready, staged != null ? 0.0F : sway * (1.0F - ready));
	}

	@Override
	public void submit(final PoseStack pose, final SubmitNodeCollector collector, final int light, final AvatarRenderState state, final float yRot, final float xRot) {
		Worn worn = state.getData(KEY);
		if (worn == null || state.isInvisible) {
			return;
		}
		int side = state.mainArm == HumanoidArm.RIGHT ? 1 : -1;
		pose.pushPose();
		this.getParentModel().body.translateAndRotate(pose);
		float ready = worn.ready();
		pose.translate(side * Mth.lerp(ready, OUT, OUT_READY), Mth.lerp(ready, DOWN, DOWN_READY) + (state.isCrouching ? STOOP : 0.0F), Mth.lerp(ready, FRONT, FRONT_READY));
		// from here y runs along it to its foot, x is out from the hunter and z is its back, the blade's edge being up
		pose.rotateDegrees(Axis.YP, side * Mth.lerp(ready, SPLAY, SPLAY_READY));
		pose.rotateDegrees(Axis.XP, 90.0F - Mth.lerp(ready, TILT, TILT_READY) + 5.0F * worn.sway() - 3.0F * Math.abs(worn.sway()));
		pose.scale(PIXEL, PIXEL, PIXEL);
		collector.submitCustomGeometry(pose, RenderTypes.entityCutout(Mistinn.id("textures/entity/sheath/" + worn.material().prefix + "_longsword_sheath.png")),
			(at, buffer) -> draw(new Sheet(at, buffer, light, side), worn.full()));
		pose.popPose();
	}

	/** What it is drawn with: every face goes on the same sheet. */
	private record Sheet(PoseStack.Pose pose, VertexConsumer buffer, int light, int side) {
		/** One face: its corners in turn from the upper left, and its place on the sheet. */
		void face(final float[][] corners, final float u, final float v, final float w, final float h, final float nx, final float ny, final float nz) {
			float[][] uv = {{u, v}, {u, v + h}, {u + w, v + h}, {u + w, v}};
			for (int i = 0; i < corners.length; i++) {
				float[] at = corners[i];
				this.buffer.addVertex(this.pose, this.side * at[0], at[1], at[2]).setColor(-1).setUv(uv[i][0] / SHEET, uv[i][1] / SHEET)
					.setOverlay(OverlayTexture.NO_OVERLAY).setLight(this.light).setNormal(this.pose, this.side * nx, ny, nz);
			}
		}
	}

	/** Where the line of the scabbard has got to: along it, across it, and the way it runs there. */
	private record Line(float y, float z, float turn) {
		Line on(final float far) {
			return new Line(this.y + Mth.cos(this.turn) * far, this.z + Mth.sin(this.turn) * far, this.turn);
		}

		float[] at(final float x, final float across) {
			return new float[] {x, this.y - Mth.sin(this.turn) * across, this.z + Mth.cos(this.turn) * across};
		}
	}

	private static void draw(final Sheet sheet, final boolean full) {
		float bend = BEND * Mth.DEG_TO_RAD;
		// it sets out turned back by half of what it bends in all, so that it bows evenly about its middle
		Line from = new Line(0.0F, 0.0F, -bend * (PIECES - 1) / 2.0F);
		float w = 1.0F;
		float e = 1.5F;
		// its mouth, seen when nothing is in it
		sheet.face(new float[][] {from.at(w, -e), from.at(-w, -e), from.at(-w, e), from.at(w, e)}, 3.0F, 24.0F, 3.0F, 2.0F, 0.0F, -1.0F, 0.0F);
		if (full) {
			hilt(sheet, from);
		}
		float each = (float) LONG / PIECES;
		for (int i = 0; i < PIECES; i++) {
			Line to = from.on(each);
			float v = i * each;
			sheet.face(new float[][] {from.at(w, -e), to.at(w, -e), to.at(w, e), from.at(w, e)}, 0.0F, v, 3.0F, each, 1.0F, 0.0F, 0.0F);
			sheet.face(new float[][] {from.at(-w, -e), to.at(-w, -e), to.at(-w, e), from.at(-w, e)}, 3.0F, v, 3.0F, each, -1.0F, 0.0F, 0.0F);
			sheet.face(new float[][] {from.at(-w, -e), to.at(-w, -e), to.at(w, -e), from.at(w, -e)}, 6.0F, v, 2.0F, each, 0.0F, 0.0F, -1.0F);
			sheet.face(new float[][] {from.at(-w, e), to.at(-w, e), to.at(w, e), from.at(w, e)}, 8.0F, v, 2.0F, each, 0.0F, 0.0F, 1.0F);
			from = new Line(to.y(), to.z(), to.turn() + bend);
		}
		sheet.face(new float[][] {from.at(w, -e), from.at(-w, -e), from.at(-w, e), from.at(w, e)}, 0.0F, 24.0F, 3.0F, 2.0F, 0.0F, 1.0F, 0.0F);
		cord(sheet);
	}

	/** The cord it hangs by, on its outer face, a third of the way down. */
	private static void cord(final Sheet sheet) {
		float x = 1.15F;
		sheet.face(new float[][] {{x, 4.0F, -2.0F}, {x, 12.0F, -2.0F}, {x, 12.0F, 2.0F}, {x, 4.0F, 2.0F}}, 12.0F, 0.0F, 4.0F, 8.0F, 1.0F, 0.0F, 0.0F);
	}

	/** The guard at the mouth and the grip out before it. */
	private static void hilt(final Sheet sheet, final Line mouth) {
		Line guard = mouth.on(-1.0F);
		float g = 2.0F;
		sheet.face(new float[][] {guard.at(g, -g), guard.at(-g, -g), guard.at(-g, g), guard.at(g, g)}, 16.0F, 8.0F, 4.0F, 4.0F, 0.0F, -1.0F, 0.0F);
		sheet.face(new float[][] {mouth.at(g, -g), mouth.at(-g, -g), mouth.at(-g, g), mouth.at(g, g)}, 20.0F, 8.0F, 4.0F, 4.0F, 0.0F, 1.0F, 0.0F);
		box(sheet, guard, mouth, g, 16.0F, 12.0F, 4.0F, 1.0F, 0.0F);
		Line end = guard.on(-8.0F);
		box(sheet, end, guard, 1.0F, 16.0F, 0.0F, 2.0F, 8.0F, 2.0F);
		sheet.face(new float[][] {end.at(1.0F, -1.0F), end.at(-1.0F, -1.0F), end.at(-1.0F, 1.0F), end.at(1.0F, 1.0F)}, 24.0F, 0.0F, 2.0F, 2.0F, 0.0F, -1.0F, 0.0F);
	}

	/** Four sides of a square length, each {@code next} further along the sheet than the last. */
	private static void box(final Sheet sheet, final Line a, final Line b, final float r, final float u, final float v, final float w, final float h, final float next) {
		sheet.face(new float[][] {a.at(r, -r), b.at(r, -r), b.at(r, r), a.at(r, r)}, u, v, w, h, 1.0F, 0.0F, 0.0F);
		sheet.face(new float[][] {a.at(-r, -r), b.at(-r, -r), b.at(-r, r), a.at(-r, r)}, u + next, v, w, h, -1.0F, 0.0F, 0.0F);
		sheet.face(new float[][] {a.at(-r, -r), b.at(-r, -r), b.at(r, -r), a.at(r, -r)}, u + next * 2.0F, v, w, h, 0.0F, 0.0F, -1.0F);
		sheet.face(new float[][] {a.at(-r, r), b.at(-r, r), b.at(r, r), a.at(r, r)}, u + next * 3.0F, v, w, h, 0.0F, 0.0F, 1.0F);
	}
}

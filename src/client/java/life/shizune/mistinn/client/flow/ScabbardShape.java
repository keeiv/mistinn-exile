package life.shizune.mistinn.client.flow;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.gear.HungLayer;
import life.shizune.mistinn.weapon.WeaponMaterial;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** The scabbard's shape, for whoever's body it hangs on: edge up at the hip, the hilt of the sword at its mouth when that is home. */
public final class ScabbardShape {
	/**
	 * A scabbard worn: its metal, the metal of the blade in it (null while there is none), how far it is brought round for the hand,
	 * how far the hunter's step has it swinging, and how far the other hand has it pushed back and laid across for a blade on its way out.
	 */
	public record Worn(WeaponMaterial material, @Nullable WeaponMaterial blade, float ready, float sway, float across) {
	}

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
	/** Laid across: how much further round it goes, how much nearer level, and how many of its own pixels back. */
	private static final float SPLAY_ACROSS = 30.0F;
	private static final float TILT_ACROSS = -6.0F;
	private static final float BACK_ACROSS = 6.0F;
	/** How far down the crouched body's hips are from the standing one's. */
	private static final float STOOP = 1.0F / 16.0F;
	/** The scabbard bends with the blade: so many lengths of it, each turned a little from the last. */
	private static final int PIECES = 6;
	private static final int LONG = 24;
	private static final float BEND = 2.2F;
	private static final float SHEET = 32.0F;
	/** Where on it the skytow case hangs: this far along it, from its lower edge at the cord. */
	private static final float HOOK = 8.0F;
	private static final float HOOK_OUT = 1.2F;
	private static final float HOOK_UNDER = -1.2F;

	private ScabbardShape() {
	}

	/** Draws it with {@code pose} on the body: at the left hip for {@code side} 1, whose right hand draws, else at the right. */
	public static void submit(final PoseStack pose, final SubmitNodeCollector collector, final int light, final Worn worn, final int side, final boolean crouching) {
		pose.pushPose();
		mount(pose, worn, side, crouching);
		collector.submitCustomGeometry(pose, sheet(worn.material()), (at, buffer) -> draw(new Sheet(at, buffer, light, side)));
		if (worn.blade() != null) {
			collector.submitCustomGeometry(pose, sheet(worn.blade()), (at, buffer) -> hilt(new Sheet(at, buffer, light, side)));
		}
		pose.popPose();
	}

	private static RenderType sheet(final WeaponMaterial material) {
		return RenderTypes.entityCutout(Mistinn.id("textures/entity/sheath/" + material.prefix + "_longsword_sheath.png"));
	}

	/** From the body to its mouth: y runs along it to its foot, x is out from the hunter and z is its back, the blade's edge being up. */
	private static void mount(final PoseStack pose, final Worn worn, final int side, final boolean crouching) {
		float ready = worn.ready();
		pose.translate(side * Mth.lerp(ready, OUT, OUT_READY), Mth.lerp(ready, DOWN, DOWN_READY) + (crouching ? STOOP : 0.0F), Mth.lerp(ready, FRONT, FRONT_READY));
		pose.rotateDegrees(Axis.YP, side * (Mth.lerp(ready, SPLAY, SPLAY_READY) + SPLAY_ACROSS * worn.across()));
		pose.rotateDegrees(Axis.XP, 90.0F - Mth.lerp(ready, TILT, TILT_READY) - TILT_ACROSS * worn.across() + 5.0F * worn.sway() - 3.0F * Math.abs(worn.sway()));
		pose.scale(PIXEL, PIXEL, PIXEL);
		pose.translate(0.0F, BACK_ACROSS * worn.across(), 0.0F);
	}

	/** Where the case hangs from it, in blocks on the body. */
	public static Vector3f hook(final Worn worn, final int side, final boolean crouching) {
		PoseStack pose = new PoseStack();
		mount(pose, worn, side, crouching);
		return pose.last().pose().transformPosition(new Vector3f(side * HOOK_OUT, HOOK, HOOK_UNDER));
	}

	/** From the body, in blocks, to the model of the sword in it: its point down the scabbard, and that point of its grip in the middle of the hilt. */
	public static Matrix4f sword(final Worn worn, final Vector3f grip, final int side, final boolean crouching) {
		PoseStack pose = new PoseStack();
		mount(pose, worn, side, crouching);
		return new Matrix4f(pose.last().pose()).translate(0.0F, -5.0F, 0.0F).rotateY(side * Mth.HALF_PI).rotateZ(Mth.PI / 4.0F).scale(16.0F).translate(-grip.x, -grip.y, -grip.z);
	}

	/** How large the sword is in its scabbard, against what it is in a hand: a long blade is drawn longer than it can be worn. */
	public static float fit(final ItemStackRenderState held) {
		return 16.0F * PIXEL / HungLayer.model(held).getScale(new Vector3f()).y;
	}

	/** Where the other hand holds it, just under its mouth, in blocks on the body. */
	public static Vector3f mouth(final Worn worn, final int side, final boolean crouching) {
		PoseStack pose = new PoseStack();
		mount(pose, worn, side, crouching);
		return pose.last().pose().transformPosition(new Vector3f(0.0F, 2.5F, 0.0F));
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

	/** Its mouth: it sets out turned back by half of what it bends in all, so that it bows evenly about its middle. */
	private static Line mouth() {
		return new Line(0.0F, 0.0F, -BEND * Mth.DEG_TO_RAD * (PIECES - 1) / 2.0F);
	}

	private static void draw(final Sheet sheet) {
		float bend = BEND * Mth.DEG_TO_RAD;
		Line from = mouth();
		float w = 1.0F;
		float e = 1.5F;
		// its mouth, seen when nothing is in it
		sheet.face(new float[][] {from.at(w, -e), from.at(-w, -e), from.at(-w, e), from.at(w, e)}, 3.0F, 24.0F, 3.0F, 2.0F, 0.0F, -1.0F, 0.0F);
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
	private static void hilt(final Sheet sheet) {
		Line mouth = mouth();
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

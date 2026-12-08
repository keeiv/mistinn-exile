package life.shizune.mistinn.client.view;

import life.shizune.mistinn.client.gear.LanternArm;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * 近身: the hunter's own arms are part of the world, so against a wall or down a narrow tunnel they, and what they hold,
 * would go into the rock and out of sight. With a block near, they are drawn smaller and as much closer to the eye
 * instead: from there that looks no different, and all of it is on this side of the wall.
 */
public final class OwnNear {
	/** Set with {@link OwnBody#KEY}: how far the nearest block is from the eye, in blocks, up to {@link #FAR}. */
	public static final RenderStateDataKey<Float> ROOM = RenderStateDataKey.create(() -> "mistinn:own_near_room");
	/** Past this nothing held gets. */
	private static final float FAR = 1.5F;
	/** How far from the eye an arm at work and the thing in its fist go. */
	private static final float REACH = 1.4F;
	/** A little room is left to the wall. */
	private static final float GAP = 0.02F;
	/** Any smaller and the arm would be nearer the eye than the game draws. */
	private static final float LEAST = 0.2F;

	private OwnNear() {
	}

	/** How far the nearest block with a shape to it is from the eye. */
	public static float room(final Vec3 eye) {
		Level level = Minecraft.getInstance().level;
		if (level == null) {
			return FAR;
		}
		double nearest = FAR * FAR;
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(eye.x - FAR, eye.y - FAR, eye.z - FAR), BlockPos.containing(eye.x + FAR, eye.y + FAR, eye.z + FAR))) {
			VoxelShape shape = level.getBlockState(pos).getShape(level, pos);
			if (!shape.isEmpty()) {
				AABB box = shape.bounds().move(pos);
				nearest = Math.min(nearest, box.distanceToSqr(eye));
			}
		}
		return (float) Math.sqrt(nearest);
	}

	/** How small, and how close to the eye, a thing that goes {@code reach} blocks from it is drawn with this much room. */
	public static float scale(final float room, final float reach) {
		return Mth.clamp((room - GAP) / reach, LEAST, 1.0F);
	}

	/** How small the arms are drawn now: 1 unless they are at work with a block near. */
	public static float arms(final EntityRenderState state) {
		Float room = state.getData(ROOM);
		Float raised = state.getData(OwnBody.RAISED);
		return room == null || raised == null || raised <= 0.0F || !Boolean.TRUE.equals(state.getData(OwnBody.KEY)) ? 1.0F : scale(room, REACH);
	}

	/** Draws the arms of the body, or of what is worn on it, in toward the eye once every pose has had them; a lantern's arm sees to itself. */
	public static void draw(final HumanoidModel<?> model, final HumanoidRenderState state) {
		float near = arms(state);
		Matrix4f toView = state.getData(OwnArms.TO_VIEW);
		if (near >= 1.0F || toView == null) {
			return;
		}
		Vector3f eye = new Matrix4f(toView).invert().transformPosition(new Vector3f()).mul(16.0F);
		for (HumanoidArm arm : HumanoidArm.values()) {
			if (LanternArm.holds(state, arm)) {
				continue;
			}
			ModelPart part = model.getArm(arm);
			part.setPos(Mth.lerp(near, eye.x, part.x), Mth.lerp(near, eye.y, part.y), Mth.lerp(near, eye.z, part.z));
			part.xScale *= near;
			part.yScale *= near;
			part.zScale *= near;
		}
	}
}

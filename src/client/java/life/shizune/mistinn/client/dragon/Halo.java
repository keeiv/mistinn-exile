package life.shizune.mistinn.client.dragon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;

/** The light about a cold flame, thinning out to nothing: what is seen of a small one from a long way off. */
final class Halo {
	/** The blue of them, and the colour of one that has been struck back. */
	static final int COLD = 0x2A78FF;
	static final int TURNED = 0xF3A94A;
	private static final int RIM = 16;
	private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
	private static final Vec3 EAST = new Vec3(1.0, 0.0, 0.0);
	private static final Vec3 NORTH = new Vec3(0.0, 0.0, -1.0);

	private Halo() {
	}

	/** Round, and turned to an eye that is at {@code eye}. */
	static void about(final PoseStack.Pose pose, final VertexConsumer into, final Vec3 at, final Vec3 eye, final double wide, final int colour, final float strong) {
		Vec3 back = eye.subtract(at);
		if (back.lengthSqr() < 1.0E-4) {
			return;
		}
		back = back.normalize();
		Vec3 right = Math.abs(back.y) > 0.999 ? EAST : UP.cross(back).normalize();
		round(pose, into, at, right, back.cross(right), wide, colour, strong);
	}

	/** What falls of it on the ground under it. */
	static void under(final PoseStack.Pose pose, final VertexConsumer into, final Vec3 at, final double wide, final int colour, final float strong) {
		round(pose, into, at, EAST, NORTH, wide, colour, strong);
	}

	private static void round(final PoseStack.Pose pose, final VertexConsumer into, final Vec3 at, final Vec3 right, final Vec3 up, final double wide, final int colour, final float strong) {
		int middle = (int) (Math.clamp(strong, 0.0F, 1.0F) * 255.0F) << 24 | colour;
		int half = (int) (Math.clamp(strong, 0.0F, 1.0F) * 80.0F) << 24 | colour;
		for (int i = 0; i < RIM; i++) {
			Vec3 one = rim(right, up, i);
			Vec3 two = rim(right, up, i + 1);
			// bright at the middle and soft at the edge: most of the way down by a third of it
			plain(pose, into, at, middle);
			plain(pose, into, at.add(one.scale(wide * 0.36)), half);
			plain(pose, into, at.add(two.scale(wide * 0.36)), half);
			plain(pose, into, at, middle);
			plain(pose, into, at.add(one.scale(wide * 0.36)), half);
			plain(pose, into, at.add(one.scale(wide)), colour);
			plain(pose, into, at.add(two.scale(wide)), colour);
			plain(pose, into, at.add(two.scale(wide * 0.36)), half);
		}
	}

	private static Vec3 rim(final Vec3 right, final Vec3 up, final int which) {
		double turn = which * Math.PI * 2.0 / RIM;
		return right.scale(Math.cos(turn)).add(up.scale(Math.sin(turn)));
	}

	private static void plain(final PoseStack.Pose pose, final VertexConsumer into, final Vec3 at, final int colour) {
		into.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(colour);
	}
}

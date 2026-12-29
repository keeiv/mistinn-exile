package life.shizune.mistinn.client.dragon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.EffectVertex;
import life.shizune.mistinn.dragon.DragonFires;
import life.shizune.mistinn.dragon.GhostFire;
import life.shizune.mistinn.dragon.WhiteDragon;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Draws a ghost fire: a cold heart turning over in a flame that is blown back from wherever it is going, four small tongues
 * about it, the sparks it leaves, and the thread to the dragon while it has one. Which of its pictures it wears tells whose it is.
 */
public final class GhostFireRenderer extends EntityRenderer<GhostFire, GhostFireState> {
	private static final RenderType KEPT = sheet("kept");
	private static final RenderType LOST = sheet("lost");
	private static final RenderType SENT = sheet("sent");
	private static final RenderType TURNED = sheet("turned");
	private static final RenderType BURST = sheet("burst");
	private static final RenderType BURST_TURNED = sheet("burst_turned");
	private static final RenderType SCORCH = sheet("scorch");
	/** The size of a sheet, in pixels. */
	private static final float WIDE = 64.0F;
	private static final float HIGH = 48.0F;
	private static final int FRAMES = 8;
	private static final double FACE = 1.7;
	private static final int TRAIL = 9;
	private static final int SEGMENTS = 9;
	private static final double HEART = 0.23;
	/** How wide the flame is to either side, and how high: as many pixels to a block both ways. */
	private static final double WIDTH = 0.72;
	private static final double HEIGHT = 2.16;
	private static final double MIDDLE = 0.45;
	private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
	/** The faces of a box of eight pixels as it is laid out: the way each looks, the way its top edge runs from its middle, and where it is on the sheet. */
	private static final Vector3f[][] FACES = {{new Vector3f(0, 1, 0), new Vector3f(0, 0, 1)}, {new Vector3f(0, -1, 0), new Vector3f(0, 0, 1)},
		{new Vector3f(1, 0, 0), new Vector3f(0, 1, 0)}, {new Vector3f(0, 0, 1), new Vector3f(0, 1, 0)}, {new Vector3f(-1, 0, 0), new Vector3f(0, 1, 0)},
		{new Vector3f(0, 0, -1), new Vector3f(0, 1, 0)}};
	private static final int[][] FACE_AT = {{8, 0}, {16, 0}, {0, 8}, {8, 8}, {16, 8}, {24, 8}};

	/** Where one has been, and where its bone was, tick by tick. */
	private static final class Been {
		int at = -1;
		Vec3 tiedWas = Vec3.ZERO;
		Vec3 tied = Vec3.ZERO;
		Vec3 went = Vec3.ZERO;
		final List<Vec3> trail = new ArrayList<>();
	}

	private final Map<GhostFire, Been> been = new WeakHashMap<>();

	public GhostFireRenderer(final EntityRendererProvider.Context context) {
		super(context);
	}

	private static RenderType sheet(final String name) {
		return RenderTypes.entityTranslucentEmissive(Mistinn.id("textures/entity/ghost_fire/" + name + ".png"));
	}

	@Override
	public GhostFireState createRenderState() {
		return new GhostFireState();
	}

	@Override
	public void extractRenderState(final GhostFire fire, final GhostFireState state, final float partial) {
		super.extractRenderState(fire, state, partial);
		state.doing = fire.state();
		state.before = fire.before();
		state.age = fire.age(partial);
		state.time = fire.tickCount + partial;
		state.number = fire.getId();
		state.goes = new Vec3(fire.getX() - fire.xo, fire.getY() - fire.yo, fire.getZ() - fire.zo);
		state.strain = fire.strain();
		Been been = this.been.computeIfAbsent(fire, each -> new Been());
		WhiteDragon dragon = fire.dragon();
		Vec3 here = new Vec3(state.x, state.y, state.z);
		if (been.at != fire.tickCount) {
			boolean anew = been.at != fire.tickCount - 1;
			been.at = fire.tickCount;
			been.tiedWas = been.tied;
			been.tied = dragon == null ? here : dragon.lampTied(fire.lamp());
			if (anew) {
				been.tiedWas = been.tied;
				been.trail.clear();
			}
			been.trail.addFirst(fire.position());
			if (been.trail.size() > TRAIL) {
				been.trail.removeLast();
			}
		}
		been.went = state.goes.lengthSqr() > 0.05 ? state.goes.normalize() : been.went;
		state.went = been.went;
		state.tied = dragon != null && fire.tied() ? been.tiedWas.lerp(been.tied, partial).subtract(here) : null;
		state.trail = been.trail.stream().map(each -> each.subtract(here)).toList();
	}

	@Override
	protected AABB getBoundingBoxForCulling(final GhostFire fire, final float partial) {
		return super.getBoundingBoxForCulling(fire, partial).inflate(4.0);
	}

	@Override
	public void submit(final GhostFireState state, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		Vec3 eye = camera.pos.subtract(state.x, state.y, state.z);
		if (state.doing == GhostFire.State.OUT && (state.before == GhostFire.State.SENT || state.before == GhostFire.State.TURNED)) {
			this.burst(state, poseStack, collector, new Quaternionf(camera.orientation), eye);
			return;
		}
		float size = switch (state.doing) {
			// it swells, and in the last of that it stands quite still
			case READY -> 1.0F + 0.5F * Math.min(1.0F, state.age / 15.0F);
			case SENT, TURNED -> 1.35F;
			case LOST -> 0.85F;
			case HELD -> 0.8F;
			// low while it waits, and swelling once somebody has come too near
			case LAID -> state.strain > 0.5F ? 1.25F + 0.2F * Mth.sin(state.time * 1.9F) : 0.7F;
			case OUT -> Math.max(0.0F, 1.0F - state.age / GhostFire.DIES);
			default -> Math.min(1.0F, state.time / 10.0F);
		};
		RenderType type = switch (state.doing) {
			// it whitens as it swells: that is when to look at it
			case READY -> state.age < 5.0F ? KEPT : SENT;
			case SENT, LAID -> SENT;
			case TURNED -> TURNED;
			case LOST -> LOST;
			case OUT -> state.before == GhostFire.State.LOST ? LOST : KEPT;
			default -> KEPT;
		};
		if (state.doing == GhostFire.State.LOST || state.doing == GhostFire.State.LAID && state.age > GhostFire.FALLS) {
			collector.submitCustomGeometry(poseStack, SCORCH, (pose, into) -> flat(pose, into, 0.95, Math.min(1.0F, state.age / 12.0F)));
		}
		float light = size * (state.doing == GhostFire.State.LOST ? 0.12F : state.doing == GhostFire.State.SENT || state.doing == GhostFire.State.TURNED ? 0.34F : 0.24F);
		collector.submitCustomGeometry(poseStack, RenderTypes.lightning(), (pose, into) ->
			Halo.about(pose, into, new Vec3(0.0, MIDDLE, 0.0), eye, 1.7 * size, state.doing == GhostFire.State.TURNED ? Halo.TURNED : Halo.COLD, light));
		collector.submitCustomGeometry(poseStack, type, (pose, into) -> {
			if (state.tied != null) {
				thread(pose, into, state, eye);
			}
			sparks(pose, into, state, eye, size);
			flame(pose, into, state, eye, size);
			heart(pose, into, state, size);
			veil(pose, into, state, eye, size);
		});
	}

	/** The way its flames stand: up, and back from where it goes, by as much as that. */
	private static Vec3 blown(final GhostFireState state, final double back) {
		Vec3 up = UP.scale(0.35).subtract(state.goes.scale(back));
		return up.lengthSqr() < 1.0E-3 ? UP : up.normalize();
	}

	/** The great flame, blown back from the way it goes, and four small tongues going round the heart. */
	private static void flame(final PoseStack.Pose pose, final VertexConsumer into, final GhostFireState state, final Vec3 eye, final float size) {
		boolean flies = state.doing == GhostFire.State.SENT || state.doing == GhostFire.State.TURNED;
		Vec3 up = blown(state, flies ? 3.0 : 0.6);
		Vec3 middle = new Vec3(0.0, MIDDLE, 0.0);
		int frame = (int) (state.time * 0.55F + state.number) & 3;
		Vec3 foot = middle.subtract(up.scale(0.6 * size));
		card(pose, into, foot, up, eye, WIDTH * size, HEIGHT * size, frame * 16, 16, 16, 24, 1.0F);
		if (flies) {
			// what is seen of it by whoever it is coming at: the round of it, and no tail
			Vec3 stands = blown(state, 0.25);
			card(pose, into, middle.subtract(stands.scale(0.66 * size)), stands, eye, WIDTH * 1.1 * size, HEIGHT * 0.8 * size, (frame + 1 & 3) * 16, 16, 16, 24, 0.9F);
		}
		for (int i = 0; i < 4; i++) {
			double turn = state.time * 0.09 + i * Math.PI * 0.5 + state.number;
			double beat = 0.75 + 0.25 * Math.sin(state.time * 0.31 + i * 2.1);
			Vec3 root = middle.add(Math.cos(turn) * 0.44 * size, -0.35 * size, Math.sin(turn) * 0.44 * size);
			card(pose, into, root, up, eye, 0.17 * size, 1.36 * size * beat, 48 + i * 4, 0, 4, 16, 0.9F);
		}
	}

	/** The near side of the flame, thin enough that the heart is seen burning in it. */
	private static void veil(final PoseStack.Pose pose, final VertexConsumer into, final GhostFireState state, final Vec3 eye, final float size) {
		Vec3 near = eye.subtract(0.0, MIDDLE, 0.0).normalize().scale(HEART * 1.8 * size);
		Vec3 up = blown(state, 0.6);
		int frame = (int) (state.time * 0.55F + state.number) + 2 & 3;
		Vec3 foot = near.add(0.0, MIDDLE, 0.0).subtract(up.scale(0.52 * size));
		card(pose, into, foot, up, eye, WIDTH * 0.86 * size, HEIGHT * 0.86 * size, frame * 16, 16, 16, 24, state.doing == GhostFire.State.LOST ? 0.3F : 0.55F);
	}

	/** A picture stood on its foot along {@code up} and turned about that to whoever looks. */
	private static void card(final PoseStack.Pose pose, final VertexConsumer into, final Vec3 foot, final Vec3 up, final Vec3 eye, final double half, final double tall,
		final int u, final int v, final int wide, final int high, final float alpha) {
		Vec3 across = up.cross(eye.subtract(foot));
		across = (across.lengthSqr() < 1.0E-5 ? new Vec3(1.0, 0.0, 0.0) : across.normalize()).scale(half);
		Vec3 head = foot.add(up.scale(tall));
		quad(pose, into, foot.subtract(across), foot.add(across), head.add(across), head.subtract(across), u, v, wide, high, alpha);
	}

	private static void quad(final PoseStack.Pose pose, final VertexConsumer into, final Vec3 lowLeft, final Vec3 lowRight, final Vec3 highRight, final Vec3 highLeft,
		final int u, final int v, final int wide, final int high, final float alpha) {
		int colour = (int) (Math.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24 | 0xFFFFFF;
		EffectVertex.put(pose, into, lowLeft, colour, u / WIDE, (v + high) / HIGH);
		EffectVertex.put(pose, into, lowRight, colour, (u + wide) / WIDE, (v + high) / HIGH);
		EffectVertex.put(pose, into, highRight, colour, (u + wide) / WIDE, v / HIGH);
		EffectVertex.put(pose, into, highLeft, colour, u / WIDE, v / HIGH);
	}

	private static void heart(final PoseStack.Pose pose, final VertexConsumer into, final GhostFireState state, final float size) {
		float quick = state.doing == GhostFire.State.SENT || state.doing == GhostFire.State.TURNED ? 0.42F : 0.05F;
		Quaternionf turn = new Quaternionf().rotationYXZ(state.time * quick, state.time * quick * 0.7F, state.time * quick * 0.4F);
		double half = HEART * size;
		for (int i = 0; i < FACES.length; i++) {
			Vector3f out = turn.transform(new Vector3f(FACES[i][0]));
			Vector3f up = turn.transform(new Vector3f(FACES[i][1]));
			Vector3f right = up.cross(out, new Vector3f());
			Vec3 middle = new Vec3(out.x * half, MIDDLE + out.y * half, out.z * half);
			Vec3 rise = new Vec3(up).scale(half);
			Vec3 across = new Vec3(right).scale(half);
			quad(pose, into, middle.subtract(rise).subtract(across), middle.subtract(rise).add(across), middle.add(rise).add(across), middle.add(rise).subtract(across),
				FACE_AT[i][0], FACE_AT[i][1], 8, 8, 1.0F);
		}
	}

	/** Where it goes it leaves them behind it; where it hangs they rise off it. */
	private static void sparks(final PoseStack.Pose pose, final VertexConsumer into, final GhostFireState state, final Vec3 eye, final float size) {
		if (state.goes.lengthSqr() > 0.05) {
			for (int i = 1; i < state.trail.size(); i++) {
				float left = 1.0F - (float) i / TRAIL;
				double stray = 0.09 * i;
				Vec3 at = state.trail.get(i).add(Math.sin(state.number + i * 2.4 + state.time) * stray, MIDDLE + Math.cos(i * 1.7 + state.number) * stray, Math.cos(state.number + i * 3.1) * stray);
				card(pose, into, at, UP, eye, 0.22 * left * size, 0.44 * left * size, (i + state.number & 7) * 8, 40, 8, 8, left);
			}
			return;
		}
		for (int i = 0; i < 3; i++) {
			float life = Mth.frac(state.time * 0.021F + i * 0.333F + state.number * 0.17F);
			double turn = i * 2.1 + state.number + life * 2.0;
			Vec3 at = new Vec3(Math.cos(turn) * (0.2 + 0.25 * life), MIDDLE + life * 1.3, Math.sin(turn) * (0.2 + 0.25 * life));
			card(pose, into, at, UP, eye, 0.1, 0.2, (i * 3 + state.number & 7) * 8, 40, 8, 8, Math.min(1.0F, 3.0F * (1.0F - life)) * Math.min(1.0F, life * 5.0F));
		}
	}

	/** It hangs in a curve while nothing draws on it, and shivers when it is about to part. */
	private static void thread(final PoseStack.Pose pose, final VertexConsumer into, final GhostFireState state, final Vec3 eye) {
		Vec3 from = new Vec3(0.0, MIDDLE, 0.0);
		Vec3 to = state.tied;
		double sag = state.doing == GhostFire.State.READY ? 0.0 : from.distanceTo(to) * 0.16 * (1.0 - state.strain);
		int row = state.strain > 0.75F ? 3 : state.strain > 0.45F ? 2 : state.strain > 0.15F ? 1 : 0;
		Vec3 was = from;
		for (int i = 1; i <= SEGMENTS; i++) {
			double share = (double) i / SEGMENTS;
			double shiver = Math.sin(share * Math.PI) * 0.06 * state.strain * Math.sin(state.time * 2.7 + i * 1.9);
			Vec3 at = from.lerp(to, share).add(shiver, -sag * 4.0 * share * (1.0 - share) + shiver, 0.0);
			Vec3 across = at.subtract(was).cross(eye.subtract(at));
			across = (across.lengthSqr() < 1.0E-6 ? UP : across.normalize()).scale(0.075);
			quad(pose, into, was.subtract(across), at.subtract(across), at.add(across), was.add(across), 32, row * 4, 16, 4, 0.95F);
			was = at;
		}
	}

	/** What it lies on, where it lies. */
	private static void flat(final PoseStack.Pose pose, final VertexConsumer into, final double half, final float alpha) {
		int colour = (int) (alpha * 255.0F) << 24 | 0xFFFFFF;
		double over = 0.02;
		EffectVertex.put(pose, into, new Vec3(-half, over, half), colour, 0.0F, 1.0F);
		EffectVertex.put(pose, into, new Vec3(half, over, half), colour, 1.0F, 1.0F);
		EffectVertex.put(pose, into, new Vec3(half, over, -half), colour, 1.0F, 0.0F);
		EffectVertex.put(pose, into, new Vec3(-half, over, -half), colour, 0.0F, 0.0F);
	}

	private void burst(final GhostFireState state, final PoseStack poseStack, final SubmitNodeCollector collector, final Quaternionf facing, final Vec3 eye) {
		int frame = Math.min(FRAMES - 1, (int) (state.age * FRAMES / GhostFire.DIES));
		double half = DragonFires.BURST * 1.08;
		Vector3f right = facing.transform(new Vector3f(1.0F, 0.0F, 0.0F));
		Vector3f up = facing.transform(new Vector3f(0.0F, 1.0F, 0.0F));
		Vec3 across = new Vec3(right).scale(half);
		Vec3 rise = new Vec3(up).scale(half);
		Vec3 at = new Vec3(0.0, MIDDLE, 0.0);
		// whoever it bursts on sees it before them, and not from within
		Vec3 middle = eye.distanceTo(at) < FACE ? eye.subtract(state.went.scale(FACE)) : at;
		collector.submitCustomGeometry(poseStack, state.before == GhostFire.State.TURNED ? BURST_TURNED : BURST, (pose, into) -> {
			float u = (float) frame / FRAMES;
			float past = (frame + 1.0F) / FRAMES;
			EffectVertex.put(pose, into, middle.subtract(across).subtract(rise), -1, u, 1.0F);
			EffectVertex.put(pose, into, middle.add(across).subtract(rise), -1, past, 1.0F);
			EffectVertex.put(pose, into, middle.add(across).add(rise), -1, past, 0.0F);
			EffectVertex.put(pose, into, middle.subtract(across).add(rise), -1, u, 0.0F);
		});
	}
}

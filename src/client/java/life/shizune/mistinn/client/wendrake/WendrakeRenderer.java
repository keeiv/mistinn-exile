package life.shizune.mistinn.client.wendrake;

import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.wendrake.Wendrake;
import life.shizune.mistinn.wild.Airs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Draws a wendrake, in its coat, with what it wears. */
public class WendrakeRenderer extends MobRenderer<Wendrake, WendrakeRenderState, WendrakeModel> {
	/** How large its model is drawn. */
	static final float SCALE = 0.875F;
	private static final Identifier[] COATS = {coat("wendrake"), coat("wendrake_ochre"), coat("wendrake_salt")};
	/** No more ticks of it than this are gone over at once, when it has not been drawn for a while. */
	private static final int CATCH_UP = 4;
	/** How far up a wall it is laid by the time its neck is before its rider's eyes. */
	private static final float WITHIN = 0.2F;

	private static final class Seen {
		private final WendrakeMotion motion;
		private final WendrakeMotion.Sense sense = new WendrakeMotion.Sense();
		private final float[] seat = new float[3];
		private int tick = Integer.MIN_VALUE;

		private Seen(final Wendrake of) {
			this.motion = new WendrakeMotion(of.getUUID().getLeastSignificantBits());
		}
	}

	private static final Map<Wendrake, Seen> SEEN = new WeakHashMap<>();

	public WendrakeRenderer(final EntityRendererProvider.Context context) {
		super(context, new WendrakeModel(context.bakeLayer(WendrakeModel.LAYER)), 0.75F);
	}

	private static Identifier coat(final String name) {
		return Mistinn.id("textures/entity/wendrake/" + name + ".png");
	}

	@Override
	public WendrakeRenderState createRenderState() {
		return new WendrakeRenderState();
	}

	@Override
	public void extractRenderState(final Wendrake entity, final WendrakeRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.saddled = entity.isSaddled();
		state.reined = entity.getControllingPassenger() instanceof Player;
		state.coat = entity.coat();
		Minecraft mc = Minecraft.getInstance();
		boolean own = mc.options.getCameraType().isFirstPerson() && mc.getCameraEntity() != null && mc.getCameraEntity().getVehicle() == entity;
		Seen seen = SEEN.computeIfAbsent(entity, Seen::new);
		int behind = entity.tickCount - seen.tick;
		if (behind != 0) {
			sense(entity, seen.sense);
			for (int i = Mth.clamp(behind, 1, CATCH_UP); i > 0; i--) {
				seen.motion.tick(seen.sense);
			}
			byte does = entity.does();
			if (does == Wendrake.CRIES) {
				seen.motion.cry();
			} else if (does == Wendrake.PECKS) {
				seen.motion.peck();
			} else if (does == Wendrake.GREETS) {
				seen.motion.greet();
			}
			seen.tick = entity.tickCount;
		}
		state.body = seen.motion.at(partialTicks);
		state.within = own && state.body[WendrakeMotion.CLIMB] > WITHIN;
		WendrakeBack.carry(seen.motion.at(1.0F), seen.seat);
		entity.seat = seen.seat;
	}

	/** How the body of one that is being drawn is now; null for one that is not. */
	static float @Nullable [] body(final Wendrake entity, final float partial) {
		Seen seen = SEEN.get(entity);
		return seen == null ? null : seen.motion.at(partial);
	}

	/** What is seen of it this tick, in its own frame. */
	private static void sense(final Wendrake entity, final WendrakeMotion.Sense in) {
		float yaw = entity.yBodyRot * Mth.DEG_TO_RAD;
		double aheadX = -Mth.sin(yaw);
		double aheadZ = Mth.cos(yaw);
		double x = entity.getX() - entity.xo;
		double z = entity.getZ() - entity.zo;
		in.ahead = (float) Mth.clamp(x * aheadX + z * aheadZ, -0.5, 1.4);
		in.rise = (float) Mth.clamp(entity.getY() - entity.yo, -1.5, 1.5);
		in.turn = Mth.clamp(Mth.wrapDegrees(entity.yBodyRot - entity.yBodyRotO), -20.0F, 20.0F);
		in.ground = entity.onGround();
		in.water = entity.isInWater();
		in.glide = entity.isGliding();
		in.climb = entity.isClimbing();
		in.resting = entity.isResting();
		in.asleep = entity.isAsleep();
		in.downed = entity.isDowned();
		in.ridden = entity.isVehicle();
		in.gust = entity.gait().way();
		Vec3 wind = Airs.over(entity.level());
		in.windBack = (float) -(wind.x * aheadX + wind.z * aheadZ);
		in.windLeft = (float) (wind.x * aheadZ - wind.z * aheadX);
		in.headYaw = in.ridden ? 0.0F : Mth.wrapDegrees(entity.yHeadRot - entity.yBodyRot);
		in.headPitch = in.ridden ? 0.0F : entity.getXRot();
	}

	@Override
	protected void scale(final WendrakeRenderState state, final com.mojang.blaze3d.vertex.PoseStack poseStack) {
		poseStack.scale(SCALE, SCALE, SCALE);
	}

	@Override
	protected float getFlipDegrees() {
		return 0.0F;
	}

	@Override
	public Identifier getTextureLocation(final WendrakeRenderState state) {
		return COATS[Mth.clamp(state.coat, 0, COATS.length - 1)];
	}
}

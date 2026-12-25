package life.shizune.mistinn.client.still;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.client.anim.SwordQi;
import life.shizune.mistinn.client.anim.WeaponSwings;
import life.shizune.mistinn.client.duel.DuelStage;
import life.shizune.mistinn.client.path.ApostleModel;
import life.shizune.mistinn.client.skytow.SkytowLine;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientMannequin;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * 3412 as the plain sees them: the hunter's own look and their own blade, moved by the scene. Only this client has them;
 * the hunter's real body stands unseen where the server put it, and nothing that happens here happens to it.
 */
public final class StillActor {
	/** What is done to the body beside how it moves, on its way to the renderer. */
	public static final RenderStateDataKey<Acting> KEY = RenderStateDataKey.create(() -> "mistinn:still_acting");
	/** An id no server gives out. */
	private static final int ID = -34_120_001;
	/** How large the game draws a player. */
	private static final float SIZE = 0.9375F;
	/** The one thread left, over their head. */
	private static final double OVERHEAD = 14.0;
	/** From the neck to the hips, and from the middle to a shoulder, in the model's dots. */
	private static final float TRUNK = 12.0F;
	private static final float SHOULDER = 5.0F;

	/** One moment of what they do, and the limbs that are gone, as a mask. */
	public record Acting(StillTake.Moment now, int gone) {
	}

	/** The body itself. */
	private static final class Body extends ClientMannequin {
		private Body(final ClientLevel level, final Minecraft mc) {
			super(level, mc.playerSkinRenderCache());
		}

		@Override
		public PlayerSkin getSkin() {
			LocalPlayer player = Minecraft.getInstance().player;
			return player == null ? super.getSkin() : player.getSkin();
		}

		/** Its steps are the scene's to count. */
		@Override
		protected void updateWalkAnimation(final float distance) {
		}
	}

	private static @Nullable Body body;
	private static @Nullable StillTake take;
	private static int gone;
	private static boolean threaded;
	/** The moment this frame shows: the body, the line it hangs by and the air about it are all drawn at the one. */
	private static float shown;
	private static ItemStack blade = ItemStack.EMPTY;

	private StillActor() {
	}

	/** Puts them there, to do what {@code doing} has them do. */
	static void enter(final Minecraft mc, final StillTake doing) {
		leave(mc);
		if (mc.level == null || mc.player == null) {
			return;
		}
		Body made = new Body(mc.level, mc);
		made.setId(ID);
		made.setNoGravity(true);
		made.noPhysics = true;
		blade = blade(mc.player);
		made.setMainArm(HumanoidArm.RIGHT);
		made.setItemSlot(EquipmentSlot.MAINHAND, blade);
		made.setItemSlot(EquipmentSlot.CHEST, mc.player.getItemBySlot(EquipmentSlot.CHEST).copy());
		body = made;
		take = doing;
		step(0, 0);
		made.setOldPosAndRot();
		mc.level.addEntity(made);
	}

	/** What they fight with: the hunter's own long sword if there is one in the hand, and otherwise the one 3412 is met with. */
	private static ItemStack blade(final LocalPlayer player) {
		ItemStack own = player.getMainHandItem();
		return WeaponStyle.of(own) == WeaponStyle.DRAW ? own.copy() : new ItemStack(BuiltInRegistries.ITEM.getValue(Mistinn.id("liberated_longsword")));
	}

	static void leave(final Minecraft mc) {
		if (body != null && mc.level != null) {
			mc.level.removeEntity(ID, Entity.RemovalReason.DISCARDED);
		}
		body = null;
		take = null;
		threaded = false;
		gone = 0;
	}

	/** Whether they are there at all. */
	static boolean here() {
		return body != null;
	}

	/** Whether this is the one the scene moves. */
	public static boolean is(final Entity entity) {
		return entity == body && body != null;
	}

	static Vec3 at(final float partial) {
		StillTake.Moment now = now(partial);
		return now == null ? Vec3.ZERO : now.place("path");
	}

	/** A tick's step: where they are now, and what they have lost. */
	static void step(final int tick, final int lost) {
		if (body == null || take == null) {
			return;
		}
		StillTake.Moment now = take.at(tick);
		float yaw = now.value("path.yaw");
		body.setPos(now.place("path"));
		body.setYRot(yaw);
		body.setYBodyRot(yaw);
		body.setYHeadRot(yaw);
		gone = lost;
	}

	static void thread(final boolean on) {
		threaded = on;
	}

	private static StillTake.@Nullable Moment now(final float partial) {
		return take == null ? null : take.at(StillClient.time(partial));
	}

	/** How the renderer is to hold them: by the clip alone. */
	public static DuelStage.@Nullable Pose staged(final Entity entity, final float partial) {
		StillTake.Moment now = is(entity) ? now(partial) : null;
		if (now == null) {
			return null;
		}
		boolean drawn = now.on("blade.right") || now.on("blade.left") || now.on("blade.loose") || now.on("blade.lost");
		return new DuelStage.Pose(now.clip(), now.tick(), now.length(), now.value("path.yaw"), drawn, false);
	}

	/** What is done to them now. */
	public static @Nullable Acting acting(final float partial) {
		StillTake.Moment now = now(partial);
		return now == null ? null : new Acting(now, gone);
	}

	/** The blade in the hand that has it, or in neither. */
	public static void hold(final Avatar entity, final AvatarRenderState state, final float partial) {
		StillTake.Moment now = now(partial);
		if (now == null) {
			return;
		}
		// where the clip has them this very frame: the entity itself is a tick or two behind its own feet
		Vec3 at = now.place("path");
		state.x = at.x;
		state.y = at.y;
		state.z = at.z;
		ItemModelResolver items = Minecraft.getInstance().getItemModelResolver();
		state.rightHandItemState.clear();
		state.leftHandItemState.clear();
		if (now.on("blade.right")) {
			items.updateForLiving(state.rightHandItemState, blade, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, entity);
		} else if (now.on("blade.left")) {
			items.updateForLiving(state.leftHandItemState, blade, ItemDisplayContext.THIRD_PERSON_LEFT_HAND, entity);
		}
	}

	/** The frame is about to be drawn, at this moment. */
	static void shows(final float time) {
		shown = time;
	}

	/** The mask of the limbs they are missing, or null for none. */
	public static @Nullable Integer gone() {
		return gone == 0 ? null : gone;
	}

	static int mask(final BodyPart... parts) {
		int mask = 0;
		for (BodyPart part : parts) {
			mask |= 1 << part.ordinal();
		}
		return mask;
	}

	/** Lays it on the body, after everything else that poses it: every joint is the clip's. */
	public static void apply(final HumanoidModel<?> model, final Acting acting) {
		StillTake.Moment now = acting.now;
		turn(model.body, now, "body");
		turn(model.head, now, "head");
		// an arm goes every way there is, and three angles would trip over themselves on the way
		Vector3f arm = now.turned("right_arm").getEulerAnglesZYX(new Vector3f());
		model.rightArm.setRotation(arm.x, arm.y, arm.z);
		now.turned("left_arm").getEulerAnglesZYX(arm);
		model.leftArm.setRotation(arm.x, arm.y, arm.z);
		turn(model.rightLeg, now, "right_leg");
		turn(model.leftLeg, now, "left_leg");
		// the trunk leans about the hips, and takes the neck and the shoulders with it
		float[] neck = ApostleModel.hips(model.body.xRot, model.body.yRot, model.body.zRot);
		float across = Mth.cos(model.body.yRot) * SHOULDER;
		float ahead = Mth.sin(model.body.yRot) * SHOULDER;
		model.body.setPos(neck[0], neck[1], neck[2]);
		model.head.setPos(neck[0], neck[1], neck[2]);
		model.rightArm.setPos(neck[0] - across + now.value("right_arm.dx"), neck[1] + 2.0F + now.value("right_arm.dy"), neck[2] + ahead + now.value("right_arm.dz"));
		model.leftArm.setPos(neck[0] + across + now.value("left_arm.dx"), neck[1] + 2.0F + now.value("left_arm.dy"), neck[2] - ahead + now.value("left_arm.dz"));
		model.rightLeg.setPos(-1.9F, TRUNK + now.value("right_leg.dy"), 0.0F);
		model.leftLeg.setPos(1.9F, TRUNK + now.value("left_leg.dy"), 0.0F);
	}

	private static void turn(final ModelPart part, final StillTake.Moment now, final String name) {
		part.xRot = now.turn(name + ".x");
		part.yRot = now.turn(name + ".y");
		part.zRot = now.turn(name + ".z");
	}

	/** How far the scabbard is turned out for the hand to come to it, and laid across. */
	public static float[] scabbard(final Acting acting) {
		return new float[] {acting.now.value("sheath.ready"), acting.now.value("sheath.across")};
	}

	/** Turns the blade in the fist that has it. */
	public static void inHand(final PoseStack pose, final Acting acting) {
		WeaponSwings.turnInHand(pose, acting.now.value("blade.turn"), acting.now.value("blade.roll"));
	}

	/** What is no longer on the body, or never was: the blade where it lies, the arm that was theirs, and the thread. */
	static void loose(final LevelRenderContext context, final FigureModel shape, final RenderType skin) {
		if (body == null || take == null) {
			return;
		}
		StillTake.Moment now = take.at(shown);
		Vec3 eye = context.levelState().cameraRenderState.pos;
		int wings = (int) (System.nanoTime() / 60_000_000L) & 1;
		StillRush.air(context.submitNodeCollector(), eye, take, shown);
		if (threaded) {
			Vec3 tied = now.place("thread");
			StillRush.taut(context.submitNodeCollector(), eye, tied, tied.add(0.0, OVERHEAD, 0.0), 1.0F, 0.0F);
			SkytowLine.one(context.submitNodeCollector(), eye, new SkytowLine.Strand(tied, tied.add(0.0, OVERHEAD, 0.0), 0.0, 1.0F, wings, new Vec3(0.0, 1.0, 0.0)));
		}
		float line = now.value("silk.seen");
		if (line > 0.02F) {
			Vec3 near = now.place("silk");
			Vec3 bug = now.place("bug");
			if (now.value("silk.sag") < 0.3F) {
				StillRush.taut(context.submitNodeCollector(), eye, near, bug, Math.min(1.0F, line), now.value("silk.fly"));
			}
			SkytowLine.one(context.submitNodeCollector(), eye, new SkytowLine.Strand(near, bug, now.value("silk.sag"), Math.min(1.0F, line), wings, bug.subtract(near)));
		}
		float frame = now.value("arc.frame");
		if (frame >= 0.0F && frame < SwordQi.FRAMES) {
			SwordQi.Shape kind = now.on("arc.line") ? SwordQi.Shape.LINE : SwordQi.Shape.SWEEP;
			SwordQi.one(context, new SwordQi.Cut(now.place("arc"), now.way("arc", "a"), now.way("arc", "u"), (int) frame, WeaponStyle.DRAW.cutColor(), kind));
		}
		PoseStack pose = context.poseStack();
		int light = LightCoordsUtil.getLightCoords(body.level(), body.blockPosition().above());
		if (now.on("blade.loose")) {
			ItemStackRenderState item = new ItemStackRenderState();
			Minecraft.getInstance().getItemModelResolver().updateForLiving(item, blade, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, body);
			lay(pose, now, "blade", eye);
			item.submit(pose, context.submitNodeCollector(), light, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
		if (now.on("torn.seen")) {
			lay(pose, now, "torn", eye);
			context.submitNodeCollector().submitModel(shape, FigureModel.Look.ARM, pose, skin, light, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
	}

	private static void lay(final PoseStack pose, final StillTake.Moment now, final String what, final Vec3 eye) {
		Vec3 at = now.place(what).subtract(eye);
		pose.pushPose();
		pose.translate(at.x, at.y, at.z);
		pose.rotate(now.turned(what));
		pose.scale(SIZE, SIZE, SIZE);
	}
}

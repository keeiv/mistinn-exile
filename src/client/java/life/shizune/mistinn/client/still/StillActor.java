package life.shizune.mistinn.client.still;

import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.client.anim.HeavyClient;
import life.shizune.mistinn.client.move.RollClient;
import life.shizune.mistinn.client.skytow.SkytowLine;
import life.shizune.mistinn.stamina.RollService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.ClientMannequin;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.Vec3;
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
	/** The one thread left, over their head. */
	private static final double OVERHEAD = 14.0;

	/**
	 * The right arm held up by something else (0 to 1); how far over they have fallen (1 on the face, -1 on the back);
	 * how low they kneel; how much they hang by the left hand; and the limbs that are gone, as a mask.
	 */
	public record Acting(float lifted, float fallen, float kneels, float hangs, int gone) {
		static final Acting NONE = new Acting(0.0F, 0.0F, 0.0F, 0.0F, 0);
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
	private static Acting acting = Acting.NONE;
	private static Acting before = Acting.NONE;
	private static Acting drawn = Acting.NONE;
	private static boolean threaded;
	private static ItemStack blade = ItemStack.EMPTY;

	private StillActor() {
	}

	/** Puts them there, facing {@code yaw}, with a blade in the right hand. */
	static void enter(final Minecraft mc, final Vec3 at, final float yaw) {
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
		put(at, yaw);
		made.setOldPosAndRot();
		made.yBodyRotO = yaw;
		made.yHeadRotO = yaw;
		mc.level.addEntity(made);
	}

	/** What they fight with: the hunter's own blade if there is one in the hand, and otherwise a longsword. */
	private static ItemStack blade(final LocalPlayer player) {
		ItemStack own = player.getMainHandItem();
		if (WeaponStyle.of(own) == WeaponStyle.DRAW) {
			return own.copy();
		}
		return BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(stack -> WeaponStyle.of(stack) == WeaponStyle.DRAW).findFirst().orElse(own.copy());
	}

	static void leave(final Minecraft mc) {
		if (body != null && mc.level != null) {
			mc.level.removeEntity(ID, Entity.RemovalReason.DISCARDED);
		}
		body = null;
		threaded = false;
		acting = Acting.NONE;
		before = Acting.NONE;
		drawn = Acting.NONE;
	}

	/** Whether this is the one the scene moves. */
	public static boolean is(final Entity entity) {
		return entity == body && body != null;
	}

	static Vec3 at(final float partial) {
		return body == null ? Vec3.ZERO : body.getPosition(partial);
	}

	/** A tick's step: where they are now, which way they look, and what is being done to them. */
	static void step(final Vec3 to, final float yaw, final Acting now) {
		if (body == null) {
			return;
		}
		double gone = body.position().subtract(to).horizontalDistance();
		body.walkAnimation.update(now.hangs > 0.0F || now.fallen != 0.0F ? 0.0F : (float) Math.min(1.0, gone * 4.0), 0.4F, 1.0F);
		put(to, yaw);
		body.setPose(now.kneels > 0.5F ? Pose.CROUCHING : Pose.STANDING);
		before = acting;
		acting = now;
	}

	private static void put(final Vec3 at, final float yaw) {
		if (body != null) {
			body.setPos(at);
			body.setYRot(yaw);
			body.setYBodyRot(yaw);
			body.setYHeadRot(yaw);
		}
	}

	static void swing() {
		if (body != null) {
			body.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
		}
	}

	static void heavy() {
		HeavyClient.strike(ID, WeaponStyle.DRAW, 1.0F);
	}

	static void roll(final float yaw) {
		RollClient.received(new RollService.RollAnimPayload(ID, RollService.Kind.ROLL.ordinal(), yaw, 1.0F, 1.0F));
	}

	/** The blade gone from the hand; or taken up again, in the left. */
	static void arm(final boolean again) {
		if (body != null) {
			body.setMainArm(again ? HumanoidArm.LEFT : HumanoidArm.RIGHT);
			body.setItemSlot(EquipmentSlot.MAINHAND, again ? blade : ItemStack.EMPTY);
		}
	}

	static void thread(final boolean on) {
		threaded = on;
	}

	static void pose(final float partial) {
		drawn = new Acting(Mth.lerp(partial, before.lifted, acting.lifted), Mth.lerp(partial, before.fallen, acting.fallen), Mth.lerp(partial, before.kneels, acting.kneels),
			Mth.lerp(partial, before.hangs, acting.hangs), acting.gone);
	}

	/** What is done to them now. */
	public static Acting acting() {
		return drawn;
	}

	/** The mask of the limbs they are missing, or null for none. */
	public static @Nullable Integer gone() {
		return acting.gone == 0 ? null : acting.gone;
	}

	static int mask(final BodyPart... parts) {
		int mask = 0;
		for (BodyPart part : parts) {
			mask |= 1 << part.ordinal();
		}
		return mask;
	}

	/** Lays it on the body, after everything else that poses it. */
	public static void apply(final HumanoidModel<?> model, final Acting now) {
		if (now.lifted > 0.0F) {
			// not lifted by the shoulder: the hand goes first, and the arm hangs from it
			model.rightArm.xRot = Mth.lerp(now.lifted, model.rightArm.xRot, -2.75F);
			model.rightArm.yRot = Mth.lerp(now.lifted, model.rightArm.yRot, 0.0F);
			model.rightArm.zRot = Mth.lerp(now.lifted, model.rightArm.zRot, -0.42F);
			model.head.yRot = Mth.lerp(now.lifted, model.head.yRot, 0.8F);
			model.head.xRot = Mth.lerp(now.lifted, model.head.xRot, -0.35F);
		}
		if (now.hangs > 0.0F) {
			model.leftArm.xRot = Mth.lerp(now.hangs, model.leftArm.xRot, -3.05F);
			model.leftArm.zRot = Mth.lerp(now.hangs, model.leftArm.zRot, 0.1F);
			model.rightLeg.xRot = Mth.lerp(now.hangs, model.rightLeg.xRot, 0.25F);
			model.leftLeg.xRot = Mth.lerp(now.hangs, model.leftLeg.xRot, -0.12F);
			model.head.xRot = Mth.lerp(now.hangs, model.head.xRot, 0.7F);
		}
		if (now.fallen != 0.0F) {
			float over = now.fallen * Mth.HALF_PI;
			model.root().xRot = over;
			// the feet stay where they are
			model.root().y = 24.0F - 24.0F * Mth.cos(over) - 2.0F * Math.abs(now.fallen);
			model.root().z = -24.0F * Mth.sin(over);
		}
	}

	static void line(final LevelRenderContext context) {
		if (!threaded || body == null) {
			return;
		}
		float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 hand = body.getPosition(partial).add(0.0, 2.1, 0.0);
		int wings = (int) (System.nanoTime() / 60_000_000L) & 1;
		SkytowLine.one(context.submitNodeCollector(), context.levelState().cameraRenderState.pos,
			new SkytowLine.Strand(hand, hand.add(0.0, OVERHEAD, 0.0), 0.0, 1.0F, wings, new Vec3(0.0, 1.0, 0.0)));
	}
}

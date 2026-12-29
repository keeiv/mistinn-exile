package life.shizune.mistinn.client.view;

import life.shizune.mistinn.client.bow.BowSight;
import life.shizune.mistinn.client.bow.BowVolleyClient;
import life.shizune.mistinn.client.gear.LanternArm;
import life.shizune.mistinn.weapon.bow.BowDraw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

/**
 * 眼前的架勢: things the game holds in front of the eye in a way no arm on a shoulder could, placed anew for the hunter's
 * own arms. A shield comes up on its own side with the fist on its grip, and leaves the middle of the view clear; a
 * bow and a crossbow point out along the view while the other hand draws the string back; a rod is held out over its line, a
 * trident beside the head. All of it in the view's space, as in {@link OwnArms}.
 */
public final class OwnStance {
	/** Where a raised shield's fist is, for the right hand (the left mirrors x), how far below that it starts, and in how many ticks it is up. */
	private static final float SHIELD_X = 0.46F;
	private static final float SHIELD_Y = -0.32F;
	private static final float SHIELD_Z = -0.55F;
	private static final float SHIELD_BELOW = 0.34F;
	private static final float SHIELD_TICKS = 3.0F;
	private static final float SHIELD_SIZE = 0.7F;
	/** Where the fist on a crossbow's stock is while it is wound, for the right hand, which way it points, and how large it is. */
	private static final float STOCK_X = 0.2F;
	private static final float STOCK_Y = -0.33F;
	private static final float STOCK_Z = -0.5F;
	private static final float STOCK_SIZE = 0.75F;
	/** Where the fist on a bow's stave is while it is drawn, for the right hand, and how large the bow is. */
	private static final float STAVE_X = 0.17F;
	private static final float STAVE_Y = -0.2F;
	private static final float STAVE_Z = -0.62F;
	private static final float STAVE_SIZE = 0.6F;
	/** Ticks a bow is drawn in. */
	private static final float BOW_TICKS = 20.0F;
	/** How far down the picture from its middle, toward the lower right, a string is taken hold of and drawn to, in pixels. */
	private static final float STRING = 0.5F;
	private static final float WOUND = 3.5F;
	private static final float DRAWN = 4.5F;
	/** Where the fist on a fishing rod is while its line is out, for the right hand, how far below that it starts, in how many ticks it is up, and how large the rod is. */
	private static final float ROD_X = 0.32F;
	private static final float ROD_Y = -0.33F;
	private static final float ROD_Z = -0.6F;
	private static final float ROD_BELOW = 0.3F;
	private static final float ROD_TICKS = 5.0F;
	private static final float ROD_SIZE = 0.8F;
	/** The end of a cast rod on its picture, where the line runs out. */
	private static final Vector3fc ROD_TIP = new Vector3f(14.5F / 16.0F, 14.5F / 16.0F, 0.5F);
	/** Where the fist on a trident is as it is drawn back, for the right hand, and how far back it goes. */
	private static final float TRIDENT_X = 0.38F;
	private static final float TRIDENT_Y = -0.14F;
	private static final float TRIDENT_Z = -0.62F;
	private static final float TRIDENT_BACK = 0.16F;
	private static final float TRIDENT_TICKS = 10.0F;
	private static final float TRIDENT_SIZE = 0.75F;
	/** How much lower, further to its own side and smaller a brush is swept, so that what it uncovers is in sight. */
	private static final float BRUSH_ASIDE = 0.02F;
	private static final float BRUSH_LOWER = 0.15F;
	private static final float BRUSH_SIZE = 0.55F;
	/** Half the square root of two: what makes a picture's two edges, set off its diagonal, as long as they were. */
	private static final float HALF = Mth.SQRT_OF_TWO / 2.0F;

	private OwnStance() {
	}

	/** Where a hand closes on what it uses, and what the other hand does with it; null for a thing held as the game has it. */
	public record Stance(OwnArms.Hold hold, OwnArms.@Nullable Hold other) {
	}

	/** The stance for {@code found}, what the hand pass made of the thing in the hand at work; {@code side} is 1 for the right arm. */
	public static @Nullable Stance of(final LocalPlayer player, final ItemStack stack, final OwnArms.Hold found, final int side, final float partial) {
		if (stack.has(DataComponents.BLOCKS_ATTACKS)) {
			float up = used(player, SHIELD_TICKS, partial);
			Vector3f at = new Vector3f(side * SHIELD_X, SHIELD_Y - SHIELD_BELOW * (1.0F - up) * (1.0F - up), SHIELD_Z);
			return new Stance(new OwnArms.Hold(found.fist(), found.along(), found.item(), null, new OwnArms.At(at, SHIELD_SIZE)), null);
		}
		if (stack.getItem() instanceof CrossbowItem) {
			// pointed out along the view, its face turned up toward the eye
			Vector3f out = new Vector3f(-side * 0.15F, 0.33F, -0.9F).normalize();
			return strung(OwnHand.Grip.STOCK, new Vector3f(side * STOCK_X, STOCK_Y, STOCK_Z), out, new Vector3f(0.0F, 0.8F, 0.6F), STOCK_SIZE,
				Mth.lerp(used(player, CrossbowItem.getChargeDuration(stack, player), partial), STRING, WOUND));
		}
		if (stack.getItem() instanceof BowItem) {
			// drawn back below the eye, so the arrow runs up toward the middle of the view; the stave leans outward
			Vector3f out = new Vector3f(side * 0.15F, 0.16F, -0.37F).normalize();
			BowVolleyClient.Pose volley = BowVolleyClient.sample(player.getId());
			if (volley != null) {
				// laid over to the side the fist is on, and kicked up and back as the arrows go
				Vector3f stave = new Vector3f(side * 0.15F, 0.98F, 0.0F).rotateAxis(-side * BowVolleyClient.FLAT * volley.over(), out.x, out.y, out.z);
				Vector3f fist = new Vector3f(side * STAVE_X, STAVE_Y + 0.02F * volley.kick(), STAVE_Z + 0.09F * volley.kick());
				out.add(0.0F, 0.12F * volley.kick(), 0.0F).normalize();
				return strung(OwnHand.Grip.STAVE, fist, out, stave.cross(out), STAVE_SIZE, BowSight.string(volley.drawn()));
			}
			Vector3f face = new Vector3f(side * 0.15F, 0.98F, 0.0F).cross(out);
			return strung(OwnHand.Grip.STAVE, new Vector3f(side * STAVE_X, STAVE_Y, STAVE_Z), out, face, STAVE_SIZE,
				BowDraw.drawing(player) ? BowSight.string(player, partial) : Mth.lerp(used(player, BOW_TICKS, partial), STRING, DRAWN));
		}
		if (stack.getItem() instanceof FishingRodItem && player.fishing != null) {
			float up = Mth.clamp((player.fishing.tickCount + partial) / ROD_TICKS, 0.0F, 1.0F);
			Vector3f fist = new Vector3f(side * ROD_X, ROD_Y - ROD_BELOW * (1.0F - up) * (1.0F - up), ROD_Z);
			// the reel hangs under it, whichever hand has it
			Vector3f out = new Vector3f(-side * 0.22F, 0.62F, -0.75F).normalize();
			Matrix4f item = set(OwnHand.Grip.HANDLE, fist, out, new Vector3f(1.0F, 0.0F, 0.0F), ROD_SIZE, 1.0F);
			return new Stance(new OwnArms.Hold(fist, out, item, null, new OwnArms.At(fist, 1.0F)), null);
		}
		if (stack.getItem() instanceof TridentItem) {
			float back = used(player, TRIDENT_TICKS, partial);
			Vector3f fist = new Vector3f(side * TRIDENT_X, TRIDENT_Y, TRIDENT_Z + TRIDENT_BACK * back * (2.0F - back));
			Vector3f out = new Vector3f(-side * 0.12F, 0.06F, -1.0F).normalize();
			// its prongs are at the lower end of the model
			Vector3f middle = new Matrix4f(found.item()).invert().transformPosition(new Vector3f(found.fist()));
			Vector3f face = new Vector3f(0.0F, 1.0F, 0.0F);
			face.sub(new Vector3f(out).mul(face.dot(out))).normalize();
			Matrix4f item = new Matrix4f().translation(fist).mul(new Matrix4f().set(new Matrix3f(new Vector3f(face).cross(out), new Vector3f(out).negate(), face)))
				.scale(TRIDENT_SIZE).translate(middle.negate());
			return new Stance(new OwnArms.Hold(fist, new Vector3f(0.0F, 1.0F, 0.0F), item, null, new OwnArms.At(fist, 1.0F)), null);
		}
		if (stack.getItem() instanceof BrushItem) {
			Vector3f fist = new Vector3f(found.fist()).add(side * BRUSH_ASIDE, -BRUSH_LOWER, 0.0F);
			return new Stance(new OwnArms.Hold(found.fist(), found.along(), found.item(), null, new OwnArms.At(fist, BRUSH_SIZE)), null);
		}
		return null;
	}

	/** Where the end of the rod whose line is out was last drawn, in the view's space; null when it is not held up in the hunter's own view. */
	public static @Nullable Vector3f rodTip(final HumanoidArm arm) {
		return OwnArms.held(arm, ROD_TIP);
	}

	/** How far what is in use has come, of the {@code ticks} it takes; all the way once it is let go of. */
	private static float used(final LocalPlayer player, final float ticks, final float partial) {
		return player.isUsingItem() ? Mth.clamp((player.getTicksUsingItem() + partial) / ticks, 0.0F, 1.0F) : 1.0F;
	}

	/**
	 * A bow or a crossbow held in one fist, its string in the other: both are pictures that point to their upper left. That
	 * way is turned to {@code out}, and the picture's face as near {@code toward} as it goes.
	 */
	private static Stance strung(final OwnHand.Grip grip, final Vector3f fist, final Vector3f out, final Vector3f toward, final float size,
		final float string) {
		Matrix4f item = set(grip, fist, out, toward, size, -1.0F);
		Vector3f pulls = item.transformPosition(new Vector3f(0.5F + string / 16.0F, 0.5F - string / 16.0F, 0.5F));
		// the thumb up, along the stave of a bow or over the stock of a crossbow
		Vector3f thumb = new Vector3f(0.0F, 1.0F, 0.0F);
		return new Stance(new OwnArms.Hold(fist, thumb, item, null, new OwnArms.At(fist, 1.0F)), new OwnArms.Hold(pulls, thumb, null, null, new OwnArms.At(pulls, 1.0F)));
	}

	/**
	 * A picture set in the fist where {@code grip} closes on it: the way it points, to its upper right (or, for a
	 * {@code hand} of -1, its upper left), is turned to {@code out}, and its face as near {@code toward} as it goes.
	 */
	private static Matrix4f set(final OwnHand.Grip grip, final Vector3f fist, final Vector3f out, final Vector3f toward, final float size, final float hand) {
		Vector3f face = new Vector3f(toward).sub(new Vector3f(out).mul(toward.dot(out))).normalize();
		Vector3f across = new Vector3f(face).cross(out).mul(hand);
		Vector3f right = new Vector3f(out).sub(across).mul(hand);
		Vector3f up = new Vector3f(out).add(across);
		Matrix3f turn = new Matrix3f(right, up, face).scale(HALF, HALF, 1.0F);
		return new Matrix4f().translation(fist).mul(new Matrix4f().set(turn)).scale(size).translate(-grip.x(), -grip.y(), -grip.z());
	}

	/**
	 * Whether what an arm holds is out of the hunter's own sight because that hand is needed on a bow or a crossbow in the
	 * other: arrows carried there would be waved about before the eye. A lantern stays: its arm carries it whatever the other does.
	 */
	public static boolean putAway(final ArmedEntityRenderState state, final HumanoidArm arm) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || state instanceof HumanoidRenderState body && LanternArm.holds(body, arm)) {
			return false;
		}
		InteractionHand hand = arm == player.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
		if (player.isUsingItem()) {
			return hand != player.getUsedItemHand() && (player.getUseItem().getItem() instanceof BowItem || player.getUseItem().getItem() instanceof CrossbowItem);
		}
		return hand == InteractionHand.OFF_HAND && player.getMainHandItem().getItem() instanceof CrossbowItem && CrossbowItem.isCharged(player.getMainHandItem());
	}
}

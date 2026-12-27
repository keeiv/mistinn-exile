package life.shizune.mistinn.client.gear;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.client.duel.DuelDraw;
import life.shizune.mistinn.client.duel.DuelStage;
import life.shizune.mistinn.client.edge.SharpenPose;
import life.shizune.mistinn.client.mixin.ItemLayerAccessor;
import life.shizune.mistinn.client.mixin.ItemLayersAccessor;
import life.shizune.mistinn.client.view.OwnBody;
import life.shizune.mistinn.gear.Hung;
import life.shizune.mistinn.gear.Hung.Place;
import life.shizune.mistinn.path.Thirteenth;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.weapon.Weapons;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ShieldItem;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** 掛在身上: the weapons and tools of the hotbar on the hunter's back and at their belt ({@link Hung}), but for what is in the hand. */
public final class HungLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	/** How a thing is turned in its place. */
	private enum Way {
		/** Its grip up, its point down. */
		GRIP_UP,
		/** Its head up, its shaft down, as a tool is carried. */
		HEAD_UP,
		/** As its picture has it: a shield, by its face. */
		FACE
	}

	private record Piece(ItemStackRenderState item, Place place, Way way, float size, boolean framed) {
	}

	/** What hangs on a body in this frame. */
	public record Shown(List<Piece> pieces) {
	}

	/**
	 * Where a thing is on the body, in the body's own pixels: the point it is held by, how far that is from its middle towards its upper end (a share of
	 * its length), then how it is rolled in the plane of the back, leaned from upright and turned about its own length, in degrees.
	 */
	private record At(float x, float y, float z, float by, float roll, float lean, float turn) {
	}

	public static final RenderStateDataKey<Shown> KEY = RenderStateDataKey.create(() -> "mistinn:hung");
	/** A trident hangs as its picture and is held as a solid, prongs up the other way: from the solid to where the picture has the same. */
	private static final Matrix4f PICTURE_OF_TRIDENT = new Matrix4f().translation(0.5F, 0.5F, 0.5F).rotateZ(-Mth.PI / 4.0F).rotateX(Mth.PI).scale(0.73F).translate(0.0F, -0.75F, 0.0F);
	/** A picture's corner to its other corner, in its own pixels. */
	static final float LENGTH = 22.6F;
	/** The back of the body, with a coat or a chestplate on it. */
	private static final float BACK = 3.35F;
	private static final float ARMOURED = 3.9F;
	/** A thing against the side of a pack stands this far off it. */
	private static final float CLEAR = 0.7F;
	/** A tool of the game's own, as large as it is in the hand; on the belt a little less, to clear the ground. */
	private static final float TOOL = 0.85F;
	private static final float BELTED = 0.66F;
	private static final float SHIELD = 1.25F;

	public HungLayer(final RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
		super(parent);
	}

	/** What hangs on this body: worked out here for the hunter at this screen, so that it changes with the key, and told by the server for others. */
	public static Hung hung(final LivingEntity entity) {
		return entity == Minecraft.getInstance().player ? Hung.lay(Minecraft.getInstance().player) : entity.getAttachedOrElse(MistinnAttachments.HUNG, Hung.NONE);
	}

	/** Takes what hangs on a body into its state; {@code home} where the hand has not got its weapon out, {@code sheathed} where the scabbard has the sword. */
	public static void extract(final LivingEntity entity, final AvatarRenderState state, final Hung hung, final boolean home, final boolean sheathed) {
		state.setData(KEY, null);
		if (hung == Hung.NONE || state.isInvisible || entity instanceof Player hunter && Thirteenth.stitched(hunter)) {
			return;
		}
		DuelStage.Pose staged = state.getData(DuelStage.KEY);
		boolean own = Boolean.TRUE.equals(state.getData(OwnBody.KEY));
		List<Piece> pieces = new ArrayList<>();
		for (Place place : Place.values()) {
			ItemStack stack = hung.at(place);
			boolean out = staged != null ? staged.blade() && ItemStack.isSameItem(stack, DuelDraw.weapon(entity)) : hung.holds(place) && !home;
			// what stands up over the shoulders is right under one's own eye
			boolean near = own && place != Place.HIP && place != Place.SCABBARD;
			if (stack.isEmpty() || out || near || SharpenPose.has(state, stack) || place == Place.SCABBARD && sheathed) {
				continue;
			}
			boolean ours = Weapons.profile(stack) != null;
			ItemStackRenderState item = new ItemStackRenderState();
			Minecraft.getInstance().getItemModelResolver().updateForLiving(item, stack, ours ? ItemDisplayContext.NONE : ItemDisplayContext.FIXED, entity);
			pieces.add(new Piece(item, place, way(stack, place), size(stack, place), !ours));
		}
		if (!pieces.isEmpty()) {
			state.setData(KEY, new Shown(List.copyOf(pieces)));
		}
	}

	/** Whether a thing hangs there by its head, the end of its shaft down. */
	public static boolean headUp(final ItemStack stack, final Place place) {
		return way(stack, place) == Way.HEAD_UP;
	}

	private static Way way(final ItemStack stack, final Place place) {
		if (stack.getItem() instanceof ShieldItem) {
			return Way.FACE;
		}
		if (place == Place.BACK || place == Place.BACK_OFF) {
			// one grip over the weapon shoulder, the other down behind the hip: the same hand gets to either
			return place == Place.BACK ? Way.GRIP_UP : Way.HEAD_UP;
		}
		boolean tool = stack.is(ItemTags.AXES) || stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.HOES) || stack.is(ItemTags.SHOVELS)
			|| stack.getItem() instanceof net.minecraft.world.item.MaceItem;
		return tool ? Way.HEAD_UP : Way.GRIP_UP;
	}

	/** Its size on the body: as in the hand. */
	private static float size(final ItemStack stack, final Place place) {
		Weapons.Profile profile = Weapons.profile(stack);
		if (profile != null) {
			return switch (profile.style()) {
				case CLEAVE, REAP -> 1.105F;
				case DRAW -> 1.33F;
				case THRUST -> 1.2325F;
				case FLURRY -> 0.7225F;
				case SLASH -> 0.85F;
				default -> 1.02F;
			};
		}
		if (stack.getItem() instanceof ShieldItem) {
			return SHIELD;
		}
		if (stack.is(ItemTags.SPEARS) || stack.getItem() instanceof net.minecraft.world.item.TridentItem) {
			return 1.2F;
		}
		if (stack.getItem() instanceof BowItem || stack.getItem() instanceof CrossbowItem) {
			return 0.95F;
		}
		return place == Place.HIP ? BELTED : TOOL;
	}

	/** Its size where it stands by itself, as in the hand. */
	static float stood(final ItemStack stack) {
		return size(stack, Place.BACK);
	}

	/** Whether it stands on the end of its shaft, its head or its point up; a blade stands on its point with its grip to the hand. */
	static boolean stoodHeadUp(final ItemStack stack) {
		Weapons.Profile profile = Weapons.profile(stack);
		if (profile != null) {
			return switch (profile.style()) {
				case THRUST, SMASH, REAP -> true;
				default -> false;
			};
		}
		return !stack.is(ItemTags.SWORDS);
	}

	/** Where a place is on this body, given what else it wears. */
	private static At at(final Place place, final Way way, final AvatarRenderState state, final boolean crossed) {
		float[] pack = GearLayer.pack(state);
		float back = state.chestEquipment.isEmpty() ? BACK : ARMOURED;
		return switch (place) {
			case SCABBARD -> new At(4.7F, 10.6F, -2.6F, 0.24F, 0.0F, 64.0F, 90.0F);
			case HIP -> way == Way.HEAD_UP ? new At(-5.0F, 11.4F, -0.4F, 0.3F, 0.0F, 22.0F, 90.0F) : new At(-4.9F, 11.0F, -1.6F, 0.27F, 0.0F, 48.0F, 90.0F);
			case SMALL -> new At(0.0F, 11.2F, pack == null ? back - 0.3F : 3.0F, 0.0F, -72.0F, 0.0F, 0.0F);
			case BACK -> pack == null ? new At(-0.7F, 6.0F, back, 0.0F, -34.0F, 0.0F, 0.0F) : new At(-pack[1] - CLEAR, 5.2F, 4.6F, 0.05F, -4.0F, -4.0F, 90.0F);
			case BACK_OFF -> pack == null ? new At(0.0F, 6.0F, back + 1.0F, 0.0F, 34.0F, 0.0F, 0.0F) : new At(pack[1] + CLEAR, 5.2F, 4.6F, 0.05F, 4.0F, -4.0F, 90.0F);
			case OUTSIDE -> new At(0.0F, 6.2F, pack == null ? back + (crossed ? 0.4F : -1.6F) : pack[0] - 1.2F, 0.0F, 0.0F, 0.0F, 0.0F);
		};
	}

	/** From the body, in blocks, to the thing in its place there, as large as it is there. */
	private static Matrix4f set(final Place place, final Way way, final float size, final boolean framed, final AvatarRenderState state, final boolean crossed) {
		At at = at(place, way, state, crossed);
		int side = state.mainArm == HumanoidArm.RIGHT ? 1 : -1;
		Matrix4f set = new Matrix4f().translation(side * at.x() / 16.0F, at.y() / 16.0F, at.z() / 16.0F).rotateZ(side * at.roll() * Mth.DEG_TO_RAD)
			.rotateX(at.lean() * Mth.DEG_TO_RAD).rotateY(side * at.turn() * Mth.DEG_TO_RAD).scale(size).translate(0.0F, at.by() * LENGTH / 16.0F, 0.0F);
		// a picture has its grip low on the left and its point high on the right; the body's down is the picture's up
		set.rotateZ((way == Way.FACE ? 180.0F : way == Way.HEAD_UP ? 225.0F : 45.0F) * Mth.DEG_TO_RAD);
		// the game turns a thing on a wall to face whoever looks at it
		return framed ? set.rotateY(Mth.PI) : set;
	}

	/** From the body, in blocks, to the model of what hangs there: for the hand that goes to take it, or null for a thing with no shape of its own. */
	public static @Nullable Matrix4f placed(final LivingEntity entity, final ItemStack stack, final Place place, final AvatarRenderState state, final boolean crossed) {
		boolean ours = Weapons.profile(stack) != null;
		ItemStackRenderState item = new ItemStackRenderState();
		Minecraft.getInstance().getItemModelResolver().updateForLiving(item, stack, ours ? ItemDisplayContext.NONE : ItemDisplayContext.FIXED, entity);
		Matrix4f model = model(item);
		if (model == null) {
			return null;
		}
		Matrix4f there = set(place, way(stack, place), size(stack, place), !ours, state, crossed).mul(model);
		return stack.is(Items.TRIDENT) ? there.mul(PICTURE_OF_TRIDENT) : there;
	}

	/** The way the point of a thing lies in the model of it that a hand holds: a picture has it at the upper right. */
	public static Vector3f point(final ItemStack stack) {
		return stack.is(Items.TRIDENT) ? new Vector3f(0.0F, -1.0F, 0.0F) : new Vector3f(1.0F, 1.0F, 0.0F).normalize();
	}

	/** From where an item is drawn to its own model, or null for an item with nothing to draw. */
	public static @Nullable Matrix4f model(final ItemStackRenderState item) {
		ItemLayersAccessor layers = (ItemLayersAccessor) item;
		if (layers.mistinn$layerCount() == 0) {
			return null;
		}
		PoseStack.Pose display = new PoseStack.Pose();
		((ItemLayerAccessor) layers.mistinn$layers()[0]).mistinn$applyTransform(display);
		return new Matrix4f(display.pose());
	}

	@Override
	public void submit(final PoseStack pose, final SubmitNodeCollector collector, final int light, final AvatarRenderState state, final float yRot, final float xRot) {
		Shown shown = state.getData(KEY);
		if (shown == null) {
			return;
		}
		boolean crossed = shown.pieces().stream().anyMatch(piece -> piece.place() == Place.BACK || piece.place() == Place.BACK_OFF);
		pose.pushPose();
		this.getParentModel().body.translateAndRotate(pose);
		for (Piece piece : shown.pieces()) {
			pose.pushPose();
			pose.mulPose(set(piece.place(), piece.way(), piece.size(), piece.framed(), state, crossed));
			piece.item().submit(pose, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
			pose.popPose();
		}
		pose.popPose();
	}
}

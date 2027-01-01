package life.shizune.mistinn.client.path;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.client.anim.Poser;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import org.jspecify.annotations.Nullable;

/**
 * 3412．鏽錨使徒 in the player's shape, wearing the skin of whoever is looking: the hunter is you, as you would be if no
 * one moved you, with the chestplate, the scabbard and the skytow case they came in ({@link ApostleGear}); nothing else worn is drawn. They move by their own choreography ({@link ApostleModel}); the
 * whole body is carried by a move's root (a roll's turn, a leap's rise and flip, a spin) here.
 */
public class RustApostleRenderer extends HumanoidMobRenderer<RustApostle, ApostleRenderState, ApostleModel> {
	/** For the reel: a move held at a tick on every apostle, instead of what they are doing. */
	public static @Nullable ApostleMove previewMove;
	public static float previewTicks;
	public static @Nullable WeaponStyle previewStyle;
	/** For the reel's calibration: the arms' tracks set outright. */
	public static float @Nullable [] previewArms;
	/** For the reel: when not negative, every apostle walks at this pace, {@link #previewTicks} far into the stride. */
	public static float previewWalk = -1.0F;

	private final ApostleModel wide;
	private final ApostleModel slim;

	public RustApostleRenderer(final EntityRendererProvider.Context context) {
		super(context, new ApostleModel(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
		this.wide = this.model;
		this.slim = new ApostleModel(context.bakeLayer(ModelLayers.PLAYER_SLIM));
		this.addLayer(new ApostleGear.Armour(this, context, PlayerModelType.WIDE));
		this.addLayer(new ApostleGear.Armour(this, context, PlayerModelType.SLIM));
		this.addLayer(new ApostleGear.Scabbard(this));
		this.addLayer(new ApostleGear.Case(this, context));
		this.addLayer(new ApostleGear.Silk(this));
	}

	/** The Helm's skin: hunter No. 0001, in the station's oldest plate and the anchor's chain. */
	private static final net.minecraft.resources.Identifier HELM_TEXTURE = life.shizune.mistinn.Mistinn.id("textures/entity/udasru/helm_0001.png");
	private static final PlayerSkin HELM = PlayerSkin.insecure(new net.minecraft.core.ClientAsset.ResourceTexture(HELM_TEXTURE, HELM_TEXTURE), null, null,
		net.minecraft.world.entity.player.PlayerModelType.WIDE);

	/** The looker's own skin, as they chose it: not the tillers' clothes the way may put on them. */
	public static PlayerSkin own() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.getConnection() == null) {
			return DefaultPlayerSkin.getDefaultSkin();
		}
		PlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
		if (info == null) {
			return DefaultPlayerSkin.get(mc.player.getUUID());
		}
		PathSkins.bypass = true;
		try {
			return info.getSkin();
		} finally {
			PathSkins.bypass = false;
		}
	}

	@Override
	public ApostleRenderState createRenderState() {
		return new ApostleRenderState();
	}

	/**
	 * Where one thrown at a hunter is drawn: along the way they were thrown, to arrive as the blow does. What is
	 * {@code heard} of where they are comes a few ticks late, and would leave them short of the one they strike; once
	 * landed it catches up, and they are let go to it.
	 */
	public static net.minecraft.world.phys.Vec3 thrown(final RustApostle entity, final @Nullable ApostleMove move, final float moveTicks,
		final net.minecraft.world.phys.Vec3 heard) {
		if (move == null || !move.floors() || entity.lungeFrom == null) {
			return heard;
		}
		int from = move.impulses.getFirst().tick();
		int lands = move.hits.getFirst().tick();
		float flown = (moveTicks + 1.0F - from) / (lands - from);
		if (flown <= 0.0F) {
			return heard;
		}
		float u = Math.min(flown, 1.0F);
		org.joml.Vector3fc by = entity.getEntityData().get(RustApostle.DATA_LUNGE);
		net.minecraft.world.phys.Vec3 at = entity.lungeFrom.add(new net.minecraft.world.phys.Vec3(by.x(), by.y(), by.z()).scale(1.0 - (1.0 - u) * (1.0 - u)));
		if (move == ApostleMove.POUNCE) {
			at = at.add(0.0, 4.0 * life.shizune.mistinn.path.ApostleMedic.ARC * u * (1.0 - u), 0.0);
		}
		return at.lerp(heard, net.minecraft.util.Mth.clamp((moveTicks - 1.0F - lands) / 4.0F, 0.0F, 1.0F));
	}

	/** The hunter this one stands on, having brought them down; null when there is none. */
	private static net.minecraft.world.entity.player.@Nullable Player pinned(final RustApostle entity) {
		for (net.minecraft.world.entity.player.Player player : entity.level().players()) {
			life.shizune.mistinn.path.Floored.State lying = life.shizune.mistinn.path.Floored.get(player);
			if (lying != null && lying.pinned() && lying.by() == entity.getId()) {
				return player;
			}
		}
		return null;
	}

	private static life.shizune.mistinn.path.Floored.@Nullable State stoodOn(final RustApostle entity) {
		net.minecraft.world.entity.player.Player player = pinned(entity);
		return player == null ? null : life.shizune.mistinn.path.Floored.get(player);
	}

	/**
	 * Where they are drawn. Stood on a hunter they brought down, they are where that hunter is seen to be, so that
	 * nothing lags between the two; thrown at one, along the way they were thrown ({@link #thrown}); otherwise where
	 * they are {@code heard} to be.
	 */
	public static net.minecraft.world.phys.Vec3 drawn(final RustApostle entity, final @Nullable ApostleMove move, final float moveTicks,
		final net.minecraft.world.phys.Vec3 heard, final float partialTicks) {
		net.minecraft.world.entity.player.Player player = pinned(entity);
		if (player != null) {
			life.shizune.mistinn.path.Floored.State lying = life.shizune.mistinn.path.Floored.get(player);
			return life.shizune.mistinn.path.Floored.over(player.getPosition(partialTicks), lying, entity.level().getGameTime() - lying.since() + partialTicks);
		}
		return thrown(entity, move, moveTicks, heard);
	}

	/**
	 * Holding a hunter's blade, they are drawn by that hunter's clock: the take of what is asked now at how far its time
	 * has run, come into out of the one before; and how it went, come into out of where the asking stood.
	 */
	private static void bound(final RustApostle entity, final ApostleRenderState state, final float partialTicks) {
		if (state.move == null || !state.move.binds() || state.move == ApostleMove.BIND) {
			return;
		}
		for (net.minecraft.world.entity.player.Player player : entity.level().players()) {
			life.shizune.mistinn.path.BladeBind.State held = life.shizune.mistinn.path.BladeBind.get(player);
			if (held == null || held.by() != entity.getId()) {
				continue;
			}
			String folder = ApostleRenderState.folder + "bind_";
			life.shizune.mistinn.client.anim.Clip asked = life.shizune.mistinn.client.anim.Clip.find(folder + BoundPose.ASKED[held.wanted() % BoundPose.ASKED.length]);
			double now = entity.level().getGameTime() + (double) partialTicks;
			if (held.outcome() != life.shizune.mistinn.path.BladeBind.HELD) {
				if (state.move != ApostleMove.BIND_HOLD) {
					state.before = asked;
					state.beforeAt = BoundPose.settledAt(held);
					state.carried = net.minecraft.util.Mth.clamp(state.moveTicks / BoundPose.CROSS, 0.0F, 1.0F);
				}
			} else if (state.move == ApostleMove.BIND_HOLD && asked != null) {
				state.take = asked;
				state.takeAt = BoundPose.pressed(held, now);
				state.before = held.index() > 0 ? life.shizune.mistinn.client.anim.Clip.find(folder + BoundPose.ASKED[held.key(held.index() - 1) % BoundPose.ASKED.length])
					: life.shizune.mistinn.client.anim.Clip.find(ApostleRenderState.folder + ApostleMove.BIND.id);
				state.beforeAt = held.index() > 0 ? BoundPose.answeredAt(held) : (float) life.shizune.mistinn.path.ApostleBind.CATCH / ApostleMove.BIND.length;
				state.carried = net.minecraft.util.Mth.clamp((float) (now - held.asked()) / BoundPose.CROSS, 0.0F, 1.0F);
			}
			return;
		}
	}

	@Override
	public void extractRenderState(final RustApostle entity, final ApostleRenderState state, final float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.skin = entity.helm() ? HELM : own();
		state.style = WeaponStyle.of(entity.getMainHandItem());
		state.move = entity.move();
		state.drawn = entity.drawn();
		// the face, the legs and the feet stay as they are: of what is worn, only the chestplate and the case show
		state.headEquipment = net.minecraft.world.item.ItemStack.EMPTY;
		state.legsEquipment = net.minecraft.world.item.ItemStack.EMPTY;
		state.feetEquipment = net.minecraft.world.item.ItemStack.EMPTY;
		state.bugs = entity.getAttachedOrElse(life.shizune.mistinn.registry.MistinnAttachments.WORN_CASE, -1);
		state.moveTicks = state.move == null ? 0.0F
			: Math.max(0.0F, (float) (entity.level().getGameTime() - entity.moveStart()) + partialTicks - 1.0F);
		if (previewMove != null) {
			state.move = previewMove;
			state.moveTicks = previewTicks;
		}
		if (previewStyle != null) {
			state.style = previewStyle;
			state.drawn = true;
		}
		if (previewWalk >= 0.0F) {
			state.walkAnimationSpeed = previewWalk;
			state.walkAnimationPos = previewTicks;
		}
		ApostleWounds.feel(entity.getId(), entity.felt(), state.ageInTicks, state.wounds);
		state.walkAnimationPos = ApostleWounds.stride(state.walkAnimationPos, state.wounds);
		state.over = false;
		state.beside = false;
		state.take = null;
		state.before = null;
		state.carried = 1.0F;
		if (previewMove == null) {
			for (net.minecraft.world.entity.player.Player player : entity.level().players()) {
				life.shizune.mistinn.path.Floored.State lying = life.shizune.mistinn.path.Floored.get(player);
				state.beside |= lying != null && !lying.pinned() && lying.by() == entity.getId() && player.distanceToSqr(entity) < 16.0;
			}
			bound(entity, state, partialTicks);
			life.shizune.mistinn.path.Floored.State under = stoodOn(entity);
			net.minecraft.world.phys.Vec3 at = drawn(entity, state.move, state.moveTicks, new net.minecraft.world.phys.Vec3(state.x, state.y, state.z), partialTicks);
			state.x = at.x;
			state.y = at.y;
			state.z = at.z;
			if (under != null) {
				state.bodyRot = under.yaw() + 180.0F;
				state.yRot = 0.0F;
				state.over = true;
			}
		}
		state.pose();
		if (previewMove == null && previewStyle == null) {
			ApostleCarry.over(entity.getId(), state);
		}
		if (state.planted) {
			state.walkAnimationSpeed = 0.0F;
			state.yRot = 0.0F;
			state.xRot = 0.0F;
		}
		if (previewArms != null) {
			System.arraycopy(previewArms, 0, state.arms, 0, previewArms.length);
			state.posed = true;
			state.twoHanded = false;
		}
		// staged by a fight's opening or stood on the list's right, the clip is the whole of it
		life.shizune.mistinn.client.duel.DuelStage.Pose staged = life.shizune.mistinn.client.duel.DuelStage.sample(entity, partialTicks);
		state.setData(life.shizune.mistinn.client.duel.DuelStage.KEY, staged);
		if (staged != null) {
			state.move = null;
			state.posed = false;
			for (int i = 0; i < ApostleRenderState.SHEATH.length; i++) {
				state.sheath[i] = staged.clip().at("sheath." + ApostleRenderState.SHEATH[i], staged.p());
			}
			for (int i = ApostleRenderState.SHOULDER; i < ApostleRenderState.LIMBS.length; i++) {
				state.limbs[i] = staged.clip().at("limbs." + ApostleRenderState.LIMBS[i], staged.p());
			}
			state.arms[ApostleRenderState.ITEM] = staged.clip().at("third_person.item_x", staged.p());
			state.arms[ApostleRenderState.ROLL] = staged.clip().at("third_person.item_roll", staged.p());
			state.walkAnimationSpeed = 0.0F;
			state.hasRedOverlay = false;
			state.bodyRot = staged.yaw();
			state.yRot = 0.0F;
			state.xRot = 0.0F;
		}
		// the long sword is in the hand or in its scabbard, and never in both
		state.scabbard = ApostleGear.Scabbard.worn(state, entity.getAttachedOrElse(life.shizune.mistinn.registry.MistinnAttachments.WORN_SCABBARD, -1), state.home());
		if (state.scabbard != null && state.style == WeaponStyle.DRAW && state.home()) {
			state.rightHandItemState.clear();
		}
		state.silk = ApostleLine.of(entity, partialTicks);
		this.reach(state);
	}

	/** Which way the free arm has to be held for the hand to be on the line, in the body's own terms as its root has it turned this frame. */
	private void reach(final ApostleRenderState state) {
		state.reaching = 0.0F;
		if (state.silk.isEmpty() || state.move == null) {
			return;
		}
		ApostleLine.Silk silk = state.silk.getLast();
		PoseStack body = new PoseStack();
		this.setupRotations(state, body, state.bodyRot, state.scale);
		body.scale(-0.9375F, -0.9375F, 0.9375F);
		body.translate(0.0F, -1.501F, 0.0F);
		org.joml.Matrix4f back = body.last().pose().invert(new org.joml.Matrix4f());
		org.joml.Vector3f end = back.transformPosition(new org.joml.Vector3f((float) (silk.end().x - state.x), (float) (silk.end().y - state.y), (float) (silk.end().z - state.z)));
		// from the shoulder, near enough: how the back is turned moves it a hand's breadth
		end.sub(0.3F, 0.15F, 0.0F);
		if (end.lengthSquared() > 0.01F) {
			state.reach.set(end.normalize());
			state.reaching = ApostleLine.reach(state.move, state.moveTicks, silk);
		}
	}

	@Override
	protected boolean affectedByCulling(final RustApostle entity) {
		// the silk may be in sight when they are not
		return !ApostleLine.any(entity) && super.affectedByCulling(entity);
	}

	@Override
	protected void setupRotations(final ApostleRenderState state, final PoseStack pose, final float bodyRot, final float entityScale) {
		super.setupRotations(state, pose, bodyRot, entityScale);
		life.shizune.mistinn.client.duel.DuelStage.Pose staged = state.getData(life.shizune.mistinn.client.duel.DuelStage.KEY);
		if (staged != null) {
			Poser.root(staged.clip(), staged.p(), pose, 1, entityScale);
		} else if (state.move != null || state.carrying) {
			float[] r = state.root;
			Poser.root(r[0], r[1], r[2], r[3], r[4], r[5], state.pivot, pose, 1, entityScale);
		}
	}

	@Override
	public void submit(final ApostleRenderState state, final PoseStack poseStack, final SubmitNodeCollector collector, final CameraRenderState camera) {
		this.model = state.skin.model() == PlayerModelType.SLIM ? this.slim : this.wide;
		super.submit(state, poseStack, collector, camera);
	}

	@Override
	public Identifier getTextureLocation(final ApostleRenderState state) {
		return state.skin.body().texturePath();
	}
}

package life.shizune.mistinn.client.comrade;

import com.mojang.blaze3d.vertex.PoseStack;
import life.shizune.mistinn.client.anim.Poser;
import life.shizune.mistinn.client.path.ApostleCarry;
import life.shizune.mistinn.client.path.ApostleGear;
import life.shizune.mistinn.client.path.ApostleModel;
import life.shizune.mistinn.client.path.ApostleRenderState;
import life.shizune.mistinn.client.path.ApostleWounds;
import life.shizune.mistinn.client.path.RustApostleRenderer;
import life.shizune.mistinn.client.station.StationHandRenderer;
import life.shizune.mistinn.comrade.Comrade;
import life.shizune.mistinn.comrade.ComradeMove;
import life.shizune.mistinn.comrade.ComradeWho;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.station.StaffRole;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.projectile.ArrowModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Those who come along, in the player's shape: 3412 in the skin of whoever looks, as ever, and the two from the village in their own. */
public final class ComradeRenderer extends HumanoidMobRenderer<Comrade, ApostleRenderState, ApostleModel> {
	/** From when to when into it they have somebody on their line, in ticks. */
	private static final float OUT = 3.0F;
	private static final float IN = 15.0F;
	private final ApostleModel wide;
	private final ApostleModel slim;
	private final ArrowModel arrow;
	/** How far round them something of theirs may be in the air. */
	private static final double ABOUT = 12.0;

	public ComradeRenderer(final EntityRendererProvider.Context context) {
		super(context, new ApostleModel(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
		this.wide = this.model;
		this.slim = new ApostleModel(context.bakeLayer(ModelLayers.PLAYER_SLIM));
		this.addLayer(new ApostleGear.Armour(this, context, PlayerModelType.WIDE));
		this.addLayer(new ApostleGear.Armour(this, context, PlayerModelType.SLIM));
		this.addLayer(new ApostleGear.Scabbard(this));
		this.addLayer(new ApostleGear.Case(this, context));
		this.arrow = new ArrowModel(context.bakeLayer(ModelLayers.ARROW));
		this.addLayer(new ComradeGear.Nocked(this, this.arrow));
		this.addLayer(new ComradeGear.Lines(this));
	}

	/** The skin each of them is drawn in. */
	public static PlayerSkin skin(final ComradeWho who) {
		return switch (who) {
			case APOSTLE -> RustApostleRenderer.own();
			case CLARE -> StationHandRenderer.skin(StaffRole.GODFIRE_QUEST);
			case MAREN -> StationHandRenderer.skin(StaffRole.GODFIRE_HALL);
		};
	}

	@Override
	public ApostleRenderState createRenderState() {
		return new ComradeRenderState();
	}

	@Override
	public void extractRenderState(final Comrade entity, final ApostleRenderState into, final float partialTicks) {
		if (!(into instanceof ComradeRenderState state)) {
			super.extractRenderState(entity, into, partialTicks);
			return;
		}
		state.who = entity.who();
		state.arm = entity.arm();
		state.act = entity.move();
		state.far = entity.far();
		for (int i = 0; i < state.hands.length; i++) {
			state.hands[i] = entity.hand(i);
		}
		state.moveTicks = state.act == null ? 0.0F : Math.max(0.0F, (float) (entity.level().getGameTime() - entity.moveStart()) + partialTicks - 1.0F);
		state.hauled = state.act == ComradeMove.SILK_SAVE && state.moveTicks > OUT && state.moveTicks < IN ? hauled(entity, partialTicks) : null;
		state.tells();
		entity.drawn = state.ticks();
		super.extractRenderState(entity, into, partialTicks);
		this.hands(entity, state);
		state.skin = skin(state.who);
		state.style = WeaponStyle.of(entity.getMainHandItem());
		state.headEquipment = ItemStack.EMPTY;
		state.legsEquipment = ItemStack.EMPTY;
		state.feetEquipment = ItemStack.EMPTY;
		state.bugs = entity.getAttachedOrElse(MistinnAttachments.WORN_CASE, -1);
		ApostleWounds.feel(entity.getId(), entity.felt(), state.ageInTicks, state.wounds);
		state.walkAnimationPos = ApostleWounds.stride(state.walkAnimationPos, state.wounds);
		state.pose();
		ApostleCarry.over(entity.getId(), state);
		if (state.planted) {
			state.walkAnimationSpeed = 0.0F;
			state.yRot = 0.0F;
			state.xRot = 0.0F;
		}
		state.scabbard = ApostleGear.Scabbard.worn(state, entity.getAttachedOrElse(MistinnAttachments.WORN_SCABBARD, -1), state.home());
		if (state.scabbard != null && state.style == WeaponStyle.DRAW && state.home()) {
			state.rightHandItemState.clear();
		}
	}

	/** Whoever they have on their line: the nearest to where that goes. */
	private static @Nullable Vec3 hauled(final Comrade entity, final float partialTicks) {
		Vec3 at = entity.position().add(Vec3.directionFromRotation(0.0F, entity.getYRot()).scale(entity.far()));
		Player one = entity.level().getNearestPlayer(at.x, at.y, at.z, 9.0, false);
		return one == null ? null : one.getPosition(partialTicks).add(0.0, 1.0, 0.0);
	}

	/** What the take has in their hands, and out of them. */
	private void hands(final Comrade entity, final ComradeRenderState state) {
		if (state.held < 0) {
			state.rightHandItemState.clear();
		} else if (state.act != null && state.brought(state.held) != state.arm) {
			this.itemModelResolver.updateForLiving(state.rightHandItemState, new ItemStack(state.brought(state.held).item()), ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, entity);
		}
		if (!state.shielded) {
			state.leftHandItemState.clear();
		}
		for (ComradeRenderState.Loose one : state.loose) {
			if (one.what < ComradeRenderState.SHIELD) {
				this.itemModelResolver.updateForLiving(one.item, new ItemStack(state.brought(one.what).item()), ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, entity);
			} else if (one.what == ComradeRenderState.SHIELD) {
				this.itemModelResolver.updateForLiving(one.item, new ItemStack(Items.SHIELD), ItemDisplayContext.THIRD_PERSON_LEFT_HAND, entity);
			}
		}
	}

	/** What they have thrown is to be seen even when they are not. */
	@Override
	protected AABB getBoundingBoxForCulling(final Comrade entity, final float partialTicks) {
		AABB box = super.getBoundingBoxForCulling(entity, partialTicks);
		return entity.move() == null ? box : box.inflate(ABOUT, 4.0, ABOUT);
	}

	@Override
	protected void setupRotations(final ApostleRenderState state, final PoseStack pose, final float bodyRot, final float entityScale) {
		super.setupRotations(state, pose, bodyRot, entityScale);
		if (state instanceof ComradeRenderState comrade && (comrade.act != null || comrade.carrying)) {
			float[] r = state.root;
			Poser.root(r[0], r[1], r[2], r[3], r[4], r[5], state.pivot, pose, 1, entityScale);
		}
	}

	@Override
	public void submit(final ApostleRenderState state, final PoseStack pose, final SubmitNodeCollector collector, final CameraRenderState camera) {
		this.model = state.skin.model() == PlayerModelType.SLIM ? this.slim : this.wide;
		super.submit(state, pose, collector, camera);
		if (state instanceof ComradeRenderState comrade) {
			ComradeGear.loose(comrade, this.arrow, pose, collector);
		}
	}

	@Override
	public Identifier getTextureLocation(final ApostleRenderState state) {
		return state.skin.body().texturePath();
	}
}

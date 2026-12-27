package life.shizune.mistinn.client.wild;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.gear.CarriedLight;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 眼睛的反光: a beast's eyes give back a light carried towards them in the dark, green in cats and foxes, amber in wolves, pale in
 * what grazes. They show long before the beast itself does, and only while it looks this way. Nothing that used to be a
 * person has such eyes.
 */
public final class EyeShine {
	/** How strong the shine is on this one now, nought to one. */
	public static final RenderStateDataKey<Float> KEY = RenderStateDataKey.create(() -> "mistinn:eye shine");
	/** From how near to how far off it shows. */
	private static final double NEAR = 2.5;
	private static final double FAR = 40.0;
	/** The light on the beast at which nothing is left of it. */
	private static final float LIT = 9.0F;
	/** How far round to the side a beast that looks ahead may be turned, and one with its eyes on the sides of its head. */
	private static final double AHEAD = 0.45;
	private static final double ASIDE = -0.1;
	private static final int GREEN = 0xC8FFB0;
	private static final int AMBER = 0xFFD890;
	private static final int PALE = 0xCDF6FF;

	/** What the eyes of a kind look like: where on its skin they are, the colour they give back and how far round they see. */
	private record Eyes(Identifier mask, int colour, double round) {
	}

	private static final Map<EntityType<?>, Eyes> KINDS = new HashMap<>();

	private EyeShine() {
	}

	private static void kind(final String mask, final int colour, final double round, final EntityType<?>... types) {
		Eyes eyes = new Eyes(Mistinn.id("textures/entity/eyes/" + mask + ".png"), colour, round);
		for (EntityType<?> type : types) {
			KINDS.put(type, eyes);
		}
	}

	public static void register() {
		kind("cow", PALE, ASIDE, EntityTypes.COW, EntityTypes.MOOSHROOM);
		kind("sheep", PALE, ASIDE, EntityTypes.SHEEP);
		kind("goat", AMBER, ASIDE, EntityTypes.GOAT);
		kind("horse", PALE, ASIDE, EntityTypes.HORSE, EntityTypes.DONKEY, EntityTypes.MULE);
		kind("fox", GREEN, AHEAD, EntityTypes.FOX);
		kind("wolf", AMBER, AHEAD, EntityTypes.WOLF);
		kind("cat", GREEN, AHEAD, EntityTypes.CAT, EntityTypes.OCELOT);
		kind("jade_antelope", PALE, ASIDE, MistinnEntities.JADE_ANTELOPE);
		kind("crystal_sheep", PALE, ASIDE, MistinnEntities.CRYSTAL_SHEEP);
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			Eyes eyes = KINDS.get(type);
			if (eyes != null) {
				helper.register(layer(renderer, eyes));
			}
		});
	}

	/** The layer for one kind; the renderer's own types only have to agree with themselves. */
	@SuppressWarnings("unchecked")
	private static <S extends LivingEntityRenderState, M extends EntityModel<S>> RenderLayer<S, M> layer(final LivingEntityRenderer<?, ?, ?> renderer, final Eyes eyes) {
		return new Layer<>((RenderLayerParent<S, M>) (RenderLayerParent<?, ?>) renderer, eyes);
	}

	/** Works out how strongly this one's eyes shine back at the camera, for its render state. */
	public static void extract(final LivingEntity beast, final LivingEntityRenderState state, final float partialTicks) {
		Eyes eyes = KINDS.get(beast.getType());
		float shine = eyes == null || state.isBaby || beast.isSleeping() || Dozing.shut(beast) || beast.isDeadOrDying() ? 0.0F : shine(beast, eyes, partialTicks);
		state.setData(KEY, shine > 0.02F ? shine : null);
	}

	private static float shine(final LivingEntity beast, final Eyes eyes, final float partialTicks) {
		Minecraft mc = Minecraft.getInstance();
		Entity watcher = mc.getCameraEntity();
		if (watcher == null || watcher == beast) {
			return 0.0F;
		}
		int carried = CarriedLight.bright(watcher);
		if (carried <= 0) {
			return 0.0F;
		}
		Vec3 to = watcher.getEyePosition(partialTicks).subtract(beast.getEyePosition(partialTicks));
		double far = to.length();
		if (far < NEAR || far > FAR) {
			return 0.0F;
		}
		double facing = beast.getViewVector(partialTicks).dot(to.scale(1.0 / far));
		if (facing <= eyes.round) {
			return 0.0F;
		}
		return strength(carried, far, (facing - eyes.round) / 0.3, dark(beast));
	}

	/** How strong it is for a light this bright, this far off, turned this well towards it, in this much dark. */
	static float strength(final int carried, final double far, final double turned, final float dark) {
		float reach = (float) (FAR * carried / CarriedLight.FLARE);
		float away = Mth.clamp((reach - (float) far) / (reach * 0.4F), 0.0F, 1.0F);
		float close = Mth.clamp((float) (far - NEAR) / 3.0F, 0.0F, 1.0F);
		return away * close * dark * Mth.clamp((float) turned, 0.0F, 1.0F);
	}

	/** How dark it is where the beast stands, by what is lit there and by the sky as it is now. */
	private static float dark(final LivingEntity beast) {
		BlockPos at = BlockPos.containing(beast.getEyePosition());
		int sky = beast.level().getBrightness(LightLayer.SKY, at) - beast.level().getSkyDarken();
		int light = Math.max(beast.level().getBrightness(LightLayer.BLOCK, at), sky);
		return Mth.clamp((LIT - light) / 4.0F, 0.0F, 1.0F);
	}

	private static final class Layer<S extends LivingEntityRenderState, M extends EntityModel<S>> extends RenderLayer<S, M> {
		private final Eyes eyes;

		private Layer(final RenderLayerParent<S, M> parent, final Eyes eyes) {
			super(parent);
			this.eyes = eyes;
		}

		@Override
		public void submit(final PoseStack poseStack, final SubmitNodeCollector collector, final int light, final S state, final float yRot, final float xRot) {
			@Nullable Float shine = state.getData(KEY);
			if (shine == null || state.isInvisible) {
				return;
			}
			collector.order(1).submitModel(this.getParentModel(), state, poseStack, RenderTypes.eyes(this.eyes.mask), light, OverlayTexture.NO_OVERLAY,
				ARGB.color((int) (shine * 255.0F), this.eyes.colour), null, state.outlineColor);
		}
	}
}

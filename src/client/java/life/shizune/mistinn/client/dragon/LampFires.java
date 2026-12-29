package life.shizune.mistinn.client.dragon;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.EffectVertex;
import life.shizune.mistinn.dragon.DragonPlace;
import life.shizune.mistinn.duel.Duel;
import life.shizune.mistinn.duel.DuelGround;
import life.shizune.mistinn.registry.DragonSounds;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Vec3i;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The cold flames on the lamps that stand round the white dragon's ground. Which of them burn is read off the ground itself. */
final class LampFires {
	private static final RenderStateDataKey<List<Flame>> SHOWN = RenderStateDataKey.create(() -> "Mistinn lamp fires");
	private static final RenderType SHEET = RenderTypes.entityTranslucentEmissive(Mistinn.id("textures/entity/ghost_fire/kept.png"));
	/** A flame's four pictures lie side by side on the sheet of the lamps about the dragon. */
	private static final float WIDE = 16.0F / 64.0F;
	private static final float TOP = 16.0F / 48.0F;
	private static final float FOOT = 40.0F / 48.0F;
	private static final double HALF = 0.36;
	private static final double TALL = 1.08;
	/** How far over the foot of its block a lamp's wick is. */
	private static final double WICK = 0.42;
	private static final float COMES = 0.14F;
	/** How far the light of one is seen about it, from near by and for every block further off, and how far it falls on the salt. */
	private static final double ABOUT = 1.15;
	private static final double FURTHER = 0.034;
	private static final double UNDER = 3.4;

	private static final float[] NOW = new float[DragonPlace.RING.size()];
	private static final float[] WAS = new float[DragonPlace.RING.size()];

	/** One of them as it is seen from the eye. */
	private record Flame(Vec3 foot, double floor, float strong, int frame) {
	}

	private LampFires() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(LampFires::tick);
		LevelExtractionEvents.END_EXTRACTION.register(LampFires::extract);
		LevelRenderEvents.COLLECT_SUBMITS.register(LampFires::submit);
	}

	private static boolean near(final Minecraft mc) {
		return mc.level != null && mc.player != null && mc.level.dimension().equals(DuelGround.KEY)
			&& mc.player.position().distanceToSqr(Duel.WHITE_DRAGON.centre()) < 160.0 * 160.0;
	}

	private static void tick(final Minecraft mc) {
		if (!near(mc)) {
			return;
		}
		int nearest = -1;
		double least = 18.0 * 18.0;
		for (int i = 0; i < NOW.length; i++) {
			Vec3i lamp = DragonPlace.RING.get(i);
			boolean burns = mc.level.getBlockState(Duel.WHITE_DRAGON.origin.offset(lamp).above()).is(Blocks.LIGHT);
			WAS[i] = NOW[i];
			NOW[i] = Math.clamp(NOW[i] + (burns ? COMES : -COMES), 0.0F, 1.0F);
			double far = Vec3.atCenterOf(Duel.WHITE_DRAGON.origin.offset(lamp)).distanceToSqr(mc.player.getEyePosition());
			if (burns && far < least) {
				least = far;
				nearest = i;
			}
		}
		if (nearest >= 0 && mc.level.getGameTime() % 90L == 0L) {
			Vec3 at = Vec3.atCenterOf(Duel.WHITE_DRAGON.origin.offset(DragonPlace.RING.get(nearest)));
			mc.level.playLocalSound(at.x, at.y, at.z, DragonSounds.LAMP_BURNS, SoundSource.BLOCKS, 0.5F, 1.0F, false);
		}
	}

	private static void extract(final LevelExtractionContext context) {
		Minecraft mc = Minecraft.getInstance();
		List<Flame> shown = new ArrayList<>();
		if (near(mc)) {
			Vec3 eye = context.camera().position();
			float partial = context.deltaTracker().getGameTimeDeltaPartialTick(true);
			for (int i = 0; i < NOW.length; i++) {
				float strong = WAS[i] + (NOW[i] - WAS[i]) * partial;
				if (strong > 0.02F) {
					Vec3 foot = Vec3.atBottomCenterOf(Duel.WHITE_DRAGON.origin.offset(DragonPlace.RING.get(i))).add(0.0, WICK, 0.0).subtract(eye);
					shown.add(new Flame(foot, Duel.WHITE_DRAGON.origin.getY() + 1.03 - eye.y, strong, (int) (mc.level.getGameTime() / 4L + i * 3L) & 3));
				}
			}
		}
		((FabricRenderState) context.levelState()).setData(SHOWN, shown);
	}

	private static void submit(final LevelRenderContext context) {
		List<Flame> shown = ((FabricRenderState) context.levelState()).getData(SHOWN);
		if (shown == null || shown.isEmpty()) {
			return;
		}
		context.submitNodeCollector().submitCustomGeometry(context.poseStack(), RenderTypes.lightning(), (pose, into) -> {
			for (Flame each : shown) {
				float beats = each.strong * (0.94F + 0.06F * Mth.sin(each.frame * 1.7F));
				Halo.under(pose, into, new Vec3(each.foot.x, each.floor, each.foot.z), UNDER, Halo.COLD, 0.26F * beats);
				Halo.about(pose, into, each.foot.add(0.0, TALL * 0.42, 0.0), Vec3.ZERO, ABOUT + FURTHER * each.foot.length(), Halo.COLD, 0.42F * beats);
			}
		});
		context.submitNodeCollector().submitCustomGeometry(context.poseStack(), SHEET, (pose, into) -> {
			for (Flame each : shown) {
				// it stands up, and turns to whoever looks
				Vec3 across = new Vec3(-each.foot.z, 0.0, each.foot.x).normalize().scale(HALF * (0.6 + 0.4 * each.strong));
				Vec3 top = each.foot.add(0.0, TALL * each.strong, 0.0);
				int colour = (int) (Math.min(1.0F, each.strong * 1.4F) * 255.0F) << 24 | 0xFFFFFF;
				float u = each.frame * WIDE;
				for (int side = -1; side <= 1; side += 2) {
					Vec3 out = across.scale(side);
					EffectVertex.put(pose, into, each.foot.subtract(out), colour, u, FOOT);
					EffectVertex.put(pose, into, each.foot.add(out), colour, u + WIDE, FOOT);
					EffectVertex.put(pose, into, top.add(out), colour, u + WIDE, TOP);
					EffectVertex.put(pose, into, top.subtract(out), colour, u, TOP);
				}
			}
		});
	}
}

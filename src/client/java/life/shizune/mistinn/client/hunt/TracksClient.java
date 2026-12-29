package life.shizune.mistinn.client.hunt;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.wild.Footprints;
import life.shizune.mistinn.hunt.BeastTracks;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The prints great beasts have left ({@link BeastTracks}), as they are seen, and read: a hunter who crouches over one learns
 * whose it is, how old, and which way it went; and for a while after, that trail stands out from the ground, and the light on
 * it runs the way the beast did.
 */
public final class TracksClient {
	private static final RenderType PRINTS = RenderTypes.entityTranslucent(Mistinn.id("textures/effect/beast_tracks.png"), false);
	private static final RenderType LIT = RenderTypes.entityTranslucentEmissive(Mistinn.id("textures/effect/beast_tracks_lit.png"));
	private static final RenderStateDataKey<List<Footprints.Shown>> SHOWN = RenderStateDataKey.create(() -> "Mistinn beast tracks");
	private static final RenderStateDataKey<List<Footprints.Shown>> SHINING = RenderStateDataKey.create(() -> "Mistinn beast tracks read");
	private static final int PICTURES = BeastTracks.Foot.values().length;
	/** For what part of its time a print is fading. */
	private static final float FADES = 0.6F;
	/** How long a hunter looks before they have it, how near they must be, and how long the trail stands out after. */
	private static final int LOOKS = 8;
	private static final double REACH = 3.2;
	private static final int FOLLOWS = 400;
	/** How many prints further along the way is told from, and how many there are from one run of light to the next. */
	private static final int AHEAD = 6;
	private static final float APART = 9.0F;

	private static List<BeastTracks.Trail> trails = List.of();
	private static int[][] lights = new int[0][];
	private static @Nullable ClientLevel where;
	/** Ticks since they were sent; and since the hunter crouched over one. */
	private static int since;
	private static int looking;
	private static int following;
	/** A print of the trail that is followed: lists come and go, the ground stays. */
	private static @Nullable Vec3 follows;

	private TracksClient() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(BeastTracks.Payload.TYPE, (payload, context) -> {
			trails = payload.trails();
			since = 0;
			light(context.player().level() instanceof ClientLevel level ? level : null);
		});
		ClientTickEvents.END_CLIENT_TICK.register(TracksClient::tick);
		LevelExtractionEvents.END_EXTRACTION.register(TracksClient::extract);
		LevelRenderEvents.COLLECT_SUBMITS.register(TracksClient::submit);
	}

	private static void light(final @Nullable ClientLevel level) {
		lights = trails.stream().map(trail -> trail.prints().stream().mapToInt(print -> level == null ? 0 : Footprints.light(level, print.at)).toArray()).toArray(int[][]::new);
	}

	private static void tick(final Minecraft mc) {
		if (mc.level != where) {
			where = mc.level;
			trails = List.of();
			following = 0;
			looking = 0;
		}
		if (mc.level == null || mc.player == null || mc.isPaused()) {
			return;
		}
		since++;
		following = Math.max(0, following - 1);
		if (since % 20 == 0) {
			light(mc.level);
		}
		read(mc, mc.player);
	}

	private static void read(final Minecraft mc, final LocalPlayer hunter) {
		if (trails.isEmpty() || !hunter.isCrouching() || !hunter.onGround() || hunter.isSpectator() || hunter.getDeltaMovement().horizontalDistanceSqr() > 0.01) {
			looking = 0;
			return;
		}
		Vec3 eye = mc.hitResult != null && mc.hitResult.getType() == HitResult.Type.BLOCK ? mc.hitResult.getLocation() : hunter.position();
		BeastTracks.Trail over = null;
		int which = -1;
		double nearest = REACH * REACH;
		for (BeastTracks.Trail trail : trails) {
			for (int i = 0; i < trail.prints().size(); i++) {
				BeastTracks.Print print = trail.prints().get(i);
				double far = print.at.distanceToSqr(eye);
				if (far < nearest && print.at.closerThan(hunter.position(), REACH * 1.6)) {
					nearest = far;
					over = trail;
					which = i;
				}
			}
		}
		if (over == null) {
			looking = 0;
			return;
		}
		if (++looking < LOOKS) {
			return;
		}
		if (looking == LOOKS) {
			mc.level.playLocalSound(hunter.blockPosition(), SoundEvents.BRUSH_SAND, hunter.getSoundSource(), 0.35F, 0.8F, false);
		}
		if (looking % 10 == LOOKS) {
			hunter.sendOverlayMessage(told(over, which));
		}
		follows = over.prints().get(which).at;
		following = FOLLOWS;
	}

	/** What there is to be read out of a print: whose it is, how old, which way it went, and whether it went well. */
	private static Component told(final BeastTracks.Trail trail, final int which) {
		List<BeastTracks.Print> prints = trail.prints();
		BeastTracks.Print print = prints.get(which);
		int worn = print.worn() + since;
		Vec3 way = prints.get(Math.min(prints.size() - 1, which + AHEAD)).at.subtract(print.at);
		double yaw = way.horizontalDistanceSqr() < 1.0 ? print.yaw : Mth.atan2(-way.x, way.z) * Mth.RAD_TO_DEG;
		int point = Math.floorMod(Math.round((float) (yaw + 180.0) / 45.0F), 8);
		MutableComponent said = Component.translatable("message.mistinn.tracks." + (worn < BeastTracks.FRESH ? "fresh" : worn < BeastTracks.OLD ? "while" : "old"),
			trail.kind().getDescription(), Component.translatable("direction.mistinn." + new String[] {"n", "ne", "e", "se", "s", "sw", "w", "nw"}[point]));
		return trail.limps() ? said.append(Component.translatable("message.mistinn.tracks.limps")) : said;
	}

	private static void extract(final LevelExtractionContext context) {
		Vec3 eye = context.camera().position();
		List<Footprints.Shown> shown = new ArrayList<>();
		List<Footprints.Shown> shining = new ArrayList<>();
		float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
		for (int t = 0; t < trails.size() && t < lights.length; t++) {
			List<BeastTracks.Print> prints = trails.get(t).prints();
			Vec3 at = follows;
			boolean followed = following > 0 && at != null && prints.stream().anyMatch(print -> print.at.distanceToSqr(at) < 0.01);
			for (int i = 0; i < prints.size(); i++) {
				BeastTracks.Print print = prints.get(i);
				float strength = Mth.clamp((1.0F - (float) (print.worn() + since) / BeastTracks.LASTS) / FADES, 0.0F, 1.0F);
				if (strength <= 0.02F) {
					continue;
				}
				Vec3 ahead = Vec3.directionFromRotation(0.0F, print.yaw);
				int color = (int) ((0.35F + 0.65F * strength) * 255.0F) << 24 | 0xFFFFFF;
				shown.add(new Footprints.Shown(print.at.subtract(eye), ahead, print.foot.ordinal(), print.size, lights[t][i], color));
				if (followed) {
					float run = i / APART - (FOLLOWS - following + partial) / 14.0F;
					float lit = Math.max(0.16F, 1.0F - 3.2F * (Mth.ceil(run) - run)) * Math.min(1.0F, following / 40.0F);
					Vec3 over = print.at.subtract(eye).add(0.0, 0.004, 0.0);
					shining.add(new Footprints.Shown(over, ahead, print.foot.ordinal(), print.size, LightCoordsUtil.FULL_BRIGHT, (int) (lit * 200.0F) << 24 | 0xFFFFFF));
				}
			}
		}
		((FabricRenderState) context.levelState()).setData(SHOWN, shown);
		((FabricRenderState) context.levelState()).setData(SHINING, shining);
	}

	private static void submit(final LevelRenderContext context) {
		Footprints.draw(context, ((FabricRenderState) context.levelState()).getData(SHOWN), PRINTS, PICTURES);
		Footprints.draw(context, ((FabricRenderState) context.levelState()).getData(SHINING), LIT, PICTURES);
	}

	/** How many there are to be seen now, and whether a trail is being followed, for tests. */
	public static int count() {
		return trails.stream().mapToInt(trail -> trail.prints().size()).sum();
	}

	public static boolean following() {
		return following > 0;
	}
}

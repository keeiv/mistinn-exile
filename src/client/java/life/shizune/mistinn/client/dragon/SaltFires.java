package life.shizune.mistinn.client.dragon;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.EffectVertex;
import life.shizune.mistinn.dragon.SaltFire;
import life.shizune.mistinn.dragon.SaltFirePayload;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.registry.DragonSounds;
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
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Draws the salt the white dragon sets to burn: the cracks that run out through it and brighten, the light its eyes lay on
 * it, the flames that stand up out of it a block at a time, and its breath. All of it is worked out from the same numbers
 * whoever is there is burnt by.
 */
public final class SaltFires {
	private static final RenderStateDataKey<Shown> SHOWN = RenderStateDataKey.create(() -> "Mistinn salt fires");
	private static final RenderType CRACK = sheet("salt_crack");
	private static final RenderType FIRE = sheet("salt_fire");
	private static final RenderType EMBER = sheet("ember");
	private static final int FRAMES = 8;
	/** The cracks are drawn over so many blocks before they come round again. */
	private static final int CRACKS = 4;
	/** How long the cracks are seen after the fire has gone, and how long those that will not burn after all take to go. */
	private static final float COOLS = 26.0F;
	private static final float QUENCHES = 9.0F;
	/** The salt whitens this long before it burns. */
	private static final float WHITENS = 9.0F;
	/** How strongly salt that is going to burn is lit from under. */
	private static final float WARNS = 0.2F;
	/** How long a flame takes to stand up, and to go. */
	private static final float STANDS = 2.6F;
	private static final float GOES = 6.0F;
	private static final double TALL = 2.6;
	private static final double WIDE = 0.68;
	/** The blue of its light, and the white the salt goes. */
	private static final int LIGHT = 0x3C7DFF;
	private static final int WHITE = 0xB8E4FF;
	private static final int SHAFTS = 11;
	private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

	/** One block of the salt: its middle, how far out it is, and a number of its own. */
	private record Cell(Vec3 at, double out, int number) {
	}

	/** One stretch of it, and what is known of it here. */
	private static final class Stretch {
		final SaltFire fire;
		final List<Cell> cells = new ArrayList<>();
		boolean shaded;
		long quenched = Long.MAX_VALUE;
		boolean cracked;
		boolean burst;

		Stretch(final SaltFire fire) {
			this.fire = fire;
		}

		double tick(final long now, final float partial) {
			return now + partial - this.fire.begun();
		}

		/** How much of it is left to be seen, if it is not going to burn after all. */
		float left(final long now, final float partial) {
			return this.quenched == Long.MAX_VALUE ? 1.0F : Math.max(0.0F, 1.0F - (now + partial - this.quenched) / QUENCHES);
		}
	}

	/** What there is to draw in a frame, about whoever looks. */
	private record Shown(List<Tile> cracks, List<Tile> glows, List<Flame> flames, List<Flame> embers, List<Shaft> shafts) {
	}

	private record Tile(Vec3 at, int colour, float u, float v) {
	}

	/** A flame on its foot, standing this way. */
	private record Flame(Vec3 foot, Vec3 up, double half, double tall, int frame, float alpha) {
	}

	/** A sheet of light from a point to the ground. */
	private record Shaft(Vec3 from, Vec3 left, Vec3 right, int colour) {
	}

	private static final List<Stretch> LIES = new ArrayList<>();
	private static @Nullable ClientLevel where;
	private static Vec3 mouthWas = Vec3.ZERO;
	private static Vec3 mouth = Vec3.ZERO;
	private static int mouthOf = -1;

	private SaltFires() {
	}

	private static RenderType sheet(final String name) {
		return RenderTypes.entityTranslucentEmissive(Mistinn.id("textures/entity/ghost_fire/" + name + ".png"));
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(SaltFirePayload.TYPE, (payload, context) -> told(payload, context.client().level));
		ClientTickEvents.END_CLIENT_TICK.register(SaltFires::tick);
		LevelExtractionEvents.END_EXTRACTION.register(SaltFires::extract);
		LevelRenderEvents.COLLECT_SUBMITS.register(SaltFires::submit);
	}

	private static void told(final SaltFirePayload payload, final @Nullable ClientLevel level) {
		if (level == null) {
			return;
		}
		if (!payload.quenched()) {
			Stretch stretch = new Stretch(payload.fire());
			lay(level, stretch);
			LIES.add(stretch);
			return;
		}
		for (Stretch each : LIES) {
			if (each.fire.begun() == payload.fire().begun() && each.fire.cracks() == payload.fire().cracks() && each.fire.dragon() == payload.fire().dragon()) {
				each.quenched = level.getGameTime();
			}
		}
	}

	/** Finds every block of the ground it covers. */
	private static void lay(final ClientLevel level, final Stretch stretch) {
		SaltFire fire = stretch.fire;
		int reach = Mth.ceil(fire.far()) + 1;
		int midX = Mth.floor(fire.at().x);
		int midZ = Mth.floor(fire.at().z);
		for (int x = midX - reach; x <= midX + reach; x++) {
			for (int z = midZ - reach; z <= midZ + reach; z++) {
				// a block nobody can stand on without being let off is left bare
				if (!fire.covers(x + 0.5, z + 0.5, -0.15)) {
					continue;
				}
				double top = ground(level, x, fire.at().y, z);
				if (!Double.isNaN(top)) {
					stretch.cells.add(new Cell(new Vec3(x + 0.5, top, z + 0.5), fire.out(x + 0.5, z + 0.5), x * 734287 ^ z * 912271));
				}
			}
		}
	}

	/** How high the ground lies there; not a number where something stands on it. */
	private static double ground(final ClientLevel level, final int x, final double y, final int z) {
		BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos();
		int feet = Mth.floor(y + 0.01);
		for (int down = feet + 1; down >= feet - 3; down--) {
			VoxelShape shape = level.getBlockState(at.set(x, down, z)).getCollisionShape(level, at);
			if (!shape.isEmpty()) {
				double top = down + shape.max(Direction.Axis.Y);
				return top > y + 1.1 ? Double.NaN : top;
			}
		}
		return Double.NaN;
	}

	private static void tick(final Minecraft mc) {
		ClientLevel level = mc.level;
		if (level != where) {
			where = level;
			LIES.clear();
		}
		if (level == null || mc.player == null || LIES.isEmpty()) {
			return;
		}
		long now = level.getGameTime();
		LIES.removeIf(each -> each.tick(now, 0.0F) > each.fire.over() + COOLS || each.left(now, 0.0F) <= 0.0F);
		for (Stretch each : LIES) {
			SaltFire fire = each.fire;
			double tick = each.tick(now, 0.0F);
			if (fire.shape() == SaltFire.Shape.LIT && !each.shaded && tick >= fire.cracks()) {
				// what stands in the way of the light keeps the salt behind it cold
				each.shaded = true;
				each.cells.removeIf(cell -> fire.shaded(level, mc.player, cell.at.x, cell.at.y, cell.at.z));
			}
			if (each.quenched != Long.MAX_VALUE) {
				continue;
			}
			if (!each.cracked && tick >= fire.cracks()) {
				each.cracked = true;
				say(level, mc, each, DragonSounds.SALT_CRACK);
			}
			if (!each.burst && tick >= fire.burns()) {
				each.burst = true;
				say(level, mc, each, DragonSounds.SALT_BURNS);
				if (fire.shape() == SaltFire.Shape.LIT) {
					say(level, mc, each, DragonSounds.SALT_BURST);
				}
			}
		}
		follow(level);
	}

	/** Where the mouth of the one whose light or breath it is has come to. */
	private static void follow(final ClientLevel level) {
		for (Stretch each : LIES) {
			if (each.fire.shape() != SaltFire.Shape.FAN && level.getEntity(each.fire.dragon()) instanceof WhiteDragon dragon) {
				Vec3 at = dragon.where("jaw");
				mouthWas = mouthOf == dragon.getId() ? mouth : at;
				mouth = at;
				mouthOf = dragon.getId();
				return;
			}
		}
		mouthOf = -1;
	}

	/** Heard from the nearest of it to whoever listens. */
	private static void say(final ClientLevel level, final Minecraft mc, final Stretch stretch, final SoundEvent sound) {
		Vec3 nearest = null;
		for (Cell each : stretch.cells) {
			if (nearest == null || each.at.distanceToSqr(mc.player.position()) < nearest.distanceToSqr(mc.player.position())) {
				nearest = each.at;
			}
		}
		if (nearest != null) {
			level.playLocalSound(nearest.x, nearest.y, nearest.z, sound, SoundSource.HOSTILE, 1.0F, 1.0F, false);
		}
	}

	// ── Drawn ──────────────────────────────────────────────────────

	private static void extract(final LevelExtractionContext context) {
		Shown shown = new Shown(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
		Vec3 eye = context.camera().position();
		if (where != null) {
			float partial = context.deltaTracker().getGameTimeDeltaPartialTick(true);
			for (int i = 0; i < LIES.size(); i++) {
				show(shown, LIES.get(i), i, eye, partial);
			}
		}
		((FabricRenderState) context.levelState()).setData(SHOWN, shown);
	}

	private static void show(final Shown shown, final Stretch stretch, final int number, final Vec3 eye, final float partial) {
		long now = where.getGameTime();
		SaltFire fire = stretch.fire;
		double tick = stretch.tick(now, partial);
		float left = stretch.left(now, partial);
		boolean lies = stretch.quenched == Long.MAX_VALUE;
		boolean lit = fire.shape() == SaltFire.Shape.LIT;
		float lights = lit ? light(fire, tick) * left : 0.0F;
		for (Cell cell : stretch.cells) {
			double cracks = fire.cracksAt(cell.out);
			double burns = fire.burnsAt(cell.out);
			double ends = fire.endsAt(cell.out);
			if (tick < cracks || tick > ends + COOLS) {
				continue;
			}
			// a hair off the ground, further the further away, and no two stretches quite level
			Vec3 at = cell.at.subtract(eye);
			Vec3 over = at.add(0.0, 0.008 + at.length() * 0.0007 + number * 0.003, 0.0);
			float whole = tick > ends ? 1.0F - (float) (tick - ends) / COOLS : 1.0F;
			float beat = 0.78F + 0.22F * Mth.sin((float) tick * 0.5F + (cell.number & 7));
			float runs = Math.min(1.0F, (float) (tick - cracks) / 4.0F);
			float glows = lit && tick < fire.burns() - SaltFire.DARKENS ? 0.35F : beat;
			shown.cracks.add(new Tile(over, colour(0xFFFFFF, runs * whole * left * glows), Math.floorMod(Mth.floor(cell.at.x), CRACKS), Math.floorMod(Mth.floor(cell.at.z), CRACKS)));
			float white = lies && tick > burns - WHITENS && tick < burns ? (float) (tick - burns + WHITENS) / WHITENS : 0.0F;
			if (lights > 0.0F) {
				shown.glows.add(new Tile(over, colour(LIGHT, 0.5F * lights * (1.0F - 0.35F * (float) (cell.out / fire.far()))), 0.0F, 0.0F));
			} else if (white > 0.0F) {
				shown.glows.add(new Tile(over, colour(WHITE, WARNS + (0.55F - WARNS) * white * white), 0.0F, 0.0F));
			} else {
				// what is going to burn is told from what is not at a glance, from as far as it can be seen
				shown.glows.add(new Tile(over, colour(LIGHT, WARNS * runs * whole * left * beat), 0.0F, 0.0F));
			}
			if (lies && tick >= burns && tick < ends + GOES) {
				flames(shown, cell, at, tick, burns, ends);
			}
		}
		if (lights > 0.0F && mouthOf == fire.dragon()) {
			shafts(shown, fire, eye, lights, partial);
		}
		if (fire.shape() == SaltFire.Shape.LINE && lies) {
			breath(shown, fire, tick, eye, partial);
		}
	}

	/** How brightly its light lies there: it comes up quickly, and goes out quicker. */
	private static float light(final SaltFire fire, final double tick) {
		double out = fire.burns() - SaltFire.DARKENS;
		return tick < fire.cracks() || tick > out + 3.0 ? 0.0F : (float) Math.min(1.0, Math.min((tick - fire.cracks()) / 5.0, (out + 3.0 - tick) / 3.0));
	}

	private static int colour(final int of, final float strength) {
		return (int) (Math.clamp(strength, 0.0F, 1.0F) * 255.0F) << 24 | of;
	}

	/** Two flames to a block, one behind the other, and a spark off every third. */
	private static void flames(final Shown shown, final Cell cell, final Vec3 at, final double tick, final double burns, final double ends) {
		float up = (float) Math.min(1.0, (tick - burns) / STANDS);
		float going = tick < ends ? 1.0F : 1.0F - (float) (tick - ends) / GOES;
		// it overshoots as it breaks out of the ground, and settles
		double leaps = 1.0 + 0.45 * Math.max(0.0, 1.0 - Math.abs(tick - burns - STANDS) / 3.0);
		for (int i = 0; i < 2; i++) {
			int number = cell.number * 31 + i * 7919;
			double x = ((number >> 3 & 15) / 15.0 - 0.5) * 0.7;
			double z = ((number >> 9 & 15) / 15.0 - 0.5) * 0.7;
			double tall = TALL * (i == 0 ? 1.0 : 0.62) * (0.78 + (number >> 5 & 7) * 0.055) * up * leaps * (0.35 + 0.65 * going);
			int frame = (int) (tick * 0.7 + (number >> 4 & 7)) % FRAMES;
			// one the eye is all but in is low and thin, or there is nothing to be seen but it
			double off = Math.clamp((at.add(x, 0.0, z).horizontalDistance() - 0.7) / 1.9, 0.0, 1.0);
			shown.flames.add(new Flame(at.add(x, -0.03, z), UP, WIDE * (i == 0 ? 1.0 : 0.72) * (0.5 + 0.5 * going), tall * (0.3 + 0.7 * off), frame,
				Math.min(1.0F, 0.25F + going) * (float) (0.4 + 0.6 * off)));
		}
		if ((cell.number & 3) == 0) {
			float life = Mth.frac((float) (tick * 0.045 + (cell.number >> 4 & 31) / 31.0));
			double sways = Math.sin(tick * 0.22 + cell.number) * 0.3;
			shown.embers.add(new Flame(at.add(sways, 1.0 + life * 3.6, Math.cos(tick * 0.19 + cell.number) * 0.3), UP, 0.11, 0.22, 0, going * (1.0F - life)));
		}
	}

	/** The light from its mouth, as far as the ground. */
	private static void shafts(final Shown shown, final SaltFire fire, final Vec3 eye, final float lights, final float partial) {
		Vec3 from = mouthWas.lerp(mouth, partial).subtract(eye);
		Vec3 last = null;
		for (int i = 0; i <= SHAFTS; i++) {
			double way = (fire.way() + (i * 2.0 / SHAFTS - 1.0) * fire.half()) * Mth.DEG_TO_RAD;
			Vec3 ends = fire.at().add(-Math.sin(way) * fire.far(), 0.0, Math.cos(way) * fire.far()).subtract(eye);
			if (last != null) {
				// darker and lighter by turns, as light is that comes through something
				shown.shafts.add(new Shaft(from, last, ends, colour(LIGHT, lights * (i % 2 == 0 ? 0.3F : 0.19F))));
			}
			last = ends;
		}
	}

	/** What pours out of its mouth and runs along the ground. */
	private static void breath(final Shown shown, final SaltFire fire, final double tick, final Vec3 eye, final float partial) {
		if (mouthOf != fire.dragon() || tick < fire.burns() - 1.0 || tick > fire.ends() + 2.0) {
			return;
		}
		Vec3 from = mouthWas.lerp(mouth, partial);
		double way = fire.way() * Mth.DEG_TO_RAD;
		Vec3 along = new Vec3(-Math.sin(way), 0.0, Math.cos(way));
		double runs = Math.min(9.0, (tick - fire.burns() + 1.0) * 2.4);
		Vec3 meets = fire.at().add(along.scale(Math.min(runs, fire.far()))).add(0.0, 0.3, 0.0);
		Vec3 pours = meets.subtract(from);
		double far = pours.length();
		Vec3 up = pours.scale(1.0 / Math.max(0.01, far));
		float going = tick > fire.ends() ? 1.0F - (float) (tick - fire.ends()) / 2.0F : 1.0F;
		int tongues = Math.max(3, (int) (far / 1.1));
		for (int i = 0; i < tongues; i++) {
			// they go out of its mouth one behind another, wider the further
			double share = Mth.frac((float) ((i + tick * 0.9) / tongues));
			double stray = 0.1 + share * 0.5;
			Vec3 at = from.add(pours.scale(share)).add(Math.sin(i * 2.4) * stray, Math.cos(i * 1.7) * stray * 0.6, Math.cos(i * 3.1) * stray).subtract(eye);
			shown.flames.add(new Flame(at.subtract(up.scale(0.6)), up, 0.55 + share * 0.75, 2.4 + share * 1.4, (int) (tick * 0.8 + i) % FRAMES, going));
		}
	}

	private static void submit(final LevelRenderContext context) {
		Shown shown = ((FabricRenderState) context.levelState()).getData(SHOWN);
		if (shown == null) {
			return;
		}
		PoseStack stack = context.poseStack();
		if (!shown.cracks.isEmpty()) {
			context.submitNodeCollector().submitCustomGeometry(stack, CRACK, (pose, into) -> shown.cracks.forEach(each -> crack(pose, into, each)));
		}
		if (!shown.glows.isEmpty() || !shown.shafts.isEmpty()) {
			context.submitNodeCollector().submitCustomGeometry(stack, RenderTypes.lightning(), (pose, into) -> {
				shown.glows.forEach(each -> glow(pose, into, each));
				shown.shafts.forEach(each -> shaft(pose, into, each));
			});
		}
		if (!shown.flames.isEmpty()) {
			context.submitNodeCollector().submitCustomGeometry(stack, FIRE, (pose, into) -> shown.flames.forEach(each -> flame(pose, into, each, FRAMES)));
		}
		if (!shown.embers.isEmpty()) {
			context.submitNodeCollector().submitCustomGeometry(stack, EMBER, (pose, into) -> shown.embers.forEach(each -> flame(pose, into, each, 1)));
		}
	}

	private static void crack(final PoseStack.Pose pose, final VertexConsumer into, final Tile tile) {
		Vec3 at = tile.at;
		float u = tile.u / CRACKS;
		float v = tile.v / CRACKS;
		float one = 1.0F / CRACKS;
		EffectVertex.put(pose, into, at.add(-0.5, 0.0, 0.5), tile.colour, u, v + one);
		EffectVertex.put(pose, into, at.add(0.5, 0.0, 0.5), tile.colour, u + one, v + one);
		EffectVertex.put(pose, into, at.add(0.5, 0.0, -0.5), tile.colour, u + one, v);
		EffectVertex.put(pose, into, at.add(-0.5, 0.0, -0.5), tile.colour, u, v);
	}

	private static void glow(final PoseStack.Pose pose, final VertexConsumer into, final Tile tile) {
		Vec3 at = tile.at.add(0.0, 0.004, 0.0);
		plain(pose, into, at.add(-0.5, 0.0, 0.5), tile.colour);
		plain(pose, into, at.add(0.5, 0.0, 0.5), tile.colour);
		plain(pose, into, at.add(0.5, 0.0, -0.5), tile.colour);
		plain(pose, into, at.add(-0.5, 0.0, -0.5), tile.colour);
	}

	/** A sheet of light, seen from both its sides, that thins out to nothing at the ground. */
	private static void shaft(final PoseStack.Pose pose, final VertexConsumer into, final Shaft shaft) {
		int thin = shaft.colour & 0xFFFFFF | (shaft.colour >>> 24) / 5 << 24;
		for (int side = 0; side < 2; side++) {
			plain(pose, into, shaft.from, shaft.colour);
			plain(pose, into, side == 0 ? shaft.left : shaft.right, thin);
			plain(pose, into, side == 0 ? shaft.right : shaft.left, thin);
			plain(pose, into, shaft.from, shaft.colour);
		}
	}

	private static void plain(final PoseStack.Pose pose, final VertexConsumer into, final Vec3 at, final int colour) {
		into.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(colour);
	}

	/** A picture stood on its foot along the way it burns, and turned about that to whoever looks. */
	private static void flame(final PoseStack.Pose pose, final VertexConsumer into, final Flame flame, final int frames) {
		Vec3 across = flame.up.cross(flame.foot.scale(-1.0));
		across = (across.lengthSqr() < 1.0E-5 ? new Vec3(1.0, 0.0, 0.0) : across.normalize()).scale(flame.half);
		Vec3 head = flame.foot.add(flame.up.scale(flame.tall));
		int colour = colour(0xFFFFFF, flame.alpha);
		float u = (float) flame.frame / frames;
		float past = (flame.frame + 1.0F) / frames;
		EffectVertex.put(pose, into, flame.foot.subtract(across), colour, u, 1.0F);
		EffectVertex.put(pose, into, flame.foot.add(across), colour, past, 1.0F);
		EffectVertex.put(pose, into, head.add(across), colour, past, 0.0F);
		EffectVertex.put(pose, into, head.subtract(across), colour, u, 0.0F);
	}

	/** How many blocks of salt are cracked or burning now, for tests. */
	public static int count() {
		return LIES.stream().mapToInt(each -> each.cells.size()).sum();
	}
}

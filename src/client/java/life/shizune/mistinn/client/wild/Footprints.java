package life.shizune.mistinn.client.wild;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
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
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 腳印: whatever walks over snow, sand, mud or salt leaves its tracks there, each kind its own, seen or not. They wear away in a
 * minute and a half, several times as fast in rain or falling snow, and at once where the ground is dug up. A great beast's are as
 * big as the beast. What makes none is worth a second look.
 */
public final class Footprints {
	/** What takes a print. */
	public static final TagKey<Block> SOFT = TagKey.create(Registries.BLOCK, Mistinn.id("takes_prints"));
	private static final RenderType PRINTS = RenderTypes.entityTranslucent(Mistinn.id("textures/effect/footprints.png"), false);
	private static final RenderStateDataKey<List<Shown>> SHOWN = RenderStateDataKey.create(() -> "Mistinn footprints");
	/** How long one lasts in the dry, in ticks, and for what part of that it is fading. */
	public static final int LASTS = 1800;
	private static final float FADES = 0.35F;
	private static final int IN_THE_WET = 5;
	private static final int MOST = 700;
	private static final double WITHIN = 44.0;
	private static final double FORGOTTEN = 72.0;
	private static final int LOOK_EVERY = 2;
	private static final int WEAR_EVERY = 10;
	/** The pictures lie side by side, each a block square. */
	private static final int PICTURES = 8;

	/** One kind of foot: its pictures, and how far apart, how far aside and how big they are for a body this wide. */
	private enum Foot {
		BOOTS("boots", 0, 1, 0.72, 0.13, 0.6F), HOOVES("hooves", 2, 2, 0.55, 0.2, 0.9F), PAWS("paws", 3, 3, 0.5, 0.15, 0.65F), CLAWS("claws", 4, 4, 0.32, 0.09, 0.55F),
		SCUTTLES("scuttles", 5, 5, 0.42, 0.0, 0.8F), BEAST_PAWS("beast_paws", 6, 6, 1.7, 0.6, 2.6F), BEAST_HANDS("beast_hands", 7, 7, 1.6, 0.6, 2.6F);

		private final TagKey<EntityType<?>> tag;
		private final int left;
		private final int right;
		private final double stride;
		private final double aside;
		private final float wide;

		Foot(final String tag, final int left, final int right, final double stride, final double aside, final float wide) {
			this.tag = TagKey.create(Registries.ENTITY_TYPE, Mistinn.id("prints/" + tag));
			this.left = left;
			this.right = right;
			this.stride = stride;
			this.aside = aside;
			this.wide = wide;
		}

		private static @Nullable Foot of(final LivingEntity body) {
			for (Foot foot : values()) {
				if (body.is(foot.tag)) {
					return foot;
				}
			}
			return null;
		}
	}

	/** How far one body has come since its last print, and which foot is next. */
	private static final class Walk {
		private Vec3 at;
		private double come;
		private boolean right;

		private Walk(final Vec3 at) {
			this.at = at;
		}
	}

	private static final class Print {
		private final Vec3 at;
		private final Vec3 ahead;
		private final int picture;
		private final float size;
		private int worn;
		private int light;

		private Print(final Vec3 at, final Vec3 ahead, final int picture, final float size, final int light) {
			this.at = at;
			this.ahead = ahead;
			this.picture = picture;
			this.size = size;
			this.light = light;
		}

		private float strength() {
			return Mth.clamp((1.0F - (float) this.worn / LASTS) / FADES, 0.0F, 1.0F);
		}
	}

	/** One mark on the ground as it is drawn: where it is from the camera, which way it points, and which picture it is. */
	record Shown(Vec3 at, Vec3 ahead, int picture, float size, int light, int color) {
	}

	private static final List<Print> LEFT = new ArrayList<>();
	private static final Map<Integer, Walk> WALKS = new HashMap<>();
	private static @Nullable ClientLevel where;
	private static int ticks;

	private Footprints() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(Footprints::tick);
		LevelExtractionEvents.END_EXTRACTION.register(Footprints::extract);
		LevelRenderEvents.COLLECT_SUBMITS.register(Footprints::submit);
	}

	private static void tick(final Minecraft mc) {
		ClientLevel level = mc.level;
		if (level != where) {
			LEFT.clear();
			WALKS.clear();
			where = level;
		}
		if (level == null || mc.player == null || mc.isPaused()) {
			return;
		}
		ticks++;
		Vec3 eye = mc.player.position();
		if (ticks % LOOK_EVERY == 0) {
			follow(level, eye);
		}
		LEFT.removeIf(print -> {
			// each looked over in its turn, a tenth of them a tick
			if ((ticks + print.hashCode()) % WEAR_EVERY != 0) {
				return false;
			}
			print.worn += WEAR_EVERY * (wet(level, print.at) ? IN_THE_WET : 1);
			print.light = light(level, print.at);
			return print.worn >= LASTS || !print.at.closerThan(eye, FORGOTTEN) || !lies(level, print.at);
		});
	}

	/** Goes after everything near that walks, and sets a print down wherever one has come a stride. */
	private static void follow(final ClientLevel level, final Vec3 eye) {
		Set<Integer> about = new HashSet<>();
		for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(eye, WITHIN * 2.0, WITHIN, WITHIN * 2.0))) {
			Foot foot = body.isSpectator() ? null : Foot.of(body);
			if (foot == null) {
				continue;
			}
			about.add(body.getId());
			Vec3 now = body.position();
			Walk walk = WALKS.computeIfAbsent(body.getId(), id -> new Walk(now));
			Vec3 step = now.subtract(walk.at).multiply(1.0, 0.0, 1.0);
			walk.at = now;
			double far = step.length();
			if (!body.onGround() || body.isPassenger() || body.isInWater() || far < 1.0E-3 || far > 6.0) {
				continue;
			}
			walk.come += far;
			float size = Mth.clamp(body.getBbWidth() / foot.wide, 0.45F, 2.4F);
			if (walk.come < foot.stride * size) {
				continue;
			}
			walk.come = 0.0;
			walk.right = !walk.right;
			Vec3 ahead = step.scale(1.0 / far);
			Vec3 aside = new Vec3(-ahead.z, 0.0, ahead.x).scale(foot.aside * size * (walk.right ? 1.0 : -1.0));
			set(level, now.add(aside), ahead, walk.right ? foot.right : foot.left, size);
		}
		WALKS.keySet().retainAll(about);
	}

	/** Sets one down if the ground there is soft, and level under the whole of it. */
	private static void set(final ClientLevel level, final Vec3 foot, final Vec3 ahead, final int picture, final float size) {
		double top = ground(level, foot.x, foot.y, foot.z);
		if (Double.isNaN(top)) {
			return;
		}
		double reach = (picture < 6 ? 0.2 : 0.42) * size;
		for (int corner = 0; corner < 4; corner++) {
			double along = (corner & 1) == 0 ? reach : -reach;
			double over = (corner & 2) == 0 ? reach : -reach;
			if (!(Math.abs(ground(level, foot.x + ahead.x * along - ahead.z * over, top, foot.z + ahead.z * along + ahead.x * over) - top) < 0.02)) {
				return;
			}
		}
		Vec3 at = new Vec3(foot.x, top, foot.z);
		if (LEFT.size() >= MOST) {
			LEFT.removeFirst();
		}
		LEFT.add(new Print(at, ahead, picture, size, light(level, at)));
	}

	/** How high the soft ground lies where a foot comes down, as it is seen and not as it is stood on; not a number where it is hard. */
	private static double ground(final Level level, final double x, final double y, final double z) {
		BlockPos feet = BlockPos.containing(x, y + 0.01, z);
		BlockState here = level.getBlockState(feet);
		if (here.is(SOFT)) {
			return feet.getY() + here.getShape(level, feet).max(Direction.Axis.Y);
		}
		BlockPos under = feet.below();
		BlockState below = level.getBlockState(under);
		if (!below.is(SOFT) || !here.getFluidState().isEmpty() || !here.getCollisionShape(level, feet).isEmpty()) {
			return Double.NaN;
		}
		return under.getY() + below.getShape(level, under).max(Direction.Axis.Y);
	}

	/** Whether the ground a print is in is still there, at the height it was; dug up or built over, it is not. */
	private static boolean lies(final ClientLevel level, final Vec3 at) {
		return Math.abs(ground(level, at.x, at.y, at.z) - at.y) < 0.02;
	}

	static boolean wet(final ClientLevel level, final Vec3 at) {
		BlockPos above = BlockPos.containing(at.x, at.y + 0.5, at.z);
		return level.getRainLevel(1.0F) > 0.2F && level.canSeeSky(above) && level.getBiome(above).value().getPrecipitationAt(above, level.getSeaLevel()) != Biome.Precipitation.NONE;
	}

	static int light(final ClientLevel level, final Vec3 at) {
		return LightCoordsUtil.getLightCoords(level, BlockPos.containing(at.x, at.y + 0.1, at.z));
	}

	private static void extract(final LevelExtractionContext context) {
		Vec3 eye = context.camera().position();
		List<Shown> shown = new ArrayList<>(LEFT.size());
		for (Print print : LEFT) {
			float strength = print.strength();
			if (strength > 0.02F) {
				shown.add(new Shown(print.at.subtract(eye), print.ahead, print.picture, print.size, print.light, (int) (strength * 255.0F) << 24 | 0xFFFFFF));
			}
		}
		((FabricRenderState) context.levelState()).setData(SHOWN, shown);
	}

	private static void submit(final LevelRenderContext context) {
		draw(context, ((FabricRenderState) context.levelState()).getData(SHOWN), PRINTS, PICTURES);
	}

	/** Lays them flat on the ground, each with its picture out of a row of {@code pictures}. */
	static void draw(final LevelRenderContext context, final @Nullable List<Shown> shown, final RenderType from, final int pictures) {
		if (shown == null || shown.isEmpty()) {
			return;
		}
		context.submitNodeCollector().submitCustomGeometry(context.poseStack(), from, (pose, buffer) -> {
			for (int i = 0; i < shown.size(); i++) {
				Shown print = shown.get(i);
				double half = print.size() * 0.5;
				Vec3 up = print.ahead().scale(half);
				Vec3 right = new Vec3(-print.ahead().z, 0.0, print.ahead().x).scale(half);
				// a hair off the ground, further the further away, and no two quite level
				double lift = 0.004 + print.at().length() * 0.0006 + i % 7 * 0.0004;
				for (int corner = 0; corner < 4; corner++) {
					int over = corner == 1 || corner == 2 ? 1 : -1;
					int along = corner < 2 ? -1 : 1;
					Vec3 at = print.at().add(up.scale(along)).add(right.scale(over));
					buffer.addVertex(pose, (float) at.x, (float) (at.y + lift), (float) at.z).setColor(print.color())
						.setUv((print.picture() + (over + 1) / 2.0F) / pictures, (1 - along) / 2.0F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(print.light())
						.setNormal(pose, 0.0F, 1.0F, 0.0F);
				}
			}
		});
	}

	/** How many there are to be seen now, for tests. */
	public static int count() {
		return LEFT.size();
	}
}

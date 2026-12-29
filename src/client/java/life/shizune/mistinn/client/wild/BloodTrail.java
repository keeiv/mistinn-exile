package life.shizune.mistinn.client.wild;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.client.enemy.Limp;
import life.shizune.mistinn.wild.SoftGround;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.FabricRenderState;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 血跡: whatever has blood in it and is hurt enough to limp ({@link Limp}) leaves it behind in drops, so one that got away can be
 * followed, over stone as well as over snow. A drop with a tail points the way it went. A hunter with an open wound leaves
 * their own. They darken and are gone in a minute and a half, much sooner in the rain.
 */
public final class BloodTrail {
	private static final TagKey<EntityType<?>> BLEEDS = TagKey.create(Registries.ENTITY_TYPE, Mistinn.id("bleeds"));
	private static final RenderType DROPS = RenderTypes.entityTranslucent(Mistinn.id("textures/effect/blood_drops.png"), false);
	private static final RenderStateDataKey<List<Footprints.Shown>> SHOWN = RenderStateDataKey.create(() -> "Mistinn blood trail");
	/** The pictures lie side by side: a drop, two, one that fell on the run, a few specks. */
	private static final int PICTURES = 4;
	private static final int RUNNING = 2;
	private static final int LASTS = 1800;
	private static final float FADES = 0.3F;
	private static final int IN_THE_WET = 6;
	private static final int MOST = 400;
	private static final double WITHIN = 40.0;
	private static final double FORGOTTEN = 72.0;
	/** Blocks from one drop to the next for the least hurt and the worst, and ticks between two where one stands. */
	private static final double FAR_APART = 3.4;
	private static final double CLOSE = 1.1;
	private static final int STANDING = 45;
	private static final int WEAR_EVERY = 10;

	/** How far one body has come since its last drop, and how long ago that was. */
	private static final class Bleeder {
		private Vec3 at;
		private double come;
		private int since;

		private Bleeder(final Vec3 at) {
			this.at = at;
		}
	}

	private static final class Drop {
		private final Vec3 at;
		private final Vec3 ahead;
		private final int picture;
		private final float size;
		private int worn;
		private int light;

		private Drop(final Vec3 at, final Vec3 ahead, final int picture, final float size, final int light) {
			this.at = at;
			this.ahead = ahead;
			this.picture = picture;
			this.size = size;
			this.light = light;
		}

		/** Darker as it dries, and then fainter. */
		private int color() {
			float age = (float) this.worn / LASTS;
			int shade = (int) (255.0F * (1.0F - 0.45F * Math.min(1.0F, age * 2.0F)));
			return (int) (Mth.clamp((1.0F - age) / FADES, 0.0F, 1.0F) * 255.0F) << 24 | shade << 16 | shade << 8 | shade;
		}
	}

	private static final List<Drop> LEFT = new ArrayList<>();
	private static final Map<Integer, Bleeder> BLEEDERS = new HashMap<>();
	private static @Nullable ClientLevel where;
	private static int ticks;

	private BloodTrail() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(BloodTrail::tick);
		LevelExtractionEvents.END_EXTRACTION.register(BloodTrail::extract);
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> Footprints.draw(context, ((FabricRenderState) context.levelState()).getData(SHOWN), DROPS, PICTURES));
	}

	private static void tick(final Minecraft mc) {
		ClientLevel level = mc.level;
		if (level != where) {
			LEFT.clear();
			BLEEDERS.clear();
			where = level;
		}
		if (level == null || mc.player == null || mc.isPaused()) {
			return;
		}
		ticks++;
		Vec3 eye = mc.player.position();
		if (ticks % 2 == 0) {
			follow(level, eye);
		}
		LEFT.removeIf(drop -> {
			if ((ticks + drop.hashCode()) % WEAR_EVERY != 0) {
				return false;
			}
			drop.worn += WEAR_EVERY * (SoftGround.wet(level, drop.at) ? IN_THE_WET : 1);
			drop.light = Footprints.light(level, drop.at);
			return drop.worn >= LASTS || !drop.at.closerThan(eye, FORGOTTEN) || !(Math.abs(ground(level, drop.at) - drop.at.y) < 0.02);
		});
	}

	/** How badly it bleeds, 0 for not at all to 1. */
	private static float bleeds(final LivingEntity body) {
		if (body instanceof Player hunter) {
			return !hunter.isSpectator() && !hunter.isInvisible() && WoundService.bleeding(hunter) ? 0.5F : 0.0F;
		}
		return body.is(BLEEDS) && !body.isInvisible() ? Limp.worse(body) : 0.0F;
	}

	private static void follow(final ClientLevel level, final Vec3 eye) {
		Set<Integer> about = new HashSet<>();
		for (LivingEntity body : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(eye, WITHIN * 2.0, WITHIN, WITHIN * 2.0))) {
			float bleeds = bleeds(body);
			if (bleeds <= 0.0F) {
				continue;
			}
			about.add(body.getId());
			Vec3 now = body.position();
			Bleeder bleeder = BLEEDERS.computeIfAbsent(body.getId(), id -> new Bleeder(now));
			Vec3 step = now.subtract(bleeder.at).multiply(1.0, 0.0, 1.0);
			bleeder.at = now;
			bleeder.since += 2;
			double far = step.length();
			if (far > 6.0 || body.isInWater()) {
				continue;
			}
			bleeder.come += far;
			boolean moves = far > 0.05;
			if (bleeder.come < Mth.lerp(bleeds, FAR_APART, CLOSE) && (moves || bleeder.since < STANDING / Math.max(0.3F, bleeds))) {
				continue;
			}
			bleeder.come = 0.0;
			bleeder.since = 0;
			RandomSource random = level.getRandom();
			double wide = body.getBbWidth() * 0.35;
			Vec3 falls = now.add((random.nextDouble() - 0.5) * wide * 2.0, 0.0, (random.nextDouble() - 0.5) * wide * 2.0);
			float turn = random.nextFloat() * Mth.TWO_PI;
			Vec3 ahead = moves ? step.scale(1.0 / far) : new Vec3(Mth.sin(turn), 0.0, Mth.cos(turn));
			int picture = far > 0.22 ? RUNNING : new int[] {0, 1, 3}[random.nextInt(3)];
			set(level, falls, ahead, picture, Mth.clamp(body.getBbWidth(), 0.7F, 1.7F) * (0.85F + 0.3F * random.nextFloat()));
		}
		BLEEDERS.keySet().retainAll(about);
	}

	private static void set(final ClientLevel level, final Vec3 falls, final Vec3 ahead, final int picture, final float size) {
		double top = Double.NaN;
		// one in the air bleeds on what is under it
		for (int down = 0; down < 4 && Double.isNaN(top); down++) {
			top = ground(level, falls.subtract(0.0, down, 0.0));
		}
		double reach = 0.28 * size;
		double y = top;
		boolean lies = !Double.isNaN(top);
		for (int corner = 0; corner < 4 && lies; corner++) {
			lies = Math.abs(ground(level, new Vec3(falls.x + ((corner & 1) == 0 ? reach : -reach), y, falls.z + ((corner & 2) == 0 ? reach : -reach))) - y) < 0.02;
		}
		Vec3 at = new Vec3(falls.x, y, falls.z);
		if (!lies || LEFT.stream().filter(drop -> drop.at.closerThan(at, 0.6)).count() >= 3) {
			return;
		}
		if (LEFT.size() >= MOST) {
			LEFT.removeFirst();
		}
		LEFT.add(new Drop(at, ahead, picture, size, Footprints.light(level, at)));
	}

	/** How high the ground lies there, or not a number where there is nothing for a drop to lie on. */
	private static double ground(final Level level, final Vec3 at) {
		BlockPos feet = BlockPos.containing(at.x, at.y + 0.01, at.z);
		BlockState here = level.getBlockState(feet);
		if (!here.getFluidState().isEmpty()) {
			return Double.NaN;
		}
		if (here.is(SoftGround.ANY) || Block.isFaceFull(here.getCollisionShape(level, feet), Direction.UP)) {
			return feet.getY() + here.getShape(level, feet).max(Direction.Axis.Y);
		}
		BlockPos under = feet.below();
		BlockState below = level.getBlockState(under);
		return here.getCollisionShape(level, feet).isEmpty() && below.getFluidState().isEmpty() && Block.isFaceFull(below.getCollisionShape(level, under), Direction.UP)
			? under.getY() + below.getShape(level, under).max(Direction.Axis.Y) : Double.NaN;
	}

	private static void extract(final LevelExtractionContext context) {
		Vec3 eye = context.camera().position();
		List<Footprints.Shown> shown = new ArrayList<>(LEFT.size());
		for (Drop drop : LEFT) {
			shown.add(new Footprints.Shown(drop.at.subtract(eye), drop.ahead, drop.picture, drop.size, drop.light, drop.color()));
		}
		((FabricRenderState) context.levelState()).setData(SHOWN, shown);
	}

	/** How many drops there are to be seen now, for tests. */
	public static int count() {
		return LEFT.size();
	}
}

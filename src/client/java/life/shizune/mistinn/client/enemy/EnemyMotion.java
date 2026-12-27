package life.shizune.mistinn.client.enemy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.enemy.EnemyRig;
import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.enemy.ExecutionMove;
import life.shizune.mistinn.enemy.ExecutionService;
import life.shizune.mistinn.enemy.StaggerService;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.creaking.Creaking;
import net.minecraft.world.entity.monster.warden.Warden;
import org.jspecify.annotations.Nullable;

/** Runs after vanilla poses its model, keeping attacks, casting, swimming and other species states intact. */
public final class EnemyMotion {
	public static final RenderStateDataKey<Sample> KEY = RenderStateDataKey.create(() -> "mistinn:enemy_motion");
	private static final Map<Model<?>, EnemyBones> BONES = new WeakHashMap<>();

	/**
	 * What the pose is drawn from. {@code rocked} is how far back a heavy blow has rocked the
	 * creature (0 none, 1 the furthest), and {@code rockedSide} toward which of its sides (-1 left, 1 right).
	 */
	public record Sample(EnemyRig rig, float seed, float swing, float hurt, float fall, boolean grounded,
		boolean aggressive, boolean riding, float finishing, int id, float hunting, float windup, boolean twitchy,
		@Nullable ExecutionMove move, float size, @Nullable Clip finisher, float rocked, float rockedSide) {
		/** The same pose, rocked this far toward this side (for tests and stills). */
		public Sample rocked(final float amount, final float side) {
			return new Sample(this.rig, this.seed, this.swing, this.hurt, this.fall, this.grounded, this.aggressive, this.riding,
				this.finishing, this.id, this.hunting, this.windup, this.twitchy, this.move, this.size, this.finisher, amount, side);
		}
	}

	/** Share of a stagger at which the creature is rocked back furthest; it comes back up over the rest. */
	private static final float ROCK_PEAK = 0.2F;

	/** A sudden jerk: which kind (0 none, 1 head snap, 2 shoulder jerk, 3 stumble), how far into it, and to which side. */
	public record Twitch(int kind, float amount, float side, int window) {
		static final Twitch NONE = new Twitch(0, 0.0F, 1.0F, -1);
	}

	/** Where the release falls in every windup clip; the charge is drawn before it, the follow-through after. */
	public static final float RELEASE_KEY = 0.6F;
	/** Ticks the hunting stance takes to come in or go out. */
	private static final float HUNT_EASE = 8.0F;
	private static final int IDLE_WINDOW = 80;
	private static final int HUNT_WINDOW = 30;
	private static final Map<Entity, float[]> HUNTING = new WeakHashMap<>();
	private static final Map<Entity, Integer> RATTLED = new WeakHashMap<>();

	private EnemyMotion() {
	}

	/** Every clip the creatures use, for checks that they are all present. */
	public static List<String> clipNames() {
		List<String> names = new ArrayList<>();
		for (EnemyRig rig : EnemyRig.values()) {
			String hunt = huntClip(rig);
			String windup = windupClip(rig);
			if (hunt != null && !names.contains(hunt)) {
				names.add(hunt);
			}
			if (windup != null && !names.contains(windup)) {
				names.add(windup);
			}
		}
		return names;
	}

	private static @Nullable String huntClip(final EnemyRig rig) {
		return switch (rig) {
			case UNDEAD, HUSK, DROWNED -> "enemy/hunt_undead";
			case SKELETON -> "enemy/hunt_skeleton";
			case ILLAGER, PIGLIN -> "enemy/hunt_brute";
			case ENDERMAN -> "enemy/hunt_enderman";
			case WARDEN, CREAKING -> "enemy/hunt_heavy";
			case SPIDER -> "enemy/hunt_spider";
			case QUADRUPED, HOGLIN, RAVAGER -> "enemy/hunt_beast";
			case VERMIN -> "enemy/hunt_vermin";
			default -> null;
		};
	}

	private static @Nullable String windupClip(final EnemyRig rig) {
		if (rig.windupTicks() <= 0) {
			return null;
		}
		return switch (rig) {
			case UNDEAD, HUSK, DROWNED, ENDERMAN -> "enemy/windup_grab";
			case SKELETON, ILLAGER, PIGLIN -> "enemy/windup_weapon";
			case WARDEN, CREAKING -> "enemy/windup_heavy";
			case SPIDER -> "enemy/windup_spider";
			case VERMIN -> "enemy/windup_vermin";
			default -> "enemy/windup_beast";
		};
	}

	/**
	 * How much larger than its model the body is drawn. Clip moves are in world blocks, and a model drawn larger
	 * carries its model units with it. Cube mobs are scaled up by their size when drawn (a grown sulfur cube at half
	 * that); every other creature only by its scale attribute, since young ones have smaller models of their own.
	 */
	public static float drawnSize(final LivingEntity entity) {
		if (entity instanceof net.minecraft.world.entity.monster.cubemob.AbstractCubeMob cube) {
			float size = Math.max(0.1F, entity.getBbHeight() / entity.getType().getHeight());
			return cube instanceof net.minecraft.world.entity.monster.cubemob.SulfurCube && !cube.isBaby() ? size * 0.5F : size;
		}
		return Math.max(0.1F, entity.getScale());
	}

	/** The striker's half of a finishing move: the creature's own variant when the move has one, else the move's shared clip. */
	public static Clip finisherClip(final ExecutionMove move, final net.minecraft.world.entity.EntityType<?> type) {
		Clip own = Clip.find("execution/" + move.id() + "/striker_" + net.minecraft.world.entity.EntityType.getKey(type).getPath());
		return own != null ? own : Clip.get("execution/" + move.id() + "/striker");
	}

	/** How far into its hunting stance a creature is, eased in and out over {@link #HUNT_EASE} ticks. */
	public static float hunting(final @Nullable LivingEntity entity, final float partialTicks) {
		if (entity == null) {
			return 0.0F;
		}
		boolean hunting = entity instanceof Mob mob && mob.isAggressive()
			|| entity instanceof Warden warden && warden.getClientAngerLevel() >= 80
			|| entity instanceof Creaking creaking && creaking.isActive();
		float age = entity.tickCount + partialTicks;
		// target, when it last changed, and the value it changed from
		float[] state = HUNTING.computeIfAbsent(entity, e -> new float[] {hunting ? 1.0F : 0.0F, -1000.0F, hunting ? 1.0F : 0.0F});
		float target = hunting ? 1.0F : 0.0F;
		if (state[0] != target) {
			state[2] = Mth.lerp(ease(age, state[1], state[1] + HUNT_EASE), state[2], state[0]);
			state[0] = target;
			state[1] = age;
		}
		return Mth.lerp(ease(age, state[1], state[1] + HUNT_EASE), state[2], state[0]);
	}

	/**
	 * The same jerk for every viewer: one per window of time (longer at rest, shorter while hunting),
	 * at a point in the window and of a kind picked from the entity id and the window.
	 */
	public static Twitch twitch(final int id, final float time, final boolean hunting) {
		int window = hunting ? HUNT_WINDOW : IDLE_WINDOW;
		int n = Mth.floor(time / window);
		int h = mix(id * 0x9E3779B1 + n * 0x85EBCA6B + (hunting ? 0x27D4EB2F : 0));
		int start = Math.floorMod(h >>> 8, window - 10);
		int hold = 1 + Math.floorMod(h >>> 16, 3);
		float t = time - n * window - start;
		float envelope;
		if (t < 0.0F) {
			return Twitch.NONE;
		} else if (t < 2.0F) {
			envelope = ease(t, 0.0F, 2.0F);
		} else if (t < 2.0F + hold) {
			envelope = 1.0F;
		} else if (t < 6.0F + hold) {
			envelope = 1.0F - ease(t, 2.0F + hold, 6.0F + hold);
		} else {
			return Twitch.NONE;
		}
		float magnitude = 0.35F + 0.25F * ((h >>> 20) & 255) / 255.0F;
		return new Twitch(1 + Math.floorMod(h, 3), envelope * magnitude, ((h >>> 4) & 1) == 0 ? 1.0F : -1.0F, n);
	}

	private static int mix(final int seed) {
		int h = seed;
		h ^= h >>> 16;
		h *= 0x7FEB352D;
		h ^= h >>> 15;
		h *= 0x846CA68B;
		return h ^ h >>> 16;
	}

	private static boolean twitchy(final LivingEntity entity, final EnemyRig rig) {
		return switch (rig) {
			case ENDERMAN, CREAKING -> true;
			case UNDEAD, HUSK, DROWNED, SKELETON, PIGLIN, HOGLIN, MOUNT, QUADRUPED -> life.shizune.mistinn.client.view.Breath.restless(entity);
			default -> false;
		};
	}

	/** Bones rattle when a skeleton jerks: played once, as the jerk starts, where the viewer is. */
	private static void rattle(final LivingEntity entity, final Twitch twitch) {
		if (twitch.kind() == 0 || twitch.window() == RATTLED.getOrDefault(entity, Integer.MIN_VALUE)) {
			return;
		}
		RATTLED.put(entity, twitch.window());
		entity.level().playLocalSound(entity.getX(), entity.getY(), entity.getZ(), SoundEvents.SKELETON_STEP, SoundSource.HOSTILE,
			0.35F, 1.3F + entity.getRandom().nextFloat() * 0.3F, false);
	}

	public static void extract(final LivingEntity entity, final LivingEntityRenderState state, final float partialTicks) {
		EnemyRig rig = EnemyRig.of(entity.getType());
		if (rig == null) {
			state.setData(KEY, null);
			return;
		}
		ExecutionService.Sequence execution = entity.getAttached(ExecutionService.SEQUENCE);
		float finishing = -1.0F;
		if (execution != null && execution.striker()) {
			float elapsed = entity.level().getGameTime() - execution.start() + partialTicks;
			if (elapsed < execution.finisher().length()) {
				finishing = Math.max(0.0F, elapsed);
				state.bodyRot = execution.yaw();
				state.yRot = 0.0F;
				state.xRot = 0.0F;
			}
		}
		float hunting = hunting(entity, partialTicks);
		boolean twitchy = twitchy(entity, rig);
		if (twitchy && rig == EnemyRig.SKELETON && finishing < 0.0F) {
			rattle(entity, twitch(entity.getId(), entity.tickCount, hunting > 0.5F));
		}
		state.setData(KEY, new Sample(rig, (entity.getId() & 63) * 0.22F,
			entity.isSwinging() ? entity.getSwingAnimation(partialTicks) : 0.0F,
			Mth.clamp((entity.hurtTime - partialTicks) / 10.0F, 0.0F, 1.0F),
			(float) entity.getKnownMovement().y, entity.onGround(), entity instanceof Mob mob && mob.isAggressive(),
			entity.isPassenger(), finishing, entity.getId(), hunting, WindupPose.follow(entity, state, partialTicks), twitchy,
			execution != null && execution.striker() ? execution.finisher() : null,
			drawnSize(entity),
			execution != null && execution.striker() ? finisherClip(execution.finisher(), entity.getType()) : null,
			rocked(entity, partialTicks), side(entity)));
		StaggerPose.extract(entity, state, partialTicks);
		Limp.extract(entity, state);
	}

	/** How far back the creature is rocked now: quickly to the furthest, then slowly back up. */
	static float rocked(final LivingEntity entity, final float partialTicks) {
		StaggerService.Stagger stagger = entity.getAttached(StaggerService.STAGGER);
		if (stagger == null || stagger.length() <= 0) {
			return 0.0F;
		}
		float t = (entity.level().getGameTime() - stagger.start() + partialTicks) / stagger.length();
		if (t < 0.0F || t >= 1.0F) {
			return 0.0F;
		}
		return t < ROCK_PEAK ? Mth.sin(t / ROCK_PEAK * Mth.HALF_PI) : 1.0F - Mth.smoothstep((t - ROCK_PEAK) / (1.0F - ROCK_PEAK));
	}

	private static float side(final LivingEntity entity) {
		StaggerService.Stagger stagger = entity.getAttached(StaggerService.STAGGER);
		return stagger == null ? 0.0F : stagger.side();
	}

	/** Used for both drawn meshes and the poses that hold equipment layers. */
	public static void apply(final Model<?> model, final Object renderState) {
		if (!(model instanceof EntityModel<?>) || !(renderState instanceof EntityRenderState state)) {
			return;
		}
		if (!(state instanceof LivingEntityRenderState living)) {
			if (state.entityType != null && EnemyRig.of(state.entityType) == EnemyRig.DRAGON) {
				EnemyPoses.dragon(BONES.computeIfAbsent(model, EnemyBones::new), state.ageInTicks);
			}
			return;
		}
		Sample motion = state.getData(KEY);
		if (motion == null || FallPose.apply(model, living) || living.bedOrientation != null) {
			return;
		}
		EnemyBones bones = BONES.computeIfAbsent(model, EnemyBones::new);
		float time = state.ageInTicks + motion.seed;
		float walk = motion.riding ? 0.0F : Mth.clamp(living.walkAnimationSpeed, 0, 1);
		float impact = Mth.sin(motion.swing * Mth.PI);
		float step = living.walkAnimationPos * 0.6662F;
		float gait = Mth.sin(step) * walk;
		float breath = Mth.sin(time * 0.105F);
		if (motion.finishing >= 0.0F && motion.move != null && motion.finisher != null) {
			// the striker's half of the finishing move, on vanilla's still pose
			bones.clip(motion.finisher, motion.finishing / motion.move.length(), 1.0F, motion.size, motion.finisher.owns(motion.finishing, true));
			return;
		}

		switch (motion.rig) {
			case UNDEAD, HUSK, DROWNED, SKELETON, ILLAGER, PIGLIN, ENDERMAN, CREAKING, WARDEN ->
				EnemyPoses.humanoid(bones, motion, living.isInWater, time, walk, gait, breath, impact);
			case CREEPER -> EnemyPoses.creeper(bones, time, walk, step, gait, breath);
			case SPIDER -> EnemyPoses.spider(bones, time, walk, step, impact);
			case RAVAGER, HOGLIN, MOUNT, QUADRUPED -> EnemyPoses.quadruped(bones, motion.rig, walk, step, gait, breath, impact);
			case GEL -> EnemyPoses.gel(bones, time, motion.grounded, motion.fall);
			case VERMIN -> EnemyPoses.vermin(bones, time, walk, step);
			case GHAST -> EnemyPoses.ghast(bones, time, walk);
			case PHANTOM, VEX, BEE -> EnemyPoses.winged(bones, motion.rig, time, walk, impact, motion.fall);
			case WITHER, BLAZE, BREEZE, SHULKER -> EnemyPoses.floating(bones, motion.rig, time, gait, breath);
			case GUARDIAN, NAUTILUS -> EnemyPoses.aquatic(bones, motion.rig, time, walk, gait);
			case DRAGON -> EnemyPoses.dragon(bones, time);
		}
		String hunt = huntClip(motion.rig);
		if (hunt != null && motion.hunting > 0.0F) {
			Clip clip = Clip.get(hunt);
			float length = clip.number("length", 40.0F);
			bones.clip(clip, (time % length) / length, motion.hunting * (motion.windup >= 0.0F ? 0.3F : 1.0F), motion.size, 0.0F);
		}
		if (motion.twitchy && motion.windup < 0.0F) {
			EnemyPoses.twitch(bones, twitch(motion.id, state.ageInTicks, motion.hunting > 0.5F));
		}
		Limp.pose(bones, motion.rig, living, motion.aggressive, walk, time, motion.windup >= 0.0F || motion.swing > 0.0F ? 0.6F : motion.rocked);
		String windup = windupClip(motion.rig);
		WindupPose.Cut cut = WindupPose.cut(living);
		if (windup != null && cut != null) {
			bones.clip(Clip.get(windup), cut.at(), Clip.get(windup).weight(cut.at()) * cut.left(), motion.size, 0.0F);
		}
		if (windup != null && motion.windup >= 0.0F) {
			Clip clip = Clip.get(windup);
			bones.clip(clip, WindupPose.held(living, motion.windup), WindupPose.weight(living, clip, motion.windup), motion.size, 0.0F);
			// the strain shows as a tremor that builds toward the release
			float strain = motion.windup < RELEASE_KEY ? Mth.square(motion.windup / RELEASE_KEY) * 0.06F * Mth.sin(time * 2.3F) : 0.0F;
			bones.turn("right_arm", strain, 0, 0);
			bones.turn("left_arm", -strain, 0, 0);
			bones.turn("head", strain * 0.5F, 0, 0);
		}
		if (!StaggerPose.pose(bones, living, state.ageInTicks) && motion.rocked > 0.0F) {
			EnemyPoses.rock(bones, motion.rig, motion.rocked, motion.rockedSide);
		}
		// a hit travels through the supporting body before the head catches up
		bones.root.y += 0.5F * motion.hurt;
		bones.turn("head", -0.16F * motion.hurt, 0.11F * motion.hurt, 0.0F);
	}

	static float ease(final float time, final float start, final float end) {
		float t = Mth.clamp((time - start) / (end - start), 0.0F, 1.0F);
		return t * t * (3.0F - 2.0F * t);
	}
}

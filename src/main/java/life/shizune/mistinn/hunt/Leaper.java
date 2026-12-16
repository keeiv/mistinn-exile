package life.shizune.mistinn.hunt;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 蛙躍類: a leaper, a toad the size of a cottage. Its tongue shoots out across a clearing and drags whoever it strikes
 * back to its mouth; it springs high and comes down belly first; it swells its throat and beats it like a drum, each beat a
 * wave that throws hunters off their feet; and it spews a cloud of its element that hangs where it lands. Its rare kin of
 * the jade, angered, swells until it bursts in a cloud all round it.
 */
public class Leaper extends HuntBeast {
	public static final int TONGUE = FIRST;
	public static final int SLAM = FIRST + 1;
	public static final int DRUM = FIRST + 2;
	public static final int SPEW = FIRST + 3;
	public static final int SWELL = FIRST + 4;

	public static final int TONGUE_TIME = 28;
	public static final int TONGUE_AT = 12;
	/** How far the tongue reaches, in blocks at size one. */
	public static final double TONGUE_REACH = 14.0;
	public static final int SLAM_TIME = 52;
	public static final int SLAM_AT = 14;
	public static final int SLAM_FLIGHT = 20;
	public static final double SLAM_FALL = 0.1;
	public static final int DRUM_TIME = 44;
	public static final int[] DRUM_BEATS = {16, 24, 32};
	public static final int SPEW_TIME = 44;
	public static final int SPEW_FROM = 14;
	public static final int SPEW_TO = 30;
	public static final int SWELL_TIME = 62;
	public static final int SWELL_BURST = 44;

	/** A cloud of its element hanging over the ground, and how many ticks it has left. */
	private record Cloud(Vec3 at, double radius, int[] left) {
	}

	private final List<Cloud> clouds = new ArrayList<>();

	public Leaper(final EntityType<? extends HuntBeast> type, final Level level) {
		super(type, level);
	}

	@Override
	protected List<BeastPart> shape(final BeastKind kind) {
		return List.of(
			new BeastPart("head", new Vec3(-2.1, 2.6, 2.2), new Vec3(2.1, 4.8, 4.8), 90.0F, List.of(
				new BeastPart.Drop(kind.trophyItem(), 1, 0.5F), new BeastPart.Drop(kind.gemItem() != null ? kind.gemItem() : kind.hideItem(), 1, 0.15F))),
			new BeastPart("sac", new Vec3(-1.5, 0.7, 2.4), new Vec3(1.5, 2.0, 4.5), 70.0F, List.of(
				new BeastPart.Drop(kind.trophyItem(), 2, 0.8F))),
			new BeastPart("legs", new Vec3(-3.8, 0.0, -3.8), new Vec3(3.8, 3.5, -0.4), 120.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 2, 1.0F))),
			new BeastPart("body", new Vec3(-2.3, 0.8, -2.9), new Vec3(2.3, 4.6, 2.3), Float.MAX_VALUE, List.of()));
	}

	@Override
	protected float weakness(final String part, final DamageSource source) {
		ItemStack weapon = source.getWeaponItem();
		WeaponStyle style = weapon == null ? null : WeaponStyle.of(weapon);
		if (source.is(DamageTypeTags.IS_PROJECTILE)) {
			return "sac".equals(part) ? 1.4F : 0.9F;
		}
		return switch (part) {
			case "head" -> style == WeaponStyle.SMASH ? 1.3F : 1.0F;
			case "sac" -> style == WeaponStyle.SMASH ? 0.9F : 1.35F;
			case "legs" -> style == WeaponStyle.SMASH ? 0.9F : 1.15F;
			default -> 0.85F;
		};
	}

	private float damage(final float times) {
		return (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * times;
	}

	// ── Choosing ───────────────────────────────────────────────────

	@Override
	protected void choose(final ServerLevel level, final LivingEntity target, final double distance) {
		BeastKind kind = this.beastKind();
		int roll = this.random.nextInt(10);
		if (kind.rank() == BeastKind.Rank.RARE && this.angry() && distance < 10.0 && roll < 3) {
			this.begin(SWELL, SWELL_TIME);
		} else if (distance > TONGUE_REACH * this.size()) {
			this.begin(roll < 6 ? SLAM : SPEW, roll < 6 ? SLAM_TIME : SPEW_TIME);
		} else if (distance > 7.0) {
			this.begin(roll < 5 ? TONGUE : roll < 8 ? SPEW : SLAM, roll < 5 ? TONGUE_TIME : roll < 8 ? SPEW_TIME : SLAM_TIME);
		} else {
			this.begin(roll < 5 ? DRUM : roll < 8 ? SLAM : TONGUE, roll < 5 ? DRUM_TIME : roll < 8 ? SLAM_TIME : TONGUE_TIME);
		}
	}

	/** How long one of its own moves takes, in ticks. */
	public static int timeOf(final int move) {
		return switch (move) {
			case TONGUE -> TONGUE_TIME;
			case SLAM -> SLAM_TIME;
			case DRUM -> DRUM_TIME;
			case SPEW -> SPEW_TIME;
			case SWELL -> SWELL_TIME;
			default -> 0;
		};
	}

	@Override
	public int lasting(final int move) {
		return timeOf(move);
	}

	@Override
	public int[][] showing() {
		return switch (this.beastKind().rank()) {
			case BASE -> new int[][] {{ROAR, 14}, {TONGUE, 10}, {TONGUE, 14}, {SLAM, 12}, {SLAM, 20}, {DRUM, 16}, {SPEW, 22}};
			case SUBSPECIES -> new int[][] {{SPEW, 22}, {DRUM, 24}};
			default -> new int[][] {{SWELL, 40}, {SWELL, 46}};
		};
	}

	@Override
	public int[] heaviest() {
		return new int[] {SLAM, TONGUE, DRUM};
	}

	// ── Acting ─────────────────────────────────────────────────────

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		BeastElement element = this.beastKind().element();
		this.clouds.removeIf(cloud -> --cloud.left()[0] <= 0);
		for (Cloud cloud : this.clouds) {
			if (cloud.left()[0] % 3 == 0) {
				element.trail(level, cloud.at().add(0.0, 0.8, 0.0), 6, cloud.radius() * 0.6);
			}
			if (cloud.left()[0] % 10 == 0) {
				for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(cloud.at(), cloud.at()).inflate(cloud.radius(), 2.5, cloud.radius()),
					e -> e != this && e.isAlive() && !(e instanceof GreatBeast) && e.position().distanceTo(cloud.at()) <= cloud.radius() + 0.5)) {
					this.afflict(level, victim, 0.25F);
				}
			}
		}
	}

	/** A cloud of its element laid on the ground here, for this many ticks. */
	private void cloud(final Vec3 at, final double radius, final int ticks) {
		if (this.clouds.size() > 6) {
			this.clouds.removeFirst();
		}
		this.clouds.add(new Cloud(at, radius, new int[] {ticks}));
	}

	/** How many of its clouds still hang over the ground (for the client game test). */
	public int clouds() {
		return this.clouds.size();
	}

	@Override
	protected void act(final ServerLevel level, final int move, final @Nullable LivingEntity target) {
		int age = timeOf(move) - this.moveTimer;
		switch (move) {
			case TONGUE -> this.tongue(level, target, age);
			case SLAM -> this.slamming(level, target, age);
			case DRUM -> this.drumming(level, age);
			case SPEW -> this.spewing(level, target, age);
			case SWELL -> this.swelling(level, age);
			default -> this.end(10);
		}
	}

	private Vec3 mouth() {
		return this.ahead(this.length() * 0.45, 2.4 * this.size());
	}

	private void tongue(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < TONGUE_AT - 2 && target != null) {
			this.face(target, 16.0F);
		}
		if (age == TONGUE_AT) {
			// shot out along the line to the quarry: the first one on it is struck and dragged back to the mouth
			Vec3 mouth = this.mouth();
			Vec3 dir = target == null ? this.forward() : target.position().add(0.0, target.getBbHeight() * 0.5, 0.0).subtract(mouth).normalize();
			Vec3 end = mouth.add(dir.scale(TONGUE_REACH * this.size()));
			this.playSound(SoundEvents.SLIME_ATTACK, 3.0F, 0.5F);
			LivingEntity caught = null;
			double nearest = Double.MAX_VALUE;
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(mouth, end).inflate(1.0),
				e -> e != this && e.isAlive() && !(e instanceof GreatBeast))) {
				Optional<Vec3> hit = victim.getBoundingBox().inflate(0.6).clip(mouth, end);
				if (hit.isPresent() && hit.get().distanceToSqr(mouth) < nearest) {
					nearest = hit.get().distanceToSqr(mouth);
					caught = victim;
				}
			}
			if (caught != null && this.hit(level, caught, this.damage(0.8F))) {
				this.afflict(level, caught, 0.3F);
				Vec3 back = mouth.subtract(caught.position()).multiply(1.0, 0.0, 1.0);
				double pull = Math.min(2.4, back.length() * 0.2);
				caught.push(back.normalize().x * pull, 0.5, back.normalize().z * pull);
				caught.syncVelocity = true;
			}
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 6 : 12);
		}
	}

	private void slamming(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < SLAM_AT) {
			if (target != null) {
				this.face(target, 16.0F);
			}
			return;
		}
		if (age == SLAM_AT) {
			// high into the air and down on the quarry, belly first
			Vec3 to = target == null ? this.forward().scale(8.0) : target.position().subtract(this.position());
			double t = SLAM_FLIGHT;
			this.rush = new Vec3(to.x / t, 0.0, to.z / t);
			this.setDeltaMovement(this.rush.x, (to.y + 0.5 * SLAM_FALL * t * t) / t, this.rush.z);
			this.dust(level, this.position(), 40);
			this.playSound(this.voice("roar"), 3.0F, this.getVoicePitch() * 1.2F);
			return;
		}
		if (!this.onGround()) {
			this.setDeltaMovement(this.rush.x, this.getDeltaMovement().y - SLAM_FALL + 0.08, this.rush.z);
			return;
		}
		if (age > SLAM_AT + 3 && this.rush != Vec3.ZERO) {
			this.rush = Vec3.ZERO;
			this.setDeltaMovement(Vec3.ZERO);
			this.landed(level, this.position(), this.getBlockStateOn(), this.damage(1.6F), 7.5 * this.size());
		}
		if (this.moveTimer <= 0 || this.rush == Vec3.ZERO && age > SLAM_AT + SLAM_FLIGHT + 8) {
			this.end(this.angry() ? 14 : 24);
		}
	}

	private void drumming(final ServerLevel level, final int age) {
		this.setDeltaMovement(this.getDeltaMovement().multiply(0.2, 1.0, 0.2));
		for (int beat : DRUM_BEATS) {
			if (age == beat) {
				this.playSound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 5.0F, 0.5F);
				this.playSound(this.voice("roar"), 2.0F, this.getVoicePitch() * 0.7F);
				this.ring(level, this.position(), 6.5 * this.size(), this.damage(0.4F), 1.6, 0.3F);
				this.dust(level, this.position(), 24);
			}
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 12 : 20);
		}
	}

	private void spewing(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < SPEW_FROM) {
			if (target != null) {
				this.face(target, 10.0F);
			}
			return;
		}
		if (age <= SPEW_TO) {
			Vec3 mouth = this.mouth();
			Vec3 dir = target == null ? this.forward() : target.position().subtract(mouth).normalize();
			this.cone(level, mouth, dir, 9.0 * this.size(), 0.88, this.damage(0.2F), 0.4F);
			if (age % 4 == 0) {
				this.playSound(SoundEvents.LLAMA_SPIT, 3.0F, 0.4F);
			}
			if (age == SPEW_FROM + 4) {
				Vec3 at = target == null ? mouth.add(this.forward().scale(8.0)) : target.position();
				this.cloud(new Vec3(at.x, this.getY(), at.z), 4.0 * this.size(), 120);
			}
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 14 : 24);
		}
	}

	private void swelling(final ServerLevel level, final int age) {
		this.setDeltaMovement(this.getDeltaMovement().multiply(0.2, 1.0, 0.2));
		if (age < SWELL_BURST && age % 6 == 0) {
			this.playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 3.0F, 0.4F + age * 0.01F);
			this.beastKind().element().trail(level, this.position().add(0.0, 2.0, 0.0), 6, 2.0);
		}
		if (age == SWELL_BURST) {
			this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.6F);
			this.ring(level, this.position(), 9.0 * this.size(), this.damage(1.2F), 2.0, 1.0F);
			this.cloud(this.position(), 7.0 * this.size(), 160);
		}
		if (this.moveTimer <= 0) {
			this.end(24);
		}
	}

	@Override
	protected float shake(final int move, final int age) {
		return switch (move) {
			case SLAM -> age == SLAM_AT ? 0.3F : age == SLAM_AT + SLAM_FLIGHT ? 1.0F : 0.0F;
			case DRUM -> age == DRUM_BEATS[0] || age == DRUM_BEATS[1] || age == DRUM_BEATS[2] ? 0.5F : 0.0F;
			case SWELL -> age == SWELL_BURST ? 1.0F : 0.0F;
			case TONGUE -> age == TONGUE_AT ? 0.15F : 0.0F;
			default -> 0.0F;
		};
	}
}

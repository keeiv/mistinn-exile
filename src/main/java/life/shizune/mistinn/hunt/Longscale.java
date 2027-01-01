package life.shizune.mistinn.hunt;

import java.util.List;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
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
 * 長鱗類: a longscale, a serpent of the sand. It strikes with its head, swings the whole length of its body round across
 * the ground, sprays its element from its jaws, and dives into the ground to swim under its quarry and burst up beneath
 * it. Under the ground it cannot be struck. Its kin of the tide sprays water; its rare kin of magma, angered, stays under
 * and comes up three times, each time in a ring of fire.
 */
public class Longscale extends HuntBeast {
	public static final int BITE = FIRST;
	public static final int SWEEP = FIRST + 1;
	public static final int SPRAY = FIRST + 2;
	public static final int BURROW = FIRST + 3;
	public static final int ERUPT = FIRST + 4;

	public static final int BITE_TIME = 22;
	public static final int BITE_AT = 12;
	public static final int SWEEP_TIME = 36;
	public static final int SWEEP_FROM = 12;
	public static final int SWEEP_TO = 24;
	public static final int SPRAY_TIME = 46;
	public static final int SPRAY_FROM = 14;
	/** A dive: under the ground from this tick, swimming under its quarry until it bursts up at the next. */
	public static final int BURROW_UNDER = 10;
	public static final int BURROW_UP = 52;
	public static final int BURROW_TIME = 70;
	public static final int ERUPT_TIME = 92;
	public static final int[] ERUPT_UP = {32, 56, 80};
	/** How long each of an eruption's surfacings shows it above the ground, in ticks. */
	public static final int ERUPT_SHOWN = 8;

	public Longscale(final EntityType<? extends HuntBeast> type, final Level level) {
		super(type, level);
	}

	@Override
	protected List<BeastPart> shape(final BeastKind kind) {
		return List.of(
			new BeastPart("head", new Vec3(-1.6, 0.0, 3.7), new Vec3(1.6, 3.4, 7.4), 70.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 2, 1.0F), new BeastPart.Drop(kind.trophyItem(), 1, 0.4F))),
			new BeastPart("fins", new Vec3(-0.6, 1.9, -8.0), new Vec3(0.6, 3.5, 1.5), 80.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 3, 1.0F), new BeastPart.Drop(kind.trophyItem(), 1, 0.5F))),
			new BeastPart("tail", new Vec3(-1.0, 0.0, -16.6), new Vec3(1.0, 1.5, -10.3), 90.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 2, 1.0F), new BeastPart.Drop(kind.gemItem() != null ? kind.gemItem() : kind.trophyItem(), 1, 0.12F))),
			new BeastPart("body", new Vec3(-1.1, 0.0, -10.3), new Vec3(1.1, 2.0, 3.7), Float.MAX_VALUE, List.of()));
	}

	@Override
	protected float weakness(final String part, final DamageSource source) {
		if (source.is(DamageTypeTags.IS_PROJECTILE)) {
			return part.equals("fins") ? 1.2F : 0.8F;
		}
		ItemStack weapon = source.getWeaponItem();
		WeaponStyle style = weapon == null ? null : WeaponStyle.of(weapon);
		return switch (part) {
			case "head" -> style == WeaponStyle.SMASH ? 1.3F : 1.1F;
			case "fins" -> style == WeaponStyle.SMASH ? 0.7F : 1.2F;
			case "tail" -> style == WeaponStyle.SMASH ? 0.8F : 1.25F;
			default -> 0.8F;
		};
	}

	private float damage(final float times) {
		return (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * times;
	}

	/** Whether it is under the ground just now, out of reach. */
	public boolean under() {
		int move = this.move();
		int age = timeOf(move) - this.moveTimer;
		if (move == BURROW) {
			return age >= BURROW_UNDER && age < BURROW_UP;
		}
		if (move == ERUPT) {
			if (age < BURROW_UNDER) {
				return false;
			}
			for (int up : ERUPT_UP) {
				if (age >= up && age < up + ERUPT_SHOWN) {
					return false;
				}
			}
			return true;
		}
		return false;
	}

	@Override
	public boolean hurtServer(final ServerLevel level, final DamageSource source, final float amount) {
		if (this.under() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return false;
		}
		return super.hurtServer(level, source, amount);
	}

	// ── Choosing ───────────────────────────────────────────────────

	/** The blows it can take back: those thrown from where it stands. */
	@Override
	protected boolean feintable(final int move) {
		return move == BITE || move == SWEEP;
	}

	@Override
	protected void choose(final ServerLevel level, final LivingEntity target, final double distance) {
		BeastKind kind = this.beastKind();
		Vec3 local = BeastPart.toLocal(this, target.position());
		boolean ahead = local.z > 0.0 && Math.abs(local.x) < local.z;
		int roll = this.random.nextInt(10);
		if (kind.rank() == BeastKind.Rank.RARE && this.angry() && roll < 3) {
			this.begin(ERUPT, ERUPT_TIME);
		} else if (distance > 14.0 || roll < 2) {
			this.begin(BURROW, BURROW_TIME);
		} else if (distance > 7.0 && roll < 6) {
			this.begin(SPRAY, SPRAY_TIME);
		} else if (!ahead || roll < 3) {
			this.begin(SWEEP, SWEEP_TIME);
		} else {
			this.begin(BITE, BITE_TIME);
		}
	}

	/** How long one of its own moves takes, in ticks. */
	public static int timeOf(final int move) {
		return switch (move) {
			case BITE -> BITE_TIME;
			case SWEEP -> SWEEP_TIME;
			case SPRAY -> SPRAY_TIME;
			case BURROW -> BURROW_TIME;
			case ERUPT -> ERUPT_TIME;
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
			case BASE -> new int[][] {{ROAR, 14}, {BITE, 9}, {BITE, 13}, {SWEEP, 10}, {SWEEP, 18}, {SPRAY, 24}, {BURROW, 6}, {BURROW, 54}};
			case SUBSPECIES -> new int[][] {{SPRAY, 24}, {BURROW, 54}};
			default -> new int[][] {{SPRAY, 24}, {ERUPT, 34}};
		};
	}

	@Override
	public int[] heaviest() {
		return new int[] {SWEEP, BURROW, BITE};
	}

	// ── Acting ─────────────────────────────────────────────────────

	@Override
	protected void act(final ServerLevel level, final int move, final @Nullable LivingEntity target) {
		int age = timeOf(move) - this.moveTimer;
		switch (move) {
			case BITE -> this.bite(level, target, age);
			case SWEEP -> this.sweeping(level, age);
			case SPRAY -> this.spraying(level, target, age);
			case BURROW -> this.burrowing(level, target, age);
			case ERUPT -> this.erupting(level, target, age);
			default -> this.end(10);
		}
	}

	private void bite(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < BITE_AT - 3 && target != null) {
			this.face(target, 14.0F);
			this.makeRoom(target, this.length() * 0.35);
		}
		if (age == BITE_AT) {
			// the head thrown forward the length of its neck
			Vec3 jaws = this.ahead(this.length() * 0.35, 1.2);
			this.playSound(SoundEvents.EVOKER_FANGS_ATTACK, 3.0F, 0.5F);
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(jaws, jaws).inflate(2.4 * this.size(), 1.6, 2.4 * this.size()),
				e -> e != this && e.isAlive() && !(e instanceof GreatBeast))) {
				if (this.hit(level, victim, this.damage(1.2F))) {
					this.afflict(level, victim, 0.5F);
				}
			}
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 8 : 14);
		}
	}

	private void sweeping(final ServerLevel level, final int age) {
		if (age >= SWEEP_FROM && age < SWEEP_TO && age % 2 == 0) {
			// the length of its body swung round one side, from behind to the front: what it passes is thrown
			float a = (age - SWEEP_FROM) / (float) (SWEEP_TO - SWEEP_FROM);
			double angle = Mth.PI * (1.0 - a);
			for (double along = 0.3; along <= 1.0; along += 0.35) {
				double far = this.length() * 0.6 * along;
				Vec3 at = BeastPart.toWorld(this, new Vec3(Math.sin(angle) * far * this.size(), 0.8, Math.cos(angle) * far * this.size()));
				for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(2.6 * this.size(), 1.5, 2.6 * this.size()),
					e -> e != this && e.isAlive() && !(e instanceof GreatBeast))) {
					if (this.hit(level, victim, this.damage(1.1F))) {
						this.afflict(level, victim, 0.4F);
						Vec3 away = victim.position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
						victim.push(away.x * 1.6, 0.5, away.z * 1.6);
						victim.syncVelocity = true;
					}
				}
				this.dust(level, at, 4);
			}
			if (age == SWEEP_FROM) {
				this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 4.0F, 0.4F);
			}
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 10 : 18);
		}
	}

	private void spraying(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < SPRAY_FROM) {
			if (target != null) {
				this.face(target, 10.0F);
			}
			return;
		}
		float sweep = Mth.sin((age - SPRAY_FROM) / (float) (SPRAY_TIME - SPRAY_FROM) * Mth.PI - Mth.HALF_PI) * 35.0F;
		float yaw = (this.yBodyRot + sweep) * Mth.DEG_TO_RAD;
		this.setYHeadRot(this.yBodyRot + sweep);
		this.cone(level, this.ahead(this.length() * 0.3, 2.6), new Vec3(-Mth.sin(yaw), -0.15, Mth.cos(yaw)), 12.0 * this.size(), 0.9, this.damage(0.3F), 0.5F);
		if (age % 4 == 0) {
			this.playSound(SoundEvents.SAND_BREAK, 3.0F, 0.5F);
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 14 : 24);
		}
	}

	/** Swims along under the ground toward a quarry, the sand churning over where it goes. */
	private void swim(final ServerLevel level, final @Nullable LivingEntity target, final double speed) {
		if (target != null) {
			Vec3 to = target.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
			if (to.lengthSqr() > 1.0) {
				this.face(target, 20.0F);
				Vec3 step = to.normalize().scale(Math.min(speed, to.length() * 0.3));
				this.setDeltaMovement(step.x, this.getDeltaMovement().y, step.z);
			} else {
				this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
			}
		}
		if (this.tickCount % 2 == 0) {
			this.dust(level, this.position(), 14);
		}
	}

	/** Bursts up out of the ground where it is: all round it thrown into the air. */
	private void surface(final ServerLevel level, final float damage, final double reach) {
		Vec3 at = this.position();
		this.setDeltaMovement(Vec3.ZERO);
		this.dust(level, at, 90);
		level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 1.0, at.z, 3, reach * 0.3, 0.5, reach * 0.3, 0.0);
		this.ring(level, at, reach, damage, 1.6, 0.8F);
		this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.5F);
		this.playSound(this.voice("roar"), 4.0F, this.getVoicePitch());
	}

	private void burrowing(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < BURROW_UNDER) {
			this.setDeltaMovement(this.getDeltaMovement().multiply(0.2, 1.0, 0.2));
			this.dust(level, this.ahead(this.length() * 0.2, 0.0), 20);
			if (age == 0) {
				this.playSound(SoundEvents.SAND_BREAK, 4.0F, 0.4F);
			}
		} else if (age < BURROW_UP) {
			this.swim(level, target, 0.55 * Math.sqrt(this.size()));
		} else if (age == BURROW_UP) {
			this.surface(level, this.damage(1.6F), 5.0 * this.size());
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 14 : 24);
		}
	}

	private void erupting(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < BURROW_UNDER) {
			this.setDeltaMovement(this.getDeltaMovement().multiply(0.2, 1.0, 0.2));
			this.dust(level, this.position(), 20);
		} else if (!this.under()) {
			for (int up : ERUPT_UP) {
				if (age == up) {
					this.surface(level, this.damage(1.4F), 6.0 * this.size());
					this.beastKind().element().trail(level, this.position().add(0.0, 1.0, 0.0), 80, 4.0 * this.size());
				}
			}
			this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
		} else {
			this.swim(level, target, 0.7 * Math.sqrt(this.size()));
		}
		if (this.moveTimer <= 0) {
			this.end(24);
		}
	}

	@Override
	protected float shake(final int move, final int age) {
		return switch (move) {
			case BURROW -> age == BURROW_UP ? 1.0F : age == 2 ? 0.3F : 0.0F;
			case ERUPT -> age == ERUPT_UP[0] || age == ERUPT_UP[1] || age == ERUPT_UP[2] ? 0.9F : 0.0F;
			case SWEEP -> age == SWEEP_FROM + 4 ? 0.4F : 0.0F;
			default -> 0.0F;
		};
	}
}

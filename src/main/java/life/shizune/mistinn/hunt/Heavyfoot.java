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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 重足類: a heavyfoot brute, two legs like pillars under a head as big as a cart, a tail like a felled trunk. It bites,
 * rears and brings its whole skull down on the ground, swings its tail round in a full circle, lowers its head and charges
 * (and when angry turns at the end of a charge and comes again), and tears up the ground in its jaws to throw at a quarry
 * that keeps away. Its kin of the hot ground breathes a sweep of fire; its rare kin of the deep stamps three times, each
 * ring of broken ground wider than the last.
 */
public class Heavyfoot extends HuntBeast {
	public static final int BITE = FIRST;
	public static final int SLAM = FIRST + 1;
	public static final int SPIN = FIRST + 2;
	public static final int CHARGE = FIRST + 3;
	public static final int THROW = FIRST + 4;
	public static final int BREATH = FIRST + 5;
	public static final int QUAKE = FIRST + 6;

	/** How long each move takes, in ticks, and the tick of it on which the blow lands. */
	public static final int BITE_TIME = 22;
	public static final int BITE_AT = 11;
	public static final int SLAM_TIME = 38;
	public static final int SLAM_AT = 20;
	public static final int SPIN_TIME = 30;
	public static final int CHARGE_WIND = 16;
	public static final int CHARGE_TIME = CHARGE_WIND + 46;
	/** How far past its quarry a charge runs on before it pulls up, in blocks at its ordinary size. */
	public static final double OVERRUN = 11.0;
	public static final int THROW_TIME = 40;
	public static final int THROW_AT = 22;
	public static final int BREATH_TIME = 50;
	public static final int BREATH_FROM = 16;
	public static final int QUAKE_TIME = 64;
	/** The three stamps of a quake, by tick. */
	public static final int[] QUAKE_AT = {18, 34, 50};

	private int charges;

	public Heavyfoot(final EntityType<? extends HuntBeast> type, final Level level) {
		super(type, level);
	}

	@Override
	protected List<BeastPart> shape(final BeastKind kind) {
		return List.of(
			new BeastPart("head", new Vec3(-1.2, 2.9, 3.8), new Vec3(1.2, 5.2, 7.2), 90.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 2, 1.0F), new BeastPart.Drop(kind.trophyItem(), 1, 0.6F))),
			new BeastPart("back", new Vec3(-1.7, 3.0, -1.6), new Vec3(1.7, 4.9, 2.6), 120.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 3, 1.0F), new BeastPart.Drop(kind.gemItem() != null ? kind.gemItem() : kind.trophyItem(), 1, 0.12F))),
			new BeastPart("tail", new Vec3(-0.9, 1.6, -7.2), new Vec3(0.9, 3.5, -1.6), 100.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 3, 1.0F), new BeastPart.Drop(kind.trophyItem(), 1, 0.35F))),
			new BeastPart("legs", new Vec3(-2.2, 0.0, -1.0), new Vec3(2.2, 3.0, 1.6), Float.MAX_VALUE, List.of()));
	}

	@Override
	protected float weakness(final String part, final DamageSource source) {
		if (source.is(DamageTypeTags.IS_PROJECTILE)) {
			return part.equals("back") ? 0.45F : 0.75F;
		}
		ItemStack weapon = source.getWeaponItem();
		WeaponStyle style = weapon == null ? null : WeaponStyle.of(weapon);
		return switch (part) {
			case "head" -> style == WeaponStyle.SMASH ? 1.3F : 1.0F;
			case "tail" -> style == WeaponStyle.SMASH ? 0.8F : 1.2F;
			case "back" -> 0.6F;
			default -> 0.85F;
		};
	}

	private float damage(final float times) {
		return (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * times;
	}

	// ── Choosing ───────────────────────────────────────────────────

	/** The blows it can take back: those thrown from where it stands. */
	@Override
	protected boolean feintable(final int move) {
		return move == BITE || move == SLAM;
	}

	@Override
	protected void choose(final ServerLevel level, final LivingEntity target, final double distance) {
		BeastKind kind = this.beastKind();
		Vec3 local = BeastPart.toLocal(this, target.position());
		boolean ahead = local.z > 0.0 && Math.abs(local.x) < local.z * 1.2;
		boolean fierce = this.angry();
		int roll = this.random.nextInt(10);
		if (kind.rank() == BeastKind.Rank.RARE && fierce && roll < 3 && distance < 16.0) {
			this.quake();
		} else if (kind.rank() == BeastKind.Rank.SUBSPECIES && distance > 4.0 && distance < 14.0 && roll < 4) {
			this.begin(BREATH, BREATH_TIME);
			this.playSound(this.voice("roar"), 4.0F, this.getVoicePitch() * 1.2F);
		} else if (distance > 16.0 && roll < 5) {
			this.begin(THROW, THROW_TIME);
		} else if (distance > 7.0) {
			this.charges = fierce ? 2 : 0;
			this.charge();
		} else if (!ahead) {
			this.begin(SPIN, SPIN_TIME);
			this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 0.4F);
		} else if (roll < 5) {
			this.begin(BITE, BITE_TIME);
		} else {
			this.begin(SLAM, SLAM_TIME);
			this.playSound(this.voice("roar"), 4.0F, this.getVoicePitch() * 0.9F);
		}
	}

	private void charge() {
		this.begin(CHARGE, CHARGE_TIME);
		this.playSound(this.voice("roar"), 4.0F, this.getVoicePitch() * 1.1F);
	}

	private void quake() {
		this.begin(QUAKE, QUAKE_TIME);
		this.playSound(this.voice("roar"), 6.0F, this.getVoicePitch() * 0.8F);
	}

	// ── Acting ─────────────────────────────────────────────────────

	@Override
	protected void act(final ServerLevel level, final int move, final @Nullable LivingEntity target) {
		int age = this.ageOf(move);
		switch (move) {
			case BITE -> this.bite(level, target, age);
			case SLAM -> this.slam(level, target, age);
			case SPIN -> this.spin(level, age);
			case CHARGE -> this.charging(level, target, age);
			case THROW -> this.throwing(level, target, age);
			case BREATH -> this.breathing(level, target, age);
			case QUAKE -> this.quaking(level, age);
			default -> this.end(10);
		}
	}

	@Override
	protected void reset() {
		this.charges = 0;
	}

	@Override
	public int lasting(final int move) {
		return timeOf(move);
	}

	@Override
	public int[][] showing() {
		return switch (this.beastKind().rank()) {
			case BASE -> new int[][] {{ROAR, 14}, {SLAM, 15}, {SLAM, 21}, {CHARGE, 26}, {THROW, 12}, {THROW, 23}, {BITE, 7}, {SPIN, 12}};
			case SUBSPECIES -> new int[][] {{SLAM, 21}, {BREATH, 26}};
			default -> new int[][] {{SLAM, 21}, {QUAKE, 16}};
		};
	}

	@Override
	public int[] heaviest() {
		return new int[] {SLAM, THROW, CHARGE};
	}

	/** How far into this move it is, in ticks. */
	private int ageOf(final int move) {
		return timeOf(move) - this.moveTimer;
	}

	/** How long one of its own moves takes, in ticks. */
	public static int timeOf(final int move) {
		return switch (move) {
			case BITE -> BITE_TIME;
			case SLAM -> SLAM_TIME;
			case SPIN -> SPIN_TIME;
			case CHARGE -> CHARGE_TIME;
			case THROW -> THROW_TIME;
			case BREATH -> BREATH_TIME;
			case QUAKE -> QUAKE_TIME;
			default -> 0;
		};
	}

	private void bite(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < BITE_AT - 2 && target != null) {
			this.face(target, 12.0F);
			this.makeRoom(target, this.length() * 0.5);
		}
		if (age == BITE_AT) {
			Vec3 jaws = this.ahead(this.length() * 0.5, 2.6);
			this.playSound(SoundEvents.EVOKER_FANGS_ATTACK, 3.0F, 0.5F);
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(jaws, jaws).inflate(2.4 * this.size()),
				e -> e != this && e.isAlive() && !(e instanceof GreatBeast))) {
				if (this.hit(level, victim, this.damage(1.2F))) {
					this.afflict(level, victim, 0.4F);
				}
			}
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 8 : 16);
		}
	}

	private void slam(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < SLAM_AT - 6 && target != null) {
			this.face(target, 8.0F);
		}
		if (age == SLAM_AT) {
			Vec3 at = this.ahead(this.length() * 0.42, 0.0);
			level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 0.5, at.z, 1, 0.0, 0.0, 0.0, 0.0);
			this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 4.0F, 0.5F);
			this.ring(level, at, 5.5 * this.size(), this.damage(1.6F), 1.8, 1.0F);
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 12 : 24);
		}
	}

	private void spin(final ServerLevel level, final int age) {
		if (age >= 8 && age < 22) {
			this.setYRot(this.getYRot() + 360.0F / 14.0F);
			this.yBodyRot = this.getYRot();
			if (age % 3 == 0) {
				Vec3 tail = this.ahead(-this.length() * 0.38, 2.0);
				this.strike(level, tail, 3.2 * this.size(), this.damage(1.3F), 2.2);
				this.dust(level, tail, 8);
			}
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 10 : 20);
		}
	}

	private void charging(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < CHARGE_WIND) {
			// head down, pawing the ground
			if (target != null) {
				this.face(target, 15.0F);
			}
			if (age % 5 == 0) {
				this.dust(level, this.ahead(0.0, 0.0), 10);
				this.playSound(this.voice("step"), 2.0F, this.getVoicePitch());
			}
			if (age == CHARGE_WIND - 1) {
				this.aim(0.75 * Math.sqrt(this.size()));
				this.struck.clear();
			}
			return;
		}
		if (this.rushing(level, this.damage(1.5F), 2.4, CHARGE_TIME - CHARGE_WIND)) {
			return;
		}
		boolean past = target != null && BeastPart.toLocal(this, target.position()).z < -OVERRUN * this.size();
		if (this.moveTimer <= 0 || past && age > CHARGE_WIND + 18) {
			this.setDeltaMovement(this.getDeltaMovement().multiply(0.2, 1.0, 0.2));
			if (this.charges > 0 && target != null) {
				// angry, it turns hard at the end of a charge and comes again
				// (the move stays a charge, so it wheels round and goes again at once, as its legs never stopped)
				this.charges--;
				this.face(target, 70.0F);
				this.aim(0.75 * Math.sqrt(this.size()));
				this.struck.clear();
				this.moveTimer = CHARGE_TIME - CHARGE_WIND;
				return;
			}
			this.end(this.angry() ? 14 : 30);
		}
	}

	private void throwing(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (target != null) {
			this.face(target, 10.0F);
		}
		if (age > 6 && age < THROW_AT && age % 3 == 0) {
			// its jaws in the ground, tearing it up
			this.dust(level, this.ahead(this.length() * 0.45, 0.0), 16);
			this.playSound(SoundEvents.GRAVEL_BREAK, 2.5F, 0.5F);
		}
		if (age == THROW_AT && target != null) {
			Vec3 mouth = this.ahead(this.length() * 0.45, 4.6);
			int shots = this.angry() ? 3 : 1;
			for (int i = 0; i < shots; i++) {
				Vec3 at = target.position().add(i == 0 ? 0.0 : this.random.nextGaussian() * 4.0, 0.0, i == 0 ? 0.0 : this.random.nextGaussian() * 4.0);
				Boulder.hurl(level, this, mouth, at, this.boulder(), (i == 0 ? 2.4F : 1.6F) * this.size(), this.damage(1.3F), 3.5, 24 + i * 4);
			}
			this.playSound(this.voice("roar"), 3.0F, this.getVoicePitch() * 1.3F);
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 12 : 24);
		}
	}

	/** What it tears up to throw: the stone of its ground, a clot of magma, or obsidian. */
	private BlockState boulder() {
		BeastKind kind = this.beastKind();
		if (kind.rank() == BeastKind.Rank.RARE) {
			return Blocks.CRYING_OBSIDIAN.defaultBlockState();
		}
		return switch (kind.element()) {
			case FIRE, BLAST -> Blocks.MAGMA_BLOCK.defaultBlockState();
			case ICE -> Blocks.PACKED_ICE.defaultBlockState();
			default -> Blocks.COBBLED_DEEPSLATE.defaultBlockState();
		};
	}

	private void breathing(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < BREATH_FROM) {
			if (target != null) {
				this.face(target, 10.0F);
			}
			if (age % 4 == 0) {
				Vec3 mouth = this.ahead(this.length() * 0.5, 3.8);
				this.beastKind().element().trail(level, mouth, 4, 0.3);
			}
			return;
		}
		// a sweep from one side to the other, the head low
		float sweep = Mth.sin((age - BREATH_FROM) / (float) (BREATH_TIME - BREATH_FROM) * Mth.PI - Mth.HALF_PI) * 50.0F;
		float yaw = (this.yBodyRot + sweep) * Mth.DEG_TO_RAD;
		Vec3 forward = new Vec3(-Mth.sin(yaw), -0.25, Mth.cos(yaw));
		Vec3 mouth = this.ahead(this.length() * 0.5, 3.4);
		this.setYHeadRot(this.yBodyRot + sweep);
		this.cone(level, mouth, forward, 11.0 * this.size(), 0.9, this.damage(0.35F), 0.5F);
		if (age % 4 == 0) {
			this.playSound(SoundEvents.BLAZE_SHOOT, 3.0F, 0.5F);
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 16 : 30);
		}
	}

	private void quaking(final ServerLevel level, final int age) {
		for (int i = 0; i < QUAKE_AT.length; i++) {
			if (age == QUAKE_AT[i]) {
				Vec3 at = this.position();
				level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 0.5, at.z, 1, 0.0, 0.0, 0.0, 0.0);
				this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 5.0F, 0.4F + i * 0.1F);
				this.ring(level, at, (6.0 + i * 4.0) * this.size(), this.damage(1.1F + i * 0.2F), 1.6 + i * 0.4, 0.8F);
			}
		}
		if (this.moveTimer <= 0) {
			this.end(40);
		}
	}

	@Override
	protected float shake(final int move, final int age) {
		return switch (move) {
			case BITE -> age == BITE_AT ? 0.2F : 0.0F;
			case SLAM -> age == SLAM_AT ? 0.9F : 0.0F;
			case QUAKE -> age == QUAKE_AT[0] || age == QUAKE_AT[1] || age == QUAKE_AT[2] ? 1.0F : 0.0F;
			case CHARGE -> age >= CHARGE_WIND && (age - CHARGE_WIND) % 6 == 0 ? 0.25F : 0.0F;
			case THROW -> age == THROW_AT ? 0.3F : 0.0F;
			default -> 0.0F;
		};
	}
}

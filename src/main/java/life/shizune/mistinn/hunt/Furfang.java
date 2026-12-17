package life.shizune.mistinn.hunt;

import java.util.List;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 毛牙類: a furfang, a great ape on its knuckles. It swats with one arm, rears up on its hind legs to bring both fists
 * down, tears a boulder out of the ground and hurls it overhead, curls into a ball and rolls at its quarry, and leaps
 * high to land on it. Its kin of the marsh breathes a cloud of miasma; its rare golden kin, angered, stands and calls
 * lightning down around itself three times.
 */
public class Furfang extends HuntBeast {
	public static final int SWIPE = FIRST;
	public static final int SMASH = FIRST + 1;
	public static final int HURL = FIRST + 2;
	public static final int ROLL = FIRST + 3;
	public static final int LEAP = FIRST + 4;
	public static final int BREATH = FIRST + 5;
	public static final int SURGE = FIRST + 6;

	public static final int SWIPE_TIME = 24;
	public static final int SWIPE_AT = 12;
	public static final int SMASH_TIME = 42;
	public static final int SMASH_AT = 24;
	public static final int HURL_TIME = 44;
	public static final int HURL_AT = 28;
	public static final int ROLL_WIND = 14;
	public static final int ROLL_TIME = ROLL_WIND + 36;
	public static final int LEAP_TIME = 46;
	public static final int LEAP_AT = 12;
	/** How long a leap hangs in the air, in ticks, and how hard it falls. */
	public static final int LEAP_FLIGHT = 18;
	public static final double LEAP_FALL = 0.08;
	public static final int BREATH_TIME = 48;
	public static final int BREATH_FROM = 16;
	public static final int SURGE_TIME = 60;
	public static final int[] SURGE_AT = {20, 32, 44};

	public Furfang(final EntityType<? extends HuntBeast> type, final Level level) {
		super(type, level);
	}

	@Override
	protected List<BeastPart> shape(final BeastKind kind) {
		return List.of(
			new BeastPart("head", new Vec3(-1.0, 3.4, 2.0), new Vec3(1.0, 5.9, 4.6), 70.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 2, 1.0F), new BeastPart.Drop(kind.trophyItem(), 1, 0.4F))),
			new BeastPart("mane", new Vec3(-1.9, 4.7, -1.9), new Vec3(1.9, 6.0, 2.4), 90.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 3, 1.0F), new BeastPart.Drop(kind.gemItem() != null ? kind.gemItem() : kind.trophyItem(), 1, 0.12F))),
			new BeastPart("arms", new Vec3(-3.0, 0.0, 0.3), new Vec3(3.0, 5.2, 2.3), 110.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 2, 1.0F), new BeastPart.Drop(kind.trophyItem(), 1, 0.5F))),
			new BeastPart("legs", new Vec3(-1.6, 0.0, -2.7), new Vec3(1.6, 2.9, -0.5), Float.MAX_VALUE, List.of()));
	}

	@Override
	protected float weakness(final String part, final DamageSource source) {
		if (source.is(DamageTypeTags.IS_PROJECTILE)) {
			return part.equals("head") ? 1.1F : 0.8F;
		}
		ItemStack weapon = source.getWeaponItem();
		WeaponStyle style = weapon == null ? null : WeaponStyle.of(weapon);
		return switch (part) {
			case "head" -> style == WeaponStyle.SMASH ? 1.3F : 1.05F;
			case "mane" -> style == WeaponStyle.SMASH ? 0.8F : 1.2F;
			case "arms" -> style == WeaponStyle.SMASH ? 1.0F : 0.7F;
			default -> 0.9F;
		};
	}

	private float damage(final float times) {
		return (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * times;
	}

	@Override
	public boolean causeFallDamage(final double distance, final float multiplier, final DamageSource source) {
		return false;
	}

	// ── Choosing ───────────────────────────────────────────────────

	/** The blows it can take back: those thrown from where it stands. */
	@Override
	protected boolean feintable(final int move) {
		return move == SWIPE || move == SMASH;
	}

	@Override
	protected void choose(final ServerLevel level, final LivingEntity target, final double distance) {
		BeastKind kind = this.beastKind();
		Vec3 local = BeastPart.toLocal(this, target.position());
		boolean ahead = local.z > 0.0 && Math.abs(local.x) < local.z * 1.4;
		int roll = this.random.nextInt(10);
		if (kind.rank() == BeastKind.Rank.RARE && this.angry() && roll < 3) {
			this.begin(SURGE, SURGE_TIME);
			this.playSound(this.voice("roar"), 5.0F, this.getVoicePitch());
		} else if (kind.rank() == BeastKind.Rank.SUBSPECIES && distance > 4.0 && distance < 12.0 && roll < 4) {
			this.begin(BREATH, BREATH_TIME);
		} else if (distance > 14.0) {
			this.begin(roll < 5 ? HURL : LEAP, roll < 5 ? HURL_TIME : LEAP_TIME);
		} else if (distance > 7.0) {
			this.begin(roll < 5 ? ROLL : LEAP, roll < 5 ? ROLL_TIME : LEAP_TIME);
		} else if (!ahead) {
			this.begin(SWIPE, SWIPE_TIME);
		} else {
			this.begin(roll < 5 ? SMASH : SWIPE, roll < 5 ? SMASH_TIME : SWIPE_TIME);
		}
	}

	/** How long one of its own moves takes, in ticks. */
	public static int timeOf(final int move) {
		return switch (move) {
			case SWIPE -> SWIPE_TIME;
			case SMASH -> SMASH_TIME;
			case HURL -> HURL_TIME;
			case ROLL -> ROLL_TIME;
			case LEAP -> LEAP_TIME;
			case BREATH -> BREATH_TIME;
			case SURGE -> SURGE_TIME;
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
			case BASE -> new int[][] {{ROAR, 14}, {SWIPE, 8}, {SWIPE, 13}, {SMASH, 18}, {SMASH, 25}, {HURL, 20}, {HURL, 29}, {ROLL, 24}, {LEAP, 9}, {LEAP, 20}};
			case SUBSPECIES -> new int[][] {{SMASH, 18}, {BREATH, 26}};
			default -> new int[][] {{SMASH, 18}, {SURGE, 21}};
		};
	}

	@Override
	public int[] heaviest() {
		return new int[] {SMASH, HURL, LEAP};
	}

	// ── Acting ─────────────────────────────────────────────────────

	@Override
	protected void act(final ServerLevel level, final int move, final @Nullable LivingEntity target) {
		int age = timeOf(move) - this.moveTimer;
		switch (move) {
			case SWIPE -> this.swipe(level, target, age);
			case SMASH -> this.smash(level, target, age);
			case HURL -> this.hurling(level, target, age);
			case ROLL -> this.rolling(level, target, age);
			case LEAP -> this.leaping(level, target, age);
			case BREATH -> this.breathing(level, target, age);
			case SURGE -> this.surging(level, age);
			default -> this.end(10);
		}
	}

	private void swipe(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < SWIPE_AT - 3 && target != null) {
			this.face(target, 16.0F);
		}
		if (age == SWIPE_AT) {
			// one arm swept round in front of it, knocking hunters aside
			this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 0.5F);
			Vec3 side = new Vec3(this.forward().z, 0.0, -this.forward().x);
			Vec3 reach = this.ahead(this.length() * 0.35, 1.5);
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(reach, reach).inflate(3.2 * this.size(), 2.0, 3.2 * this.size()),
				e -> e != this && e.isAlive() && !(e instanceof GreatBeast))) {
				if (this.hit(level, victim, this.damage(1.0F))) {
					this.afflict(level, victim, 0.4F);
					victim.push(side.x * 1.4 + this.forward().x * 0.4, 0.45, side.z * 1.4 + this.forward().z * 0.4);
					victim.syncVelocity = true;
				}
			}
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 6 : 12);
		}
	}

	private void smash(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < SMASH_AT - 6 && target != null) {
			this.face(target, 10.0F);
		}
		if (age == SMASH_AT) {
			Vec3 fists = this.ahead(this.length() * 0.38, 0.0);
			this.landed(level, fists, this.boulder(), this.damage(1.4F), 5.5 * this.size());
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 12 : 22);
		}
	}

	private void hurling(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (target != null) {
			this.face(target, 10.0F);
		}
		if (age > 4 && age < 16 && age % 3 == 0) {
			// its fists dug into the ground, tearing the rock loose
			this.dust(level, this.ahead(this.length() * 0.35, 0.0), 18);
			this.playSound(SoundEvents.GRAVEL_BREAK, 2.5F, 0.5F);
		}
		if (age == HURL_AT && target != null) {
			Vec3 hands = this.ahead(this.length() * 0.1, 7.0 * this.size());
			int shots = this.angry() ? 2 : 1;
			for (int i = 0; i < shots; i++) {
				Vec3 at = target.position().add(i == 0 ? 0.0 : this.random.nextGaussian() * 4.0, 0.0, i == 0 ? 0.0 : this.random.nextGaussian() * 4.0);
				Boulder.hurl(level, this, hands, at, this.boulder(), (i == 0 ? 2.8F : 1.8F) * this.size(), this.damage(1.4F), 4.0, 26 + i * 5);
			}
			this.playSound(this.voice("roar"), 3.0F, this.getVoicePitch() * 1.2F);
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 12 : 24);
		}
	}

	/** What it tears up to throw: a block of its own ground's ice, moss or stone. */
	private BlockState boulder() {
		return switch (this.beastKind().element()) {
			case ICE -> Blocks.PACKED_ICE.defaultBlockState();
			case POISON -> Blocks.MOSSY_COBBLESTONE.defaultBlockState();
			case THUNDER -> Blocks.RAW_COPPER_BLOCK.defaultBlockState();
			default -> Blocks.COBBLED_DEEPSLATE.defaultBlockState();
		};
	}

	private void rolling(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < ROLL_WIND) {
			if (target != null) {
				this.face(target, 18.0F);
			}
			if (age == ROLL_WIND - 1) {
				this.aim(0.7 * Math.sqrt(this.size()));
				this.struck.clear();
			}
			return;
		}
		if (age % 5 == 0) {
			this.dust(level, this.position(), 12);
		}
		if (this.rushing(level, this.damage(1.3F), 1.8, ROLL_TIME - ROLL_WIND)) {
			return;
		}
		if (this.moveTimer <= 0) {
			this.setDeltaMovement(this.getDeltaMovement().multiply(0.2, 1.0, 0.2));
			this.end(this.angry() ? 12 : 22);
		}
	}

	private void leaping(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < LEAP_AT) {
			if (target != null) {
				this.face(target, 20.0F);
			}
			return;
		}
		if (age == LEAP_AT) {
			// a jump that comes down where the quarry stands, high enough to clear what is between
			Vec3 to = target == null ? this.forward().scale(8.0) : target.position().subtract(this.position());
			double t = LEAP_FLIGHT;
			this.rush = new Vec3(to.x / t, 0.0, to.z / t);
			this.setDeltaMovement(this.rush.x, (to.y + 0.5 * LEAP_FALL * t * t) / t, this.rush.z);
			this.dust(level, this.position(), 40);
			this.playSound(this.voice("roar"), 3.0F, this.getVoicePitch() * 1.1F);
			return;
		}
		if (!this.onGround()) {
			// carried on through the air, past the drag that would cut it short
			this.setDeltaMovement(this.rush.x, this.getDeltaMovement().y, this.rush.z);
			return;
		}
		if (age > LEAP_AT + 3 && this.rush != Vec3.ZERO) {
			this.rush = Vec3.ZERO;
			this.setDeltaMovement(Vec3.ZERO);
			Vec3 at = this.position();
			this.landed(level, at, this.boulder(), this.damage(1.5F), 6.0 * this.size());
		}
		if (this.moveTimer <= 0 || this.rush == Vec3.ZERO && age > LEAP_AT + LEAP_FLIGHT + 6) {
			this.end(this.angry() ? 14 : 26);
		}
	}

	private void breathing(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < BREATH_FROM) {
			if (target != null) {
				this.face(target, 10.0F);
			}
			if (age % 4 == 0) {
				this.beastKind().element().trail(level, this.ahead(this.length() * 0.5, 4.5), 4, 0.4);
			}
			return;
		}
		// a cloud breathed out in a slow arc, the head swinging through it
		float sweep = Mth.sin((age - BREATH_FROM) / (float) (BREATH_TIME - BREATH_FROM) * Mth.PI - Mth.HALF_PI) * 40.0F;
		float yaw = (this.yBodyRot + sweep) * Mth.DEG_TO_RAD;
		this.setYHeadRot(this.yBodyRot + sweep);
		this.cone(level, this.ahead(this.length() * 0.5, 4.2), new Vec3(-Mth.sin(yaw), -0.35, Mth.cos(yaw)), 9.0 * this.size(), 0.85, this.damage(0.25F), 0.6F);
		if (age % 5 == 0) {
			this.playSound(SoundEvents.BREWING_STAND_BREW, 2.0F, 0.5F);
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 14 : 26);
		}
	}

	private void surging(final ServerLevel level, final int age) {
		this.setDeltaMovement(Vec3.ZERO);
		if (age < SURGE_AT[0] && age % 3 == 0) {
			this.beastKind().element().trail(level, this.position().add(0.0, this.getBbHeight() * 1.1, 0.0), 6, 1.0);
		}
		for (int i = 0; i < SURGE_AT.length; i++) {
			if (age != SURGE_AT[i]) {
				continue;
			}
			// each strike wider than the last, bolts falling round the ring
			double reach = (5.0 + i * 3.5) * this.size();
			for (int b = 0; b < 4 + i * 2; b++) {
				double a = this.random.nextDouble() * Mth.TWO_PI;
				LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
				if (bolt != null) {
					bolt.setVisualOnly(true);
					bolt.snapTo(this.getX() + Math.cos(a) * reach, this.getY(), this.getZ() + Math.sin(a) * reach);
					level.addFreshEntity(bolt);
				}
			}
			level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.0, this.getZ(), 80, reach * 0.5, 0.5, reach * 0.5, 0.2);
			this.ring(level, this.position(), reach, this.damage(1.1F), 1.0, 0.9F);
		}
		if (this.moveTimer <= 0) {
			this.end(20);
		}
	}

	@Override
	protected float shake(final int move, final int age) {
		return switch (move) {
			case SMASH -> age == SMASH_AT ? 0.9F : 0.0F;
			case LEAP -> age == LEAP_AT ? 0.3F : age == LEAP_AT + LEAP_FLIGHT ? 0.9F : 0.0F;
			case ROLL -> age >= ROLL_WIND && (age - ROLL_WIND) % 5 == 0 ? 0.25F : 0.0F;
			case SURGE -> age == SURGE_AT[0] || age == SURGE_AT[1] || age == SURGE_AT[2] ? 0.7F : 0.0F;
			case HURL -> age == HURL_AT ? 0.3F : 0.0F;
			default -> 0.0F;
		};
	}
}

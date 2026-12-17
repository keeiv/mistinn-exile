package life.shizune.mistinn.hunt;

import java.util.List;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 節足類: a jointleg, a mantis the size of a barn. It cuts with one scythe, raises both and brings them down crossed,
 * springs onto its quarry from far off and lands blades first, and sprays a sticky thread of its element that drags at the
 * legs. Its rare kin of the silver, angered, whirls on the spot with both scythes out.
 */
public class Jointleg extends HuntBeast {
	public static final int SLASH = FIRST;
	public static final int CROSS = FIRST + 1;
	public static final int POUNCE = FIRST + 2;
	public static final int THREAD = FIRST + 3;
	public static final int WHIRL = FIRST + 4;

	public static final int SLASH_TIME = 22;
	public static final int SLASH_AT = 11;
	public static final int CROSS_TIME = 34;
	public static final int CROSS_AT = 18;
	public static final int POUNCE_TIME = 44;
	public static final int POUNCE_AT = 12;
	/** How long a pounce hangs in the air, in ticks, and how hard it falls. */
	public static final int POUNCE_FLIGHT = 16;
	public static final double POUNCE_FALL = 0.08;
	public static final int THREAD_TIME = 40;
	public static final int THREAD_FROM = 14;
	public static final int WHIRL_TIME = 48;
	public static final int WHIRL_FROM = 12;
	public static final int WHIRL_TO = 38;

	public Jointleg(final EntityType<? extends HuntBeast> type, final Level level) {
		super(type, level);
	}

	@Override
	protected List<BeastPart> shape(final BeastKind kind) {
		return List.of(
			new BeastPart("head", new Vec3(-0.9, 3.6, 2.1), new Vec3(0.9, 5.2, 3.9), 70.0F, List.of(
				new BeastPart.Drop(kind.trophyItem(), 1, 0.6F), new BeastPart.Drop(kind.gemItem() != null ? kind.gemItem() : kind.hideItem(), 1, 0.15F))),
			new BeastPart("scythes", new Vec3(-1.5, 3.0, 1.4), new Vec3(1.5, 7.0, 3.6), 90.0F, List.of(
				new BeastPart.Drop(kind.trophyItem(), 2, 0.8F), new BeastPart.Drop(kind.hideItem(), 1, 1.0F))),
			new BeastPart("abdomen", new Vec3(-1.4, 1.8, -5.0), new Vec3(1.4, 5.0, -0.2), 110.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 3, 1.0F))),
			new BeastPart("legs", new Vec3(-4.6, 0.0, -2.2), new Vec3(4.6, 3.4, 2.4), Float.MAX_VALUE, List.of()));
	}

	@Override
	protected float weakness(final String part, final DamageSource source) {
		ItemStack weapon = source.getWeaponItem();
		WeaponStyle style = weapon == null ? null : WeaponStyle.of(weapon);
		if (source.is(DamageTypeTags.IS_PROJECTILE)) {
			return "abdomen".equals(part) ? 1.3F : 1.0F;
		}
		return switch (part) {
			case "head" -> style == WeaponStyle.SMASH ? 1.3F : 1.1F;
			case "scythes" -> style == WeaponStyle.SMASH ? 0.9F : 0.75F;
			case "abdomen" -> style == WeaponStyle.SMASH ? 1.0F : 1.25F;
			default -> 1.1F;
		};
	}

	private float damage(final float times) {
		return (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * times;
	}

	// ── Choosing ───────────────────────────────────────────────────

	/** The blows it can take back: those thrown from where it stands. */
	@Override
	protected boolean feintable(final int move) {
		return move == SLASH || move == CROSS;
	}

	@Override
	protected void choose(final ServerLevel level, final LivingEntity target, final double distance) {
		BeastKind kind = this.beastKind();
		int roll = this.random.nextInt(10);
		if (kind.rank() == BeastKind.Rank.RARE && this.angry() && distance < 9.0 && roll < 3) {
			this.begin(WHIRL, WHIRL_TIME);
		} else if (distance > 14.0) {
			this.begin(roll < 6 ? POUNCE : THREAD, roll < 6 ? POUNCE_TIME : THREAD_TIME);
		} else if (distance > 7.0) {
			this.begin(roll < 4 ? POUNCE : roll < 8 ? THREAD : CROSS, roll < 4 ? POUNCE_TIME : roll < 8 ? THREAD_TIME : CROSS_TIME);
		} else {
			this.begin(roll < 6 ? SLASH : CROSS, roll < 6 ? SLASH_TIME : CROSS_TIME);
		}
	}

	/** How long one of its own moves takes, in ticks. */
	public static int timeOf(final int move) {
		return switch (move) {
			case SLASH -> SLASH_TIME;
			case CROSS -> CROSS_TIME;
			case POUNCE -> POUNCE_TIME;
			case THREAD -> THREAD_TIME;
			case WHIRL -> WHIRL_TIME;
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
			case BASE -> new int[][] {{ROAR, 14}, {SLASH, 8}, {SLASH, 12}, {CROSS, 14}, {CROSS, 19}, {POUNCE, 9}, {POUNCE, 18}, {THREAD, 22}};
			case SUBSPECIES -> new int[][] {{THREAD, 22}, {CROSS, 14}};
			default -> new int[][] {{WHIRL, 20}, {WHIRL, 30}};
		};
	}

	@Override
	public int[] heaviest() {
		return new int[] {CROSS, POUNCE, SLASH};
	}

	// ── Acting ─────────────────────────────────────────────────────

	@Override
	protected void act(final ServerLevel level, final int move, final @Nullable LivingEntity target) {
		int age = timeOf(move) - this.moveTimer;
		switch (move) {
			case SLASH -> this.cut(level, target, age, SLASH_AT, 1.1F, 0.4F, 5.5, 0.35);
			case CROSS -> this.cut(level, target, age, CROSS_AT, 1.7F, 0.7F, 6.0, 0.6);
			case POUNCE -> this.pouncing(level, target, age);
			case THREAD -> this.threading(level, target, age);
			case WHIRL -> this.whirling(level, age);
			default -> this.end(10);
		}
	}

	/** A cut of the scythes at this tick: everyone in front within reach, out to the width {@code cos} gives, is struck. */
	private void cut(final ServerLevel level, final @Nullable LivingEntity target, final int age, final int at, final float damage,
		final float strength, final double reach, final double cos) {
		if (age < at - 3 && target != null) {
			this.face(target, 14.0F);
		}
		if (age == at) {
			Vec3 from = this.ahead(this.length() * 0.15, 2.0);
			Vec3 dir = this.forward();
			this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.5F, 0.6F);
			this.playSound(this.voice("ambient"), 2.0F, this.getVoicePitch() * 0.8F);
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, from).inflate(reach * this.size()),
				e -> e != this && e.isAlive() && !(e instanceof GreatBeast))) {
				Vec3 to = victim.position().subtract(from).multiply(1.0, 0.0, 1.0);
				if (to.length() <= reach * this.size() + victim.getBbWidth() && (to.length() < 1.0 || to.normalize().dot(dir) > cos)
					&& this.hit(level, victim, this.damage(damage))) {
					this.afflict(level, victim, strength);
				}
			}
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 6 : 12);
		}
	}

	private void pouncing(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < POUNCE_AT) {
			if (target != null) {
				this.face(target, 20.0F);
			}
			return;
		}
		if (age == POUNCE_AT) {
			// a spring that comes down just short of the quarry, blades first
			Vec3 to = target == null ? this.forward().scale(10.0) : target.position().subtract(this.position());
			Vec3 flat = to.multiply(1.0, 0.0, 1.0);
			if (flat.length() > 2.5 * this.size()) {
				to = to.subtract(flat.normalize().scale(2.5 * this.size()));
			}
			double t = POUNCE_FLIGHT;
			this.rush = new Vec3(to.x / t, 0.0, to.z / t);
			this.setDeltaMovement(this.rush.x, (to.y + 0.5 * POUNCE_FALL * t * t) / t, this.rush.z);
			this.dust(level, this.position(), 30);
			this.playSound(this.voice("roar"), 3.0F, this.getVoicePitch() * 1.3F);
			return;
		}
		if (!this.onGround()) {
			this.setDeltaMovement(this.rush.x, this.getDeltaMovement().y, this.rush.z);
			return;
		}
		if (age > POUNCE_AT + 3 && this.rush != Vec3.ZERO) {
			this.rush = Vec3.ZERO;
			this.setDeltaMovement(Vec3.ZERO);
			this.landed(level, this.ahead(this.length() * 0.3, 0.0), this.getBlockStateOn(), this.damage(1.5F), 4.5 * this.size());
		}
		if (this.moveTimer <= 0 || this.rush == Vec3.ZERO && age > POUNCE_AT + POUNCE_FLIGHT + 6) {
			this.end(this.angry() ? 12 : 22);
		}
	}

	private void threading(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < THREAD_FROM) {
			if (target != null) {
				this.face(target, 10.0F);
			}
			return;
		}
		Vec3 mouth = this.ahead(this.length() * 0.35, 3.8 * this.size());
		Vec3 dir = target == null ? this.forward() : target.position().add(0.0, 1.0, 0.0).subtract(mouth).normalize();
		if (age == THREAD_FROM && target != null) {
			int orbs = this.angry() ? 3 : 1;
			for (int i = 0; i < orbs; i++) {
				Vec3 at = target.position().add((i - (orbs - 1) * 0.5) * 3.0, 0.0, 0.0);
				Boulder.spit(level, this, mouth, at, this.beastKind().element(), 1.0F, this.damage(0.6F), 2.5, 18);
			}
		}
		if ((age - THREAD_FROM) % 3 == 0) {
			double reach = 12.0 * this.size();
			this.cone(level, mouth, dir, reach, 0.93, this.damage(0.15F), 0.35F);
			// the thread clings, and drags at the legs
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(mouth, mouth).inflate(reach),
				e -> e != this && e.isAlive() && !(e instanceof GreatBeast))) {
				Vec3 to = victim.position().add(0.0, victim.getBbHeight() * 0.5, 0.0).subtract(mouth);
				if (to.length() <= reach && to.normalize().dot(dir) > 0.93) {
					victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 2, false, true), this);
				}
			}
			this.playSound(SoundEvents.SLIME_SQUISH, 2.0F, 0.6F);
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 12 : 22);
		}
	}

	private void whirling(final ServerLevel level, final int age) {
		if (age >= WHIRL_FROM && age <= WHIRL_TO) {
			float yaw = this.getYRot() + 32.0F;
			this.setYRot(yaw);
			this.yBodyRot = yaw;
			this.yHeadRot = yaw;
			if ((age - WHIRL_FROM) % 6 == 0) {
				this.ring(level, this.position(), 5.5 * this.size(), this.damage(0.7F), 1.2, 0.5F);
				this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 0.5F + this.random.nextFloat() * 0.2F);
				this.beastKind().element().trail(level, this.ahead(0.0, 3.0), 12, 4.0);
			}
		}
		if (this.moveTimer <= 0) {
			this.end(20);
		}
	}

	@Override
	protected float shake(final int move, final int age) {
		return switch (move) {
			case CROSS -> age == CROSS_AT ? 0.6F : 0.0F;
			case POUNCE -> age == POUNCE_AT ? 0.25F : age == POUNCE_AT + POUNCE_FLIGHT ? 0.8F : 0.0F;
			case SLASH -> age == SLASH_AT ? 0.2F : 0.0F;
			case WHIRL -> age >= WHIRL_FROM && age <= WHIRL_TO && (age - WHIRL_FROM) % 6 == 0 ? 0.3F : 0.0F;
			default -> 0.0F;
		};
	}
}

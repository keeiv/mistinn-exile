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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 翼爪類: a wingclaw wyvern, standing on its hind legs with its wings folded at its sides. On the ground it bites, whips
 * round with the bladed tail, charges on all fours, and rears to spit an orb of its element. Then it beats up into the
 * air: it hangs over its quarry spitting orbs down, drives hunters back with the wind of its wings, and folds and dives
 * on them talons first before it lands. Its kin of the frost sweeps a breath of ice along the ground; its rare kin of the
 * storm comes down from a dive in a ring of lightning.
 */
public class Wingclaw extends HuntBeast {
	public static final int BITE = FIRST;
	public static final int WHIP = FIRST + 1;
	public static final int CHARGE = FIRST + 2;
	public static final int SPIT = FIRST + 3;
	public static final int SWEEP = FIRST + 4;
	public static final int TAKEOFF = FIRST + 5;
	public static final int HOVER = FIRST + 6;
	public static final int DIVE = FIRST + 7;
	public static final int LAND = FIRST + 8;

	public static final int BITE_TIME = 20;
	public static final int BITE_AT = 10;
	public static final int WHIP_TIME = 28;
	public static final int CHARGE_WIND = 12;
	public static final int CHARGE_TIME = CHARGE_WIND + 34;
	public static final int SPIT_TIME = 30;
	public static final int SPIT_AT = 18;
	public static final int SWEEP_TIME = 46;
	public static final int SWEEP_FROM = 14;
	public static final int TAKEOFF_TIME = 26;
	public static final int HOVER_TIME = 110;
	/** How often it spits from the air, and how high over the ground it hangs. */
	public static final int HOVER_SPIT = 26;
	public static final double ALOFT = 8.0;
	public static final int DIVE_TIME = 40;
	public static final int DIVE_WIND = 12;
	public static final int LAND_TIME = 22;

	public Wingclaw(final EntityType<? extends HuntBeast> type, final Level level) {
		super(type, level);
	}

	@Override
	protected List<BeastPart> shape(final BeastKind kind) {
		return List.of(
			new BeastPart("head", new Vec3(-0.8, 2.8, 3.4), new Vec3(0.8, 4.6, 6.3), 70.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 2, 1.0F), new BeastPart.Drop(kind.trophyItem(), 1, 0.4F))),
			new BeastPart("wings", new Vec3(-4.5, 1.6, -1.6), new Vec3(4.5, 4.2, 2.2), 90.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 3, 1.0F), new BeastPart.Drop(kind.trophyItem(), 1, 0.5F))),
			new BeastPart("tail", new Vec3(-0.7, 2.5, -7.3), new Vec3(0.7, 3.8, -1.2), 80.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 2, 1.0F), new BeastPart.Drop(kind.gemItem() != null ? kind.gemItem() : kind.trophyItem(), 1, 0.12F))),
			new BeastPart("legs", new Vec3(-1.5, 0.0, -1.0), new Vec3(1.5, 3.9, 1.9), Float.MAX_VALUE, List.of()));
	}

	@Override
	protected float weakness(final String part, final DamageSource source) {
		if (source.is(DamageTypeTags.IS_PROJECTILE)) {
			return part.equals("wings") ? 1.2F : 0.8F;
		}
		ItemStack weapon = source.getWeaponItem();
		WeaponStyle style = weapon == null ? null : WeaponStyle.of(weapon);
		return switch (part) {
			case "head" -> style == WeaponStyle.SMASH ? 1.3F : 1.1F;
			case "wings" -> style == WeaponStyle.SMASH ? 0.8F : 1.15F;
			case "tail" -> style == WeaponStyle.SMASH ? 0.7F : 1.2F;
			default -> 0.85F;
		};
	}

	private float damage(final float times) {
		return (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * times;
	}

	/** Whether this move is one it makes in the air. */
	public static boolean aloft(final int move) {
		return move == TAKEOFF || move == HOVER || move == DIVE || move == LAND;
	}

	@Override
	public void tick() {
		super.tick();
		if (!this.level().isClientSide()) {
			// down from the air the moment it stops flying, whatever stopped it
			this.setNoGravity(aloft(this.move()));
		}
	}

	// ── Choosing ───────────────────────────────────────────────────

	/** The blows it can take back: those thrown from where it stands. */
	@Override
	protected boolean feintable(final int move) {
		return move == BITE || move == WHIP;
	}

	@Override
	protected void choose(final ServerLevel level, final LivingEntity target, final double distance) {
		BeastKind kind = this.beastKind();
		Vec3 local = BeastPart.toLocal(this, target.position());
		boolean ahead = local.z > 0.0 && Math.abs(local.x) < local.z * 1.2;
		int roll = this.random.nextInt(10);
		if (roll < (this.angry() ? 4 : 2) && distance > 5.0) {
			this.begin(TAKEOFF, TAKEOFF_TIME);
			this.playSound(this.voice("roar"), 4.0F, this.getVoicePitch());
		} else if (kind.rank() == BeastKind.Rank.SUBSPECIES && distance < 12.0 && roll < 5) {
			this.begin(SWEEP, SWEEP_TIME);
		} else if (distance > 12.0) {
			this.begin(roll < 6 ? SPIT : CHARGE, roll < 6 ? SPIT_TIME : CHARGE_TIME);
		} else if (distance > 6.0) {
			this.begin(roll < 5 ? CHARGE : SPIT, roll < 5 ? CHARGE_TIME : SPIT_TIME);
		} else if (!ahead) {
			this.begin(WHIP, WHIP_TIME);
			this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 0.5F);
		} else {
			this.begin(BITE, BITE_TIME);
		}
	}

	@Override
	public int lasting(final int move) {
		return timeOf(move);
	}

	@Override
	public int[][] showing() {
		return switch (this.beastKind().rank()) {
			case BASE -> new int[][] {{ROAR, 14}, {BITE, 9}, {WHIP, 13}, {CHARGE, 20}, {SPIT, 16}, {TAKEOFF, 14}, {HOVER, 20}, {DIVE, 10}, {DIVE, 18}};
			case SUBSPECIES -> new int[][] {{SWEEP, 10}, {SWEEP, 26}, {HOVER, 20}};
			default -> new int[][] {{SPIT, 16}, {DIVE, 18}, {LAND, 6}};
		};
	}

	@Override
	public int[] heaviest() {
		return new int[] {TAKEOFF, DIVE, WHIP};
	}

	/** How long one of its own moves takes, in ticks. */
	public static int timeOf(final int move) {
		return switch (move) {
			case BITE -> BITE_TIME;
			case WHIP -> WHIP_TIME;
			case CHARGE -> CHARGE_TIME;
			case SPIT -> SPIT_TIME;
			case SWEEP -> SWEEP_TIME;
			case TAKEOFF -> TAKEOFF_TIME;
			case HOVER -> HOVER_TIME;
			case DIVE -> DIVE_TIME;
			case LAND -> LAND_TIME;
			default -> 0;
		};
	}

	// ── Acting ─────────────────────────────────────────────────────

	@Override
	protected void act(final ServerLevel level, final int move, final @Nullable LivingEntity target) {
		int age = timeOf(move) - this.moveTimer;
		switch (move) {
			case BITE -> this.bite(level, target, age);
			case WHIP -> this.whip(level, age);
			case CHARGE -> this.charging(level, target, age);
			case SPIT -> this.spitting(level, target, age);
			case SWEEP -> this.sweeping(level, target, age);
			case TAKEOFF -> this.takingOff(level, age);
			case HOVER -> this.hovering(level, target, age);
			case DIVE -> this.diving(level, target, age);
			case LAND -> this.landing(level, age);
			default -> this.end(10);
		}
	}

	private void bite(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < BITE_AT - 2 && target != null) {
			this.face(target, 14.0F);
			this.makeRoom(target, this.length() * 0.48);
		}
		if (age == BITE_AT) {
			Vec3 jaws = this.ahead(this.length() * 0.48, 3.0);
			this.playSound(SoundEvents.EVOKER_FANGS_ATTACK, 3.0F, 0.6F);
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(jaws, jaws).inflate(2.0 * this.size()),
				e -> e != this && e.isAlive() && !(e instanceof GreatBeast))) {
				if (this.hit(level, victim, this.damage(1.1F))) {
					this.afflict(level, victim, 0.4F);
				}
			}
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 8 : 14);
		}
	}

	private void whip(final ServerLevel level, final int age) {
		// half a turn, the tail's blade sweeping through
		if (age >= 8 && age < 18) {
			this.setYRot(this.getYRot() + 18.0F);
			this.yBodyRot = this.getYRot();
			if (age % 2 == 0) {
				Vec3 blade = this.ahead(-this.length() * 0.45, 2.6);
				for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(blade, blade).inflate(2.6 * this.size()),
					e -> e != this && e.isAlive() && !(e instanceof GreatBeast))) {
					if (this.hit(level, victim, this.damage(1.2F))) {
						this.afflict(level, victim, 0.6F);
						victim.push(this.forward().x * -1.2, 0.5, this.forward().z * -1.2);
						victim.syncVelocity = true;
					}
				}
			}
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 10 : 18);
		}
	}

	private void charging(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < CHARGE_WIND) {
			if (target != null) {
				this.face(target, 18.0F);
			}
			if (age == CHARGE_WIND - 1) {
				this.aim(0.65 * Math.sqrt(this.size()));
				this.struck.clear();
			}
			return;
		}
		if (this.rushing(level, this.damage(1.3F), 2.0, CHARGE_TIME - CHARGE_WIND)) {
			return;
		}
		if (this.moveTimer <= 0) {
			this.setDeltaMovement(this.getDeltaMovement().multiply(0.2, 1.0, 0.2));
			this.end(this.angry() ? 12 : 24);
		}
	}

	private void spitting(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (target != null && age < SPIT_AT) {
			this.face(target, 12.0F);
		}
		if (age > 4 && age < SPIT_AT && age % 3 == 0) {
			this.beastKind().element().trail(level, this.ahead(this.length() * 0.5, 4.2), 3, 0.3);
		}
		if (age == SPIT_AT && target != null) {
			this.spit(level, target, this.angry() ? 3 : 1, this.ahead(this.length() * 0.5, 4.2));
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 12 : 22);
		}
	}

	/** Spits this many orbs at a quarry from a point, the first straight at it, the others to either side. */
	private void spit(final ServerLevel level, final LivingEntity target, final int count, final Vec3 mouth) {
		Vec3 side = new Vec3(this.forward().z, 0.0, -this.forward().x);
		for (int i = 0; i < count; i++) {
			double off = i == 0 ? 0.0 : (i % 2 == 0 ? 1.0 : -1.0) * 4.5;
			Vec3 at = target.position().add(side.scale(off));
			int ticks = (int) Math.max(12, mouth.distanceTo(at) / 1.1);
			Boulder.spit(level, this, mouth, at, this.beastKind().element(), 1.6F * this.size(), this.damage(1.1F), 3.0, ticks);
		}
		this.playSound(SoundEvents.BLAZE_SHOOT, 3.0F, 0.5F);
		this.playSound(this.voice("roar"), 2.0F, this.getVoicePitch() * 1.4F);
	}

	private void sweeping(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < SWEEP_FROM) {
			if (target != null) {
				this.face(target, 10.0F);
				// its breath goes out over whoever is right under its head
				this.makeRoom(target, this.length() * 0.5 + 4.0);
			}
			return;
		}
		float sweep = Mth.sin((age - SWEEP_FROM) / (float) (SWEEP_TIME - SWEEP_FROM) * Mth.PI - Mth.HALF_PI) * 55.0F;
		float yaw = (this.yBodyRot + sweep) * Mth.DEG_TO_RAD;
		this.setYHeadRot(this.yBodyRot + sweep);
		this.cone(level, this.ahead(this.length() * 0.5, 3.4), new Vec3(-Mth.sin(yaw), -0.3, Mth.cos(yaw)), 10.0 * this.size(), 0.9, this.damage(0.3F), 0.5F);
		if (age % 4 == 0) {
			this.playSound(SoundEvents.PLAYER_HURT_FREEZE, 2.0F, 0.6F);
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 14 : 26);
		}
	}

	private void takingOff(final ServerLevel level, final int age) {
		// a crouch, then great beats lifting it, the dust driven out flat around it
		if (age < 8) {
			this.setDeltaMovement(Vec3.ZERO);
			return;
		}
		double rise = Math.max(0.0, this.groundBelow() + ALOFT - this.getY());
		this.setDeltaMovement(0.0, Math.min(0.45, rise * 0.12), 0.0);
		if (age % 5 == 0) {
			this.gust(level, 0.6);
		}
		if (this.moveTimer <= 0) {
			this.begin(HOVER, HOVER_TIME);
		}
	}

	private void hovering(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (target == null) {
			this.begin(LAND, LAND_TIME);
			return;
		}
		// it circles over its quarry a little way off, never quite above it
		double angle = (this.tickCount * 0.02) % Mth.TWO_PI;
		Vec3 want = target.position().add(Math.cos(angle) * 9.0, 0.0, Math.sin(angle) * 9.0);
		want = new Vec3(want.x, this.groundBelow() + ALOFT, want.z);
		Vec3 to = want.subtract(this.position());
		this.setDeltaMovement(this.getDeltaMovement().scale(0.8).add(to.scale(0.025)));
		this.face(target, 12.0F);
		if (age % 12 == 0) {
			this.gust(level, 0.35);
			this.playSound(SoundEvents.ENDER_DRAGON_FLAP, 3.0F, 0.6F);
		}
		if (age % HOVER_SPIT == HOVER_SPIT - 1) {
			this.spit(level, target, this.angry() ? 2 : 1, this.ahead(this.length() * 0.45, 3.6));
		}
		if (this.moveTimer <= 0) {
			if (this.random.nextInt(3) > 0) {
				this.begin(DIVE, DIVE_TIME);
				this.playSound(this.voice("roar"), 5.0F, this.getVoicePitch());
			} else {
				this.begin(LAND, LAND_TIME);
			}
		}
	}

	private void diving(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < DIVE_WIND) {
			// drawn up and back, wings half folded, before it drops
			this.setDeltaMovement(this.getDeltaMovement().scale(0.6).add(0.0, 0.05, 0.0));
			if (target != null) {
				this.face(target, 25.0F);
				if (age == DIVE_WIND - 1) {
					Vec3 to = target.position().subtract(this.position());
					this.rush = to.normalize().scale(1.15 * Math.sqrt(this.size()));
					this.struck.clear();
				}
			}
			return;
		}
		this.setDeltaMovement(this.rush);
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(1.0),
			e -> e != this && e.isAlive() && !(e instanceof GreatBeast) && !this.struck.contains(e.getUUID()))) {
			this.struck.add(victim.getUUID());
			if (this.hit(level, victim, this.damage(1.6F))) {
				this.afflict(level, victim, 0.8F);
				victim.push(this.rush.x * 1.5, 0.6, this.rush.z * 1.5);
				victim.syncVelocity = true;
			}
		}
		if (this.onGround() || this.horizontalCollision || this.moveTimer <= 0) {
			this.setDeltaMovement(Vec3.ZERO);
			Vec3 at = this.position();
			level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 0.5, at.z, 2, 1.0, 0.2, 1.0, 0.0);
			this.playSound(SoundEvents.GENERIC_EXPLODE.value(), 3.0F, 0.6F);
			boolean storm = this.beastKind().rank() == BeastKind.Rank.RARE;
			this.ring(level, at, (storm ? 7.0 : 4.0) * this.size(), this.damage(storm ? 1.2F : 0.8F), 1.4, storm ? 1.0F : 0.4F);
			this.end(this.angry() ? 18 : 30);
		}
	}

	private void landing(final ServerLevel level, final int age) {
		double over = this.getY() - this.groundBelow();
		this.setDeltaMovement(this.getDeltaMovement().multiply(0.7, 0.0, 0.7).add(0.0, -Math.min(0.4, Math.max(0.08, over * 0.1)), 0.0));
		if (age % 6 == 0) {
			this.gust(level, 0.3);
		}
		if (this.onGround() || this.moveTimer <= 0) {
			this.dust(level, this.position(), 40);
			this.playSound(this.voice("step"), 4.0F, this.getVoicePitch() * 0.8F);
			this.end(this.angry() ? 10 : 20);
		}
	}

	/** Hunters near are driven back by the wind of its wings, and the dust under it flies out. */
	private void gust(final ServerLevel level, final double strength) {
		double reach = 6.0 + this.getBbWidth() * 1.5;
		for (Player hunter : level.getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(reach, ALOFT + 2.0, reach))) {
			Vec3 away = hunter.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
			if (away.lengthSqr() > 1.0E-4) {
				away = away.normalize().scale(strength);
				hunter.push(away.x, 0.05, away.z);
				hunter.syncVelocity = true;
			}
		}
		Vec3 under = new Vec3(this.getX(), this.groundBelow(), this.getZ());
		this.dust(level, under, 20);
		level.sendParticles(ParticleTypes.CLOUD, under.x, under.y + 0.3, under.z, 12, reach * 0.4, 0.1, reach * 0.4, 0.15);
	}

	/** The height of the ground under it (as far as twenty blocks down). */
	private double groundBelow() {
		net.minecraft.core.BlockPos.MutableBlockPos pos = this.blockPosition().mutable();
		for (int i = 0; i < 20 && pos.getY() > this.level().getMinY(); i++) {
			// water is ground enough to hover over
			if (!this.level().getBlockState(pos.below()).getCollisionShape(this.level(), pos.below()).isEmpty() || !this.level().getFluidState(pos.below()).isEmpty()) {
				return pos.getY();
			}
			pos.move(0, -1, 0);
		}
		return this.getY() - 20.0;
	}

	@Override
	protected float shake(final int move, final int age) {
		return switch (move) {
			case TAKEOFF -> age == 8 ? 0.5F : 0.0F;
			case LAND -> age == 0 ? 0.2F : 0.0F;
			case CHARGE -> age >= CHARGE_WIND && (age - CHARGE_WIND) % 7 == 0 ? 0.2F : 0.0F;
			default -> 0.0F;
		};
	}
}

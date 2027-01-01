package life.shizune.mistinn.hunt;

import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 迅牙類: a swiftfang, a long-legged hunting beast. It comes in a run of pounces, each a short leap that lands claws first,
 * bites, sweeps the brush of its tail round behind it, and dashes straight through its quarry. When it has room it stops
 * and gathers its element into its body: charged, it runs faster, every blow carries the element at full strength, and
 * each pounce lands in a burst of it. Its kin of the mist charges with a fog that blinds; its rare white kin, charged and
 * angry, lets it all go at once in a great ring.
 */
public class Swiftfang extends HuntBeast {
	public static final int POUNCE = FIRST;
	public static final int BITE = FIRST + 1;
	public static final int SWEEP = FIRST + 2;
	public static final int DASH = FIRST + 3;
	public static final int GATHER = FIRST + 4;
	public static final int NOVA = FIRST + 5;

	/** One pounce of a run: a crouch, a leap at this tick, and the flight's length and fall. */
	public static final int POUNCE_EACH = 18;
	public static final int POUNCE_AT = 6;
	public static final int POUNCE_FLIGHT = 9;
	public static final double POUNCE_FALL = 0.08;
	/** How far ahead of its middle its claws come down, as a share of its length. */
	private static final double CLAWS = 0.3;
	public static final int BITE_TIME = 18;
	public static final int BITE_AT = 9;
	public static final int SWEEP_TIME = 24;
	public static final int DASH_WIND = 10;
	public static final int DASH_TIME = DASH_WIND + 26;
	public static final int GATHER_TIME = 50;
	public static final int NOVA_TIME = 40;
	public static final int NOVA_AT = 24;
	/** How long a gathered charge lasts, in ticks. */
	public static final int CHARGE_LASTS = 600;
	private static final Identifier QUICK = Mistinn.id("swiftfang_charged");

	private int charge;
	/** How long the move under way was begun to last, for a run of pounces of any length. */
	private int moveLength;

	public Swiftfang(final EntityType<? extends HuntBeast> type, final Level level) {
		super(type, level);
	}

	@Override
	protected List<BeastPart> shape(final BeastKind kind) {
		return List.of(
			new BeastPart("head", new Vec3(-0.7, 2.2, 3.4), new Vec3(0.7, 4.2, 6.0), 60.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 2, 1.0F), new BeastPart.Drop(kind.trophyItem(), 1, 0.4F))),
			new BeastPart("back", new Vec3(-0.8, 3.2, -1.9), new Vec3(0.8, 4.3, 1.9), 80.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 3, 1.0F), new BeastPart.Drop(kind.trophyItem(), 1, 0.5F))),
			new BeastPart("tail", new Vec3(-0.5, 2.3, -7.4), new Vec3(0.5, 3.1, -2.0), 70.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 2, 1.0F), new BeastPart.Drop(kind.gemItem() != null ? kind.gemItem() : kind.trophyItem(), 1, 0.12F))),
			new BeastPart("legs", new Vec3(-1.3, 0.0, -2.4), new Vec3(1.3, 2.9, 2.4), Float.MAX_VALUE, List.of()));
	}

	@Override
	protected float weakness(final String part, final DamageSource source) {
		if (source.is(DamageTypeTags.IS_PROJECTILE)) {
			return part.equals("back") ? 0.7F : 1.05F;
		}
		ItemStack weapon = source.getWeaponItem();
		WeaponStyle style = weapon == null ? null : WeaponStyle.of(weapon);
		return switch (part) {
			case "head" -> style == WeaponStyle.SMASH ? 1.3F : 1.1F;
			case "back" -> style == WeaponStyle.SMASH ? 1.1F : 0.75F;
			case "tail" -> style == WeaponStyle.SMASH ? 0.7F : 1.25F;
			default -> 1.0F;
		};
	}

	private float damage(final float times) {
		return (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * times;
	}

	/** Whether it has gathered its element into its body. */
	public boolean charged() {
		return this.charge > 0;
	}

	@Override
	protected void afflict(final ServerLevel level, final LivingEntity victim, final float strength) {
		super.afflict(level, victim, this.charged() ? Math.max(1.0F, strength * 2.0F) : strength);
	}

	@Override
	public void tick() {
		super.tick();
		if (this.level() instanceof ServerLevel level && this.charge > 0) {
			if (--this.charge == 0) {
				this.quicken(false);
			}
			if (this.tickCount % 3 == 0) {
				// the element crawling over its whole body while it lasts
				this.beastKind().element().trail(level, this.position().add(0.0, this.getBbHeight() * 0.6, 0.0), 6, this.getBbWidth() * 0.5);
			}
		}
	}

	private void quicken(final boolean on) {
		AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed == null) {
			return;
		}
		speed.removeModifier(QUICK);
		if (on) {
			speed.addTransientModifier(new AttributeModifier(QUICK, 0.35, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
	}

	@Override
	protected void begin(final int move, final int time) {
		super.begin(move, time);
		this.moveLength = time;
	}

	@Override
	protected void reset() {
		this.rush = Vec3.ZERO;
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
		boolean ahead = local.z > 0.0 && Math.abs(local.x) < local.z * 1.2;
		int roll = this.random.nextInt(10);
		if (!this.charged() && distance > 6.0 && roll < (this.angry() ? 4 : 2)) {
			this.begin(GATHER, GATHER_TIME);
			this.playSound(this.voice("roar"), 4.0F, this.getVoicePitch() * 1.1F);
		} else if (this.charged() && this.angry() && kind.rank() == BeastKind.Rank.RARE && roll < 3) {
			this.begin(NOVA, NOVA_TIME);
		} else if (distance > 12.0) {
			if (roll < 5) {
				this.begin(DASH, DASH_TIME);
			} else {
				this.pounce();
			}
		} else if (distance > 5.0) {
			this.pounce();
		} else if (!ahead) {
			this.begin(SWEEP, SWEEP_TIME);
			this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 0.6F);
		} else if (roll < 5) {
			this.begin(BITE, BITE_TIME);
		} else {
			this.pounce();
		}
	}

	/** A run of pounces: two, or three when it is angry or charged. */
	private void pounce() {
		this.begin(POUNCE, POUNCE_EACH * (this.angry() || this.charged() ? 3 : 2));
	}

	/** How long one of its own moves takes, in ticks (a run of pounces at its longest). */
	public static int timeOf(final int move) {
		return switch (move) {
			case POUNCE -> POUNCE_EACH * 3;
			case BITE -> BITE_TIME;
			case SWEEP -> SWEEP_TIME;
			case DASH -> DASH_TIME;
			case GATHER -> GATHER_TIME;
			case NOVA -> NOVA_TIME;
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
			case BASE -> new int[][] {{ROAR, 14}, {POUNCE, 5}, {POUNCE, 10}, {BITE, 8}, {SWEEP, 12}, {DASH, 18}, {GATHER, 30}};
			case SUBSPECIES -> new int[][] {{POUNCE, 10}, {GATHER, 30}};
			default -> new int[][] {{GATHER, 30}, {NOVA, 20}};
		};
	}

	@Override
	public int[] heaviest() {
		return new int[] {POUNCE, DASH, GATHER};
	}

	// ── Acting ─────────────────────────────────────────────────────

	@Override
	protected void act(final ServerLevel level, final int move, final @Nullable LivingEntity target) {
		int age = this.ageIn(move);
		switch (move) {
			case POUNCE -> this.pouncing(level, target, age);
			case BITE -> this.bite(level, target, age);
			case SWEEP -> this.sweeping(level, age);
			case DASH -> this.dashing(level, target, age);
			case GATHER -> this.gathering(level, age);
			case NOVA -> this.nova(level, age);
			default -> this.end(10);
		}
	}

	/** How far into this move it is, in ticks; a run of pounces counts from its own start, however long it was made. */
	private int ageIn(final int move) {
		if (move == POUNCE) {
			int hops = this.moveLength / POUNCE_EACH;
			return hops * POUNCE_EACH - this.moveTimer;
		}
		return timeOf(move) - this.moveTimer;
	}

	private void pouncing(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		int c = age % POUNCE_EACH;
		if (c < POUNCE_AT) {
			this.setDeltaMovement(this.getDeltaMovement().multiply(0.3, 1.0, 0.3));
			if (target != null) {
				this.face(target, 30.0F);
			}
		} else if (c == POUNCE_AT) {
			Vec3 to = target == null ? this.forward().scale(7.0) : this.clawsOn(target);
			double t = POUNCE_FLIGHT;
			this.rush = new Vec3(to.x / t, 0.0, to.z / t);
			this.setDeltaMovement(this.rush.x, (to.y + 0.5 * POUNCE_FALL * t * t) / t, this.rush.z);
			this.playSound(SoundEvents.RAVAGER_ATTACK, 2.0F, 1.3F);
		} else if (!this.onGround()) {
			this.setDeltaMovement(this.rush.x, this.getDeltaMovement().y, this.rush.z);
		} else if (c > POUNCE_AT + 2 && this.rush != Vec3.ZERO) {
			this.rush = Vec3.ZERO;
			this.setDeltaMovement(Vec3.ZERO);
			// claws first: a blow where it lands, and its element bursting round it while it is charged
			Vec3 claws = this.ahead(this.length() * CLAWS, 0.0);
			this.dust(level, claws, 20);
			this.ring(level, claws, (this.charged() ? 4.0 : 2.4) * this.size(), this.damage(1.1F), 1.0, 0.5F);
			if (this.charged()) {
				this.beastKind().element().trail(level, claws.add(0.0, 0.5, 0.0), 30, 2.0 * this.size());
				this.beastKind().element().sound(level, claws, 2.0F);
			}
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 8 : 16);
		}
	}

	/**
	 * How far to leap for the claws to come down on them, not the middle of its body: it would stand over whoever does not
	 * move, with every blow of its out past them. One already under it, it springs back from.
	 */
	private Vec3 clawsOn(final LivingEntity target) {
		Vec3 to = target.position().subtract(this.position());
		Vec3 flat = to.multiply(1.0, 0.0, 1.0);
		Vec3 way = flat.lengthSqr() < 1.0 ? this.forward() : flat.normalize();
		return to.subtract(way.scale(this.length() * CLAWS * this.size()));
	}

	private void bite(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < BITE_AT - 2 && target != null) {
			this.face(target, 20.0F);
		}
		if (age == BITE_AT) {
			Vec3 jaws = this.ahead(this.length() * 0.45, 2.6);
			this.playSound(SoundEvents.EVOKER_FANGS_ATTACK, 3.0F, 0.8F);
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(jaws, jaws).inflate(1.8 * this.size()),
				e -> e != this && e.isAlive() && !(e instanceof GreatBeast))) {
				if (this.hit(level, victim, this.damage(1.0F))) {
					this.afflict(level, victim, 0.4F);
				}
			}
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 6 : 12);
		}
	}

	private void sweeping(final ServerLevel level, final int age) {
		// a quick half turn, the brush of the tail swept round through what is behind it
		if (age >= 6 && age < 16) {
			this.setYRot(this.getYRot() + 18.0F);
			this.yBodyRot = this.getYRot();
			if (age % 2 == 0) {
				Vec3 brush = this.ahead(-this.length() * 0.45, 2.0);
				for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(brush, brush).inflate(2.2 * this.size()),
					e -> e != this && e.isAlive() && !(e instanceof GreatBeast))) {
					if (this.hit(level, victim, this.damage(0.9F))) {
						this.afflict(level, victim, 0.5F);
						victim.push(-this.forward().x, 0.4, -this.forward().z);
						victim.syncVelocity = true;
					}
				}
			}
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 8 : 16);
		}
	}

	private void dashing(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < DASH_WIND) {
			if (target != null) {
				this.face(target, 24.0F);
			}
			if (age == DASH_WIND - 1) {
				this.aim((this.charged() ? 1.0 : 0.8) * Math.sqrt(this.size()));
				this.struck.clear();
			}
			return;
		}
		if (this.charged() && age % 2 == 0) {
			this.beastKind().element().trail(level, this.position().add(0.0, 1.0, 0.0), 8, 0.6);
		}
		if (this.rushing(level, this.damage(1.2F), 1.5, DASH_TIME - DASH_WIND)) {
			return;
		}
		if (this.moveTimer <= 0) {
			this.setDeltaMovement(this.getDeltaMovement().multiply(0.2, 1.0, 0.2));
			this.end(this.angry() ? 10 : 18);
		}
	}

	private void gathering(final ServerLevel level, final int age) {
		this.setDeltaMovement(this.getDeltaMovement().multiply(0.2, 1.0, 0.2));
		if (age % 2 == 0) {
			// the element drawn in from all round it, tighter as it fills
			double spread = (1.0 - age / (double) GATHER_TIME) * 5.0 + 1.0;
			this.beastKind().element().trail(level, this.position().add(0.0, this.getBbHeight() * 0.6, 0.0), 10, spread * this.size());
		}
		if (age == GATHER_TIME - 6) {
			this.charge = CHARGE_LASTS;
			this.quicken(true);
			this.beastKind().element().sound(level, this.position(), 3.0F);
			this.playSound(this.voice("roar"), 4.0F, this.getVoicePitch() * 1.2F);
			this.ring(level, this.position(), 3.0 * this.size(), this.damage(0.4F), 1.2, 0.5F);
		}
		if (this.moveTimer <= 0) {
			this.end(6);
		}
	}

	private void nova(final ServerLevel level, final int age) {
		this.setDeltaMovement(Vec3.ZERO);
		if (age < NOVA_AT && age % 2 == 0) {
			this.beastKind().element().trail(level, this.position().add(0.0, this.getBbHeight() * 0.6, 0.0), 12, 0.8);
		}
		if (age == NOVA_AT) {
			// everything it gathered let go at once
			this.ring(level, this.position(), 9.0 * this.size(), this.damage(1.6F), 1.8, 1.0F);
			this.beastKind().element().trail(level, this.position().add(0.0, 1.0, 0.0), 120, 6.0 * this.size());
			this.beastKind().element().sound(level, this.position(), 4.0F);
			this.charge = 0;
			this.quicken(false);
		}
		if (this.moveTimer <= 0) {
			this.end(24);
		}
	}

	@Override
	protected float shake(final int move, final int age) {
		return switch (move) {
			case POUNCE -> age % POUNCE_EACH == POUNCE_AT + POUNCE_FLIGHT ? 0.3F : 0.0F;
			case GATHER -> age == GATHER_TIME - 6 ? 0.5F : 0.0F;
			case NOVA -> age == NOVA_AT ? 1.0F : 0.0F;
			case DASH -> age >= DASH_WIND && (age - DASH_WIND) % 5 == 0 ? 0.15F : 0.0F;
			default -> 0.0F;
		};
	}
}

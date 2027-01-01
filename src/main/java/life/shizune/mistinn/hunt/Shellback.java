package life.shizune.mistinn.hunt;

import java.util.List;
import life.shizune.mistinn.weapon.WeaponStyle;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 甲殼類: a shellback, a giant crab. It snaps with one pincer, seizes a hunter in a claw, squeezes and flings them away,
 * turns its back and rams with the spiked shell, scuttles sideways across the ground into whatever is beside it, and
 * sprays a froth of its element. Its rare kin of the rust, angered, slams both pincers into the ground together.
 */
public class Shellback extends HuntBeast {
	public static final int PINCH = FIRST;
	public static final int GRAB = FIRST + 1;
	public static final int RAM = FIRST + 2;
	public static final int SCUTTLE = FIRST + 3;
	public static final int SPRAY = FIRST + 4;
	public static final int CLAP = FIRST + 5;

	public static final int PINCH_TIME = 22;
	public static final int PINCH_AT = 11;
	/** A seizing: the claw closes at this tick, holds and squeezes, and flings at the next. */
	public static final int GRAB_AT = 12;
	public static final int GRAB_FLING = 38;
	public static final int GRAB_TIME = 52;
	public static final int RAM_TURN = 14;
	public static final int RAM_WIND = 18;
	public static final int RAM_TIME = 44;
	public static final int SCUTTLE_WIND = 10;
	public static final int SCUTTLE_TIME = 40;
	public static final int SPRAY_TIME = 46;
	public static final int SPRAY_FROM = 14;
	public static final int CLAP_TIME = 42;
	public static final int CLAP_AT = 24;
	/** How far out from its middle a pincer shuts. */
	private static final double PINCER = 7.0;

	private @Nullable LivingEntity held;

	public Shellback(final EntityType<? extends HuntBeast> type, final Level level) {
		super(type, level);
	}

	@Override
	protected List<BeastPart> shape(final BeastKind kind) {
		return List.of(
			new BeastPart("claws", new Vec3(-4.0, 1.2, 1.7), new Vec3(4.0, 4.1, 8.2), 100.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 2, 1.0F), new BeastPart.Drop(kind.trophyItem(), 1, 0.5F))),
			new BeastPart("shell", new Vec3(-3.2, 2.3, -2.3), new Vec3(3.2, 6.2, 2.5), 130.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 3, 1.0F), new BeastPart.Drop(kind.gemItem() != null ? kind.gemItem() : kind.trophyItem(), 1, 0.15F))),
			new BeastPart("legs", new Vec3(-5.4, 0.0, -2.4), new Vec3(5.4, 3.4, 2.4), Float.MAX_VALUE, List.of()));
	}

	@Override
	protected float weakness(final String part, final DamageSource source) {
		if (source.is(DamageTypeTags.IS_PROJECTILE)) {
			return 0.7F;
		}
		ItemStack weapon = source.getWeaponItem();
		WeaponStyle style = weapon == null ? null : WeaponStyle.of(weapon);
		return switch (part) {
			case "claws" -> style == WeaponStyle.SMASH ? 1.25F : 0.8F;
			case "shell" -> style == WeaponStyle.SMASH ? 1.3F : 0.6F;
			default -> style == WeaponStyle.SMASH ? 0.9F : 1.15F;
		};
	}

	private float damage(final float times) {
		return (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * times;
	}

	/** Who it holds in its claw just now, if anyone (for the client game test). */
	public @Nullable LivingEntity held() {
		return this.held;
	}

	@Override
	protected void reset() {
		this.held = null;
	}

	// ── Choosing ───────────────────────────────────────────────────

	/** The blows it can take back: those thrown from where it stands. */
	@Override
	protected boolean feintable(final int move) {
		return move == PINCH;
	}

	@Override
	protected void choose(final ServerLevel level, final LivingEntity target, final double distance) {
		BeastKind kind = this.beastKind();
		Vec3 local = BeastPart.toLocal(this, target.position());
		boolean ahead = local.z > 0.0 && Math.abs(local.x) < local.z * 1.2;
		boolean beside = Math.abs(local.x) > Math.abs(local.z);
		int roll = this.random.nextInt(10);
		if (kind.rank() == BeastKind.Rank.RARE && this.angry() && distance < 10.0 && roll < 3) {
			this.begin(CLAP, CLAP_TIME);
		} else if (distance > 12.0) {
			// its froth carries ten blocks: from out here it comes at them instead, side on or back first
			this.farther(roll);
		} else if (beside && distance > 3.0) {
			this.begin(SCUTTLE, SCUTTLE_TIME);
		} else if (!ahead) {
			this.begin(RAM, RAM_TIME);
		} else if (distance < 6.0 && roll < 4) {
			this.begin(GRAB, GRAB_TIME);
		} else if (distance > 6.0) {
			this.begin(roll < 5 ? SPRAY : SCUTTLE, roll < 5 ? SPRAY_TIME : SCUTTLE_TIME);
		} else {
			this.begin(PINCH, PINCH_TIME);
		}
	}

	private void farther(final int roll) {
		if (roll < 2) {
			this.begin(SPRAY, SPRAY_TIME);
		} else if (roll < 6) {
			this.begin(SCUTTLE, SCUTTLE_TIME);
		} else {
			this.begin(RAM, RAM_TIME);
		}
	}

	/** How long one of its own moves takes, in ticks. */
	public static int timeOf(final int move) {
		return switch (move) {
			case PINCH -> PINCH_TIME;
			case GRAB -> GRAB_TIME;
			case RAM -> RAM_TIME;
			case SCUTTLE -> SCUTTLE_TIME;
			case SPRAY -> SPRAY_TIME;
			case CLAP -> CLAP_TIME;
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
			case BASE -> new int[][] {{ROAR, 14}, {PINCH, 8}, {PINCH, 12}, {GRAB, 10}, {GRAB, 24}, {GRAB, 39}, {RAM, 24}, {SCUTTLE, 20}, {SPRAY, 24}};
			case SUBSPECIES -> new int[][] {{SPRAY, 24}, {GRAB, 24}};
			default -> new int[][] {{CLAP, 18}, {CLAP, 25}};
		};
	}

	@Override
	public int[] heaviest() {
		return new int[] {GRAB, RAM, PINCH};
	}

	// ── Acting ─────────────────────────────────────────────────────

	@Override
	protected void act(final ServerLevel level, final int move, final @Nullable LivingEntity target) {
		int age = timeOf(move) - this.moveTimer;
		switch (move) {
			case PINCH -> this.pinch(level, target, age);
			case GRAB -> this.grabbing(level, target, age);
			case RAM -> this.ramming(level, target, age);
			case SCUTTLE -> this.scuttling(level, target, age);
			case SPRAY -> this.spraying(level, target, age);
			case CLAP -> this.clapping(level, target, age);
			default -> this.end(10);
		}
	}

	/** The point between its right pincer's fingers. */
	private Vec3 claw() {
		return BeastPart.toWorld(this, new Vec3(-2.8 * this.size(), 2.6 * this.size(), 7.0 * this.size()));
	}

	/** Turned toward the quarry so that its right pincer, not its face, lines up with it. */
	private void faceClaw(final LivingEntity target, final float most) {
		double dx = target.getX() - this.getX();
		double dz = target.getZ() - this.getZ();
		double off = Math.asin(Math.min(1.0, 2.8 * this.size() / Math.max(0.1, Math.sqrt(dx * dx + dz * dz))));
		float want = (float) ((Mth.atan2(dz, dx) - off) * Mth.RAD_TO_DEG) - 90.0F;
		float yaw = Mth.approachDegrees(this.getYRot(), want, most);
		this.setYRot(yaw);
		this.yBodyRot = yaw;
		this.yHeadRot = yaw;
	}

	private void pinch(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < PINCH_AT - 3 && target != null) {
			this.faceClaw(target, 14.0F);
			this.makeRoom(target, PINCER);
		}
		if (age == PINCH_AT) {
			Vec3 at = this.claw();
			this.playSound(SoundEvents.ANVIL_LAND, 1.5F, 0.6F);
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(2.2 * this.size()),
				e -> e != this && e.isAlive() && !(e instanceof GreatBeast))) {
				if (this.hit(level, victim, this.damage(1.1F))) {
					this.afflict(level, victim, 0.4F);
				}
			}
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 6 : 12);
		}
	}

	private void grabbing(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < GRAB_AT && target != null) {
			this.faceClaw(target, 16.0F);
			this.makeRoom(target, PINCER);
		}
		if (age == GRAB_AT) {
			// the claw shuts on whoever is in it
			Vec3 at = this.claw();
			this.playSound(SoundEvents.ANVIL_LAND, 2.0F, 0.5F);
			this.held = level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(2.4 * this.size()),
				e -> e != this && e.isAlive() && !e.isSpectator() && !(e instanceof GreatBeast)).stream().min((a, b) ->
				Double.compare(a.distanceToSqr(at), b.distanceToSqr(at))).orElse(null);
			if (this.held != null && !this.hit(level, this.held, this.damage(0.6F))) {
				// rolled through it, or not to be hurt: the claw shuts on nothing
				this.held = null;
			}
		}
		LivingEntity in = this.held;
		if (in != null && age > GRAB_AT && age < GRAB_FLING) {
			if (!in.isAlive()) {
				this.held = null;
			} else {
				// lifted up in the claw and squeezed
				Vec3 at = this.claw().add(0.0, 1.0 + Math.min(1.0, (age - GRAB_AT) / 8.0) * 2.0, 0.0);
				Vec3 to = new Vec3(at.x, at.y - in.getBbHeight() * 0.5, at.z);
				if (level.noCollision(in, in.getBoundingBox().move(to.subtract(in.position())))) {
					in.teleportTo(to.x, to.y, to.z);
				}
				in.setDeltaMovement(Vec3.ZERO);
				in.fallDistance = 0.0;
				if ((age - GRAB_AT) % 8 == 0) {
					this.hit(level, in, this.damage(0.35F));
					this.afflict(level, in, 0.3F);
					this.playSound(SoundEvents.ANVIL_PLACE, 1.0F, 0.6F);
				}
			}
		}
		if (age == GRAB_FLING && in != null) {
			// and flung away
			Vec3 away = this.forward();
			Vec3 side = this.side();
			in.push(away.x * 1.6 - side.x * 1.2, 1.1, away.z * 1.6 - side.z * 1.2);
			in.syncVelocity = true;
			this.playSound(this.voice("roar"), 3.0F, this.getVoicePitch() * 1.2F);
			this.held = null;
		}
		if (this.moveTimer <= 0) {
			this.held = null;
			this.end(this.angry() ? 10 : 18);
		}
	}

	private void ramming(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < RAM_TURN) {
			// round on the spot until its back is to the quarry
			float want = target == null ? this.getYRot() + 180.0F
				: (float) (Mth.atan2(target.getZ() - this.getZ(), target.getX() - this.getX()) * Mth.RAD_TO_DEG) + 90.0F;
			float turn = Mth.wrapDegrees(want - this.getYRot());
			this.setYRot(this.getYRot() + Mth.clamp(turn, -16.0F, 16.0F));
			this.yBodyRot = this.getYRot();
			this.setDeltaMovement(this.getDeltaMovement().multiply(0.2, 1.0, 0.2));
			return;
		}
		if (age < RAM_WIND) {
			if (age == RAM_WIND - 1) {
				this.rush = this.forward().scale(-0.75 * Math.sqrt(this.size()));
				this.struck.clear();
			}
			return;
		}
		if (this.rushing(level, this.damage(1.4F), 2.0, RAM_TIME - RAM_WIND, false)) {
			return;
		}
		if (this.moveTimer <= 0) {
			this.setDeltaMovement(this.getDeltaMovement().multiply(0.2, 1.0, 0.2));
			this.end(this.angry() ? 12 : 22);
		}
	}

	/** Which way is off its left side. */
	private Vec3 side() {
		return new Vec3(this.forward().z, 0.0, -this.forward().x);
	}

	/** Round on the spot until the side nearer the quarry is to it: it runs the way its legs go, not the way it looks. */
	private void sideOn(final LivingEntity target, final boolean left) {
		float want = (float) (Mth.atan2(target.getZ() - this.getZ(), target.getX() - this.getX()) * Mth.RAD_TO_DEG)
			- 90.0F + (left ? 90.0F : -90.0F);
		float yaw = Mth.approachDegrees(this.getYRot(), want, 12.0F);
		this.setYRot(yaw);
		this.yBodyRot = yaw;
		this.yHeadRot = yaw;
	}

	private void scuttling(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < SCUTTLE_WIND) {
			boolean left = target == null || target.position().subtract(this.position()).dot(this.side()) >= 0.0;
			if (target != null) {
				this.sideOn(target, left);
			}
			if (age == SCUTTLE_WIND - 1) {
				// sideways, toward whichever side the quarry is on
				this.rush = this.side().scale((left ? 0.7 : -0.7) * Math.sqrt(this.size()));
				this.struck.clear();
			}
			return;
		}
		if (this.rushing(level, this.damage(1.2F), 1.8, SCUTTLE_TIME - SCUTTLE_WIND, false)) {
			return;
		}
		if (this.moveTimer <= 0) {
			this.setDeltaMovement(this.getDeltaMovement().multiply(0.2, 1.0, 0.2));
			this.end(this.angry() ? 10 : 18);
		}
	}

	private void spraying(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < SPRAY_FROM) {
			if (target != null) {
				this.face(target, 10.0F);
			}
			if (age % 3 == 0) {
				this.beastKind().element().trail(level, this.ahead(this.length() * 0.2, 2.2), 4, 0.4);
			}
			return;
		}
		float sweep = Mth.sin((age - SPRAY_FROM) / (float) (SPRAY_TIME - SPRAY_FROM) * Mth.PI - Mth.HALF_PI) * 40.0F;
		float yaw = (this.yBodyRot + sweep) * Mth.DEG_TO_RAD;
		this.cone(level, this.ahead(this.length() * 0.2, 2.2), new Vec3(-Mth.sin(yaw), -0.1, Mth.cos(yaw)), 10.0 * this.size(), 0.88, this.damage(0.3F), 0.5F);
		if (age % 4 == 0) {
			this.playSound(SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, 3.0F, 0.6F);
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 14 : 24);
		}
	}

	private void clapping(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < CLAP_AT - 6 && target != null) {
			this.face(target, 10.0F);
		}
		if (age == CLAP_AT) {
			this.landed(level, this.ahead(this.length() * 0.45, 0.0), Blocks.RAW_COPPER_BLOCK.defaultBlockState(), this.damage(1.5F), 7.0 * this.size());
		}
		if (this.moveTimer <= 0) {
			this.end(20);
		}
	}

	@Override
	protected float shake(final int move, final int age) {
		return switch (move) {
			case CLAP -> age == CLAP_AT ? 1.0F : 0.0F;
			case RAM -> age >= RAM_WIND && (age - RAM_WIND) % 5 == 0 ? 0.25F : 0.0F;
			case SCUTTLE -> age >= SCUTTLE_WIND && (age - SCUTTLE_WIND) % 4 == 0 ? 0.2F : 0.0F;
			case PINCH -> age == PINCH_AT ? 0.2F : 0.0F;
			default -> 0.0F;
		};
	}
}

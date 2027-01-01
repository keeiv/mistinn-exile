package life.shizune.mistinn.hunt;

import java.util.List;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.WeatherData;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 古龍類: an elder, the oldest and largest of the things in the mist. It bites, spins to bring its bladed tail round in a
 * full circle, sweeps the ground with a long breath of its element, and beats its wings into a gale that drives hunters
 * back. Brought below half its strength it roars again and the sky changes with it: from then on it may rise high over
 * the field, rain its element down on the hunters below, and fall on them from the sky.
 */
public class Elder extends HuntBeast {
	public static final int BITE = FIRST;
	public static final int SPIN = FIRST + 1;
	public static final int BREATH = FIRST + 2;
	public static final int GALE = FIRST + 3;
	public static final int SKYFALL = FIRST + 4;

	public static final int BITE_TIME = 26;
	public static final int BITE_AT = 13;
	public static final int SPIN_TIME = 44;
	public static final int SPIN_FROM = 16;
	public static final int SPIN_TO = 30;
	public static final int BREATH_TIME = 64;
	public static final int BREATH_FROM = 20;
	public static final int BREATH_TO = 52;
	public static final int GALE_TIME = 42;
	public static final int[] GALE_BEATS = {14, 22, 30};
	public static final int SKYFALL_TIME = 140;
	/** A skyfall: risen by this tick, raining down till the next, falling from the one after. */
	public static final int SKYFALL_UP = 30;
	public static final int SKYFALL_RAIN = 96;
	public static final int SKYFALL_DIVE = 104;
	/** How high over the ground it rises, in blocks. */
	public static final double SKYFALL_HEIGHT = 14.0;

	/** Whether it has roared its second roar, below half its strength. */
	private boolean risen;

	public Elder(final EntityType<? extends HuntBeast> type, final Level level) {
		super(type, level);
	}

	@Override
	protected List<BeastPart> shape(final BeastKind kind) {
		return List.of(
			new BeastPart("crown", new Vec3(-1.8, 5.4, 5.6), new Vec3(1.8, 10.2, 11.2), 160.0F, List.of(
				new BeastPart.Drop(kind.trophyItem(), 2, 1.0F), new BeastPart.Drop(kind.gemItem() != null ? kind.gemItem() : kind.trophyItem(), 1, 0.3F))),
			new BeastPart("wings", new Vec3(-10.6, 5.6, -3.6), new Vec3(10.6, 7.0, 2.4), 200.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 3, 1.0F))),
			new BeastPart("tail", new Vec3(-1.5, 4.2, -17.5), new Vec3(1.5, 6.5, -2.8), 180.0F, List.of(
				new BeastPart.Drop(kind.hideItem(), 2, 1.0F), new BeastPart.Drop(kind.trophyItem(), 1, 0.6F))),
			new BeastPart("body", new Vec3(-3.1, 0.0, -3.4), new Vec3(3.1, 7.5, 4.2), Float.MAX_VALUE, List.of()));
	}

	@Override
	protected float weakness(final String part, final DamageSource source) {
		ItemStack weapon = source.getWeaponItem();
		WeaponStyle style = weapon == null ? null : WeaponStyle.of(weapon);
		if (source.is(DamageTypeTags.IS_PROJECTILE)) {
			return "wings".equals(part) ? 1.3F : 0.8F;
		}
		return switch (part) {
			case "crown" -> style == WeaponStyle.SMASH ? 1.35F : 1.1F;
			case "wings" -> style == WeaponStyle.SMASH ? 0.9F : 1.2F;
			case "tail" -> style == WeaponStyle.SMASH ? 0.85F : 1.25F;
			default -> 0.8F;
		};
	}

	private float damage(final float times) {
		return (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE) * times;
	}

	/** Whether it has risen into its second and fiercer part of the fight. */
	public boolean risen() {
		return this.risen;
	}

	@Override
	protected void addAdditionalSaveData(final ValueOutput output) {
		super.addAdditionalSaveData(output);
		output.putBoolean("risen", this.risen);
	}

	@Override
	protected void readAdditionalSaveData(final ValueInput input) {
		super.readAdditionalSaveData(input);
		this.risen = input.getBooleanOr("risen", false);
	}

	@Override
	public void tick() {
		super.tick();
		if (!this.level().isClientSide()) {
			// down from the sky the moment it stops its skyfall, whatever stopped it
			this.setNoGravity(this.move() == SKYFALL && this.moveTimer > SKYFALL_TIME - SKYFALL_DIVE);
		}
	}

	@Override
	protected void customServerAiStep(final ServerLevel level) {
		super.customServerAiStep(level);
		if (!this.risen && !this.sleeping() && !this.limping() && this.getHealth() < this.getMaxHealth() * 0.5F) {
			this.risen = true;
			this.perform(ROAR);
			this.sky(level);
			for (ServerPlayer hunter : level.getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(64.0))) {
				hunter.sendSystemMessage(Component.translatable("message.mistinn.hunt." + this.kind() + "_risen").withStyle(ChatFormatting.GOLD));
			}
		}
		if (this.risen && this.tickCount % 200 == 0) {
			this.sky(level);
		}
	}

	/** The sky over the field held to its element: rain and mist, a hard bright clear, or a storm of snow and thunder. */
	private void sky(final ServerLevel level) {
		if (!level.dimensionType().hasSkyLight()) {
			return;
		}
		WeatherData weather = level.getWeatherData();
		switch (this.beastKind().element()) {
			case FIRE -> {
				weather.setClearWeatherTime(600);
				weather.setRaining(false);
				weather.setThundering(false);
			}
			case ICE -> {
				weather.setClearWeatherTime(0);
				weather.setRaining(true);
				weather.setRainTime(600);
				weather.setThundering(true);
				weather.setThunderTime(600);
			}
			default -> {
				weather.setClearWeatherTime(0);
				weather.setRaining(true);
				weather.setRainTime(600);
			}
		}
		weather.setDirty();
	}

	// ── Choosing ───────────────────────────────────────────────────

	/** The blows it can take back: those thrown from where it stands. */
	@Override
	protected boolean feintable(final int move) {
		return move == BITE || move == SPIN;
	}

	@Override
	protected void choose(final ServerLevel level, final LivingEntity target, final double distance) {
		Vec3 local = BeastPart.toLocal(this, target.position());
		boolean behind = local.z < 0.0;
		int roll = this.random.nextInt(10);
		if (this.risen && roll < 2 && distance < 30.0) {
			this.begin(SKYFALL, SKYFALL_TIME);
		} else if (behind && distance < 16.0 || distance < 1.0) {
			// behind it, or right in under its neck, where its jaws come down past them
			this.begin(SPIN, SPIN_TIME);
		} else if (distance > 12.0) {
			this.begin(roll < 6 ? BREATH : GALE, roll < 6 ? BREATH_TIME : GALE_TIME);
		} else if (distance < 7.0) {
			this.begin(roll < 6 ? BITE : SPIN, roll < 6 ? BITE_TIME : SPIN_TIME);
		} else {
			this.begin(roll < 5 ? GALE : BREATH, roll < 5 ? GALE_TIME : BREATH_TIME);
		}
	}

	/** How long one of its own moves takes, in ticks. */
	public static int timeOf(final int move) {
		return switch (move) {
			case BITE -> BITE_TIME;
			case SPIN -> SPIN_TIME;
			case BREATH -> BREATH_TIME;
			case GALE -> GALE_TIME;
			case SKYFALL -> SKYFALL_TIME;
			default -> 0;
		};
	}

	@Override
	public int lasting(final int move) {
		return timeOf(move);
	}

	@Override
	public int[][] showing() {
		return new int[][] {{ROAR, 14}, {BITE, 10}, {SPIN, 22}, {BREATH, 10}, {BREATH, 36}, {GALE, 14}, {SKYFALL, 60}, {SKYFALL, 106}};
	}

	@Override
	public int[] heaviest() {
		return new int[] {BREATH, SPIN, BITE};
	}

	// ── Acting ─────────────────────────────────────────────────────

	@Override
	protected void act(final ServerLevel level, final int move, final @Nullable LivingEntity target) {
		int age = timeOf(move) - this.moveTimer;
		switch (move) {
			case BITE -> this.biting(level, target, age);
			case SPIN -> this.spinning(level, age);
			case BREATH -> this.breathing(level, target, age);
			case GALE -> this.gale(level, target, age);
			case SKYFALL -> this.skyfall(level, target, age);
			default -> this.end(10);
		}
	}

	private Vec3 mouth() {
		return this.ahead(this.length() * 0.42, 5.6 * this.size());
	}

	private void biting(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < BITE_AT - 3 && target != null) {
			this.face(target, 12.0F);
			this.makeRoom(target, this.length() * 0.42);
		}
		if (age == BITE_AT) {
			Vec3 at = this.ahead(this.length() * 0.42, 2.0);
			this.playSound(this.voice("roar"), 3.0F, this.getVoicePitch() * 1.2F);
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(4.0 * this.size(), 4.0, 4.0 * this.size()),
				e -> e != this && e.isAlive() && !(e instanceof GreatBeast))) {
				if (this.hit(level, victim, this.damage(1.4F))) {
					this.afflict(level, victim, 0.5F);
				}
			}
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 8 : 14);
		}
	}

	private void spinning(final ServerLevel level, final int age) {
		this.setDeltaMovement(this.getDeltaMovement().multiply(0.2, 1.0, 0.2));
		if (age == SPIN_FROM) {
			this.struck.clear();
		}
		if (age >= SPIN_FROM && age < SPIN_TO) {
			// a full turn on the spot, the tail sweeping every point of the circle round it
			float yaw = this.getYRot() + 360.0F / (SPIN_TO - SPIN_FROM);
			this.setYRot(yaw);
			this.yBodyRot = yaw;
			this.yHeadRot = yaw;
			double reach = this.length() * 0.62;
			for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(reach, 2.0, reach),
				e -> e != this && e.isAlive() && !(e instanceof GreatBeast) && !this.struck.contains(e.getUUID())
					&& e.position().distanceTo(this.position()) <= reach)) {
				this.struck.add(victim.getUUID());
				if (this.hit(level, victim, this.damage(1.2F))) {
					Vec3 away = victim.position().subtract(this.position()).multiply(1.0, 0.0, 1.0).normalize();
					victim.push(away.x * 2.2, 0.8, away.z * 2.2);
					victim.syncVelocity = true;
				}
			}
			if ((age - SPIN_FROM) % 4 == 0) {
				this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 4.0F, 0.4F);
				this.dust(level, this.position(), 20);
			}
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 12 : 20);
		}
	}

	private void breathing(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < BREATH_FROM) {
			if (target != null) {
				this.face(target, 8.0F);
			}
			if (age % 3 == 0) {
				this.beastKind().element().trail(level, this.mouth(), 6, 0.6);
			}
			return;
		}
		if (age <= BREATH_TO) {
			// a long breath swept across the ground from one side to the other
			float sweep = Mth.sin((age - BREATH_FROM) / (float) (BREATH_TO - BREATH_FROM) * Mth.PI - Mth.HALF_PI) * 45.0F;
			float yaw = (this.yBodyRot + sweep) * Mth.DEG_TO_RAD;
			Vec3 mouth = this.mouth();
			Vec3 dir = new Vec3(-Mth.sin(yaw), -0.3, Mth.cos(yaw));
			this.cone(level, mouth, dir, 20.0 * this.size(), 0.93, this.damage(0.35F), 0.6F);
			if (age % 4 == 0) {
				this.playSound(SoundEvents.ENDER_DRAGON_SHOOT, 4.0F, 0.5F);
			}
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 16 : 26);
		}
	}

	private void gale(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < GALE_BEATS[0] - 4 && target != null) {
			this.face(target, 10.0F);
		}
		for (int beat : GALE_BEATS) {
			if (age == beat) {
				this.playSound(SoundEvents.ENDER_DRAGON_FLAP, 5.0F, 0.5F);
				Vec3 forward = this.forward();
				double reach = 18.0 * this.size();
				for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(reach, 4.0, reach),
					e -> e != this && e.isAlive() && !(e instanceof GreatBeast))) {
					Vec3 to = victim.position().subtract(this.position()).multiply(1.0, 0.0, 1.0);
					if (to.length() <= reach && (to.length() < 4.0 || to.normalize().dot(forward) > 0.3)) {
						Vec3 away = to.normalize();
						victim.push(away.x * 1.6, 0.45, away.z * 1.6);
						victim.syncVelocity = true;
						if (to.length() < reach * 0.5 && this.hit(level, victim, this.damage(0.3F))) {
							this.afflict(level, victim, 0.4F);
						}
					}
				}
				for (int i = 0; i < 4; i++) {
					this.beastKind().element().trail(level, this.ahead(4.0 + i * 3.0, 2.0), 10, 2.0 + i);
				}
				this.dust(level, this.position(), 30);
			}
		}
		if (this.moveTimer <= 0) {
			this.end(this.angry() ? 12 : 20);
		}
	}

	private void skyfall(final ServerLevel level, final @Nullable LivingEntity target, final int age) {
		if (age < SKYFALL_UP) {
			// up into the sky on great beats of the wings
			double ground = this.groundBelow();
			double want = ground + SKYFALL_HEIGHT;
			this.setDeltaMovement(0.0, Mth.clamp((want - this.getY()) * 0.15, -0.2, 0.8), 0.0);
			if (age % 8 == 0) {
				this.playSound(SoundEvents.ENDER_DRAGON_FLAP, 5.0F, 0.5F);
				this.dust(level, new Vec3(this.getX(), ground, this.getZ()), 30);
			}
			return;
		}
		if (age < SKYFALL_RAIN) {
			// hanging there, raining its element on the field below
			this.setDeltaMovement(this.getDeltaMovement().multiply(0.6, 0.0, 0.6));
			if (target != null) {
				this.face(target, 6.0F);
			}
			if (age % 6 == 0 && target != null) {
				Vec3 at = target.position().add(this.random.nextGaussian() * 5.0, 0.0, this.random.nextGaussian() * 5.0);
				Boulder.spit(level, this, this.position().add(0.0, -1.0, 0.0), at, this.beastKind().element(), 1.4F, this.damage(0.6F), 3.0, 22);
			}
			if (age % 10 == 0) {
				this.playSound(SoundEvents.ENDER_DRAGON_FLAP, 4.0F, 0.6F);
			}
			return;
		}
		if (age < SKYFALL_DIVE) {
			// drawn up and back before the fall
			if (target != null) {
				this.face(target, 20.0F);
			}
			this.setDeltaMovement(0.0, 0.15, 0.0);
			if (age == SKYFALL_RAIN) {
				this.playSound(this.voice("roar"), 5.0F, this.getVoicePitch() * 0.9F);
			}
			return;
		}
		if (age == SKYFALL_DIVE) {
			Vec3 to = target == null ? this.forward().scale(8.0).add(0.0, -SKYFALL_HEIGHT, 0.0) : target.position().subtract(this.position());
			// always down, however high its quarry stands: it comes to earth, and the dive has an end
			this.rush = new Vec3(to.x, Math.min(to.y, -SKYFALL_HEIGHT), to.z).scale(1.0 / 10.0);
			this.struck.clear();
		}
		if (!this.onGround()) {
			if (this.moveTimer <= 0) {
				this.rush = Vec3.ZERO;
				this.setDeltaMovement(Vec3.ZERO);
				this.end(30);
				return;
			}
			this.setDeltaMovement(this.rush);
			return;
		}
		if (this.rush != Vec3.ZERO) {
			this.rush = Vec3.ZERO;
			this.setDeltaMovement(Vec3.ZERO);
			this.landed(level, this.position(), this.getBlockStateOn(), this.damage(2.0F), 10.0 * this.size());
		}
		if (this.moveTimer <= 0) {
			this.end(30);
		}
	}

	/** The height of the ground under it. */
	private double groundBelow() {
		double y = this.getY();
		for (int i = 0; i < 40; i++) {
			if (!this.level().getBlockState(this.blockPosition().below(i + 1)).isAir()) {
				return Math.floor(y) - i;
			}
		}
		return y - 40.0;
	}

	@Override
	protected float shake(final int move, final int age) {
		return switch (move) {
			case SKYFALL -> age == SKYFALL_DIVE + 10 ? 1.0F : age < SKYFALL_UP && age % 8 == 0 ? 0.2F : 0.0F;
			case GALE -> age == GALE_BEATS[0] || age == GALE_BEATS[1] || age == GALE_BEATS[2] ? 0.4F : 0.0F;
			case SPIN -> age >= SPIN_FROM && age < SPIN_TO && (age - SPIN_FROM) % 4 == 0 ? 0.3F : 0.0F;
			case BREATH -> age >= BREATH_FROM && age <= BREATH_TO && age % 8 == 0 ? 0.2F : 0.0F;
			default -> 0.0F;
		};
	}
}

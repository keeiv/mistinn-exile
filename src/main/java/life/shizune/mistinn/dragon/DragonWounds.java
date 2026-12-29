package life.shizune.mistinn.dragon;

import life.shizune.mistinn.hunt.BeastPart;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What has been done to the white dragon, quarter by quarter. Three things are kept of each: how far it is toward
 * breaking, how far the thread of a lamp tied there is toward parting, and how sore the lamps already put out there have
 * left it. All of it is counted in harm done, so that no weapon is let off cheaper than another.
 */
final class DragonWounds {
	/** The share of its whole health that parts a thread, and that brings a leg down under it. */
	static final float THREAD = 0.022F;
	private static final float LEG = 0.06F;
	/** How much sorer each lamp put out leaves the quarter it was tied to, and the most that comes to. */
	private static final float SORE = 0.1F;
	private static final float SOREST = 0.6F;
	/** How far toward either anybody but a hunter brings it. */
	private static final float NEARLY = 0.8F;
	/** How far toward breaking one of them has to be for that to be seen. */
	private static final double SHOWS = 0.35;
	/** How much more than it is a blow has to tell for before that is heard. */
	private static final float TELLS = 1.1F;

	private final WhiteDragon dragon;
	private final float[] worn = new float[DragonQuarter.values().length];
	private final float[] pulled = new float[this.worn.length];
	private final float[] sore = new float[this.worn.length];
	private final boolean[] broken = new boolean[this.worn.length];
	private float legs;
	private float hunters;
	private float allies;

	DragonWounds(final WhiteDragon dragon) {
		this.dragon = dragon;
	}

	/** How far this quarter is toward breaking, 1 for broken: nothing for one that never breaks, and for one that has. */
	double toward(final DragonQuarter quarter) {
		return quarter.breaksAt > 0.0F && !this.broken[quarter.ordinal()] ? this.worn[quarter.ordinal()] / (quarter.breaksAt * this.dragon.getMaxHealth()) : 0.0;
	}

	/** How near it is to losing whichever of its quarters has been worked at most, 0 to 1. */
	double sorest() {
		double most = 0.0;
		for (DragonQuarter quarter : DragonQuarter.values()) {
			most = Math.max(most, this.toward(quarter));
		}
		return Math.min(1.0, most);
	}

	/** The one that is nearest to breaking, if any is some way to it. */
	@Nullable DragonQuarter worst() {
		DragonQuarter worst = null;
		double most = SHOWS;
		for (DragonQuarter quarter : DragonQuarter.values()) {
			double at = this.toward(quarter);
			if (at > most) {
				most = at;
				worst = quarter;
			}
		}
		return worst;
	}

	/** How a blow on this quarter tells. */
	float tells(final DragonQuarter quarter) {
		return quarter.tells * (1.0F + this.sore[quarter.ordinal()]);
	}

	/** Shows a hunter where their blow has landed, and lets them hear it where it tells for more than it is. */
	private void marks(final DamageSource source, final @Nullable BeastPart part) {
		Vec3 at = source.isDirect() ? this.dragon.hands().landed() : null;
		if (at == null || part == null || !(this.dragon.level() instanceof ServerLevel level)) {
			return;
		}
		level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 7, 0.12, 0.12, 0.12, 0.25);
		if (this.tells(DragonQuarter.of(part)) > TELLS) {
			level.sendParticles(ParticleTypes.ENCHANTED_HIT, at.x, at.y, at.z, 12, 0.18, 0.18, 0.18, 0.45);
			level.playSound(null, at.x, at.y, at.z, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.HOSTILE, 0.9F, 0.75F);
		}
	}

	/** A blow has done it this much harm: a hunter's on one of its parts is counted where it is dealt. */
	void struck(final DamageSource source, final @Nullable BeastPart part, final float harm) {
		if (source.getEntity() instanceof ServerPlayer hunter) {
			this.hunters += harm;
			this.marks(source, part);
			this.dragon.will().crowd.heard(hunter, DragonAlly.Deed.STRIKES);
			return;
		}
		if (source.getEntity() instanceof DragonAlly) {
			this.allies += harm;
		}
		if (part == null) {
			return;
		}
		DragonQuarter quarter = DragonQuarter.of(part);
		if (!(source.getEntity() instanceof DragonAlly) || !(source.getEntity() instanceof LivingEntity by)) {
			this.take(quarter, harm);
			return;
		}
		// they bring a part near to breaking and a thread near to parting: the rest is the hunter's to do
		int at = quarter.ordinal();
		float whole = this.dragon.getMaxHealth();
		this.dragon.will().crowd.struck(by, harm / whole);
		if (quarter.breaksAt > 0.0F && !this.broken[at]) {
			this.worn[at] = Math.max(this.worn[at], Math.min(this.worn[at] + harm, quarter.breaksAt * whole * NEARLY));
		}
		if (this.dragon.fires().tied(quarter)) {
			this.pulled[at] = Math.max(this.pulled[at], Math.min(this.pulled[at] + harm * 0.5F, THREAD * whole * NEARLY));
		}
	}

	/** How far those who came along may still go, as a share of its whole health, if they are to do {@code portion} of what the hunter does and {@code ahead} more. */
	float owed(final float portion, final float ahead) {
		return (this.hunters * portion - this.allies) / this.dragon.getMaxHealth() + ahead;
	}

	/** Harm done to a quarter of it. */
	void take(final DragonQuarter quarter, final float harm) {
		if (harm <= 0.0F || !this.dragon.isAlive()) {
			return;
		}
		float whole = this.dragon.getMaxHealth();
		int at = quarter.ordinal();
		this.pull(quarter, harm);
		float stays = harm * this.dragon.will().crowd.gathers(quarter);
		this.worn[at] += stays;
		if (!this.broken[at] && quarter.breaksAt > 0.0F && this.worn[at] >= quarter.breaksAt * whole) {
			this.broken[at] = true;
			this.dragon.feels().breaks(quarter);
			return;
		}
		if (quarter == DragonQuarter.HIND || quarter == DragonQuarter.FORE_LEFT || quarter == DragonQuarter.FORE_RIGHT) {
			this.legs += stays;
			if (this.legs >= LEG * whole && this.dragon.feels().legGives(quarter)) {
				this.legs = 0.0F;
			}
		}
	}

	/** Harm that comes to a quarter's thread and nothing else of it: a blow on the lamp itself runs up it to the bone. */
	void pull(final DragonQuarter quarter, final float harm) {
		int at = quarter.ordinal();
		float parts = THREAD * this.dragon.getMaxHealth();
		if (!this.dragon.fires().tied(quarter)) {
			// nothing there to part: it does not wait for the next one
			this.pulled[at] = 0.0F;
			return;
		}
		this.pulled[at] += harm * this.dragon.will().crowd.gathers(quarter);
		while (this.pulled[at] >= parts && this.dragon.fires().loosen(quarter)) {
			this.pulled[at] -= parts;
		}
	}

	/** How near the thread of a quarter's next lamp is to parting, 0 to 1. */
	float strain(final DragonQuarter quarter) {
		return Math.clamp(this.pulled[quarter.ordinal()] / (THREAD * this.dragon.getMaxHealth()), 0.0F, 1.0F);
	}

	/** A lamp that was tied here has been put out. */
	void sore(final DragonQuarter quarter) {
		this.sore[quarter.ordinal()] = Math.min(SOREST, this.sore[quarter.ordinal()] + SORE);
	}

	boolean broken(final DragonQuarter quarter) {
		return this.broken[quarter.ordinal()];
	}
}

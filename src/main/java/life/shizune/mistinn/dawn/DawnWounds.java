package life.shizune.mistinn.dawn;

import java.util.Arrays;
import life.shizune.mistinn.hunt.BeastPart;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What has been done to the dawnmane. Its plate is shut, and turns most of what falls on it; but it has to open it to burn, to
 * strike with all it has and to get its breath, and then there is nothing between a blade and what is under it. Enough of that
 * puts out one of its lights, and two in a short while bring it down.
 */
final class DawnWounds {
	/** How a blow tells on plate that is shut, and on plate that is open. */
	private static final float SHUT = 0.62F;
	private static final float OPEN = 1.2F;
	/** What it comes to more on an arm or a tail that has lost its plate. */
	private static final float BARE = 1.25F;
	/** The share of its whole health that puts out a light, with its plate shut and with it open. */
	private static final float PUTS_OUT = 0.05F;
	private static final float PUTS_OUT_OPEN = 0.035F;
	/** Two lights put out within this many ticks bring it down, and then not again for so long. */
	private static final int TOGETHER = 260;
	private static final int FALLS_AGAIN = 700;
	/** How much of its health it must lose within a while to give under it, and how long before it will again. */
	private static final float GIVES = 0.045F;
	private static final int GIVES_AGAIN = 130;
	private static final int FORGETS = 60;
	/** How far off a hunter is told what has broken, in blocks. */
	private static final double TOLD = 96.0;
	private static final DustParticleOptions LIGHT = new DustParticleOptions(0xFFD766, 1.3F);

	private final Dawnmane dawn;
	private final float[] worn = new float[DawnPart.values().length];
	private float dimmed;
	private int dimmedAt = -TOGETHER;
	private int fellAt = -FALLS_AGAIN;
	private float taken;
	private int takenAt = -FORGETS;
	private int gaveAt = -GIVES_AGAIN;

	DawnWounds(final Dawnmane dawn) {
		this.dawn = dawn;
		Arrays.fill(this.worn, 0.0F);
	}

	private float share(final float of) {
		return of * this.dawn.getMaxHealth();
	}

	/** Whether its plate stands open: it burns, or it is doing what it cannot do with it shut, or it has not the strength to keep it so. */
	boolean open() {
		DawnMove move = this.dawn.doing();
		return this.dawn.embers().burning() || move == DawnMove.SPENT || move.suffered() || move == DawnMove.FLARE && this.dawn.moment() > 1.1F
			|| move == DawnMove.PACK || move == DawnMove.IGNITE && this.dawn.moment() > 1.4F;
	}

	/** How a blow on this part tells. */
	float tells(final DawnPart part) {
		if (!part.plated) {
			return part.tells;
		}
		if (this.dawn.broken(part)) {
			return part.tells * BARE;
		}
		return part.tells * (this.open() ? OPEN : SHUT);
	}

	/** A blow has done it this much harm: shows whoever dealt it where it landed and what it was worth. */
	void struck(final DamageSource source, final @Nullable BeastPart part, final float harm) {
		if (!(this.dawn.level() instanceof ServerLevel level) || harm <= 0.0F) {
			return;
		}
		if (part != null) {
			DawnPart where = DawnPart.of(part);
			Vec3 landed = source.isDirect() ? this.dawn.hands().landed() : null;
			Vec3 at = landed == null ? part.centre(this.dawn, this.dawn.size()) : landed;
			boolean turned = where.plated && !this.dawn.broken(where) && !this.open();
			if (turned) {
				level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 8, 0.15, 0.15, 0.15, 0.35);
				level.playSound(null, at.x, at.y, at.z, DawnSay.CLANGS.sound, SoundSource.HOSTILE, 0.5F, 1.0F);
			} else {
				level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 7, 0.12, 0.12, 0.12, 0.25);
			}
			this.take(level, where, harm, at);
		}
		if (source.getDirectEntity() != null) {
			this.gives(source.getDirectEntity().position(), harm);
		}
	}

	private void take(final ServerLevel level, final DawnPart part, final float harm, final Vec3 at) {
		if (!this.dawn.isAlive()) {
			return;
		}
		if (part.plated && this.dawn.embers().has(0.5F)) {
			this.dims(level, harm, at);
		}
		int number = part.ordinal();
		if (part.breaksAt <= 0.0F || this.dawn.broken(part)) {
			return;
		}
		this.worn[number] += harm;
		if (this.worn[number] >= this.share(part.breaksAt)) {
			this.breaks(part, at);
		}
	}

	private void dims(final ServerLevel level, final float harm, final Vec3 at) {
		this.dimmed += harm;
		if (this.dimmed < this.share(this.open() ? PUTS_OUT_OPEN : PUTS_OUT)) {
			return;
		}
		int now = this.dawn.tickCount;
		boolean burned = this.dawn.embers().burning();
		this.dimmed = 0.0F;
		this.dawn.embers().spend(1.0F);
		level.sendParticles(LIGHT, at.x, at.y, at.z, 40, 0.7, 0.7, 0.7, 0.05);
		this.dawn.sounds(DawnSay.SNUFFED, 1.0F);
		boolean both = now - this.dimmedAt < TOGETHER;
		this.dimmedAt = now;
		if (burned && !this.dawn.embers().has(0.1F)) {
			// put out as it burned, it has nothing left to stand on
			this.dawn.perform(DawnMove.SPENT);
		} else if (both && this.falls(this.struckLeft())) {
			this.dimmedAt = now - TOGETHER;
		} else if (!this.dawn.doing().suffered() && !this.dawn.doing().high()) {
			this.dawn.perform(DawnMove.STAGGER);
		}
	}

	/** Brings it down on its left side or its right, if it has been long enough on its feet; whether it did. */
	boolean falls(final boolean left) {
		int now = this.dawn.tickCount;
		if (!this.dawn.isAlive() || this.dawn.leaving() || this.dawn.doing().down() || this.dawn.doing().high() || now - this.fellAt < FALLS_AGAIN) {
			return false;
		}
		this.fellAt = now;
		this.dawn.perform(left ? DawnMove.FALL_LEFT : DawnMove.FALL_RIGHT);
		return true;
	}

	/** Under so much in so short a while even it gives, if it is not in the middle of something. */
	private void gives(final Vec3 from, final float harm) {
		int now = this.dawn.tickCount;
		if (now - this.takenAt > FORGETS) {
			this.taken = 0.0F;
		}
		this.takenAt = now;
		this.taken += harm;
		DawnMove move = this.dawn.doing();
		float[] when = move.when();
		boolean open = move.idle() || when != null && this.dawn.moment() > when[1] + 0.15F;
		if (this.taken >= this.share(GIVES) && now - this.gaveAt >= GIVES_AGAIN && open && this.dawn.isAlive() && !move.high() && !this.dawn.leaving()) {
			this.taken = 0.0F;
			this.gaveAt = now;
			this.dawn.perform(DawnMove.FLINCH_LEFT.side(BeastPart.toLocal(this.dawn, from).x > 0.0));
		}
	}

	/** Whether whoever struck it last stands to its left. */
	boolean struckLeft() {
		LivingEntity by = this.dawn.getLastHurtByMob();
		return by == null || BeastPart.toLocal(this.dawn, by.position()).x > 0.0;
	}

	/** A part of it breaks for good. */
	void breaks(final DawnPart part, final Vec3 at) {
		this.worn[part.ordinal()] = this.share(part.breaksAt);
		this.dawn.loses(part);
		if (!(this.dawn.level() instanceof ServerLevel level)) {
			return;
		}
		level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 40, 0.8, 0.8, 0.8, 0.4);
		level.sendParticles(LIGHT, at.x, at.y, at.z, 50, 0.9, 0.9, 0.9, 0.05);
		this.dawn.sounds(DawnSay.BREAKS, 1.0F);
		Component said = Component.translatable("message.mistinn.hunt.part_broken", this.dawn.getDisplayName(),
			Component.translatable("hunt.mistinn.dawnmane.part." + part.id)).withStyle(ChatFormatting.GOLD);
		for (ServerPlayer hunter : level.players()) {
			if (hunter.distanceToSqr(this.dawn) < TOLD * TOLD) {
				hunter.sendOverlayMessage(said);
			}
		}
		if (this.dawn.doing().down() || this.dawn.doing().high() || this.dawn.leaving()) {
			return;
		}
		this.dawn.perform(switch (part) {
			case HORN_LEFT -> DawnMove.HORN_LEFT;
			case HORN_RIGHT -> DawnMove.HORN_RIGHT;
			case TAIL -> DawnMove.TAIL_LOST;
			default -> DawnMove.STAGGER;
		});
	}

	/** How badly it wants to keep them off: one light has just been put out, and the next is near it. */
	double sore() {
		if (this.dawn.tickCount - this.dimmedAt >= TOGETHER) {
			return 0.0;
		}
		return 0.35 + 0.65 * Math.min(1.0, this.dimmed / this.share(this.open() ? PUTS_OUT_OPEN : PUTS_OUT));
	}
}

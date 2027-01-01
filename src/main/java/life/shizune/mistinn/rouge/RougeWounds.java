package life.shizune.mistinn.rouge;

import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.registry.RougeSounds;
import net.minecraft.ChatFormatting;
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
 * What has been done to the rougeveil. There is little to it under what it wears, and it goes by nobody finding that out: struck
 * in the moment that it goes from one thing to another it has been seen through, and comes down a long way for that; and twice
 * in a while brings it down altogether.
 */
final class RougeWounds {
	/** What it comes to more while there is nothing about it that stands up. */
	private static final float LOW = 1.25F;
	/** The least there has to be in a blow for it to be found out by it. */
	private static final float FINDS = 3.0F;
	/** The second time within so many ticks brings it down, and then not again for so long. */
	private static final int TOGETHER = 620;
	private static final int FALLS_AGAIN = 700;
	/** The share of its health it must lose as it sings for the song to come to nothing. */
	private static final float SILENCES = 0.025F;
	/** How much of its health it must lose within a while to give under it, and how long before it will again. */
	private static final float GIVES = 0.045F;
	private static final int GIVES_AGAIN = 130;
	private static final int FORGETS = 60;
	private static final double TOLD = 96.0;

	private final Rougeveil rouge;
	private final float[] worn = new float[RougePart.values().length];
	private int seenAt = -TOGETHER;
	private int fellAt = -FALLS_AGAIN;
	private float taken;
	private int takenAt = -FORGETS;
	private int gaveAt = -GIVES_AGAIN;
	private float sung;
	private int songs = -1;
	private int found;

	RougeWounds(final Rougeveil rouge) {
		this.rouge = rouge;
	}

	private float share(final float of) {
		return of * this.rouge.getMaxHealth();
	}

	/** How often it has been seen through. */
	int found() {
		return this.found;
	}

	/** How a blow on this part tells. */
	float tells(final RougePart part) {
		RougeMove move = this.rouge.doing();
		return (this.rouge.broken(part) ? part.bare : part.tells) * (move == RougeMove.SPENT || move == RougeMove.SEEN || move.down() ? LOW : 1.0F);
	}

	/** A blow has done it this much harm. */
	void struck(final DamageSource source, final @Nullable BeastPart part, final float harm) {
		if (!(this.rouge.level() instanceof ServerLevel level) || harm <= 0.0F || !this.rouge.isAlive()) {
			return;
		}
		if (part != null) {
			RougePart where = RougePart.of(part);
			Vec3 landed = source.isDirect() ? this.rouge.hands().landed() : null;
			Vec3 at = landed == null ? part.centre(this.rouge, this.rouge.size()) : landed;
			boolean silk = where == RougePart.MANTLE && !this.rouge.broken(where);
			level.sendParticles(silk ? RougeFlowers.RED : ParticleTypes.CRIT, at.x, at.y, at.z, silk ? 14 : 7, 0.2, 0.2, 0.2, silk ? 0.02 : 0.25);
			this.wears(where, harm, at);
		}
		if (source.getDirectEntity() == null) {
			return;
		}
		if (harm >= FINDS && source.isDirect() && source.getEntity() instanceof ServerPlayer hunter && this.rouge.will().mind().caught()) {
			this.seenThrough(level, hunter);
		} else if (!this.silences(harm)) {
			this.gives(source.getDirectEntity().position(), harm);
		}
	}

	private void wears(final RougePart part, final float harm, final Vec3 at) {
		if (part.breaksAt <= 0.0F || this.rouge.broken(part)) {
			return;
		}
		this.worn[part.ordinal()] += harm;
		if (this.worn[part.ordinal()] >= this.share(part.breaksAt)) {
			this.breaks(part, at);
		}
	}

	/** Somebody has not gone by what it let them see, and was there when it was about to be something else. */
	private void seenThrough(final ServerLevel level, final ServerPlayer hunter) {
		int now = this.rouge.tickCount;
		this.found++;
		this.rouge.will().tails().seen();
		RougeWill.petals(level, this.rouge.where("head"), 90, 3.0);
		this.rouge.sounds(RougeSounds.FAILS, 1.15F);
		hunter.sendOverlayMessage(Component.translatable("message.mistinn.rougeveil.seen").withStyle(ChatFormatting.GOLD));
		boolean again = now - this.seenAt < TOGETHER;
		this.seenAt = now;
		if (!again || !this.falls(this.struckLeft())) {
			this.rouge.perform(RougeMove.SEEN);
		} else {
			this.seenAt = now - TOGETHER;
		}
	}

	/** Whether this was what it took to have its song come to nothing. */
	private boolean silences(final float harm) {
		if (this.rouge.doing() != RougeMove.SONG) {
			return false;
		}
		if (this.songs != this.rouge.times()) {
			this.songs = this.rouge.times();
			this.sung = 0.0F;
		}
		this.sung += harm;
		if (this.sung < this.share(SILENCES)) {
			return false;
		}
		this.rouge.sounds(RougeSounds.FAILS, 1.0F);
		this.rouge.perform(RougeMove.STAGGER);
		return true;
	}

	/** Brings it down on its left side or its right, if it has been long enough on its feet; whether it did. */
	boolean falls(final boolean left) {
		int now = this.rouge.tickCount;
		if (!this.rouge.isAlive() || this.rouge.leaving() || this.rouge.doing().down() || this.rouge.veiled() || now - this.fellAt < FALLS_AGAIN) {
			return false;
		}
		this.fellAt = now;
		this.rouge.perform(left ? RougeMove.FALL_LEFT : RougeMove.FALL_RIGHT);
		return true;
	}

	/** Under so much in so short a while even it gives, if it is not in the middle of something. */
	private void gives(final Vec3 from, final float harm) {
		int now = this.rouge.tickCount;
		if (now - this.takenAt > FORGETS) {
			this.taken = 0.0F;
		}
		this.takenAt = now;
		this.taken += harm;
		RougeMove move = this.rouge.doing();
		float[] when = move.when();
		boolean open = move.idle() || when != null && this.rouge.moment() > when[1] + 0.15F;
		if (this.taken >= this.share(GIVES) && now - this.gaveAt >= GIVES_AGAIN && open && !this.rouge.leaving()) {
			this.taken = 0.0F;
			this.gaveAt = now;
			this.rouge.perform(RougeMove.FLINCH_LEFT.side(BeastPart.toLocal(this.rouge, from).x > 0.0));
		}
	}

	/** Whether whoever struck it last stands to its left. */
	boolean struckLeft() {
		LivingEntity by = this.rouge.getLastHurtByMob();
		return by == null || BeastPart.toLocal(this.rouge, by.position()).x > 0.0;
	}

	/** A part of it breaks for good. */
	void breaks(final RougePart part, final Vec3 at) {
		this.worn[part.ordinal()] = this.share(part.breaksAt);
		this.rouge.loses(part);
		if (!(this.rouge.level() instanceof ServerLevel level)) {
			return;
		}
		RougeWill.petals(level, at, 90, 3.0);
		level.playSound(null, at.x, at.y, at.z, RougeSounds.CLINKS, SoundSource.HOSTILE, 1.6F, 0.7F);
		Component said = Component.translatable("message.mistinn.hunt.part_broken", this.rouge.getDisplayName(),
			Component.translatable("hunt.mistinn.rougeveil.part." + part.id)).withStyle(ChatFormatting.GOLD);
		for (ServerPlayer hunter : level.players()) {
			if (hunter.distanceToSqr(this.rouge) < TOLD * TOLD) {
				hunter.sendOverlayMessage(said);
			}
		}
		if (this.rouge.doing().down() || this.rouge.veiled() || this.rouge.leaving()) {
			return;
		}
		this.rouge.perform(switch (part) {
			case CREST_LEFT, CREST_RIGHT -> RougeMove.CREST_LOST;
			case TAIL -> RougeMove.TAIL_LOST;
			default -> RougeMove.STAGGER;
		});
	}

	/** How badly it wants to keep them off: it has just been found out, and would not have that again. */
	double sore() {
		int since = this.rouge.tickCount - this.seenAt;
		return since >= TOGETHER ? 0.0 : 1.0 - 0.6 * since / TOGETHER;
	}
}

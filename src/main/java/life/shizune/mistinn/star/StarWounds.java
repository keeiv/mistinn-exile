package life.shizune.mistinn.star;

import life.shizune.mistinn.hunt.BeastPart;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What has been done to the starwake. There are two times when it can be had: as it draws in what it burns, when that can be
 * knocked back out of its breast; and as it comes by, when whoever stands their ground and strikes it in that moment strikes it
 * with all the speed it has itself. Enough of that in one flight, and it does not come down where it meant to.
 */
final class StarWounds {
	/** What it comes to more while it has nothing left, and what a blow comes to that meets it as it comes by. */
	private static final float SPENT = 1.2F;
	private static final float MET = 1.5F;
	/** How much longer than its own blow somebody can meet it, on either side of that, in seconds. */
	private static final float ABOUT = 0.25F;
	/** The share of its health it has to lose as it draws breath to have that go the wrong way, and in one flight to be brought down; a blow that met it counts for two. */
	private static final float CHOKES = 0.022F;
	private static final float DOWNS = 0.040F;
	/** How much of that it comes to that its blow was turned aside. */
	private static final float ASIDE = 0.5F;
	/** The second time it has choked within so many ticks brings it down, and nothing does again for so long. */
	private static final int TOGETHER = 1200;
	private static final int FALLS_AGAIN = 700;
	/** How much of its health it must lose within a while to give under it, and how long before it will again. */
	private static final float GIVES = 0.045F;
	private static final int GIVES_AGAIN = 130;
	private static final int FORGETS = 60;
	private static final double TOLD = 96.0;

	private final Starwake star;
	private final float[] worn = new float[StarPart.values().length];
	private int chokedAt = -TOGETHER;
	private int fellAt = -FALLS_AGAIN;
	private float taken;
	private int takenAt = -FORGETS;
	private int gaveAt = -GIVES_AGAIN;
	private float drawn;
	private int breath = -1;
	private float flight;
	private int downs;

	StarWounds(final Starwake star) {
		this.star = star;
	}

	private float share(final float of) {
		return of * this.star.getMaxHealth();
	}

	/** How often it has been brought down out of the air. */
	int downs() {
		return this.downs;
	}

	/** It has gone up: what was done to it before that is nothing to this. */
	void goesUp() {
		this.flight = 0.0F;
	}

	/** Whether its breast stands open. */
	private boolean open() {
		StarMove move = this.star.doing();
		return move == StarMove.INTAKE || move.spent() || move.down();
	}

	/** Whether it is coming by just now, and can be met. */
	boolean comes() {
		StarMove move = this.star.doing();
		float[] when = this.meets() ? move.when() : null;
		return when != null && this.star.moment() > when[0] - ABOUT && this.star.moment() < when[1] + ABOUT;
	}

	/** Whether what it is at now is something that can be met: it comes by, or has still to. */
	boolean meets() {
		StarMove move = this.star.doing();
		return move.winged() && move.strikes() || move == StarMove.BURST;
	}

	/** How a blow on this part tells. */
	float tells(final StarPart part) {
		StarMove move = this.star.doing();
		float tells = this.star.broken(part) || part == StarPart.BREAST && this.open() ? part.bare : part.tells;
		return tells * (move.spent() || move.down() ? SPENT : 1.0F) * (this.comes() ? MET : 1.0F);
	}

	/** A blow has done it this much harm. */
	void struck(final DamageSource source, final @Nullable BeastPart part, final float harm) {
		if (!(this.star.level() instanceof ServerLevel level) || harm <= 0.0F || !this.star.isAlive()) {
			return;
		}
		if (part != null) {
			StarPart where = StarPart.of(part);
			Vec3 landed = source.isDirect() ? this.star.hands().landed() : null;
			Vec3 at = landed == null ? part.centre(this.star, this.star.size()) : landed;
			level.sendParticles(this.comes() ? ParticleTypes.ENCHANTED_HIT : ParticleTypes.CRIT, at.x, at.y, at.z, 9, 0.2, 0.2, 0.2, 0.25);
			if (this.wears(where, harm, at)) {
				return;
			}
		}
		if (source.getDirectEntity() == null) {
			return;
		}
		if (this.star.aloft() && !this.star.doing().down()) {
			this.flight += harm * (this.comes() ? 2.0F : 1.0F);
			if (this.flight >= this.share(DOWNS)) {
				this.shot(this.struckLeft());
			}
		} else if (!this.chokes(harm)) {
			this.gives(source.getDirectEntity().position(), harm);
		}
	}

	/** Three of its blows have been turned aside one after another. */
	void turnedAside() {
		if (!this.star.aloft()) {
			this.star.perform(StarMove.STAGGER);
			return;
		}
		this.flight += this.share(DOWNS) * ASIDE;
		if (this.flight >= this.share(DOWNS)) {
			this.shot(this.struckLeft());
		}
	}

	/** It has run into something that did not give, with all the way on it that it had. */
	void runsInto() {
		if (this.star.aloft()) {
			this.shot(this.struckLeft());
		} else if (!this.falls(this.struckLeft())) {
			this.star.perform(StarMove.STAGGER);
		}
	}

	private boolean wears(final StarPart part, final float harm, final Vec3 at) {
		if (part.breaksAt <= 0.0F || this.star.broken(part)) {
			return false;
		}
		this.worn[part.ordinal()] += harm;
		if (this.worn[part.ordinal()] < this.share(part.breaksAt)) {
			return false;
		}
		this.breaks(part, at);
		return true;
	}

	/** Whether this was what it took to have what it draws in go the wrong way. */
	private boolean chokes(final float harm) {
		if (this.star.doing() != StarMove.INTAKE) {
			return false;
		}
		if (this.breath != this.star.times()) {
			this.breath = this.star.times();
			this.drawn = 0.0F;
		}
		this.drawn += harm;
		if (this.drawn < this.share(CHOKES)) {
			return false;
		}
		int now = this.star.tickCount;
		this.star.will().empties();
		boolean again = now - this.chokedAt < TOGETHER;
		this.chokedAt = now;
		if (!again || !this.falls(this.struckLeft())) {
			this.star.perform(StarMove.CHOKE);
		}
		return true;
	}

	/** Brings it down out of the air, over on its left side or its right. */
	void shot(final boolean left) {
		if (!this.star.isAlive() || this.star.doing().down()) {
			return;
		}
		this.downs++;
		this.fellAt = this.star.tickCount;
		this.star.will().empties();
		this.star.will().pilot().down();
		this.star.perform(left ? StarMove.SHOT_LEFT : StarMove.SHOT_RIGHT);
	}

	/** Brings it down on its left side or its right, if it has been long enough on its feet; whether it did. */
	boolean falls(final boolean left) {
		int now = this.star.tickCount;
		if (!this.star.isAlive() || this.star.doing().down() || this.star.gone() || this.star.aloft() || now - this.fellAt < FALLS_AGAIN) {
			return false;
		}
		this.fellAt = now;
		this.star.perform(left ? StarMove.FALL_LEFT : StarMove.FALL_RIGHT);
		return true;
	}

	/** Under so much in so short a while even it gives, if it is not in the middle of something. */
	private void gives(final Vec3 from, final float harm) {
		int now = this.star.tickCount;
		if (now - this.takenAt > FORGETS) {
			this.taken = 0.0F;
		}
		this.takenAt = now;
		this.taken += harm;
		StarMove move = this.star.doing();
		float[] when = move.when();
		boolean open = move.idle() || when != null && !move.winged() && this.star.moment() > when[1] + 0.15F;
		if (this.taken >= this.share(GIVES) && now - this.gaveAt >= GIVES_AGAIN && open) {
			this.taken = 0.0F;
			this.gaveAt = now;
			this.star.perform(StarMove.FLINCH_LEFT.side(BeastPart.toLocal(this.star, from).x > 0.0));
		}
	}

	/** Whether whoever struck it last stands to its left. */
	private boolean struckLeft() {
		LivingEntity by = this.star.getLastHurtByMob();
		return by == null || BeastPart.toLocal(this.star, by.position()).x > 0.0;
	}

	/** A part of it breaks for good. */
	void breaks(final StarPart part, final Vec3 at) {
		this.worn[part.ordinal()] = this.share(part.breaksAt);
		this.star.loses(part);
		if (!(this.star.level() instanceof ServerLevel level)) {
			return;
		}
		StarWill.motes(level, at, 110, 3.0);
		this.star.will().holds();
		Component said = Component.translatable("message.mistinn.hunt.part_broken", this.star.getDisplayName(),
			Component.translatable("hunt.mistinn.starwake.part." + part.id)).withStyle(ChatFormatting.GOLD);
		for (ServerPlayer hunter : level.players()) {
			if (hunter.distanceToSqr(this.star) < TOLD * TOLD) {
				hunter.sendOverlayMessage(said);
			}
		}
		if (this.star.doing().down() || this.star.gone()) {
			return;
		}
		if (this.star.aloft()) {
			// there is no flying with that gone from under it
			this.shot(part != StarPart.RIGHT_BLADES);
			return;
		}
		this.star.perform(switch (part) {
			case CROWN_LEFT, CROWN_RIGHT -> StarMove.CROWN_LOST;
			case LEFT_BLADES -> StarMove.BLADES_LOST_LEFT;
			case RIGHT_BLADES -> StarMove.BLADES_LOST_RIGHT;
			case TAIL -> StarMove.TAIL_LOST;
			default -> StarMove.STAGGER;
		});
	}
}

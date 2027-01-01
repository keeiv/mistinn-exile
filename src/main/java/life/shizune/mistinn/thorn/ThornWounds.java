package life.shizune.mistinn.thorn;

import java.util.Arrays;
import life.shizune.mistinn.hunt.BeastPart;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What has been done to the thorncrown, and what grows over it. Thorns are struck short and come up again; those that are
 * left alone go hard and black, one place after another, so that it is always worst armed where nobody has been at work.
 */
final class ThornWounds {
	/** The share of its whole health that cuts pale thorns short, and that breaks black ones. */
	private static final float SHORT = 0.04F;
	private static final float SHATTERS = 0.06F;
	/** What a blow comes to on black thorns, and how much more on the place they have just been broken from. */
	private static final float TURNS = 0.55F;
	private static final float RAW = 1.25F;
	private static final int RAW_FOR = 160;
	/** How long cut thorns take to come up again, and how long whole ones must have stood for the next to go hard. */
	private static final int GROWS = 300;
	private static final int HARDENS = 520;
	private static final int HARDENS_ANGRY = 320;
	/** Two places cut within this many ticks bring it down, and then not again for so long. */
	private static final int TOGETHER = 240;
	private static final int FALLS_AGAIN = 700;
	/** How much of its health it must lose within a while to give under it, and how long before it will again. */
	private static final float GIVES = 0.045F;
	private static final int GIVES_AGAIN = 130;
	private static final int FORGETS = 60;
	/** How far off a hunter is told what has broken, in blocks. */
	private static final double TOLD = 96.0;

	private final Thorncrown crown;
	private final float[] grown = new float[ThornQuarter.COUNT];
	private final float[] cut = new float[ThornQuarter.COUNT];
	private final boolean[] hard = new boolean[ThornQuarter.COUNT];
	private final int[] stood = new int[ThornQuarter.COUNT];
	private final int[] raw = new int[ThornQuarter.COUNT];
	private final int[] cutAt = new int[ThornQuarter.COUNT];
	private final float[] worn = new float[ThornPart.values().length];
	private int fellAt = -FALLS_AGAIN;
	private float taken;
	private int takenAt = -FORGETS;
	private int gaveAt = -GIVES_AGAIN;

	ThornWounds(final Thorncrown crown) {
		this.crown = crown;
		Arrays.fill(this.grown, 1.0F);
		Arrays.fill(this.cutAt, -TOGETHER);
	}

	private float share(final float of) {
		return of * this.crown.getMaxHealth();
	}

	// ── What grows ─────────────────────────────────────────────────

	/** Each tick: what has been cut comes up, and the oldest of what stands goes hard. */
	void tick() {
		int oldest = -1;
		for (int i = 0; i < ThornQuarter.COUNT; i++) {
			this.raw[i] = Math.max(0, this.raw[i] - 1);
			if (this.lost(i)) {
				this.grown[i] = 0.0F;
				this.hard[i] = false;
				continue;
			}
			this.grown[i] = Math.min(1.0F, this.grown[i] + 1.0F / GROWS);
			this.stood[i] = this.grown[i] >= 1.0F && !this.hard[i] ? this.stood[i] + 1 : 0;
			if (this.stood[i] > 0 && (oldest < 0 || this.stood[i] > this.stood[oldest])) {
				oldest = i;
			}
		}
		if (oldest >= 0 && this.stood[oldest] >= (this.crown.angry() ? HARDENS_ANGRY : HARDENS)) {
			this.harden(ThornQuarter.values()[oldest]);
			// one place at a time: the others wait for it
			for (int i = 0; i < this.stood.length; i++) {
				this.stood[i] = Math.min(this.stood[i], this.stood[i] / 2);
			}
		}
		this.crown.tellThorns(this.told());
	}

	/** Whether nothing grows there any more: what it grew from is broken off. */
	private boolean lost(final int quarter) {
		return switch (ThornQuarter.values()[quarter]) {
			case LEFT_CROWN -> this.crown.broken(ThornPart.LEFT);
			case RIGHT_CROWN -> this.crown.broken(ThornPart.RIGHT);
			case TAIL -> this.crown.broken(ThornPart.TAIL);
			default -> false;
		};
	}

	/** Whether anything there can go hard: there is something to grow from, and plate under it to hold it. */
	private boolean hardens(final ThornQuarter quarter) {
		boolean plateless = quarter == ThornQuarter.LEFT_ARM && this.crown.broken(ThornPart.LEFT_ARM) || quarter == ThornQuarter.RIGHT_ARM && this.crown.broken(ThornPart.RIGHT_ARM);
		return !plateless && !this.lost(quarter.ordinal());
	}

	/** The thorns there go hard and black; whether they had not yet. */
	boolean harden(final ThornQuarter quarter) {
		int at = quarter.ordinal();
		if (this.hard[at] || !this.hardens(quarter)) {
			return false;
		}
		this.hard[at] = true;
		this.grown[at] = 1.0F;
		this.cut[at] = 0.0F;
		this.crown.sounds(ThornSay.HARDENS, 1.0F);
		return true;
	}

	/** It has thrown away all it had: what was black is short again. */
	void spend() {
		for (int i = 0; i < ThornQuarter.COUNT; i++) {
			if (this.hard[i]) {
				this.hard[i] = false;
				this.grown[i] = 0.2F;
				this.cut[i] = 0.0F;
			}
		}
	}

	/** What was black there has broken off in the ground: the place is bare, and sore for a while; whether there was any. */
	boolean sheds(final ThornQuarter quarter) {
		int at = quarter.ordinal();
		if (!this.hard[at]) {
			return false;
		}
		this.hard[at] = false;
		this.grown[at] = 0.1F;
		this.cut[at] = 0.0F;
		this.raw[at] = RAW_FOR;
		return true;
	}

	/** It has thrown away so much of what grew there; none of it is hard any more. */
	void thins(final ThornQuarter quarter, final float by) {
		int at = quarter.ordinal();
		this.hard[at] = false;
		this.grown[at] = Math.max(0.0F, this.grown[at] - by);
	}

	/** Thorns come home to it: they are put back where it has least. */
	void mend(final float by) {
		int least = -1;
		for (int i = 0; i < ThornQuarter.COUNT; i++) {
			if (!this.lost(i) && !this.hard[i] && (least < 0 || this.grown[i] < this.grown[least])) {
				least = i;
			}
		}
		if (least >= 0) {
			this.grown[least] = Math.min(1.0F, this.grown[least] + by);
			this.stood[least] += (int) (by * 120.0F);
		}
	}

	/** How each place stands, three bits to each: how far grown in thirds, and whether it is hard. */
	private int told() {
		int told = 0;
		for (int i = 0; i < ThornQuarter.COUNT; i++) {
			told |= (Math.round(this.grown[i] * 3.0F) | (this.hard[i] ? 4 : 0)) << i * 3;
		}
		return told;
	}

	// ── What is done to it ─────────────────────────────────────────

	/** How a blow on this part tells. */
	float tells(final ThornPart part) {
		int at = part.thorns == null ? -1 : part.thorns.ordinal();
		return part.tells * (at < 0 ? 1.0F : this.hard[at] ? TURNS / part.tells : this.raw[at] > 0 ? RAW : 1.0F);
	}

	/** A blow has done it this much harm: shows whoever dealt it where it landed and what it was worth. */
	void struck(final DamageSource source, final @Nullable BeastPart part, final float harm) {
		if (!(this.crown.level() instanceof ServerLevel level) || harm <= 0.0F) {
			return;
		}
		if (part != null) {
			ThornPart where = ThornPart.of(part);
			Vec3 landed = source.isDirect() ? this.crown.hands().landed() : null;
			Vec3 at = landed == null ? part.centre(this.crown, this.crown.size()) : landed;
			if (where.thorns != null && this.hard[where.thorns.ordinal()]) {
				level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 10, 0.15, 0.15, 0.15, 0.4);
				level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.35F, 1.7F);
			} else {
				level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 7, 0.12, 0.12, 0.12, 0.25);
			}
			this.take(where, harm, at);
		}
		if (source.getDirectEntity() != null) {
			this.gives(source.getDirectEntity().position(), harm);
		}
	}

	private void take(final ThornPart part, final float harm, final Vec3 at) {
		if (!this.crown.isAlive()) {
			return;
		}
		if (part.thorns != null && !this.lost(part.thorns.ordinal())) {
			this.cuts(part.thorns, harm, at);
		}
		int number = part.ordinal();
		if (part.breaksAt <= 0.0F || this.crown.broken(part)) {
			return;
		}
		this.worn[number] += harm;
		if (this.worn[number] >= this.share(part.breaksAt)) {
			this.breaks(part, at);
		}
	}

	private void cuts(final ThornQuarter quarter, final float harm, final Vec3 at) {
		int number = quarter.ordinal();
		if (this.grown[number] < 0.6F) {
			return;
		}
		this.cut[number] += harm;
		if (this.cut[number] < this.share(this.hard[number] ? SHATTERS : SHORT)) {
			return;
		}
		boolean black = this.hard[number];
		int now = this.crown.tickCount;
		this.cut[number] = 0.0F;
		this.grown[number] = 0.0F;
		this.hard[number] = false;
		this.raw[number] = RAW_FOR;
		ThornShards.goes(this.crown, at, black);
		boolean both = false;
		for (int i = 0; i < ThornQuarter.COUNT; i++) {
			both |= i != number && now - this.cutAt[i] < TOGETHER;
		}
		this.cutAt[number] = now;
		if (both && this.falls(this.struckLeft())) {
			return;
		}
		if (black && !this.crown.doing().suffered()) {
			this.crown.perform(ThornMove.STAGGER);
		}
	}

	/** Brings it down on its left side or its right, if it has been long enough on its feet; whether it did. */
	boolean falls(final boolean left) {
		int now = this.crown.tickCount;
		if (!this.crown.isAlive() || this.crown.leaving() || this.crown.doing().down() || now - this.fellAt < FALLS_AGAIN) {
			return false;
		}
		this.fellAt = now;
		this.crown.perform(left ? ThornMove.FALL_LEFT : ThornMove.FALL_RIGHT);
		return true;
	}

	/** Under so much in so short a while even it gives, if it is not in the middle of something. */
	private void gives(final Vec3 from, final float harm) {
		int now = this.crown.tickCount;
		if (now - this.takenAt > FORGETS) {
			this.taken = 0.0F;
		}
		this.takenAt = now;
		this.taken += harm;
		ThornMove move = this.crown.doing();
		float[] when = ThornStrikes.when(move);
		boolean open = move.idle() || when != null && this.crown.moment() > when[1] + 0.15F;
		if (this.taken >= this.share(GIVES) && now - this.gaveAt >= GIVES_AGAIN && open && this.crown.isAlive() && !this.crown.aloft() && !this.crown.leaving()) {
			this.taken = 0.0F;
			this.gaveAt = now;
			this.crown.perform(ThornMove.FLINCH_LEFT.side(BeastPart.toLocal(this.crown, from).x > 0.0));
		}
	}

	/** Whether whoever struck it last stands to its left. */
	boolean struckLeft() {
		LivingEntity by = this.crown.getLastHurtByMob();
		return by == null || BeastPart.toLocal(this.crown, by.position()).x > 0.0;
	}

	/** A part of it breaks for good. */
	void breaks(final ThornPart part, final Vec3 at) {
		this.worn[part.ordinal()] = this.share(part.breaksAt);
		this.crown.loses(part);
		if (part.thorns != null) {
			this.hard[part.thorns.ordinal()] = false;
			this.grown[part.thorns.ordinal()] = 0.0F;
		}
		ThornShards.goes(this.crown, at, true);
		Component said = Component.translatable("message.mistinn.hunt.part_broken", this.crown.getDisplayName(),
			Component.translatable("hunt.mistinn.thorncrown.part." + part.id)).withStyle(ChatFormatting.GOLD);
		if (this.crown.level() instanceof ServerLevel level) {
			for (ServerPlayer hunter : level.players()) {
				if (hunter.distanceToSqr(this.crown) < TOLD * TOLD) {
					hunter.sendOverlayMessage(said);
				}
			}
		}
		if (this.crown.doing().down() || this.crown.leaving()) {
			return;
		}
		this.crown.perform(switch (part) {
			case LEFT -> ThornMove.CROWN_LEFT;
			case RIGHT -> ThornMove.CROWN_RIGHT;
			case TAIL -> ThornMove.TAIL_LOST;
			default -> ThornMove.STAGGER;
		});
	}

	/** How far the thorns there are grown, 0 to 1. */
	float grown(final ThornQuarter quarter) {
		return this.grown[quarter.ordinal()];
	}

	/** How much of what could grow on it is wanting, 0 to 1. */
	double bare() {
		double sum = 0.0;
		int count = 0;
		for (int i = 0; i < ThornQuarter.COUNT; i++) {
			if (!this.lost(i)) {
				sum += 1.0 - this.grown[i];
				count++;
			}
		}
		return count == 0 ? 0.0 : sum / count;
	}

	/** Whether it is black in every place but one, of those that can still go black. */
	boolean ripe() {
		int black = 0;
		int could = 0;
		for (ThornQuarter quarter : ThornQuarter.values()) {
			black += this.hard[quarter.ordinal()] ? 1 : 0;
			could += this.hardens(quarter) ? 1 : 0;
		}
		return could >= 3 && black >= could - 1;
	}

	/** How badly it wants to keep them off: one place has just been cut, and another is near it. */
	double sore() {
		int now = this.crown.tickCount;
		double near = 0.0;
		boolean one = false;
		for (int i = 0; i < ThornQuarter.COUNT; i++) {
			if (now - this.cutAt[i] < TOGETHER) {
				one = true;
			} else if (this.grown[i] >= 0.6F) {
				near = Math.max(near, this.cut[i] / this.share(this.hard[i] ? SHATTERS : SHORT));
			}
		}
		return one ? 0.35 + 0.65 * Math.min(1.0, near) : 0.0;
	}

	/** How near it is to losing this part, 0 to 1. */
	float toward(final ThornPart part) {
		return part.breaksAt <= 0.0F ? 0.0F : Math.min(1.0F, this.worn[part.ordinal()] / this.share(part.breaksAt));
	}
}

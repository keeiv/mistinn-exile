package life.shizune.mistinn.awakening;

import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.fix.Fleeting;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.HeavyNumbers;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.WeaponStyle;
import life.shizune.mistinn.weapon.bow.BowDraw;
import life.shizune.mistinn.weapon.flow.Flow;
import life.shizune.mistinn.weapon.flow.FlowService;
import life.shizune.mistinn.weapon.flow.SpiritService;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** The fourth step's traits: a hunt going badly, turned round. */
public final class TraitTurns {
	/** 回天: how little breath is left for a parry to give some back, how much of it, and ticks between two times. */
	public static final float SPENT = 0.25F;
	public static final float WIND = 0.5F;
	public static final int WIND_REST = 160;
	/** 奪命: how soon the blood has to be taken back, in ticks, in how many blows, and how much of it comes back. */
	public static final int BLEEDS = 80;
	public static final int BLOWS = 3;
	public static final float RECLAIMED = 0.4F;

	/** What a beast took from a hunter, when, and the blows given back for it so far. */
	private record Loss(float health, long at, int blows) {
	}

	private static final Map<UUID, Long> WINDED = Fleeting.byHunter();
	private static final Map<UUID, Loss> LOSSES = Fleeting.byHunter();
	private static final Map<UUID, Float> HEALTH = Fleeting.byHunter();

	private TraitTurns() {
	}

	/** 回天: a parry with next to no breath left gives half of it back; {@code back} is what the parry itself gave. */
	static void parried(final ServerPlayer hunter, final float back) {
		float max = StaminaService.max(hunter);
		long now = hunter.level().getGameTime();
		if (StaminaService.get(hunter) - back >= max * SPENT || !Awakening.works(hunter, Trait.SECOND_WIND)
			|| now - WINDED.getOrDefault(hunter.getUUID(), -(long) WIND_REST) < WIND_REST) {
			return;
		}
		WINDED.put(hunter.getUUID(), now);
		StaminaService.restore(hunter, max * WIND);
		hunter.level().sendParticles(ParticleTypes.CLOUD, hunter.getX(), hunter.getY() + 1.2, hunter.getZ(), 12, 0.3, 0.4, 0.3, 0.03);
		hunter.level().playSound(null, hunter.blockPosition(), SoundEvents.PLAYER_BREATH, SoundSource.PLAYERS, 1.2F, 0.8F);
	}

	/** Keeps what health the hunter had at the end of the tick, to tell what the next blow takes. */
	static void tick(final ServerPlayer hunter) {
		HEALTH.put(hunter.getUUID(), BodyService.get(hunter).total());
	}

	/** A great beast has hurt the hunter: 奪命 counts what it took. */
	static void hurt(final ServerPlayer hunter) {
		float now = BodyService.get(hunter).total();
		float lost = HEALTH.getOrDefault(hunter.getUUID(), now) - now;
		if (lost > 0.0F && Awakening.works(hunter, Trait.RECLAIM)) {
			LOSSES.put(hunter.getUUID(), new Loss(lost, hunter.level().getGameTime(), 0));
		}
	}

	/** 奪命: a blow of the hunter's own has landed on a beast; a full heavy one counts for two. */
	static void struck(final ServerPlayer hunter, final boolean full) {
		int counts = full ? 2 : 1;
		Loss loss = LOSSES.get(hunter.getUUID());
		if (loss == null) {
			return;
		}
		if (hunter.level().getGameTime() - loss.at() > BLEEDS || !Awakening.works(hunter, Trait.RECLAIM)) {
			LOSSES.remove(hunter.getUUID());
			return;
		}
		if (loss.blows() + counts < BLOWS) {
			LOSSES.put(hunter.getUUID(), new Loss(loss.health(), loss.at(), loss.blows() + counts));
			return;
		}
		LOSSES.remove(hunter.getUUID());
		BodyService.heal(hunter, loss.health() * RECLAIMED / BodyService.DAMAGE_SCALE);
		hunter.level().sendParticles(ParticleTypes.HEART, hunter.getX(), hunter.getY() + 1.4, hunter.getZ(), 5, 0.4, 0.3, 0.4, 0.0);
	}

	/** 棄守: a roll out of a charge, paid for twice, keeps it for the next; with no breath to pay again it is an ordinary roll. */
	public static void rolled(final ServerPlayer hunter, final float cost) {
		Flow flow = FlowService.of(hunter);
		if (flow != null && !flow.landed && flow.move.cuts() && flow.move.spirit > 0.0F && StaminaService.has(hunter, cost)
			&& Awakening.works(hunter, Trait.CAST_OFF) && Awakening.hunting(hunter)) {
			// a spirit cut left before it lands gives back what went into it
			StaminaService.spend(hunter, cost);
			SpiritService.gain(hunter, flow.move.spirit);
			return;
		}
		if (BowDraw.drawing(hunter)) {
			float share = BowDraw.share(hunter);
			if (share >= (float) BowDraw.ticks(1) / BowDraw.ticks(BowDraw.FULL) && StaminaService.has(hunter, cost) && Awakening.works(hunter, Trait.CAST_OFF)
				&& Awakening.hunting(hunter)) {
				StaminaService.spend(hunter, cost);
				HeadStart.give(hunter, Trait.CAST_OFF, share, TraitSteps.MOMENT);
			}
			return;
		}
		WeaponStyle style = WeaponStyle.of(hunter.getUseItem());
		if (!hunter.isUsingItem() || style == null || !StaminaService.has(hunter, cost) || !Awakening.works(hunter, Trait.CAST_OFF) || !Awakening.hunting(hunter)) {
			return;
		}
		float charge = HeavyNumbers.charge(hunter, style, hunter.getTicksUsingItem());
		if (charge >= HeavyService.MIN_CHARGE) {
			StaminaService.spend(hunter, cost);
			HeadStart.give(hunter, Trait.CAST_OFF, charge, TraitSteps.MOMENT);
		}
	}
}

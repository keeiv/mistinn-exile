package life.shizune.mistinn.awakening;

import it.unimi.dsi.fastutil.floats.FloatConsumer;
import life.shizune.mistinn.body.Blows;
import life.shizune.mistinn.forge.Liberation;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.skill.StrengthPerks;
import life.shizune.mistinn.weapon.HeavyService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.jspecify.annotations.Nullable;

/** What the traits make of a hunter's own blows on a great beast. */
public final class TraitBlows {
	/** 截鋒: how much harder the blow after a parry wears at a part. */
	public static final float TURNED_WEAR = 2.0F;

	/** 續震: how much of the next charge a full one that landed gives. */
	public static final float AFTERSHOCK = 0.25F;

	private TraitBlows() {
	}

	/** A blow of the hunter's has hurt a great beast on this part (null for none); {@code wear} takes what the part suffers for it. */
	public static void struck(final ServerPlayer hunter, final GreatBeast beast, final DamageSource source, final @Nullable BeastPart part, final float landed, final FloatConsumer wear) {
		boolean own = Blows.byHand(source) && source.getDirectEntity() == hunter && !Liberation.letting();
		boolean broken = part != null && beast.broken(part.id());
		float share = 1.0F;
		// what makes a blow break harder is not spent on what does not break
		if (own && part != null && !broken && part.toughness() < Float.MAX_VALUE) {
			share = TraitMoments.take(hunter, Trait.EDGE_TURNER) ? TURNED_WEAR : 1.0F;
			share *= TraitMarks.loosened(hunter, beast, part);
		}
		if (part != null) {
			wear.accept(landed * share);
		}
		if (!own) {
			return;
		}
		boolean full = HeavyService.landingFull();
		if (part != null && !broken && beast.broken(part.id())) {
			TraitCrowns.broke(hunter, beast, full);
		}
		TraitTurns.struck(hunter, full);
		if (broken) {
			TraitMarks.wounded(hunter);
		}
		if (!StrengthPerks.heavying()) {
			TraitCrowns.light(hunter);
			if (Awakening.works(hunter, Trait.SLIP)) {
				EasedRoll.give(hunter);
			}
		} else if (full) {
			TraitMarks.quaked(hunter, beast);
			if (Awakening.works(hunter, Trait.AFTERSHOCK)) {
				HeadStart.give(hunter, Trait.AFTERSHOCK, AFTERSHOCK, TraitSteps.MOMENT);
			}
		}
	}
}

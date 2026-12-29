package life.shizune.mistinn.awakening;

import it.unimi.dsi.fastutil.floats.FloatConsumer;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.body.Blows;
import life.shizune.mistinn.fix.Fleeting;
import life.shizune.mistinn.forge.Liberation;
import life.shizune.mistinn.hunt.BeastPart;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.skill.StrengthPerks;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.bow.BowShot;
import life.shizune.mistinn.weapon.bow.BowVolley;
import life.shizune.mistinn.weapon.bow.HuntingBowItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.jspecify.annotations.Nullable;

/** What the traits make of a hunter's own blows on a great beast. */
public final class TraitBlows {
	/** 截鋒: how much harder the blow after a parry wears at a part. */
	public static final float TURNED_WEAR = 2.0F;

	/** 續震: how much of the next charge a full one that landed gives. */
	public static final float AFTERSHOCK = 0.25F;

	/** Ticks in which arrows that went abreast are one blow, and when each hunter's last such blow landed. */
	private static final int ABREAST = 3;
	private static final Map<UUID, Long> VOLLEYS = Fleeting.byHunter();

	private TraitBlows() {
	}

	/** Whether this arrow is a blow of its own for the bow in the hunter's hands, and not one beside another that has landed. */
	private static boolean counts(final ServerPlayer hunter, final BowShot shot) {
		if (!HuntingBowItem.liberated(hunter.getMainHandItem())) {
			return false;
		}
		if (shot.power() != BowVolley.SHARE) {
			return true;
		}
		long now = hunter.level().getGameTime();
		Long last = VOLLEYS.get(hunter.getUUID());
		if (last != null && now - last <= ABREAST) {
			return false;
		}
		VOLLEYS.put(hunter.getUUID(), now);
		return true;
	}

	/** A blow of the hunter's has hurt a great beast on this part (null for none); {@code wear} takes what the part suffers for it. */
	public static void struck(final ServerPlayer hunter, final GreatBeast beast, final DamageSource source, final @Nullable BeastPart part, final float landed, final FloatConsumer wear) {
		BowShot shot = BowShot.of(source);
		boolean own = shot != null ? counts(hunter, shot) : Blows.byHand(source) && source.getDirectEntity() == hunter && !Liberation.letting();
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
		boolean full = shot != null ? shot.full() : HeavyService.landingFull();
		if (part != null && !broken && beast.broken(part.id())) {
			TraitCrowns.broke(hunter, beast, full);
		}
		TraitTurns.struck(hunter, full);
		if (broken) {
			TraitMarks.wounded(hunter);
		}
		// an arrow short of a full draw is as light a blow as a bow has
		if (shot != null ? !full : !StrengthPerks.heavying()) {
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

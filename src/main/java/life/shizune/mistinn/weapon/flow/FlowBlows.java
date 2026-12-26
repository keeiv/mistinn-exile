package life.shizune.mistinn.weapon.flow;

import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.awakening.TraitSteps;
import life.shizune.mistinn.edge.Edge;
import life.shizune.mistinn.hunt.BeastBalance;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.net.Latency;
import life.shizune.mistinn.skill.Masteries;
import life.shizune.mistinn.skill.SpeedPerks;
import life.shizune.mistinn.skill.StrengthPerks;
import life.shizune.mistinn.weapon.HeavyReach;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Where the long sword's moves meet others: the cuts as they land, and the blows its hunter lets go past them. */
public final class FlowBlows {
	/** A drawn spirit cut that met no blow, for its share of one that did. */
	private static final double UNMET = 0.4;
	/** What a falling cut comes to on another hunter. */
	private static final double ON_HUNTERS = 0.75;
	/** Spirit a move gives when it lands; what a blow let past gives; what a draw at nothing costs. */
	private static final float FADES = 10.0F;
	private static final float DRAWS = 10.0F;
	private static final float ANSWERS = 20.0F;
	private static final float READS = 40.0F;
	private static final float MEETS = 25.0F;
	private static final float WASTED = -20.0F;
	private static final float HUNGER = 0.1F;

	private FlowBlows() {
	}

	/** The move's cut comes down on whoever is under it. */
	static void land(final ServerPlayer hunter, final Flow flow, final long now) {
		FlowMove move = flow.move;
		boolean unmet = move == FlowMove.IAI_SPIRIT && flow.met < 0L;
		boolean full = move.cut.breaks() && !unmet;
		double amount = hunter.getAttributeValue(Attributes.ATTACK_DAMAGE) * move.cut.share() * (unmet ? UNMET : 1.0)
			* Scabbards.share(hunter, move);
		int struck = 0;
		boolean hard = false;
		for (LivingEntity target : HeavyReach.targets(hunter, move.cut.shape())) {
			double much = move.leaps() && target instanceof Player ? amount * ON_HUNTERS : amount;
			boolean dulls = Edge.hard(target);
			if (HeavyService.strike(hunter, hunter.getMainHandItem(), WeaponStyle.DRAW, target, much, move.cut.shape(), full)) {
				struck++;
				hard |= dulls;
			}
		}
		flow.hit = struck > 0;
		if (flow.hit) {
			Edge.landed(hunter, hunter.getMainHandItem(), Math.max(Edge.LIGHT, move.cut.wear()), hard);
			hunter.causeFoodExhaustion(HUNGER);
			StrengthPerks.landed(hunter);
			if (full && struck >= 3) {
				AchievementService.grant(hunter, Achievement.HEAVY_THREE);
			}
			FlowService.show(hunter, FlowPayloads.HIT, move, flow.way);
		}
		settle(hunter, flow, now);
	}

	/** What the hunter's spirit gets out of it. */
	private static void settle(final ServerPlayer hunter, final Flow flow, final long now) {
		if (flow.move == FlowMove.IAI_SPIRIT && flow.met < 0L) {
			SpiritService.gain(hunter, WASTED);
			return;
		}
		if (!flow.hit) {
			return;
		}
		switch (flow.move) {
			case WHIRL -> SpiritService.set(hunter, Spirit.of(hunter).keener(now, Scabbards.keenest(hunter)));
			case FADE -> SpiritService.gain(hunter, FADES);
			case IAI -> {
				SpiritService.gain(hunter, DRAWS);
				SpiritService.flows(hunter);
			}
			case FORESIGHT -> {
				if (flow.met >= 0L) {
					SpiritService.gain(hunter, ANSWERS);
				}
			}
			case IAI_SPIRIT -> {
				SpiritService.gain(hunter, MEETS);
				SpiritService.set(hunter, Spirit.of(hunter).keener(now, Scabbards.keenest(hunter)));
			}
			case THRUST -> FlowService.rise(hunter, flow, now);
			default -> {
			}
		}
	}

	/** Whether a blow now would go past this hunter for the move they are in; once one has, the rest do until the answer lands. */
	public static boolean evading(final Player player) {
		if (!(player instanceof ServerPlayer hunter)) {
			return false;
		}
		Flow flow = FlowService.of(hunter);
		if (flow == null || flow.move.evade.to() < flow.move.evade.from()) {
			return false;
		}
		int age = flow.age(hunter.level().getGameTime());
		return age >= flow.move.evade.from() && age <= flow.move.evade.to() + Latency.grace(hunter)
			|| flow.met >= 0L && flow.move.cuts() && age <= Math.max(flow.move.beat.land(), flow.move.evade.to()) + 2;
	}

	/** A blow has gone past the hunter in a move of theirs. A step back is only that; the other two have it answered. */
	public static void met(final ServerPlayer hunter, final DamageSource source) {
		Flow flow = FlowService.of(hunter);
		if (flow == null || flow.met >= 0L || source.getEntity() == null) {
			return;
		}
		flow.met = hunter.level().getGameTime();
		SpeedPerks.slipped(hunter);
		TraitSteps.slipped(hunter, source);
		if (!flow.move.cuts()) {
			return;
		}
		Masteries.parried(hunter);
		if (source.getEntity() instanceof GreatBeast beast) {
			BeastBalance.parried(beast, hunter.level());
			TraitSteps.parried(hunter);
		}
		if (flow.move == FlowMove.FORESIGHT) {
			SpiritService.gain(hunter, READS);
		}
		Vec3 at = hunter.getEyePosition().add(hunter.getLookAngle().scale(0.7)).add(0.0, -0.35, 0.0);
		hunter.level().sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 12, 0.2, 0.2, 0.2, 0.25);
		hunter.level().playSound(null, hunter.blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 0.8F, 1.6F);
		FlowService.show(hunter, FlowPayloads.MET, flow.move, flow.way);
	}
}

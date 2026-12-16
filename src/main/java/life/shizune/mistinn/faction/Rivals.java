package life.shizune.mistinn.faction;

import life.shizune.mistinn.mixin.MobTargetsAccessor;
import life.shizune.mistinn.mixin.NearestTargetAccessor;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.terra.CrystalLizard;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;

/**
 * The factions fighting where they meet: everyone who can fight for one of them is given eyes for the others. The 窳民 go for
 * villagers as they always have; nobody else does.
 * <p>
 * The kind ones, the militia, the station's patrol and a village's own golems, keep people safe besides: they put down the undead on sight, and
 * anything else that is hunting a person (a hunter, a villager, one of their own), the great beasts, the lighthouse keepers
 * and 3412．鏽錨使徒 among them; what lies still or minds its own business they leave be, and never a creeper, whose blast would
 * do more harm than it. The undead go for them in turn, as they go for villagers.
 */
public final class Rivals {
	/** How often, in ticks on average, each looks about for someone to go for. */
	private static final int LOOK = 20;

	private Rivals() {
	}

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof IronGolem golem) {
				spareCompanions(golem);
			}
			if (!(entity instanceof Mob mob) || mob.isNoAi() || WorldMode.of(level.getServer()).drill()) {
				return;
			}
			if (!(mob instanceof AbstractVillager) && Faction.of(mob) != null) {
				// under what they already hunt: a hunter in reach comes first
				((MobTargetsAccessor) mob).mistinn$targetSelector().addGoal(4, new Goal(mob));
			} else if (undead(mob)) {
				// as a zombie goes for a villager
				((MobTargetsAccessor) mob).mistinn$targetSelector().addGoal(3, new NearestAttackableTargetGoal<>(mob, FactionFighter.class, LOOK, true, false,
					(other, at) -> other instanceof FactionFighter fighter && fighter.faction().kind()));
			}
		});
	}

	/**
	 * An iron golem goes for every hostile creature of old, and a hunter's companion crystal lizard is one by kind: the
	 * golem's look-about for creatures is swapped for the same one that leaves a tamed companion be.
	 */
	private static void spareCompanions(final IronGolem golem) {
		GoalSelector targets = ((MobTargetsAccessor) golem).mistinn$targetSelector();
		targets.removeAllGoals(goal -> goal instanceof NearestAttackableTargetGoal<?> look && ((NearestTargetAccessor) look).mistinn$targetType() == Mob.class);
		targets.addGoal(3, new NearestAttackableTargetGoal<>(golem, Mob.class, 5, false, false,
			(target, at) -> target instanceof Enemy && !(target instanceof Creeper) && !(target instanceof CrystalLizard lizard && lizard.tamed())));
	}

	/** Whether this one goes for that one on sight. */
	public static boolean quarrels(final Mob mob, final LivingEntity other) {
		Faction mine = Faction.of(mob);
		Faction theirs = Faction.of(other);
		if (mine == null || other instanceof AbstractVillager) {
			return false;
		}
		if (theirs == null) {
			// a village's own golem keeps its people the same way, besides what it goes for of old
			return (mob instanceof FactionFighter || mob instanceof IronGolem) && mine.kind() && other instanceof Mob threat && threatens(mob, threat);
		}
		return mine.hostile(theirs);
	}

	/** Whether a creature of no faction is one the kind ones go for: the undead, or anything hunting a person. */
	static boolean threatens(final Mob guard, final Mob other) {
		if (!other.isAlive() || other instanceof Creeper || other instanceof IronGolem || other instanceof OwnableEntity pet && pet.getOwnerReference() != null) {
			return false;
		}
		if (undead(other)) {
			return true;
		}
		LivingEntity quarry = other.getTarget();
		return quarry != null && quarry.isAlive() && (quarry == guard || person(quarry));
	}

	/** The walking dead and the bony ones, always out for the living; not the piglins' dead, who mind their own business. */
	static boolean undead(final Mob mob) {
		return (mob instanceof Zombie || mob instanceof AbstractSkeleton) && !(mob instanceof NeutralMob);
	}

	/** Someone the kind ones keep: a hunter in play, a villager, or one of their own. */
	private static boolean person(final LivingEntity who) {
		return who instanceof Player player && !player.isSpectator() && !player.isCreative() || who instanceof AbstractVillager
			|| who instanceof FactionFighter fighter && fighter.faction().kind();
	}

	/** The nearest of another faction, or of what the kind ones put down, looked for about once a second. */
	private static final class Goal extends NearestAttackableTargetGoal<LivingEntity> {
		Goal(final Mob mob) {
			super(mob, LivingEntity.class, LOOK, true, false, (other, level) -> quarrels(mob, other));
		}
	}
}

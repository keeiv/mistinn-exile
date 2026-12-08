package life.shizune.mistinn.faction;

import life.shizune.mistinn.cunning.Cunning;
import life.shizune.mistinn.mixin.MobTargetsAccessor;
import life.shizune.mistinn.story.WorldMode;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.npc.villager.AbstractVillager;

/**
 * The factions fighting where they meet: everyone who can fight for one of them is given eyes for the others. The 窳民 go for
 * villagers as they always have; nobody else does.
 */
public final class Rivals {
	private Rivals() {
	}

	public static void register() {
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Mob mob && !(mob instanceof AbstractVillager) && Faction.of(mob) != null && !mob.isNoAi() && !WorldMode.of(level.getServer()).drill()) {
				// under what they already hunt: a hunter in reach comes first
				((MobTargetsAccessor) mob).mistinn$targetSelector().addGoal(4, new Goal(mob));
			}
		});
	}

	/** Whether this one goes for that one on sight. */
	public static boolean quarrels(final Mob mob, final LivingEntity other) {
		Faction mine = Faction.of(mob);
		Faction theirs = Faction.of(other);
		if (mine == null || other instanceof AbstractVillager) {
			return false;
		}
		if (theirs == null) {
			// the militia and the patrol put down the walking dead besides
			return mob instanceof FactionFighter && mine.kind() && other instanceof Mob dead && Cunning.walkingDead(dead);
		}
		return mine.hostile(theirs);
	}

	/** The nearest of another faction, looked for about once a second. */
	private static final class Goal extends NearestAttackableTargetGoal<LivingEntity> {
		Goal(final Mob mob) {
			super(mob, LivingEntity.class, 20, true, false, (other, level) -> quarrels(mob, other));
		}
	}
}

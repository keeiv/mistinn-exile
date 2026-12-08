package life.shizune.mistinn.faction;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** 土匪: of the three, the ones who come for hunters too. */
public class Bandit extends FactionFighter implements Enemy {
	public Bandit(final EntityType<? extends Bandit> type, final Level level) {
		super(type, level);
		this.xpReward = 6;
	}

	@Override
	protected void registerGoals() {
		super.registerGoals();
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}
}

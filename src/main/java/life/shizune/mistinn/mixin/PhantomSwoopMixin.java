package life.shizune.mistinn.mixin;

import life.shizune.mistinn.enemy.Openings;
import org.spongepowered.asm.mixin.Mixin;

/** Lets a phantom's dive be told from its circling. */
@Mixin(targets = "net.minecraft.world.entity.monster.Phantom$PhantomSweepAttackGoal")
public abstract class PhantomSwoopMixin implements Openings.Swoop {
}

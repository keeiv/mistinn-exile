package life.shizune.mistinn.client.anim;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;

/**
 * A swing that meets only air is heard: the local hunter swinging a weapon at nothing hears it cut the air, low and full
 * after a long draw, quick and thin when it was swung again at once. A swing that lands, or that only strikes the ground or
 * a wall, keeps its own sounds. It gives a missed swing its weight, so that a miss is felt as a miss and not as nothing.
 */
public final class SwingWhoosh {
	/** How far drawn the weapon must be for a swing to make any sound. */
	public static final float LEAST = 0.3F;

	private static LivingEntity.@Nullable SwingDescription lastSwing;
	private static float lastCharge;
	private static int whooshes;
	private static float lastStrength;

	private SwingWhoosh() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(SwingWhoosh::tick);
	}

	private static void tick(final Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null || mc.isPaused()) {
			lastSwing = null;
			return;
		}
		// each swing begun is a new description of it
		LivingEntity.SwingDescription swing = player.isSwinging() ? player.getCurrentSwing() : null;
		boolean fresh = swing != null && swing != lastSwing && swing.hand() == InteractionHand.MAIN_HAND;
		if (fresh && lastCharge >= LEAST && player.getMainHandItem().has(DataComponents.WEAPON)
			&& (mc.hitResult == null || mc.hitResult.getType() == HitResult.Type.MISS)) {
			// the further it was drawn, the fuller and lower the cut
			float strength = Math.min(1.0F, lastCharge);
			mc.level.playLocalSound(player.getX(), player.getEyeY() - 0.3, player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS,
				0.15F + 0.3F * strength, 1.6F - 0.5F * strength + mc.level.getRandom().nextFloat() * 0.1F, false);
			whooshes++;
			lastStrength = strength;
		}
		lastSwing = swing;
		lastCharge = player.getAttackStrengthScale(0.0F);
	}

	/** How many swings have cut the air, for tests. */
	public static int whooshes() {
		return whooshes;
	}

	/** How far drawn the last swing that cut the air was, for tests. */
	public static float lastStrength() {
		return lastStrength;
	}
}

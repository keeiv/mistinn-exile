package life.shizune.mistinn.tool;

import life.shizune.mistinn.enemy.NoiseService;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.Level;

/**
 * A salt bomb, a flare, a bell lure, a flashbang, a ring of smoke or a ball of hushsmoke, thrown as a hunter throws a grenade: the use key
 * held, the pin is pulled (a click those near can hear; a flare or a fuse is lit instead), then the arm goes back, further the
 * longer it is held; let go, it is thrown, as far as the arm was drawn. Let go crouched, it is lobbed underhand, short
 * and low. Let go before the pin is out and nothing is thrown: the pin goes back in. While one is held ready the hunter
 * walks, though not at a run. A dispenser throws one too, its pin already out.
 */
public class ThrowableToolItem extends Item implements ProjectileItem {
	/** Ticks before the next can be thrown. */
	public static final int COOLDOWN = 20;
	/** Ticks to pull the pin (or strike the flare), and to draw the arm all the way back after it. */
	public static final int READY = 8;
	public static final int FULL = 24;
	/** How hard it leaves the hand: drawn back least and most, and lobbed. */
	public static final float LEAST = 0.7F;
	public static final float MOST = 1.5F;
	public static final float LOB = 0.55F;
	/** How far the pin's click carries to creatures listening. */
	public static final double CLICK_HEARD = 6.0;
	/** Held this long, it is held as long as anyone likes. */
	public static final int HELD = 72000;

	public ThrowableToolItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		player.startUsingItem(hand);
		return InteractionResult.CONSUME;
	}

	@Override
	public int getUseDuration(final ItemStack stack, final LivingEntity user) {
		return HELD;
	}

	@Override
	public ItemUseAnimation getUseAnimation(final ItemStack stack) {
		// the hands are posed by the mod's own throw, in both views
		return ItemUseAnimation.NONE;
	}

	@Override
	public void onUseTick(final Level level, final LivingEntity user, final ItemStack stack, final int remaining) {
		if (HELD - remaining == READY && level instanceof ServerLevel server) {
			SoundEvent ready = ThrowService.Kind.of(stack).lit() ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.TRIPWIRE_CLICK_ON;
			server.playSound(null, user.getX(), user.getEyeY(), user.getZ(), ready, SoundSource.PLAYERS, 0.8F, 1.6F);
			NoiseService.hear(server, user.position(), CLICK_HEARD);
		}
	}

	@Override
	public boolean releaseUsing(final ItemStack stack, final Level level, final LivingEntity user, final int remaining) {
		int held = HELD - remaining;
		if (!(user instanceof Player player) || held < READY) {
			// the pin goes back in
			return false;
		}
		InteractionHand hand = player.getUsedItemHand();
		player.swing(hand, SwingAnimation.DEFAULT, false);
		if (level instanceof ServerLevel server) {
			boolean lob = player.isCrouching();
			float speed = life.shizune.mistinn.skill.MindPerks.throwSpeed(player, lob ? LOB : Mth.lerp(drawn(held), LEAST, MOST));
			// a lob leaves the hand low and rising a little; a throw where the hunter looks
			float lift = lob ? -8.0F : 0.0F;
			Projectile.spawnProjectileFromRotation(ThrownTool::new, server, stack, player, lift, speed, 1.0F);
			server.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.6F,
				lob ? 0.5F : 0.35F + 0.2F * drawn(held));
			// 省料: now and then the throw costs nothing; spent on the server only, so the count never runs ahead of it
			if (!life.shizune.mistinn.skill.MindPerks.spares(player)) {
				stack.consume(1, player);
			}
		}
		player.getCooldowns().addCooldown(stack, COOLDOWN);
		return true;
	}

	@Override
	public Projectile asProjectile(final Level level, final Position at, final ItemStack stack, final Direction direction) {
		return new ThrownTool(level, at, stack);
	}

	/** How far back the arm is drawn after {@code held} ticks: 0 as the pin comes out, 1 all the way. */
	public static float drawn(final float held) {
		return Mth.clamp((held - READY) / (FULL - READY), 0.0F, 1.0F);
	}

	/** Whether this hunter is holding one ready to throw, its pin out. */
	public static boolean primed(final LivingEntity user) {
		return user.isUsingItem() && user.getUseItem().getItem() instanceof ThrowableToolItem && user.getTicksUsingItem() >= READY;
	}
}

package life.shizune.mistinn.comrade;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** 弒神笛γ in the hands of somebody it was not made for: it cannot be swung to any purpose, and it gives no note. */
public final class GodfellHornItem extends Item {
	public GodfellHornItem(final Properties properties) {
		super(properties);
	}

	@Override
	public float getAttackDamageBonus(final Entity victim, final float damage, final DamageSource source) {
		return -damage;
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		if (player instanceof ServerPlayer hunter) {
			hunter.sendOverlayMessage(Component.translatable("item.mistinn.godfell_horn.mute"));
		}
		return InteractionResult.CONSUME;
	}
}

package life.shizune.mistinn.medical;

import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.IronLimbs;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** 鏽錨義肢: strapped on where a limb was lost ({@link IronLimbs}), a leg before an arm. It can be put on with either hand gone, or both. */
public class IronLimbItem extends TreatmentItem {
	/** 6 s to strap on. */
	public static final int USE_TICKS = 120;

	public IronLimbItem(final Properties properties) {
		super(properties);
	}

	@Override
	public Treatment treatment(final ServerPlayer player, final ItemStack stack) {
		return Treatment.SPLINT;
	}

	@Override
	public @Nullable String refusal(final ServerPlayer player, final ItemStack stack) {
		return IronLimbs.next(player) == null ? "message.mistinn.iron_limb.none" : null;
	}

	@Override
	public int ticks(final ServerPlayer player, final ItemStack stack) {
		return USE_TICKS;
	}

	@Override
	public void finish(final ServerPlayer player, final ItemStack stack, final InteractionHand hand) {
		BodyPart part = IronLimbs.next(player);
		if (part == null) {
			return;
		}
		IronLimbs.fit(player, part);
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), MistinnSounds.REPAIR_STRAP, SoundSource.PLAYERS, 1.0F, 0.75F);
		player.sendSystemMessage(Component.translatable("message.mistinn.iron_limb.done", WoundService.partName(part)), true);
		stack.consume(1, player);
	}
}

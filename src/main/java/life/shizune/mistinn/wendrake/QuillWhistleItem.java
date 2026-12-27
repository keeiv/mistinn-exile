package life.shizune.mistinn.wendrake;

import java.util.Locale;
import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 羽哨: a whistle cut from a wendrake's own quill. Within earshot it comes running; from further it sets out all the same,
 * and what comes back on the wind says which way it is and how many days. Whatever else is within earshot hears it too.
 */
public final class QuillWhistleItem extends Item {
	public static final double EARSHOT = 96.0;
	/** How far it brings what hunts hunters. */
	private static final double CARRIES = 26.0;
	private static final int BETWEEN = 40;
	/** What it does of ground in a day, by and large. */
	private static final double DAY = 2100.0;

	public QuillWhistleItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		if (player.isPassenger() && player.getVehicle() instanceof Wendrake) {
			return InteractionResult.PASS;
		}
		player.getCooldowns().addCooldown(player.getItemInHand(hand), BETWEEN);
		if (player instanceof ServerPlayer hunter) {
			ServerLevel here = hunter.level();
			here.playSound(null, hunter.getX(), hunter.getEyeY(), hunter.getZ(), MistinnSounds.QUILL_WHISTLE, SoundSource.PLAYERS, 3.0F, 0.97F + here.getRandom().nextFloat() * 0.06F);
			NoiseService.hear(here, hunter.position(), CARRIES);
			hunter.sendOverlayMessage(blow(hunter));
		}
		return InteractionResult.SUCCESS;
	}

	/** Blown over one's own while crouched beside it: it is let go. */
	@Override
	public InteractionResult interactLivingEntity(final ItemStack stack, final Player player, final LivingEntity target, final InteractionHand hand) {
		if (player.isSecondaryUseActive() && target instanceof Wendrake self && self.isTamed() && self.isOwnedBy(player)) {
			if (player instanceof ServerPlayer hunter) {
				Bond.release(self, hunter);
			}
			return InteractionResult.SUCCESS;
		}
		return super.interactLivingEntity(stack, player, target, hand);
	}

	/** What comes of a whistle blown here, and what is heard of it. */
	public static MutableComponent blow(final ServerPlayer hunter) {
		Kept kept = Keeping.of(hunter);
		if (kept == null) {
			return Component.translatable("message.mistinn.whistle.none").withStyle(ChatFormatting.GRAY);
		}
		Wendrake self = Keeping.find(hunter);
		if (self != null && self.isDowned()) {
			return self.level() == hunter.level() && self.distanceTo(hunter) < EARSHOT * 4.0
				? Component.translatable("message.mistinn.whistle.down", way(hunter.blockPosition(), self.blockPosition())).withStyle(ChatFormatting.RED)
				: Component.translatable("message.mistinn.whistle.down_far").withStyle(ChatFormatting.RED);
		}
		if (self != null && self.level() == hunter.level() && self.distanceTo(hunter) < EARSHOT && !self.isComing()) {
			if (self.distanceTo(hunter) > 4.0F) {
				self.whistled();
			}
			return Component.translatable("message.mistinn.whistle.heard").withStyle(ChatFormatting.GRAY);
		}
		Keeping.call(hunter);
		if (!kept.at().dimension().equals(hunter.level().dimension())) {
			return Component.translatable("message.mistinn.whistle.beyond").withStyle(ChatFormatting.GRAY);
		}
		BlockPos at = self == null ? kept.at().pos() : self.blockPosition();
		double left = Trail.flat(at, hunter.blockPosition());
		Component from = way(hunter.blockPosition(), at);
		if (left < DAY * 0.4) {
			return Component.translatable("message.mistinn.whistle.near", from).withStyle(ChatFormatting.GRAY);
		}
		int days = Math.max(1, (int) Math.round(left / DAY));
		return Component.translatable(days == 1 ? "message.mistinn.whistle.day" : "message.mistinn.whistle.days", from, days).withStyle(ChatFormatting.GRAY);
	}

	private static Component way(final BlockPos from, final BlockPos to) {
		Vec3 off = Vec3.atCenterOf(to).subtract(Vec3.atCenterOf(from));
		String[] names = {"south", "southwest", "west", "northwest", "north", "northeast", "east", "southeast"};
		int turn = Math.floorMod((int) Math.round(Math.atan2(-off.x, off.z) / (Math.PI / 4.0)), 8);
		return Component.translatable("way.mistinn." + names[turn].toLowerCase(Locale.ROOT));
	}
}

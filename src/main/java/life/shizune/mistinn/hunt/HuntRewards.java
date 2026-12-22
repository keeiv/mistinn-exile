package life.shizune.mistinn.hunt;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.grid.GridService;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * 狩獵報酬: what each hunter takes home from a great beast brought down, besides what it drops where it fell. Every hunter
 * who did a fair share of the work draws {@link #DRAWS} times from the beast's table, each draw weighed by its weight; what
 * they draw goes into their pack (or at their feet, if it is full). They are told its size, and a gold crown when it earns
 * one.
 */
public final class HuntRewards {
	/** How many times each hunter draws. */
	public static final int DRAWS = 3;

	/** What each hunter has dealt a beast, saved with it: whoever wore it down is paid even when it falls another day. */
	public static final Codec<Map<UUID, Float>> SHARES = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.FLOAT);

	/** One line of a beast's table: so many of an item, this often against the others. */
	public record Reward(Item item, int count, int weight) {
	}

	private HuntRewards() {
	}

	/** Pays every hunter whose share of the work reached {@code least}. */
	public static void pay(final ServerLevel level, final GreatBeast beast, final Map<UUID, Float> dealt, final float least) {
		if (life.shizune.mistinn.duel.DuelService.practice(level)) {
			// a beast brought down on the duel ground pays nothing: it was a practice fight
			return;
		}
		List<Reward> table = beast.rewards();
		int total = table.stream().mapToInt(Reward::weight).sum();
		String crown = beast.crown();
		Component size = Component.translatable("message.mistinn.hunt.size", beast.getDisplayName(),
			String.format(java.util.Locale.ROOT, "%.1f", beast.measured()));
		for (Map.Entry<UUID, Float> share : dealt.entrySet()) {
			if (share.getValue() < least || !(level.getEntity(share.getKey()) instanceof ServerPlayer hunter)) {
				continue;
			}
			hunter.sendSystemMessage(Component.translatable("message.mistinn.hunt.done", beast.getDisplayName()).withStyle(ChatFormatting.GOLD));
			hunter.sendSystemMessage(size.copy().withStyle(ChatFormatting.GRAY));
			if (crown != null) {
				hunter.sendSystemMessage(Component.translatable("message.mistinn.hunt.crown." + crown).withStyle(ChatFormatting.YELLOW));
			}
			for (int i = 0; i < DRAWS + beast.mark().draws && total > 0; i++) {
				Reward reward = draw(table, total, hunter.getRandom());
				ItemStack stack = new ItemStack(reward.item(), reward.count());
				hunter.sendSystemMessage(Component.translatable("message.mistinn.hunt.reward", stack.getHoverName(), reward.count())
					.withStyle(ChatFormatting.WHITE));
				GridService.store(hunter, stack);
				if (!stack.isEmpty()) {
					hunter.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
				}
			}
			if (beast.mark() == BeastMark.MISTBITTEN) {
				// what the mist left in it
				ItemStack crystal = new ItemStack(life.shizune.mistinn.registry.HuntItems.MIST_CRYSTAL);
				hunter.sendSystemMessage(Component.translatable("message.mistinn.hunt.reward", crystal.getHoverName(), 1).withStyle(ChatFormatting.LIGHT_PURPLE));
				GridService.store(hunter, crystal);
				if (!crystal.isEmpty()) {
					hunter.drop(crystal, false, net.minecraft.util.Prediction.SERVER_ONLY);
				}
			}
			level.playSound(null, hunter.getX(), hunter.getY(), hunter.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 0.8F);
		}
	}

	private static Reward draw(final List<Reward> table, final int total, final RandomSource random) {
		int roll = random.nextInt(total);
		for (Reward reward : table) {
			roll -= reward.weight();
			if (roll < 0) {
				return reward;
			}
		}
		return table.getLast();
	}
}

package life.shizune.mistinn.hunt;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.grid.GridService;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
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

	/** What is kept for hunters who were dead or away when their beast fell. */
	private static final AttachmentType<Map<UUID, List<ItemStack>>> OWED = AttachmentRegistry.<Map<UUID, List<ItemStack>>>create(Mistinn.id("hunt_owed"), builder -> builder
		.persistent(Codec.unboundedMap(UUIDUtil.STRING_CODEC, ItemStack.CODEC.listOf())));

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
			if (share.getValue() < least) {
				continue;
			}
			List<ItemStack> drawn = new ArrayList<>();
			for (int i = 0; i < DRAWS + beast.mark().draws && total > 0; i++) {
				Reward reward = draw(table, total, level.getRandom());
				drawn.add(new ItemStack(reward.item(), reward.count()));
			}
			if (beast.mark() == BeastMark.MISTBITTEN) {
				// what the mist left in it
				drawn.add(new ItemStack(life.shizune.mistinn.registry.HuntItems.MIST_CRYSTAL));
			}
			drawn.addAll(Rageheart.left(beast));
			ServerPlayer hunter = level.getServer().getPlayerList().getPlayer(share.getKey());
			if (hunter != null) {
				HuntLog.Line was = HuntLog.get(hunter).line(beast.kind());
				HuntLog.brought(hunter, beast, dealt.size() == 1);
				BeastSize.down(hunter, beast.kind());
				Writ.paid(hunter, beast, drawn);
				if (Rageheart.first(was, HuntLog.get(hunter).line(beast.kind()).frenzy())) {
					// enough for a heart of whichever kind is wanting
					drawn.add(new ItemStack(life.shizune.mistinn.registry.HuntItems.CORE_SHARD, Rageheart.SHARDS));
				}
			}
			if (hunter == null || !hunter.isAlive()) {
				owe(level.getServer(), share.getKey(), drawn);
				continue;
			}
			hunter.sendSystemMessage(Component.translatable("message.mistinn.hunt.done", beast.getDisplayName()).withStyle(ChatFormatting.GOLD));
			hunter.sendSystemMessage(size.copy().withStyle(ChatFormatting.GRAY));
			if (crown != null) {
				hunter.sendSystemMessage(Component.translatable("message.mistinn.hunt.crown." + crown).withStyle(ChatFormatting.YELLOW));
			}
			give(hunter, drawn);
		}
	}

	static void give(final ServerPlayer hunter, final List<ItemStack> drawn) {
		for (ItemStack stack : drawn) {
			hunter.sendSystemMessage(Component.translatable("message.mistinn.hunt.reward", stack.getHoverName(), stack.getCount())
				.withStyle(stack.is(life.shizune.mistinn.registry.HuntItems.MIST_CRYSTAL) ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.WHITE));
			GridService.store(hunter, stack);
			if (!stack.isEmpty()) {
				hunter.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
			}
		}
		hunter.level().playSound(null, hunter.getX(), hunter.getY(), hunter.getZ(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8F, 0.8F);
	}

	// ── Owed to those who were not there ──────────────────────────

	public static void register() {
		// once the new body has its pack back: put in any sooner, it would be lost under the one that comes over from the old
		ServerPlayerEvents.AFTER_RESPAWN.register(life.shizune.mistinn.Mistinn.RISEN, (old, hunter, alive) -> settle(hunter));
		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> settle(handler.getPlayer()));
	}

	/** Kept for a hunter who is dead or away when the beast falls. */
	private static void owe(final MinecraftServer server, final UUID hunter, final List<ItemStack> drawn) {
		Map<UUID, List<ItemStack>> owed = new HashMap<>(server.overworld().getAttachedOrElse(OWED, Map.of()));
		List<ItemStack> all = new ArrayList<>(owed.getOrDefault(hunter, List.of()));
		all.addAll(drawn);
		owed.put(hunter, List.copyOf(all));
		server.overworld().setAttached(OWED, Map.copyOf(owed));
	}

	private static void settle(final ServerPlayer hunter) {
		Map<UUID, List<ItemStack>> owed = hunter.level().getServer().overworld().getAttachedOrElse(OWED, Map.of());
		if (!hunter.isAlive() || !owed.containsKey(hunter.getUUID())) {
			return;
		}
		Map<UUID, List<ItemStack>> rest = new HashMap<>(owed);
		List<ItemStack> drawn = rest.remove(hunter.getUUID());
		hunter.level().getServer().overworld().setAttached(OWED, Map.copyOf(rest));
		give(hunter, drawn.stream().map(ItemStack::copy).toList());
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

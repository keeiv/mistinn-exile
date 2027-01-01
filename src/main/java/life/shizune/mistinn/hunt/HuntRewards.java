package life.shizune.mistinn.hunt;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.thorn.Thorncrown;
import life.shizune.mistinn.trial.Boon;
import life.shizune.mistinn.trial.Boons;
import life.shizune.mistinn.trial.Trials;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * 狩獵報酬: what each hunter takes home from a great beast brought down or taken alive, besides what it drops where it fell. Every hunter
 * who did a fair share of the work draws {@link #DRAWS} times from the beast's table, each draw weighed by its weight; what
 * they draw goes into their pack (or at their feet, if it is full). They are told its size, and a gold crown when it earns
 * one.
 */
public final class HuntRewards {
	/** How many times each hunter draws. */
	public static final int DRAWS = 3;

	/** How many fewer of them there are for one taken alive, and how much of its plain hide there is instead. */
	public static final int FEWER = 2;
	public static final int HIDES = 4;

	/** What each hunter has dealt a beast, saved with it: whoever wore it down is paid even when it falls another day. */
	public static final Codec<Map<UUID, Float>> SHARES = Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.FLOAT);

	/** What is kept for hunters who were dead or away when their beast fell. */
	static final AttachmentType<Map<UUID, List<ItemStack>>> OWED = AttachmentRegistry.<Map<UUID, List<ItemStack>>>create(Mistinn.id("hunt_owed"), builder -> builder
		.persistent(Codec.unboundedMap(UUIDUtil.STRING_CODEC, ItemStack.CODEC.listOf())));

	/** And what is still to go into their records. */
	static final AttachmentType<Map<UUID, List<Kill>>> UNTOLD = AttachmentRegistry.<Map<UUID, List<Kill>>>create(Mistinn.id("hunt_untold"), builder -> builder
		.persistent(Codec.unboundedMap(UUIDUtil.STRING_CODEC, Kill.CODEC.listOf())));

	/** One line of a beast's table: so many of an item, this often against the others. */
	public record Reward(Item item, int count, int weight) {
	}

	private HuntRewards() {
	}

	/** Pays every hunter whose share of the work reached {@code least}. */
	public static void pay(final ServerLevel level, final GreatBeast beast, final Map<UUID, Float> dealt, final float least) {
		pay(level, beast, dealt, least, null);
	}

	/** The same, unless it was the thorncrown that finished it, the last of these: then that has what they would have had. */
	public static void pay(final ServerLevel level, final GreatBeast beast, final Map<UUID, Float> dealt, final float least, final @Nullable Entity by) {
		if (life.shizune.mistinn.duel.DuelService.practice(level)) {
			// a beast brought down on the duel ground pays nothing: it was a practice fight
			return;
		}
		if (beast instanceof Firstborn firstborn) {
			// one keepsake each, without counting an extra species towards the ordinary crowns
			for (Map.Entry<UUID, Float> share : dealt.entrySet()) {
				if (share.getValue() >= least && firstborn.signed(share.getKey())) {
					if (beast instanceof Thorncrown) {
						ThornSpoils.gives(level, share.getKey());
					}
					List<ItemStack> gift = List.of(new ItemStack(firstborn.keepsake()));
					ServerPlayer hunter = level.getServer().getPlayerList().getPlayer(share.getKey());
					if (hunter == null || !hunter.isAlive()) {
						keep(level.getServer(), OWED, share.getKey(), gift);
					} else {
						hunter.sendSystemMessage(Component.translatable("message.mistinn." + beast.kind() + ".farewell").withStyle(ChatFormatting.GOLD));
						give(hunter, gift);
					}
				}
			}
			return;
		}
		List<Reward> table = beast.rewards();
		if (table.isEmpty()) {
			// one that is only ever met on the duel ground has nothing about it to give
			return;
		}
		int total = table.stream().mapToInt(Reward::weight).sum();
		String crown = beast.crown();
		Component size = Component.translatable("message.mistinn.hunt.size", beast.getDisplayName(),
			String.format(java.util.Locale.ROOT, "%.1f", beast.measured()));
		boolean caught = Capture.taken(beast);
		int hunters = (int) dealt.values().stream().filter(share -> share >= least).count();
		BeastSize.over(level, beast);
		for (Map.Entry<UUID, Float> share : dealt.entrySet()) {
			if (share.getValue() < least) {
				continue;
			}
			List<ItemStack> drawn = new ArrayList<>();
			ServerPlayer hunter = level.getServer().getPlayerList().getPlayer(share.getKey());
			// 多帶一份: one more for whoever has brought home enough of them
			int draws = DRAWS - (caught ? FEWER : 0) + beast.mark().draws + (hunter != null && Boons.has(hunter, Boon.GOOD_HAUL) ? 1 : 0);
			for (int i = 0; i < draws && total > 0; i++) {
				Reward reward = draw(table, total, level.getRandom());
				drawn.add(new ItemStack(reward.item(), reward.count()));
			}
			if (caught) {
				// the first line of every table is the hide it is known by
				drawn.add(new ItemStack(table.getFirst().item(), HIDES));
			}
			if (beast.mark() == BeastMark.MISTBITTEN) {
				// what the mist left in it
				drawn.add(new ItemStack(life.shizune.mistinn.registry.HuntItems.MIST_CRYSTAL));
			}
			drawn.addAll(Rageheart.left(beast));
			Kill kill = Kill.of(beast, share.getKey(), hunters);
			if (by instanceof Thorncrown thief) {
				ThornSpoils.takes(level.getServer(), share.getKey(), drawn, kill);
				thief.errand().robs();
				thief.errand().shows(drawn);
				if (hunter != null) {
					hunter.sendSystemMessage(Component.translatable("message.mistinn.thorncrown.robbed", beast.getDisplayName()).withStyle(ChatFormatting.RED));
				}
				continue;
			}
			if (hunter == null) {
				keep(level.getServer(), UNTOLD, share.getKey(), List.of(kill));
			} else {
				told(hunter, kill, drawn);
			}
			if (hunter == null || !hunter.isAlive()) {
				keep(level.getServer(), OWED, share.getKey(), drawn);
				continue;
			}
			hunter.sendSystemMessage(done(caught, beast.getDisplayName()));
			hunter.sendSystemMessage(size.copy().withStyle(ChatFormatting.GRAY));
			if (crown != null) {
				hunter.sendSystemMessage(Component.translatable("message.mistinn.hunt.crown." + crown).withStyle(ChatFormatting.YELLOW));
			}
			give(hunter, drawn);
		}
	}

	private static Component done(final boolean caught, final Component name) {
		return Component.translatable(caught ? "message.mistinn.hunt.caught" : "message.mistinn.hunt.done", name).withStyle(ChatFormatting.GOLD);
	}

	/** Puts one brought down into a hunter's records, with what it pays them for that. */
	private static void told(final ServerPlayer hunter, final Kill kill, final List<ItemStack> drawn) {
		int was = HuntLog.get(hunter).line(kill.kind()).frenzy();
		HuntLog.brought(hunter, kill);
		Trials.hunted(hunter, kill.kind(), kill.size(), kill.frenzy());
		BeastSize.down(hunter, kill.kind());
		kill.writ().ifPresent(week -> Writ.paid(hunter, week, drawn));
		int firsts = Rageheart.firsts(was, HuntLog.get(hunter).line(kill.kind()).frenzy());
		if (firsts > 0) {
			// enough for a heart of whichever kind is wanting, for each
			drawn.add(new ItemStack(life.shizune.mistinn.registry.HuntItems.CORE_SHARD, firsts * Rageheart.SHARDS));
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
	static <T> void keep(final MinecraftServer server, final AttachmentType<Map<UUID, List<T>>> where, final UUID hunter, final List<T> more) {
		Map<UUID, List<T>> kept = new HashMap<>(server.overworld().getAttachedOrElse(where, Map.of()));
		List<T> all = new ArrayList<>(kept.getOrDefault(hunter, List.of()));
		all.addAll(more);
		kept.put(hunter, List.copyOf(all));
		server.overworld().setAttached(where, Map.copyOf(kept));
	}

	/** Takes what is kept there for this hunter, leaving nothing. */
	static <T> List<T> taken(final MinecraftServer server, final UUID hunter, final AttachmentType<Map<UUID, List<T>>> where) {
		Map<UUID, List<T>> kept = new HashMap<>(server.overworld().getAttachedOrElse(where, Map.of()));
		List<T> theirs = kept.remove(hunter);
		if (theirs == null) {
			return List.of();
		}
		server.overworld().setAttached(where, Map.copyOf(kept));
		return theirs;
	}

	/** Gives a hunter who is back all that is kept for them. */
	public static void settle(final ServerPlayer hunter) {
		if (!hunter.isAlive()) {
			return;
		}
		List<ItemStack> drawn = new ArrayList<>(taken(hunter.level().getServer(), hunter.getUUID(), OWED).stream().map(ItemStack::copy).toList());
		for (Kill kill : taken(hunter.level().getServer(), hunter.getUUID(), UNTOLD)) {
			hunter.sendSystemMessage(done(kill.caught(), Frenzy.name(kill.frenzy(), kill.name())));
			told(hunter, kill, drawn);
		}
		if (!drawn.isEmpty()) {
			give(hunter, drawn);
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

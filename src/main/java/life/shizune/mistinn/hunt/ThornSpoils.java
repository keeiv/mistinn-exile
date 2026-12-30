package life.shizune.mistinn.hunt;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.thorn.Thorncrown;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * What the thorncrown has carried off: a beast that dies by it pays it, and not whoever had been wearing it down. It keeps
 * all of that, with the kill itself, until it is made to let go of it; then it is theirs as if they had just brought it home.
 */
public final class ThornSpoils {
	private static final AttachmentType<Map<UUID, List<ItemStack>>> TAKEN = AttachmentRegistry.<Map<UUID, List<ItemStack>>>create(Mistinn.id("thorn_taken"), builder -> builder
		.persistent(Codec.unboundedMap(UUIDUtil.STRING_CODEC, ItemStack.CODEC.listOf())));
	private static final AttachmentType<Map<UUID, List<Kill>>> KILLS = AttachmentRegistry.<Map<UUID, List<Kill>>>create(Mistinn.id("thorn_kills"), builder -> builder
		.persistent(Codec.unboundedMap(UUIDUtil.STRING_CODEC, Kill.CODEC.listOf())));

	private ThornSpoils() {
	}

	public static void register() {
		ServerLivingEntityEvents.ALLOW_DEATH.register((dies, source, amount) -> {
			if (dies instanceof GreatBeast && source.getEntity() instanceof Thorncrown) {
				// what there was to learn from it goes the same way
				dies.skipDropExperience();
			}
			return true;
		});
	}

	/** It has what this hunter would have had for a beast. */
	static void takes(final MinecraftServer server, final UUID hunter, final List<ItemStack> drawn, final Kill kill) {
		HuntRewards.keep(server, TAKEN, hunter, drawn);
		HuntRewards.keep(server, KILLS, hunter, List.of(kill));
	}

	/** What it has of this hunter's. */
	public static List<ItemStack> held(final ServerPlayer hunter) {
		return hunter.level().getServer().overworld().getAttachedOrElse(TAKEN, Map.of()).getOrDefault(hunter.getUUID(), List.of());
	}

	/** It has let go of all it had of this hunter's: they have it now, or once they are here to have it. */
	static void gives(final ServerLevel level, final UUID hunter) {
		MinecraftServer server = level.getServer();
		List<ItemStack> drawn = HuntRewards.taken(server, hunter, TAKEN);
		List<Kill> kills = HuntRewards.taken(server, hunter, KILLS);
		if (drawn.isEmpty() && kills.isEmpty()) {
			return;
		}
		HuntRewards.keep(server, HuntRewards.OWED, hunter, drawn);
		HuntRewards.keep(server, HuntRewards.UNTOLD, hunter, kills);
		ServerPlayer here = server.getPlayerList().getPlayer(hunter);
		if (here != null) {
			here.sendSystemMessage(Component.translatable("message.mistinn.thorncrown.returned").withStyle(ChatFormatting.GOLD));
			HuntRewards.settle(here);
		}
	}
}

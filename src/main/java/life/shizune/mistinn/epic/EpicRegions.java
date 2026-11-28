package life.shizune.mistinn.epic;

import com.mojang.serialization.Codec;
import java.util.EnumSet;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.udasru.UdasruMap;
import life.shizune.mistinn.udasru.UdasruRegion;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/**
 * The land's names, as a hunter first comes into each part of it: the name large across the middle of the screen and a
 * line under it, and a far bell, as the old songs of a wide land do it. Each once for each hunter (kept with them); none
 * while still in the fog, where the epic's own card shows the land. A tower rung says its name the same way.
 */
public final class EpicRegions {
	/** How often a hunter's ground is looked at. */
	public static final int EVERY = 20;
	/** The parts of the land that have a name to show: not the sea, the shore and the fog, the rivers, or the capital (it has its card). */
	public static final Set<UdasruRegion> NAMED = EnumSet.of(UdasruRegion.ANCHOR_HILLS, UdasruRegion.BELL_PLAINS, UdasruRegion.SALT_FLATS,
		UdasruRegion.SALT_MARSH, UdasruRegion.OLD_WOODS, UdasruRegion.FROST_RIDGE, UdasruRegion.RUST_WASTES, UdasruRegion.CRYSTAL_HIGHLAND,
		UdasruRegion.LAKE, UdasruRegion.BELL_BAY);

	/** The parts of the land a hunter has come into, a bit each. */
	public static final AttachmentType<Integer> SEEN = AttachmentRegistry.<Integer>builder()
		.persistent(Codec.INT)
		.copyOnDeath()
		.buildAndRegister(Mistinn.id("epic_regions_seen"));

	private EpicRegions() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % EVERY == 11 && EpicService.active(server)) {
				look(server);
			}
		});
	}

	/** Looks at where each hunter stands: a part of the land not yet come into shows its name. */
	public static void look(final MinecraftServer server) {
		EpicStep at = EpicService.state(server).at();
		if (at == EpicStep.WAKE || at == EpicStep.FOG_WALL) {
			return;
		}
		for (ServerPlayer player : server.overworld().players()) {
			if (!player.isAlive() || player.isSpectator()) {
				continue;
			}
			UdasruRegion region = UdasruRegion.byId(UdasruMap.get().region(player.getX(), player.getZ()));
			int bit = 1 << region.ordinal();
			int seen = player.getAttachedOrElse(SEEN, 0);
			if (!NAMED.contains(region) || (seen & bit) != 0) {
				continue;
			}
			player.setAttached(SEEN, seen | bit);
			show(player, Component.translatable("biome.mistinn.udasru_" + region.name), Component.translatable("epic.mistinn.region." + region.name));
		}
	}

	/** Whether this hunter has walked into every named region of Udasru. */
	public static boolean walkedAll(final ServerPlayer player) {
		int seen = player.getAttachedOrElse(SEEN, 0);
		for (UdasruRegion region : NAMED) {
			if ((seen & 1 << region.ordinal()) == 0) {
				return false;
			}
		}
		return true;
	}

	/** A tower rung: its name across the screen, and what its bell did. */
	public static void towerRung(final ServerPlayer player, final String tower) {
		show(player, Component.translatable("epic.mistinn.map.tower", Component.translatable("epic.mistinn.tower." + tower)).withStyle(ChatFormatting.GOLD),
			Component.translatable("epic.mistinn.tower_title"));
	}

	private static void show(final ServerPlayer player, final Component title, final Component under) {
		player.connection.send(new ClientboundSetTitlesAnimationPacket(20, 70, 30));
		player.connection.send(new ClientboundSetSubtitleTextPacket(under.copy().withStyle(ChatFormatting.GRAY)));
		player.connection.send(new ClientboundSetTitleTextPacket(title));
		player.level().playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.AMBIENT, 0.5F, 1.4F);
	}
}

package life.shizune.mistinn.hunt;

import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;

/**
 * How big a beast is born, and how big the ones are that hunters set out after. The size found for a hunter is kept until
 * they bring one of its kind down: gone home from or fallen to, the next is as big, so nobody can leave and come back for a
 * better one.
 */
public final class BeastSize {
	/** One in this many is a giant or a runt outright; with those born so by themselves, about one in fourteen earns a crown. */
	private static final int OUTRIGHT = 30;
	/** With a watchtower at home, one in this many of the rest is made one as well: twice as many in all. */
	public static final int WATCHED = 14;

	private static final AttachmentType<Map<String, Float>> FOUND = AttachmentRegistry.<Map<String, Float>>create(Mistinn.id("sizes_found"), builder -> builder
		.persistent(Codec.unboundedMap(Codec.STRING, Codec.FLOAT))
		.copyOnDeath());

	/** On a beast called for a hunter: who they are. */
	private static final AttachmentType<UUID> CALLER = AttachmentRegistry.create(Mistinn.id("sized_for"), builder -> builder.persistent(UUIDUtil.STRING_CODEC));

	private BeastSize() {
	}

	/** Most are near the middle; one in many is a giant or a runt. */
	static float roll(final RandomSource random) {
		if (random.nextInt(OUTRIGHT) == 0) {
			return crowned(random, random.nextBoolean());
		}
		return GreatBeast.SMALLEST + (GreatBeast.LARGEST - GreatBeast.SMALLEST) * (random.nextFloat() + random.nextFloat()) * 0.5F;
	}

	private static float crowned(final RandomSource random, final boolean large) {
		return large ? GreatBeast.GOLD_LARGE + random.nextFloat() * (GreatBeast.LARGEST - GreatBeast.GOLD_LARGE)
			: GreatBeast.SMALLEST + random.nextFloat() * (GreatBeast.GOLD_SMALL - GreatBeast.SMALLEST);
	}

	/** Settles how big the beast just found for this hunter is, with a watchtower this far built where they set out from, and has the tower tell them. */
	public static void settle(final GreatBeast beast, final ServerPlayer hunter, final int tower) {
		beast.setAttached(CALLER, hunter.getUUID());
		Map<String, Float> found = hunter.getAttachedOrElse(FOUND, Map.of());
		Float kept = found.get(beast.kind());
		if (kept != null) {
			beast.setSize(kept);
		} else {
			RandomSource random = beast.getRandom();
			if (tower >= 2 && beast.crown() == null && random.nextInt(WATCHED) == 0) {
				beast.setSize(crowned(random, random.nextBoolean()));
			}
			if (tower >= 3 && beast.crown() != null) {
				beast.setSize(crowned(random, wanted(HuntLog.get(hunter).line(beast.kind()), beast.size() >= GreatBeast.GOLD_LARGE)));
			}
			Map<String, Float> next = new HashMap<>(found);
			next.put(beast.kind(), beast.size());
			hunter.setAttached(FOUND, Map.copyOf(next));
		}
		if (tower >= 1) {
			String crown = beast.crown();
			hunter.sendSystemMessage(Component.translatable("message.mistinn.tower." + (crown == null ? "plain" : crown)).withStyle(crown == null ? ChatFormatting.GRAY : ChatFormatting.YELLOW));
		}
	}

	/** Which end a crowned one is of: the one this hunter has no crown of yet, or as it was born if they have both or neither. */
	private static boolean wanted(final HuntLog.Line line, final boolean large) {
		return line.crownedLarge() == line.crownedSmall() ? large : line.crownedSmall();
	}

	/** A beast is down, by whoever: the hunter it was called for has met it, and it is not kept for them to call again. */
	static void over(final ServerLevel level, final GreatBeast beast) {
		UUID caller = beast.getAttached(CALLER);
		ServerPlayer hunter = caller == null ? null : level.getServer().getPlayerList().getPlayer(caller);
		if (hunter != null) {
			down(hunter, beast.kind());
		}
	}

	/** One of this kind is down by this hunter: the next will be as it comes. */
	static void down(final ServerPlayer hunter, final String kind) {
		Map<String, Float> found = hunter.getAttachedOrElse(FOUND, Map.of());
		if (found.containsKey(kind)) {
			Map<String, Float> next = new HashMap<>(found);
			next.remove(kind);
			hunter.setAttached(FOUND, Map.copyOf(next));
		}
	}
}

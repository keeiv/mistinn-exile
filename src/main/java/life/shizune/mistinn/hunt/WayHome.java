package life.shizune.mistinn.hunt;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.terra.HomesteadTravel;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * What a hunter out on a {@link HuntTrip} has coming to them if the game stops, or they drop out of it, before the end: the
 * place they set out from, whether they have left it, the salt of a hunt that has not begun, and what is in the pot between
 * two of a run. Kept with the hunter and not through death, it is made good the next time they come in.
 */
public record WayHome(Vec3 from, boolean out, int salt, int pot) {
	private static final Codec<WayHome> CODEC = RecordCodecBuilder.create(i -> i.group(
		Vec3.CODEC.fieldOf("from").forGetter(WayHome::from),
		Codec.BOOL.fieldOf("out").forGetter(WayHome::out),
		Codec.INT.optionalFieldOf("salt", 0).forGetter(WayHome::salt),
		Codec.INT.optionalFieldOf("pot", 0).forGetter(WayHome::pot)
	).apply(i, WayHome::new));
	public static final AttachmentType<WayHome> KEPT = AttachmentRegistry.create(Mistinn.id("hunt_way_home"), builder -> builder.persistent(CODEC));

	static void register() {
		// not as they join, when they are not yet in any world to be moved from
		ServerTickEvents.END_SERVER_TICK.register(server -> List.copyOf(server.getPlayerList().getPlayers()).forEach(WayHome::settle));
	}

	void keep(final ServerPlayer hunter) {
		hunter.setAttached(KEPT, this);
	}

	static void forget(final ServerPlayer hunter) {
		hunter.removeAttached(KEPT);
	}

	/** Makes good what a hunter who is on no hunt any more has coming: home first, then what is theirs. */
	public static void settle(final ServerPlayer hunter) {
		WayHome kept = hunter.getAttached(KEPT);
		if (kept == null || HuntTrip.on(hunter) || !hunter.isAlive() || hunter.hasDisconnected()) {
			return;
		}
		forget(hunter);
		if (kept.out) {
			HomesteadTravel.carry(hunter, hunter.level().getServer().overworld(), kept.from);
			hunter.sendSystemMessage(Component.translatable("message.mistinn.departure.brought_back").withStyle(ChatFormatting.GRAY));
		}
		if (kept.salt > 0) {
			SaltService.share(hunter, kept.salt);
			hunter.sendSystemMessage(Component.translatable("message.mistinn.departure.refunded", kept.salt).withStyle(ChatFormatting.GRAY));
		}
		HuntTrip.pay(hunter, kept.pot);
	}
}

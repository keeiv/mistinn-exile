package life.shizune.mistinn.gear;

import com.mojang.serialization.Codec;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnSounds;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 夜視儀: cheap goggles worn where a mask is worn, a little armour for the face. With an empty hand and nothing in reach
 * to use, the hunter reaches up and flicks them on, or off: while they are on the world goes dim but stays readable, and
 * every creature in sight stands out white. They stay on as long as the hunter likes; only blows to the face wear them.
 */
public final class NightVision {
	/** What the worn mask is told as while the goggles are worn and off, and while they are on (the lenses lit). */
	public static final int WORN = 65;
	public static final int WORN_LIT = 66;
	/** The face armour they give, and how many blows to the face they take. */
	public static final int ARMOR = 2;
	public static final int DURABILITY = 160;
	/** The fewest ticks between two flicks, so a held button does not flick them back and forth. */
	private static final int REST = 10;

	/** Whether this hunter has them switched on (only the hunter needs to know: the others see the lit lenses). */
	public static final AttachmentType<Boolean> ON = AttachmentRegistry.<Boolean>builder()
		.persistent(Codec.BOOL)
		.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.targetOnly())
		.buildAndRegister(Mistinn.id("night_vision_on"));
	/** When they were last flicked (game time), not saved. */
	private static final AttachmentType<Long> FLICKED = AttachmentRegistry.<Long>builder()
		.buildAndRegister(Mistinn.id("night_vision_flicked"));

	private NightVision() {
	}

	/**
	 * Loads the class, and with it registers its attachments, as the mod starts: a synced attachment registered only once
	 * someone has joined is never offered to that connection, so the hunter would not be told the goggles are on.
	 */
	public static void register() {
		java.util.Objects.requireNonNull(ON);
		java.util.Objects.requireNonNull(FLICKED);
	}

	public static boolean is(final ItemStack stack) {
		return stack.is(MistinnItems.NIGHT_VISION);
	}

	/** Whether this hunter wears them, switched on. */
	public static boolean on(final Player player) {
		return player.getAttachedOrElse(ON, false);
	}

	/** The hunter touched them: on if they were off, off if they were on. Returns whether they flicked. */
	public static boolean flick(final ServerPlayer player) {
		if (!player.isAlive() || player.isSpectator() || !is(GridService.get(player).mask())) {
			return false;
		}
		long now = player.level().getGameTime();
		if (now - player.getAttachedOrElse(FLICKED, Long.MIN_VALUE / 2) < REST) {
			return false;
		}
		player.setAttached(FLICKED, now);
		boolean on = !on(player);
		if (on) {
			player.setAttached(ON, true);
		} else {
			player.removeAttached(ON);
		}
		GridService.showWorn(player, GridService.get(player));
		// the hand comes up to them, seen by all, and the switch and the tube are heard nearby
		Detector.ReachPayload reach = new Detector.ReachPayload(player.getId());
		ServerPlayNetworking.send(player, reach);
		for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
			if (watcher != player) {
				ServerPlayNetworking.send(watcher, reach);
			}
		}
		player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), on ? MistinnSounds.NIGHT_VISION_ON : MistinnSounds.NIGHT_VISION_OFF,
			SoundSource.PLAYERS, 0.8F, 0.97F + player.getRandom().nextFloat() * 0.06F);
		return true;
	}

	/** What the worn mask is told as for goggles in the mask's place; switched off (and forgotten) once they are not. */
	public static int worn(final ServerPlayer player, final ItemStack mask) {
		if (!is(mask)) {
			if (on(player)) {
				player.removeAttached(ON);
			}
			return -1;
		}
		return on(player) ? WORN_LIT : WORN;
	}
}

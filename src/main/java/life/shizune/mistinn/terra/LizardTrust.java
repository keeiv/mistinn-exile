package life.shizune.mistinn.terra;

import com.mojang.serialization.Codec;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.server.level.ServerPlayer;

/**
 * 晶蜥的信任: a crystal lizard takes grit from a hunter's hand one time in {@link CrystalLizard#tameOdds}, and each that
 * refuses leaves the grit's scent on them, so the next is likelier to take it. With the usual odds the third always does.
 */
public final class LizardTrust {
	/** How many have refused this hunter since one last kept with them; saved, and kept through death. */
	private static final AttachmentType<Integer> REFUSED = AttachmentRegistry.<Integer>create(Mistinn.id("lizard_refused"), builder -> builder
		.persistent(Codec.INT)
		.copyOnDeath());

	private LizardTrust() {
	}

	/** Loads the class, so what is kept is known before anyone joins. */
	public static void init() {
	}

	/** Whether a lizard takes the grit this hunter offers now; a refusal is remembered, and forgotten once one takes it. */
	public static boolean takes(final CrystalLizard lizard, final ServerPlayer hunter) {
		int refused = hunter.getAttachedOrElse(REFUSED, 0);
		if (lizard.getRandom().nextInt(Math.max(1, CrystalLizard.tameOdds)) <= refused) {
			hunter.removeAttached(REFUSED);
			return true;
		}
		hunter.setAttached(REFUSED, refused + 1);
		return false;
	}
}

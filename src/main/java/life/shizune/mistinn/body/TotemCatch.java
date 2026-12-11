package life.shizune.mistinn.body;

import net.minecraft.server.level.ServerPlayer;

/**
 * A totem catching a hunter's killing blow. Vanilla's totem only sets health; the hunter's body is what decides life
 * here, so the parts the blow destroyed come back to {@link BodyService#TOTEM_REVIVE} as well. That happens the moment
 * the totem is used: left for the end of the tick, the body was still dead when the totem's own regeneration mended it
 * at the start of the hunter's next tick, and the hunter died with the totem spent. The end of the tick still catches
 * a body found dead in a living hunter, as before.
 */
public final class TotemCatch {
	private TotemCatch() {
	}

	/** A totem has just caught a killing blow on this player: a dead body comes back now, if bringing it back saves it. */
	public static void caught(final ServerPlayer player) {
		if (!BodyService.applies(player)) {
			return;
		}
		Body body = BodyService.get(player);
		Body revived = revived(body);
		// a body a lost limb still holds dead is left to the end of the tick, as before
		if (body.lethal() && !revived.lethal()) {
			BodyService.set(player, revived);
		}
	}

	/** The body with each destroyed part brought back to the totem's measure. */
	public static Body revived(final Body body) {
		Body revived = body;
		for (BodyPart part : BodyPart.values()) {
			if (revived.destroyed(part)) {
				revived = revived.with(part, BodyService.TOTEM_REVIVE);
			}
		}
		return revived;
	}
}

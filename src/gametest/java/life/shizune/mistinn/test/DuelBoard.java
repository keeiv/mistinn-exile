package life.shizune.mistinn.test;

import life.shizune.mistinn.client.duel.DuelClient;
import life.shizune.mistinn.client.duel.DuelLoadoutStore;
import life.shizune.mistinn.client.duel.DuelSelectScreen;
import life.shizune.mistinn.duel.DuelLoadout;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** The hunt board, for a test: nobody is asked, the list is simply turned to the hunter once they are free in the village. */
final class DuelBoard {
	/** How many openings this run has armed the hunter for. */
	private static int armed;
	private DuelBoard() {
	}

	/** Waits until the hunter is in the village with nothing asked of them, and has the list up; a list already up is left as it is. */
	static void list(final ClientGameTestContext context) {
		if (context.computeOnClient(mc -> mc.gui.screen() instanceof DuelSelectScreen)) {
			return;
		}
		context.waitFor(mc -> mc.player != null && mc.gui.screen() == null
			&& mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase() == DuelService.SELECT
			&& mc.player.hasAttached(DuelService.STATE), 600);
		context.runOnClient(DuelClient::list);
		context.waitForScreen(DuelSelectScreen.class);
	}

	/** Each opening filmed has another branch in the hunter's hand, all six in turn. */
	static void arm(final ClientGameTestContext context) {
		WeaponStyle style = WeaponStyle.values()[armed++ % WeaponStyle.values().length];
		context.runOnClient(mc -> DuelLoadoutStore.get().choose(DuelLoadout.Slot.BLADE, "mistinn:iron_" + style.id));
	}
}

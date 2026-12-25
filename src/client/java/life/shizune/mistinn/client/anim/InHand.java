package life.shizune.mistinn.client.anim;

import life.shizune.mistinn.client.combat.ParryClient;
import life.shizune.mistinn.client.flow.FlowClient;
import life.shizune.mistinn.client.gear.HungLayer;
import life.shizune.mistinn.client.medical.TreatmentClient;
import life.shizune.mistinn.client.move.EarlyPress;
import life.shizune.mistinn.client.move.RollClient;
import life.shizune.mistinn.enemy.ExecutionService;
import life.shizune.mistinn.gear.DrawTimes;
import life.shizune.mistinn.gear.Hung;
import life.shizune.mistinn.gear.Hung.Place;
import life.shizune.mistinn.gear.HungService;
import life.shizune.mistinn.path.Floored;
import life.shizune.mistinn.team.DownService;
import life.shizune.mistinn.weapon.ShieldHand;
import life.shizune.mistinn.weapon.WeaponStyle;
import life.shizune.mistinn.weapon.Weapons;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * 手上的東西: what the hunter at this screen has in the hand, and when it may be used. A key for another slot first has what is held hung up in its
 * place, and only then takes out what is in that slot; nothing is swung, raised or used until it is out and held true. {@link DrawPose} shows it.
 *
 * <p>Nothing here can hold the hands for good: every wait has an end, and whatever else changes what is held (the pack, the server, a fall, a death)
 * ends it there and then.
 */
public final class InHand {
	/** The longest a blow or a move under way is waited for before the weapon is hung up all the same, in ticks. */
	private static final int PATIENCE = 30;

	/** The slot asked for while what is held is still being hung up, or -1. */
	private static int wanted = -1;
	/** From -1, the hand setting out, by 0, where it has the grip, to 1, held true. */
	private static float drawn = 1.0F;
	private static @Nullable Place place;
	private static int waited;
	/** Whether others have been told that what is held is being hung up. */
	private static boolean told;
	private static int slot = -1;
	private static @Nullable Item item;
	private static @Nullable LocalPlayer whose;

	private InHand() {
	}

	/** A key or the wheel asks for a slot. */
	public static void choose(final Inventory inventory, final int to) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || inventory != player.getInventory() || !careful(player)) {
			forget();
			inventory.setSelectedSlot(to);
			return;
		}
		int from = inventory.getSelectedSlot();
		if (to == from) {
			// thought better of it: it comes out again from wherever it had got to
			if (wanted >= 0) {
				wanted = -1;
				tell(false);
			}
			return;
		}
		if (hangs(player) == null) {
			take(player, to);
			return;
		}
		if (wanted < 0) {
			place = hangs(player);
			waited = 0;
			told = false;
			if (drawn <= 0.0F) {
				// the hand has not even got to it
				take(player, to);
				return;
			}
		}
		wanted = to;
	}

	/** The slot the hunter has asked for, for the hotbar to show and the wheel to go on from; what is in the hand if they have asked for none. */
	public static int chosen(final int selected) {
		return wanted >= 0 ? wanted : selected;
	}

	/** Whether what is held is on its way to its place now, and not only about to be once a blow has ended. */
	public static boolean hanging() {
		return wanted >= 0 && told;
	}

	/** Whether something else has been asked for, and what is held is on its way out of the hand or waiting to be. */
	public static boolean leaving() {
		return wanted >= 0;
	}

	/** Whether what is in the hand cannot be used yet, or no more. */
	public static boolean busy() {
		return wanted >= 0 || drawn < 1.0F;
	}

	/** What becomes of a move asked for now: kept while the weapon is on its way out, lost while it goes back. Null when nothing stands in its way. */
	public static EarlyPress.@Nullable Answer answer() {
		return !busy() ? null : wanted < 0 ? EarlyPress.Answer.LATER : EarlyPress.Answer.SPENT;
	}

	/** Whether the use key is for what is in the hand and has to wait for it, the other hand with it: held down, it is answered as soon as it can be. */
	public static boolean keepsUse(final Player player) {
		ItemStack held = player.getMainHandItem();
		return busy() && held.getUseDuration(player) > 0 && WeaponStyle.of(held) != WeaponStyle.DRAW && !(WeaponStyle.of(held) != null && ShieldHand.takesUse(player));
	}

	public static void tick(final Minecraft mc) {
		LocalPlayer player = mc.player;
		if (player == null || player != whose) {
			forget();
			whose = player;
			return;
		}
		if (mc.isPaused()) {
			return;
		}
		if (wanted < 0) {
			// a tick after the slot has changed: nobody sees the old one taken out again in between
			tell(false);
		}
		int selected = player.getInventory().getSelectedSlot();
		ItemStack held = player.getMainHandItem();
		if (selected != slot || held.getItem() != item) {
			// changed by something other than the keys: the server, the pack, a drop, the last of a stack
			if (wanted >= 0) {
				int to = wanted;
				forget();
				take(player, to);
				return;
			}
			forget();
			slot = selected;
			item = held.getItem();
		}
		if (!careful(player)) {
			if (wanted >= 0) {
				take(player, wanted);
			}
			drawn = 1.0F;
			return;
		}
		Place now = place;
		if (now == null) {
			return;
		}
		DrawTimes times = DrawTimes.of(player, held, now);
		if (wanted < 0) {
			drawn = Math.min(1.0F, drawn + 1.0F / (drawn < 0.0F ? times.reach() : times.out()));
			return;
		}
		if (atWork(player) && ++waited < PATIENCE) {
			return;
		}
		if (!told) {
			tell(true);
		}
		drawn = Math.max(0.0F, drawn - 1.0F / times.away());
		if (drawn <= 0.0F) {
			take(player, wanted);
		}
	}

	/** What is in that slot is taken: at once if it is no weapon, else the hand goes for it. */
	private static void take(final LocalPlayer player, final int to) {
		wanted = -1;
		player.getInventory().setSelectedSlot(to);
		slot = to;
		item = player.getMainHandItem().getItem();
		place = hangs(player);
		drawn = place == null || !careful(player) ? 1.0F : -1.0F;
	}

	/** Everything as it is: nothing is hung up or taken out any more. */
	public static void forget() {
		tell(false);
		wanted = -1;
		drawn = 1.0F;
		place = null;
		slot = -1;
		item = null;
	}

	private static void tell(final boolean on) {
		if (told == on) {
			return;
		}
		told = on;
		if (Minecraft.getInstance().getConnection() != null && ClientPlayNetworking.canSend(HungService.StowPayload.TYPE)) {
			ClientPlayNetworking.send(new HungService.StowPayload(on));
		}
	}

	/** Where what is in the hand hangs when it is not, or null for what stays in a pocket, or for a tool in the hand of one who only builds. */
	private static @Nullable Place hangs(final LocalPlayer player) {
		Hung hung = HungLayer.hung(player);
		return hung.held() < 0 || player.hasInfiniteMaterials() && Weapons.profile(player.getMainHandItem()) == null ? null : Place.values()[hung.held()];
	}

	/** Whether weapons are taken out and hung up one after the other now: not by hands that have hold of something else, or a body that is not on its feet. */
	private static boolean careful(final LocalPlayer player) {
		if (player.isSpectator() || !player.isAlive() || Grasp.holding(player) > 0.5F) {
			return false;
		}
		Pose pose = player.getPose();
		return (pose == Pose.STANDING || pose == Pose.CROUCHING) && !DownService.isDown(player) && !Floored.bound(player) && !ExecutionService.gripped(player)
			&& TreatmentClient.sample(player.getId()) == null;
	}

	/** Whether the weapon in the hand is at work: a blow is ended before it is hung up. */
	private static boolean atWork(final LocalPlayer player) {
		return player.isSwinging() && Weapons.profile(player.getMainHandItem()) != null || HeavyClient.sample(player, 1.0F) != null
			|| ParryClient.sample(player.getId()) != null || FlowClient.holds() || RollClient.busy();
	}
}

package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.client.duel.DuelClient;
import life.shizune.mistinn.client.duel.DuelCutsceneScreen;
import life.shizune.mistinn.client.duel.DuelLoadoutScreen;
import life.shizune.mistinn.client.duel.DuelLoadoutStore;
import life.shizune.mistinn.client.duel.DuelSelectScreen;
import life.shizune.mistinn.duel.DuelGround;
import life.shizune.mistinn.duel.DuelKit;
import life.shizune.mistinn.duel.DuelLoadout;
import life.shizune.mistinn.duel.DuelService;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.grid.Placed;
import life.shizune.mistinn.grid.QuickUse;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skytow.FoxTail;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.weapon.SpecialWeapon;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import life.shizune.mistinn.weapon.flow.Scabbards;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 正面交鋒的配裝: nothing chosen is the kit as it always was; every piece every place may be given can be laid out
 * and leaves what is stowed for the fight still carried; what a place does not allow is refused; a special weapon
 * answers anyone on that ground. Then by hand: Tab from the list to the weapons, a piece taken with the keys and
 * worn at once on the quay, on to what is worn, and from there into a fight that begins with the chosen blade.
 */
@SuppressWarnings("UnstableApiUsage")
public class MistinnDuelLoadoutTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		context.getInput().resizeWindow(1280, 720);
		context.runOnClient(mc -> {
			mc.options.languageCode = System.getProperty("mistinn.duellang", "zh_tw");
			mc.getLanguageManager().setSelected(mc.options.languageCode);
			mc.reloadResourcePacks();
			DuelLoadoutStore.get().clear();
		});
		context.waitTicks(100);
		context.runOnClient(DuelClient::createWorld);
		context.waitFor(mc -> mc.player != null && mc.level != null, 2400);
		DuelBoard.list(context);
		context.waitTicks(40);
		shot(context, "loadout-0-list");

		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(player.level().dimension() == DuelGround.KEY, "the hunter waits on the head-on ground");
			DuelLoadout.accept(player, List.of());
			standard(player, "with nothing said");
			// every piece of every place, one at a time
			int tried = 0;
			for (DuelLoadout.Slot slot : DuelLoadout.Slot.values()) {
				List<String> each = new ArrayList<>();
				for (Item item : DuelLoadout.options(slot)) {
					each.add(DuelLoadout.id(item));
				}
				if (slot.bare) {
					each.add(DuelLoadout.BARE);
				}
				check(each.size() > 1, slot.id + " has pieces to choose from");
				for (String pick : each) {
					DuelLoadout.accept(player, told(slot, pick));
					ItemStack has = worn(player, slot);
					check(pick.equals(DuelLoadout.BARE) ? has.isEmpty() : DuelLoadout.id(has.getItem()).equals(pick), slot.id + " is given " + pick + ", has " + has);
					check(has.isEmpty() || has.getCount() == DuelLoadout.piece(has.getItem()).getCount(), slot.id + " holds as many as the kit gives: " + has);
					stowed(player, slot.id + " as " + pick);
					tried++;
				}
			}
			System.out.println("[mistinn duel loadout] pieces laid out: " + tried);
			// what a place does not allow leaves it as the kit has it
			DuelLoadout.accept(player, told(DuelLoadout.Slot.BLADE, "minecraft:diamond_sword"));
			standard(player, "asked for a sword that is not the mod's");
			DuelLoadout.accept(player, told(DuelLoadout.Slot.BLADE, DuelLoadout.id(MistinnItems.HELMETS.getFirst())));
			standard(player, "asked for a helmet in the hand");
			DuelLoadout.accept(player, told(DuelLoadout.Slot.BLADE, DuelLoadout.BARE));
			standard(player, "asked for an empty hand");
			DuelLoadout.accept(player, told(DuelLoadout.Slot.RIG, DuelLoadout.BARE));
			standard(player, "asked for no rig");
			DuelLoadout.accept(player, told(DuelLoadout.Slot.POUCH_ONE, DuelLoadout.id(MistinnItems.ANCHOR_BLADE)));
			standard(player, "asked for a blade in a pouch");
			// a pouch chosen is what the hunter reaches for: four flashbangs where the injectors were, and one pouch to a kind
			DuelLoadout.accept(player, told(DuelLoadout.Slot.POUCH_ONE, DuelLoadout.id(MistinnItems.FLASHBANG)));
			check(player.getInventory().getItem(4).is(MistinnItems.FLASHBANG) && player.getInventory().getItem(4).getCount() == 4
				&& player.getInventory().getItem(6).isEmpty(), "flashbangs in the first pouch, and the third, left as the kit, gives them up: " + player.getInventory().getItem(6));
			List<String> twice = told(DuelLoadout.Slot.POUCH_TWO, DuelLoadout.id(MistinnItems.POTENT_INJECTOR));
			twice.set(DuelLoadout.Slot.POUCH_FOUR.ordinal(), DuelLoadout.id(MistinnItems.POTENT_INJECTOR));
			DuelLoadout.accept(player, twice);
			check(count(player, MistinnItems.POTENT_INJECTOR) == 3, "injectors asked for in three pouches are carried in one: " + count(player, MistinnItems.POTENT_INJECTOR));
			// a long sword brings a scabbard of its own metal to its place, and only the chosen one where one is chosen
			Item sword = MistinnItems.WEAPONS.get(WeaponStyle.DRAW).get(WeaponMaterial.IRON);
			List<String> drawn = told(DuelLoadout.Slot.SECOND, DuelLoadout.id(sword));
			DuelLoadout.accept(player, drawn);
			check(GridService.get(player).scabbard().is(MistinnItems.SCABBARDS.get(WeaponMaterial.IRON)), "an iron one with an iron sword: " + GridService.get(player).scabbard());
			Item hard = MistinnItems.SCABBARDS.get(WeaponMaterial.NETHERITE);
			drawn.set(DuelLoadout.Slot.SCABBARD.ordinal(), DuelLoadout.id(hard));
			DuelLoadout.accept(player, drawn);
			Scabbards.unpack(player, player.getInventory().getItem(1));
			check(GridService.get(player).scabbard().is(hard) && count(player, MistinnItems.SCABBARDS.get(WeaponMaterial.IRON)) == 0, "the chosen one, and no second");
			drawn.set(DuelLoadout.Slot.SCABBARD.ordinal(), DuelLoadout.BARE);
			DuelLoadout.accept(player, drawn);
			Scabbards.unpack(player, player.getInventory().getItem(1));
			check(GridService.get(player).scabbard().isEmpty(), "and none where none is wanted");
			// what is on the belt says how many bugs begin at home
			for (Item belt : DuelLoadout.options(DuelLoadout.Slot.BELT)) {
				DuelLoadout.accept(player, told(DuelLoadout.Slot.BELT, DuelLoadout.id(belt)));
				int home = Skytow.of(player).ready();
				check(home == (FoxTail.is(new ItemStack(belt)) ? FoxTail.BUGS : SkytowService.BUGS), belt + " begins with all of its bugs: " + home);
			}
			for (SpecialWeapon special : SpecialWeapon.values()) {
				check(special.fits(player) && special.lacking(player) == null, special.id + " answers anyone head on");
				check(DuelLoadout.options(DuelLoadout.Slot.BLADE).contains(special.item()), special.id + " may be carried");
			}
			return null;
		});

		// by hand: on to the weapons, among the pieces, the second weapon there is taken
		context.getInput().pressKey(InputConstants.KEY_TAB);
		context.waitForScreen(DuelLoadoutScreen.class);
		context.waitTicks(20);
		shot(context, "loadout-1-weapons");
		// the page with its eight places, on the smallest window it is played in
		context.getInput().resizeWindow(854, 480);
		context.waitTicks(5);
		context.takeScreenshot(TestScreenshotOptions.of("loadout-1-weapons-small"));
		context.getInput().resizeWindow(1280, 720);
		context.waitTicks(5);
		context.getInput().pressKey(InputConstants.KEY_RIGHT);
		context.getInput().pressKey(InputConstants.KEY_RIGHT);
		context.getInput().pressKey(InputConstants.KEY_RIGHT);
		context.waitTicks(2);
		context.getInput().pressKey(InputConstants.KEY_RETURN);
		context.waitTicks(20);
		Item blade = DuelLoadout.options(DuelLoadout.Slot.BLADE).get(1);
		check(context.computeOnClient(mc -> DuelLoadoutStore.get().chosen(DuelLoadout.Slot.BLADE)) == blade, "the piece the keys were on is the one kept");
		check(context.computeOnClient(mc -> mc.player.getInventory().getItem(DuelKit.BLADE_SLOT).is(blade)), "and is in hand on the quay at once");
		// a pouch given what another carries trades with it
		check(context.computeOnClient(mc -> {
			DuelLoadoutStore store = DuelLoadoutStore.get();
			store.choose(DuelLoadout.Slot.POUCH_ONE, DuelLoadout.id(MistinnItems.RING_SMOKE));
			boolean traded = store.carried(DuelLoadout.Slot.POUCH_ONE) == MistinnItems.RING_SMOKE && store.carried(DuelLoadout.Slot.POUCH_FOUR) == MistinnItems.POTENT_INJECTOR;
			store.restore(DuelLoadout.Slot.POUCH_ONE);
			store.restore(DuelLoadout.Slot.POUCH_FOUR);
			return traded;
		}), "smoke put in the first pouch sends its injectors to the fourth, where the smoke was");
		shot(context, "loadout-2-taken");
		// on to what is worn, and a place further down
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.getInput().pressKey(InputConstants.KEY_TAB);
		context.waitTicks(5);
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof DuelLoadoutScreen page && page.slot() == DuelLoadout.Slot.HEAD), "Tab goes on to what is worn");
		context.getInput().pressKey(InputConstants.KEY_DOWN);
		context.getInput().pressKey(InputConstants.KEY_RIGHT);
		context.getInput().pressKey(InputConstants.KEY_RIGHT);
		context.getInput().pressKey(InputConstants.KEY_RIGHT);
		context.getInput().pressKey(InputConstants.KEY_RETURN);
		context.waitTicks(20);
		shot(context, "loadout-3-gear");
		// what is handed over on the quay is not news: no card calls out new recipes over the pages
		check(context.computeOnClient(mc -> mc.gui.toastManager().getToast(net.minecraft.client.gui.components.toasts.RecipeToast.class,
			net.minecraft.client.gui.components.toasts.Toast.NO_TOKEN) == null), "no new-recipe card shows while the kit is changed");
		// back, and the list is as it was left
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof DuelSelectScreen), "Esc goes back to the list of fights");
		// the steps answer the real left button, not only the keys: to what is worn, back to the weapons, back to the list
		click(context, mc -> ((DuelSelectScreen) mc.gui.screen()).stepCentre(2));
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof DuelLoadoutScreen page && !page.slot().hotbar()), "the left button on a step goes to what is worn");
		click(context, mc -> ((DuelLoadoutScreen) mc.gui.screen()).stepCentre(1));
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof DuelLoadoutScreen page && page.slot().hotbar()), "and on the step above, back to the weapons");
		click(context, mc -> ((DuelLoadoutScreen) mc.gui.screen()).stepCentre(0));
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof DuelSelectScreen), "and on the first, back to the list of fights");
		// through both pages again and into the fight from the last
		context.getInput().pressKey(InputConstants.KEY_TAB);
		context.getInput().pressKey(InputConstants.KEY_TAB);
		context.waitTicks(3);
		context.getInput().pressKey(InputConstants.KEY_TAB);
		context.waitFor(mc -> mc.player.getAttachedOrElse(DuelService.STATE, DuelService.State.WAITING).phase() != DuelService.SELECT, 200);
		Item chest = DuelLoadout.options(DuelLoadout.Slot.CHEST).getFirst();
		onServer(context, server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			check(player.getInventory().getItem(DuelKit.BLADE_SLOT).is(blade), "the fight begins with the chosen blade: " + player.getInventory().getItem(DuelKit.BLADE_SLOT));
			check(player.getItemBySlot(EquipmentSlot.CHEST).is(chest), "and in the chosen armour: " + player.getItemBySlot(EquipmentSlot.CHEST));
			check(player.getInventory().getItem(1).is(MistinnItems.BELL_GREATSWORD), "with what was left alone as the kit has it");
			return null;
		});
		context.runOnClient(mc -> {
			DuelLoadoutStore.get().clear();
			DuelLoadoutStore.get().save();
		});
		// the world may go while the opening plays, and takes the opening with it
		context.waitForScreen(DuelCutsceneScreen.class);
		context.waitTicks(20);
		closeWorld(context);
	}

	/** Every place as the kit has it, but one. */
	private static List<String> told(final DuelLoadout.Slot slot, final String pick) {
		List<String> told = new ArrayList<>();
		for (DuelLoadout.Slot each : DuelLoadout.Slot.values()) {
			told.add(each == slot ? pick : DuelLoadout.STANDARD);
		}
		return told;
	}

	/** What the hunter has in a place now. */
	private static ItemStack worn(final ServerPlayer player, final DuelLoadout.Slot slot) {
		GridInventory grid = GridService.get(player);
		return switch (slot) {
			case BLADE, SECOND, THIRD, FOURTH -> player.getInventory().getItem(slot.ordinal());
			case POUCH_ONE, POUCH_TWO, POUCH_THREE, POUCH_FOUR -> player.getInventory().getItem(4 + slot.ordinal() - DuelLoadout.Slot.POUCH_ONE.ordinal());
			case HEAD -> player.getItemBySlot(EquipmentSlot.HEAD);
			case CHEST -> player.getItemBySlot(EquipmentSlot.CHEST);
			case LEGS -> player.getItemBySlot(EquipmentSlot.LEGS);
			case FEET -> player.getItemBySlot(EquipmentSlot.FEET);
			case MASK -> grid.mask();
			case RIG -> grid.rig();
			case BACKPACK -> grid.backpack();
			case SCABBARD -> grid.scabbard();
			case BELT -> grid.belt();
		};
	}

	private static void standard(final ServerPlayer player, final String when) {
		for (DuelLoadout.Slot slot : DuelLoadout.Slot.values()) {
			Item kit = DuelLoadout.standard(slot);
			ItemStack has = worn(player, slot);
			check(kit == null ? has.isEmpty() : has.is(kit), when + ", " + slot.id + " is as the kit has it: " + has);
		}
		check(player.getInventory().getItem(4).is(MistinnItems.POTENT_INJECTOR) && player.getInventory().getItem(8).is(Items.COOKED_BEEF), when + ", what heals is on the hotbar");
		stowed(player, when);
	}

	/** What is stowed for the fight is carried, and the medicine of it lies where the quick-use wheel reaches. */
	private static void stowed(final ServerPlayer player, final String when) {
		int tourniquets = count(player, MistinnItems.TOURNIQUET) - pouched(player, MistinnItems.TOURNIQUET);
		int splints = count(player, MistinnItems.SPLINT) - pouched(player, MistinnItems.SPLINT);
		check(tourniquets == 2 && splints == 2 && count(player, MistinnItems.SURGERY_KIT) == 1,
			when + ", the tourniquets, splints and surgery kit are carried: " + tourniquets + " " + splints + " " + count(player, MistinnItems.SURGERY_KIT));
		for (Item medicine : List.of(MistinnItems.TOURNIQUET, MistinnItems.SPLINT, MistinnItems.SURGERY_KIT)) {
			check(QuickUse.spots(player).stream().anyMatch(spot -> QuickUse.at(player, spot).is(medicine)), when + ", the wheel reaches " + medicine);
		}
	}

	/** How many of a thing lie in the pouches on the hotbar, over what is stowed. */
	private static int pouched(final ServerPlayer player, final Item item) {
		int count = 0;
		for (int i = 4; i < 8; i++) {
			ItemStack stack = player.getInventory().getItem(i);
			count += stack.is(item) ? stack.getCount() : 0;
		}
		return count;
	}

	private static int count(final ServerPlayer player, final Item item) {
		int count = player.getInventory().countItem(item);
		GridInventory grid = GridService.get(player);
		for (Area area : GridService.ORDER) {
			for (Placed placed : grid.items(area)) {
				if (placed.stack().is(item)) {
					count += placed.stack().getCount();
				}
			}
		}
		return count;
	}

	private static <T> T onServer(final ClientGameTestContext context, final java.util.function.Function<MinecraftServer, T> task) {
		MinecraftServer server = context.computeOnClient(Minecraft::getSingleplayerServer);
		java.util.concurrent.CompletableFuture<T> done = server.submit(() -> task.apply(server));
		// the server only runs while the game does: waited for through the game's own ticks
		context.waitFor(mc -> done.isDone(), 400);
		return done.join();
	}

	/** Sends the real pointer to a spot on the open screen, in the screen's own measure, and presses the left button there. */
	private static void click(final ClientGameTestContext context, final java.util.function.Function<Minecraft, double[]> where) {
		double[] spot = context.computeOnClient(mc -> {
			double[] at = where.apply(mc);
			double scale = mc.getWindow().getGuiScale();
			return new double[] {at[0] * scale, at[1] * scale};
		});
		context.getInput().setCursorPos(spot[0], spot[1]);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(5);
	}

	private static void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).withSize(1280, 720));
	}

	private static void closeWorld(final ClientGameTestContext context) {
		net.minecraft.client.server.IntegratedServer previous = context.computeOnClient(Minecraft::getSingleplayerServer);
		context.runOnClient(mc -> {
			if (mc.level != null) {
				mc.level.disconnect(ClientLevel.DEFAULT_QUIT_MESSAGE);
				mc.disconnectWithSavingScreen();
			}
		});
		context.waitFor(mc -> mc.level == null && (previous == null || !previous.getRunningThread().isAlive()), 2400);
		context.setScreen(TitleScreen::new);
	}

	private static void check(final boolean condition, final String description) {
		if (!condition) {
			throw new AssertionError(description);
		}
	}
}

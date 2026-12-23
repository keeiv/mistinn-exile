package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.List;
import life.shizune.mistinn.hunt.BeastElement;
import life.shizune.mistinn.hunt.BeastKind;
import life.shizune.mistinn.hunt.HideLining;
import life.shizune.mistinn.hunt.HuntBeast;
import life.shizune.mistinn.hunt.HuntKinds;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

/**
 * Hides sewn into armour: every kind's hide guards against its beast's element; at a real smithing table a worn vest and a
 * hide make a lined vest with its wear kept, the same hide twice makes nothing and another takes its place; and what a
 * beast's element leaves on a hunter is a good deal shorter in four lined pieces, and nothing at all when it only brushes them.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnHideLiningTest implements FabricClientGameTest {
	private static final Path DIR = Path.of("hunt");
	private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final BlockPos TABLE = new BlockPos(0, 100, 2);

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule spawn_monsters false");
			world.getServer().runOnServer(server -> {
				hides();
				stand(server);
			});
			context.waitTicks(20);
			world.getServer().runOnServer(MistinnHideLiningTest::table);
			context.waitTicks(10);
			context.takeScreenshot(TestScreenshotOptions.of("lining-table").withDestinationDir(DIR).withSize(1280, 720));
			world.getServer().runOnServer(server -> player(server).closeContainer());
			world.getServer().runOnServer(MistinnHideLiningTest::marks);
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
	}

	/** Every kind's hide keeps off its beast's own element. */
	private static void hides() {
		for (BeastKind kind : HuntKinds.all()) {
			List<HideLining.Guard> guards = HideLining.guards(kind.hideItem());
			check(!guards.isEmpty() && guards.getFirst().element() == kind.element(), kind.id + "'s hide keeps off its element");
			check(HideLining.guards(kind.trophyItem()).isEmpty(), kind.id + "'s trophy is no lining");
		}
		for (BeastElement element : BeastElement.values()) {
			check(HuntKinds.all().stream().anyMatch(kind -> kind.element() == element), "some hide keeps off " + element);
		}
	}

	private static void stand(final MinecraftServer server) {
		ServerLevel level = server.overworld();
		for (BlockPos pos : BlockPos.betweenClosed(-12, 99, -12, 12, 99, 12)) {
			level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
		}
		level.setBlockAndUpdate(TABLE, Blocks.SMITHING_TABLE.defaultBlockState());
		player(server).teleportTo(level, 0.5, 100.0, 0.5, java.util.Set.of(), 0.0F, 20.0F, true);
	}

	/** A vest lined at the table by hand, then with the same hide, then with another. */
	private static void table(final MinecraftServer server) {
		ServerPlayer player = player(server);
		Item first = HuntKinds.byId("scorchwing").hideItem();
		Item second = HuntKinds.byId("frostabyss").hideItem();
		player.openMenu(Blocks.SMITHING_TABLE.defaultBlockState().getMenuProvider(player.level(), TABLE));
		check(player.containerMenu instanceof SmithingMenu, "the smithing table opens");
		SmithingMenu menu = (SmithingMenu) player.containerMenu;
		ItemStack vest = new ItemStack(MistinnItems.ARMORS.get(3));
		vest.setDamageValue(17);
		menu.getSlot(SmithingMenu.BASE_SLOT).set(vest);
		menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).set(new ItemStack(first, 3));
		ItemStack lined = menu.getSlot(SmithingMenu.RESULT_SLOT).getItem().copy();
		check(HideLining.of(lined) == first && lined.is(vest.getItem()) && lined.getDamageValue() == 17, "a vest and a hide make a lined vest: " + lined);
		menu.clicked(SmithingMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
		check(HideLining.of(menu.getCarried()) == first, "it is taken from the table");
		check(menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).getItem().getCount() == 2, "for one hide");
		menu.setCarried(ItemStack.EMPTY);
		menu.getSlot(SmithingMenu.BASE_SLOT).set(lined.copy());
		check(menu.getSlot(SmithingMenu.RESULT_SLOT).getItem().isEmpty(), "the same hide twice makes nothing");
		menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).set(new ItemStack(second));
		check(HideLining.of(menu.getSlot(SmithingMenu.RESULT_SLOT).getItem()) == second, "another hide takes its place");
		menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).set(new ItemStack(Items.LEATHER));
		check(menu.getSlot(SmithingMenu.RESULT_SLOT).getItem().isEmpty(), "leather is no beast's hide");
		menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).set(new ItemStack(HuntItems.CINDER_SCALE));
		check(HideLining.of(menu.getSlot(SmithingMenu.RESULT_SLOT).getItem()) == HuntItems.CINDER_SCALE, "a cinderback's scale is one");
		menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).set(new ItemStack(second));
	}

	/** What a poisonous beast leaves on a hunter unlined, lined against it, and lined against something else. */
	private static void marks(final MinecraftServer server) {
		ServerPlayer player = player(server);
		ServerLevel level = player.level();
		BeastKind toad = HuntKinds.byId("scytheweaver");
		HuntBeast beast = (HuntBeast) toad.type().create(level, EntitySpawnReason.COMMAND);
		check(toad.element() == BeastElement.POISON, "a scytheweaver's element is poison");
		int bare = poisoned(level, player, beast, null, 1.0F);
		int lined = poisoned(level, player, beast, toad.hideItem(), 1.0F);
		int other = poisoned(level, player, beast, HuntKinds.byId("scorchwing").hideItem(), 1.0F);
		check(bare == 100 && other == bare, "poison holds in the wrong lining: " + bare + ", " + other);
		check(lined == 40, "and wears off sooner in the right one: " + lined);
		check(poisoned(level, player, beast, null, 0.2F) > 0, "a brush of it still poisons");
		check(poisoned(level, player, beast, toad.hideItem(), 0.2F) == 0, "but not through its own beast's hide");
		beast.discard();
	}

	private static int poisoned(final ServerLevel level, final ServerPlayer player, final HuntBeast beast, final Item hide, final float strength) {
		Item[] pieces = {MistinnItems.HELMETS.get(3), MistinnItems.ARMORS.get(3), MistinnItems.LEGGINGS.get(3), MistinnItems.BOOTS.get(3)};
		for (int i = 0; i < WORN.length; i++) {
			ItemStack piece = new ItemStack(pieces[i]);
			player.setItemSlot(WORN[i], hide == null ? piece : HideLining.line(piece, new ItemStack(hide)));
		}
		player.removeAllEffects();
		BeastElement.POISON.afflict(level, player, beast, strength);
		MobEffectInstance left = player.getEffect(MobEffects.POISON);
		return left == null ? 0 : left.getDuration();
	}
}

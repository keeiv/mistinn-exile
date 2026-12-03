package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyGear;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.gear.Gear;
import life.shizune.mistinn.gear.MouthPlate;
import life.shizune.mistinn.gear.NightVision;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.CameraType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import life.shizune.mistinn.grid.GridWear;

/**
 * The face in two halves: goggles and the dockworker's guard over the eyes, the wrap, the jaw guard and the mouth plate
 * over the mouth, the rest over the whole face (and then nothing more over the mouth). Each half has its own armour and
 * wears on its own; a blow on the face lands on the lower half when it lands low on the head. An old save's jaw piece
 * moves down to the mouth. Seen from the front: goggles with the plate, a guard with a jaw guard, a whole-face mask.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnFaceHalvesTest implements FabricClientGameTest {
	private static final Path DIR = Path.of("face_halves");

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			// which half each piece is worn over (items are only whole once a world is up)
			check(GridInventory.faceOf(new ItemStack(MistinnItems.MASKS.get(0))) == Gear.Face.LOWER, "the face wrap is worn over the mouth");
			check(GridInventory.faceOf(new ItemStack(MistinnItems.MASKS.get(1))) == Gear.Face.UPPER, "the dockworker's guard over the eyes");
			check(GridInventory.faceOf(new ItemStack(MistinnItems.MASKS.get(3))) == Gear.Face.LOWER, "the anchor jaw guard over the mouth");
			check(GridInventory.faceOf(new ItemStack(MistinnItems.MASKS.get(6))) == Gear.Face.FULL, "the bone face over all of it");
			check(GridInventory.faceOf(new ItemStack(MistinnItems.NIGHT_VISION)) == Gear.Face.UPPER, "the goggles over the eyes");
			check(GridInventory.faceOf(new ItemStack(MistinnItems.MOUTH_PLATE)) == Gear.Face.LOWER, "the mouth plate over the mouth");

			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("gamerule advance_time false");
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.teleportTo(server.overworld(), player.getX(), player.getY(), player.getZ(), Set.of(), 0.0F, 0.0F, true);
				// an old save had one place for the face: it still loads, the lower half bare
				CompoundTag old = new CompoundTag();
				old.put("mask", ItemStack.OPTIONAL_CODEC.encodeStart(server.registryAccess().createSerializationContext(NbtOps.INSTANCE),
					new ItemStack(MistinnItems.MASKS.get(3))).getOrThrow());
				GridInventory loaded = GridInventory.CODEC.parse(server.registryAccess().createSerializationContext(NbtOps.INSTANCE), old).getOrThrow();
				check(loaded.mask().is(MistinnItems.MASKS.get(3)) && loaded.mouth().isEmpty(), "an old save loads, nothing over the lower face");
				// and its jaw guard moves down to the mouth
				GridService.set(player, loaded);
				GridWear.settleFace(player);
				check(GridService.get(player).mask().isEmpty() && GridService.get(player).mouth().is(MistinnItems.MASKS.get(3)),
					"its jaw guard moves down to the mouth's place");
				GridService.set(player, GridService.get(player).withMouth(ItemStack.EMPTY));

				// goggles over the eyes and the plate over the mouth, together
				carry(player, new ItemStack(MistinnItems.NIGHT_VISION));
				GridWear.maskSlot(player);
				carry(player, new ItemStack(MistinnItems.MOUTH_PLATE));
				GridWear.mouthSlot(player);
				GridInventory inv = GridService.get(player);
				check(NightVision.is(inv.mask()) && MouthPlate.is(inv.mouth()) && player.containerMenu.getCarried().isEmpty(), "goggles and plate worn together");
				check(BodyGear.faceArmor(player, false) == NightVision.ARMOR, "the eyes have the goggles' armour: " + BodyGear.faceArmor(player, false));
				check(BodyGear.faceArmor(player, true) == MouthPlate.ARMOR, "the mouth the plate's: " + BodyGear.faceArmor(player, true));
				// a blow on the mouth wears the plate, not the goggles
				BodyGear.wearMask(player, 8.0F, true);
				check(GridService.get(player).mouth().getDamageValue() == 2 && GridService.get(player).mask().getDamageValue() == 0,
					"a blow on the mouth wears the plate alone");

				// a jaw piece will not go over the eyes, nor a whole-face mask over a covered mouth
				carry(player, new ItemStack(MistinnItems.MASKS.get(3)));
				GridWear.maskSlot(player);
				check(player.containerMenu.getCarried().is(MistinnItems.MASKS.get(3)) && NightVision.is(GridService.get(player).mask()),
					"a jaw guard is not worn over the eyes");
				carry(player, new ItemStack(MistinnItems.MASKS.get(6)));
				GridWear.maskSlot(player);
				check(player.containerMenu.getCarried().is(MistinnItems.MASKS.get(6)), "a whole-face mask waits for the mouth to be bare");
			});
			// seen from the front: goggles over the eyes, the plate over the mouth
			context.waitTicks(5);
			check(context.computeOnClient(mc -> mc.player.getAttachedOrElse(MistinnAttachments.WORN_MOUTH, -1)) == MouthPlate.WORN,
				"everyone sees the plate over the mouth");
			front(context, "goggles-and-plate");

			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				// the dockworker's guard over the eyes with the anchor jaw guard
				carry(player, ItemStack.EMPTY);
				GridService.set(player, GridService.get(player).withMask(new ItemStack(MistinnItems.MASKS.get(1))).withMouth(new ItemStack(MistinnItems.MASKS.get(3))));
				check(BodyGear.faceArmor(player, false) == 2.0F && BodyGear.faceArmor(player, true) == 3.0F, "each half its own guard");
			});
			context.waitTicks(5);
			front(context, "guard-and-jaw");

			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				// the mouth bare, the bone face goes on and covers both halves
				GridService.set(player, GridService.get(player).withMask(ItemStack.EMPTY).withMouth(ItemStack.EMPTY));
				carry(player, new ItemStack(MistinnItems.MASKS.get(6)));
				GridWear.maskSlot(player);
				GridInventory inv = GridService.get(player);
				check(inv.mask().is(MistinnItems.MASKS.get(6)) && inv.guarding(true).is(MistinnItems.MASKS.get(6)), "the bone face covers both halves");
				check(BodyGear.faceArmor(player, true) == 4.0F, "and guards the mouth too: " + BodyGear.faceArmor(player, true));
				carry(player, new ItemStack(MistinnItems.MOUTH_PLATE));
				GridWear.mouthSlot(player);
				check(player.containerMenu.getCarried().is(MistinnItems.MOUTH_PLATE) && GridService.get(player).mouth().isEmpty(),
					"nothing more goes over the mouth under it");
				carry(player, ItemStack.EMPTY);
				BodyGear.wearMask(player, 8.0F, true);
				check(GridService.get(player).mask().getDamageValue() == 2, "a blow on the mouth wears the whole-face mask");

				// where on the face a blow lands
				Vec3 front = player.position().add(-Mth.sin(player.getYRot() * Mth.DEG_TO_RAD) * 2, 0, Mth.cos(player.getYRot() * Mth.DEG_TO_RAD) * 2);
				BodyService.Hit low = BodyService.locate(player, 0.82, front, player.getRandom());
				BodyService.Hit high = BodyService.locate(player, 0.95, front, player.getRandom());
				check(low.face() && low.lower(), "a blow low on the head lands on the mouth");
				check(high.face() && !high.lower(), "one higher on the eyes");
				// a tall creature strikes at the body as a man-high one does; a zombie's reach is as it was
				double feet = player.getY();
				check(BodyService.blowHeight(feet + 4.0, player) - feet <= player.getBbHeight() * BodyService.HIGHEST_AIM + 1.0E-6,
					"a tall creature's blow is aimed no higher than a zombie's reach");
				check(Math.abs(BodyService.blowHeight(feet + 1.74, player) - (feet + 1.34)) < 1.0E-6, "a zombie's blow lands where it always did");
			});
			context.waitTicks(5);
			front(context, "whole-face");
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		}
	}

	private static void front(final ClientGameTestContext context, final String name) {
		context.runOnClient(mc -> {
			mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
			mc.player.setXRot(0.0F);
		});
		context.waitTicks(3);
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(DIR));
	}

	private static void carry(final ServerPlayer player, final ItemStack stack) {
		player.containerMenu.setCarried(stack);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		Mistinn.LOGGER.info("[mistinn face halves] ok: {}", what);
	}
}

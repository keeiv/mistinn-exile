package life.shizune.mistinn.test;

import life.shizune.mistinn.client.training.TrainingGuide;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skytow.SilkArt;
import life.shizune.mistinn.skytow.SilkArts;
import life.shizune.mistinn.skytow.Skytow;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.skytow.SkytowSnares;
import life.shizune.mistinn.training.TrainingLesson;
import life.shizune.mistinn.training.TrainingService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import static life.shizune.mistinn.test.MistinnTrainingTest.check;
import static life.shizune.mistinn.test.MistinnTrainingTest.go;
import static life.shizune.mistinn.test.MistinnTrainingTest.move;
import static life.shizune.mistinn.test.MistinnTrainingTest.server;
import static life.shizune.mistinn.test.MistinnTrainingTest.waitLesson;

/** From the listening pen to the doctor's door, using the issued gear and the actual cast key. */
@SuppressWarnings("UnstableApiUsage")
final class RiggingChecks {
	private RiggingChecks() {
	}

	/** A returning hunter can try the wrong way and string from either lamp without going back to the doctor. */
	static void across(final ClientGameTestContext context) {
		server(context, player -> {
			player.getInventory().setItem(1, new ItemStack(MistinnItems.SKYTOW_CASE));
			Skytow loaded = new Skytow(2, java.util.List.of(), 0);
			player.setAttached(Skytow.BUGS, loaded);
			move(player, TrainingLesson.TOW.target);
			player.setAttached(TrainingService.LESSON, TrainingLesson.TOW);
			check(SkytowService.request(player, SkytowService.Kind.PULL, player.getEyePosition().add(0, 1, -8)), "a backwards pull still spends a bug");
			boolean backwards = player.getAttached(TrainingService.LESSON) != TrainingLesson.TOW;
			move(player, TrainingLesson.EAST_PAD);
			player.setAttached(TrainingService.LESSON, TrainingLesson.SNARE);
			player.setAttached(Skytow.BUGS, loaded);
			check(SkytowSnares.string(player, player.position().add(0, 0, 3)), "a line along the bridge is possible");
			boolean along = player.getAttached(TrainingService.LESSON) != TrainingLesson.SNARE;
			check(!backwards && !along, "no credit for the wrong direction, credited backwards pull=" + backwards + " lengthwise snare=" + along);
		});
		context.waitFor(mc -> Skytow.of(mc.player).strung() == 2, 100);
		context.waitFor(mc -> Skytow.of(mc.player).ready() == 2, 360);
		server(context, player -> {
			Vec3 nearWest = Vec3.atBottomCenterOf(TrainingLesson.WEST_PAD).add(0.5, 0.0, -1.0);
			check(SkytowSnares.string(player, nearWest), "the bugs return for another attempt from the east");
			check(player.getAttached(TrainingService.LESSON) == TrainingLesson.SKILLS, "the refitted route skips medicine already learned");
			player.setAttached(TrainingService.LESSON, TrainingLesson.QUARTERMASTER);
		});
	}

	static void course(final ClientGameTestContext context) {
		waitLesson(context, TrainingLesson.BELT);
		go(context, TrainingLesson.BELT, 0);
		server(context, player -> {
			check(GridService.get(player).belt().isEmpty(), "the station does not put the case on for the hunter");
			check(player.getAttached(TrainingService.LESSON) == TrainingLesson.BELT, "a loose case does not complete the drill");
		});
		check(context.computeOnClient(mc -> TrainingGuide.lead(mc, TrainingLesson.BELT) == null),
			"the guide vanishes once the case is in reach");
		hold(context, MistinnItems.SKYTOW_CASE);
		context.takeScreenshot("training-belt");
		context.getInput().pressKey(options -> options.keyUse);
		waitLesson(context, TrainingLesson.TOW);
		server(context, player -> check(GridService.get(player).belt().is(MistinnItems.SKYTOW_CASE), "the issue went to the belt"));
		go(context, TrainingLesson.TOW, -1);
		context.waitFor(mc -> mc.player.onGround() && Skytow.of(mc.player).ready() == 2, 120);
		look(context, 0.0F, -2.0F);
		check(context.computeOnClient(mc -> TrainingLesson.TOW.target.south(13).equals(TrainingGuide.lead(mc, TrainingLesson.TOW))),
			"the arrow points down the pier from the line");
		context.takeScreenshot("training-tow");
		context.getInput().pressKey(MistinnSkytowLookTest::skytowKey);
		waitLesson(context, TrainingLesson.SILK);
		context.waitFor(mc -> mc.player.getZ() > -40 && mc.player.onGround(), 100);
		server(context, player -> check(Skytow.of(player).ready() == 1, "a real pull down the lane spent a bug"));

		go(context, TrainingLesson.SILK, -2);
		hold(context, MistinnItems.ANCHOR_BLADE);
		look(context, 0.0F, 0.0F);
		server(context, player -> {
			check(!SilkArts.cast(player, SilkArt.SHEAR.ordinal()), "a request without a charge is refused");
			check(player.getAttached(TrainingService.LESSON) == TrainingLesson.SILK, "a failed cast earns nothing");
		});
		// a cast in the wrong direction spends a bug without striking the practice line
		look(context, 180.0F, 0.0F);
		cut(context, false);
		context.waitTicks(15);
		server(context, player -> {
			check(player.getAttached(TrainingService.LESSON) == TrainingLesson.SILK, "missing the dummies earns no credit");
			check(dummies(player) == 3, "the line waits for the next attempt");
		});
		context.waitFor(mc -> Skytow.of(mc.player).ready() > 0, 250);
		look(context, 0.0F, 0.0F);
		cut(context, true);
		waitLesson(context, TrainingLesson.CRAFT);
		server(context, player -> check(dummies(player) == 0, "clear the ring before walking on to the workshop"));
		context.getInput().holdKey(options -> options.keyUp);
		try {
			context.waitFor(mc -> mc.player.getZ() > TrainingLesson.SILK.target.getZ() + 2.0, 60);
		} finally {
			context.getInput().releaseKey(options -> options.keyUp);
		}
		go(context, TrainingLesson.CRAFT, 0);
		server(context, RiggingChecks::craft);
		waitLesson(context, TrainingLesson.SNARE);
		server(context, player -> move(player, TrainingLesson.WEST_PAD));
		context.waitTicks(12);
		context.waitFor(mc -> mc.player.onGround() && Skytow.of(mc.player).ready() == 2, 250);
		context.getInput().holdKey(options -> options.keyShift);
		try {
			context.waitTicks(4);
			check(context.computeOnClient(mc -> TrainingLesson.EAST_PAD.equals(TrainingGuide.lead(mc, TrainingLesson.SNARE))),
				"the other light is marked from the western pad");
			float angle = context.computeOnClient(mc -> {
				Vec3 guide = TrainingGuide.marker(mc, TrainingLesson.SNARE);
				check(guide != null && guide.y < TrainingLesson.SNARE.target.getY() + 0.5, "the line points at the floor lamp");
				Vec3 ray = guide.subtract(mc.player.getEyePosition());
				return (float) Math.toDegrees(Math.atan2(-ray.y, ray.horizontalDistance()));
			});
			look(context, -90.0F, angle);
			context.takeScreenshot("training-snare");
			context.getInput().pressKey(MistinnSkytowLookTest::skytowKey);
			waitLesson(context, TrainingLesson.TOURNIQUET);
			server(context, player -> check(SkytowSnares.count() == 1 && Skytow.of(player).strung() == 2, "both bugs hold the line across the span"));
		} finally {
			context.getInput().releaseKey(options -> options.keyShift);
		}
	}

	private static int dummies(final ServerPlayer player) {
		return player.level().getEntitiesOfClass(Mob.class, new AABB(TrainingLesson.SILK.target).inflate(8.0),
			mob -> mob.entityTags().contains("mistinn.training_dummy")).size();
	}

	private static void cut(final ClientGameTestContext context, final boolean aimed) {
		context.getInput().holdKey(options -> options.keyUse);
		try {
			context.waitTicks(WeaponStyle.SLASH.chargeTicks + 6);
			if (aimed) {
				context.takeScreenshot("training-silk");
			}
			context.getInput().pressKey(MistinnSkytowLookTest::skytowKey);
			context.waitTicks(3);
		} finally {
			context.getInput().releaseKey(options -> options.keyUse);
		}
	}

	private static void craft(final ServerPlayer player) {
		BlockPos pos = TrainingLesson.CRAFTING_TABLE;
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.WEST, pos, false);
		player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
		check(player.containerMenu instanceof CraftingMenu, "the lesson provides a reachable crafting station");
		var menu = player.containerMenu;
		for (int slot : new int[] {2, 4, 5, 6, 7, 9}) {
			Item wanted = slot == 2 ? Items.IRON_CHAIN : Items.RAW_GOLD;
			int source = player.getInventory().findSlotMatchingItem(new ItemStack(wanted));
			check(source >= 0, "the station supplied the materials for slot " + slot);
			menu.getSlot(slot).set(player.getInventory().removeItem(source, 1));
		}
		check(menu.getSlot(0).getItem().is(MistinnItems.ORE_BELL), "the workshop recipe yields a bell");
		menu.clicked(0, 0, ContainerInput.PICKUP, player);
		check(menu.getCarried().is(MistinnItems.ORE_BELL), "the bell is picked up");
		player.closeContainer();
	}

	private static void hold(final ClientGameTestContext context, final Item item) {
		context.runOnClient(mc -> {
			int slot = java.util.stream.IntStream.range(0, 9).filter(i -> mc.player.getInventory().getItem(i).is(item)).findFirst().orElse(-1);
			check(slot >= 0 && slot < 9, "the instructor supplies " + item + " to the hotbar");
			mc.player.getInventory().setSelectedSlot(slot);
		});
		look(context, 0.0F, -10.0F);
		context.waitFor(mc -> mc.player.getMainHandItem().is(item), 80);
	}

	private static void look(final ClientGameTestContext context, final float yaw, final float pitch) {
		context.runOnClient(mc -> {
			mc.player.setYRot(yaw);
			mc.player.setXRot(pitch);
		});
		context.waitTicks(5);
	}
}

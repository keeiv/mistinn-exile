package life.shizune.mistinn.test;

import life.shizune.mistinn.block.GravestoneBlockEntity;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.body.Wounds;
import net.minecraft.server.level.ServerLevel;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.grid.Placed;
import life.shizune.mistinn.client.grid.GridPanel;
import life.shizune.mistinn.registry.MistinnItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.residue.DeathMark;
import life.shizune.mistinn.residue.ResidueService;
import life.shizune.mistinn.salt.SaltService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import life.shizune.mistinn.world.Lighthouse;

/**
 * Plays the core loop in a real client: hold each weapon and swing it (screenshots in first and
 * third person), rest at a golden bell, carry salt, die, come back at the bell, find the
 * gravestone on the minimap and take the salt back.
 */
@SuppressWarnings("UnstableApiUsage")
public class MistinnClientGameTest implements FabricClientGameTest {
	private static final String[] WEAPONS = {"anchor_blade", "bell_greatsword", "mist_spear", "salt_fang", "iron_hammer", "stone_blade"};

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		if (Boolean.getBoolean("mistinn.photo") || Boolean.getBoolean("mistinn.animsheet") || Boolean.getBoolean("mistinn.medreel")) {
			return; // photo mode only shoots pictures; see MistinnPhotoTest
		}
		// screenshots in Traditional Chinese, without chat lines over them
		boolean[] reloaded = {false};
		context.runOnClient(mc -> {
			mc.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
			mc.options.languageCode = "zh_tw";
			mc.getLanguageManager().setSelected("zh_tw");
			mc.reloadResourcePacks().thenRun(() -> reloaded[0] = true);
		});
		context.waitFor(mc -> reloaded[0], 1200);
		// the title screen is the mod's
		context.waitTicks(40);
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof life.shizune.mistinn.client.title.MistinnTitleScreen), "the game opens on the Mistinn title screen");
		context.takeScreenshot("title");
		// a new world first asks for the mode; free exploration then shows the world settings
		// with no world yet, the world list goes straight to creating one, which asks first
		context.runOnClient(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.worldselection.SelectWorldScreen(mc.gui.screen())));
		context.waitFor(mc -> mc.gui.screen() instanceof life.shizune.mistinn.client.title.ModeSelectScreen, 400);
		context.waitTicks(10);
		context.takeScreenshot("mode-select");
		context.runOnClient(mc -> ((life.shizune.mistinn.client.title.ModeSelectScreen) mc.gui.screen()).pick(life.shizune.mistinn.story.WorldMode.FREE));
		// the settings load their data packs first
		context.waitFor(mc -> mc.gui.screen() instanceof net.minecraft.client.gui.screens.worldselection.CreateWorldScreen, 1200);
		context.runOnClient(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.TitleScreen()));
		context.waitTicks(5);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerConnection connection = world.getConnection();
			connection.waitForChunksRender();
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("weather clear");
			context.waitTicks(40);

			// ── Arrival: spawn station, clear air, the guide ────────
			world.getServer().runOnServer(server -> {
				CompoundTag saved = new CompoundTag();
				saved.putString("id", "mistinn:bell_salve");
				saved.putInt("count", 8);
				net.minecraft.resources.RegistryOps<net.minecraft.nbt.Tag> ops = server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
				ItemStack stack = ItemStack.CODEC.parse(ops, saved).getOrThrow();
				check(stack.is(Items.RAW_GOLD) && stack.getCount() == 8, "old salve stacks load as the same amount of raw gold");
				check(ItemStack.CODEC.encodeStart(ops, stack).getOrThrow() instanceof CompoundTag updated
					&& updated.getStringOr("id", "").equals("minecraft:raw_gold"), "migrated stacks save with the current item id");

				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				net.minecraft.server.level.ServerLevel level = server.overworld();
				check(level.getAttachedOrElse(life.shizune.mistinn.world.MistinnWorld.SPAWN_STATION, false), "a drop station was built at the world spawn");
				BlockPos feet = player.blockPosition();
				check(level.getBlockState(feet).getCollisionShape(level, feet).isEmpty()
					&& level.getBlockState(feet.above()).getCollisionShape(level, feet.above()).isEmpty(), "the hunter does not spawn inside a wall: " + feet);
				check(feet.equals(level.getRespawnData().pos()), "the hunter starts on the marked approach to the hatch at " + feet);
				// the broken station has a stone walk, the counterfeit a timber one
				var floor = level.getBlockState(feet.below());
				check(floor.is(Blocks.POLISHED_DEEPSLATE) || floor.is(Blocks.STRIPPED_OAK_LOG), "the hunter stands on the station's approach, found " + floor);
				boolean hasGuide = false;
				for (int i = 0; i < 9; i++) {
					hasGuide |= player.getInventory().getItem(i).is(MistinnItems.HUNTER_GUIDE);
				}
				hasGuide |= GridService.get(player).pockets().stream().anyMatch(p -> p.stack().is(MistinnItems.HUNTER_GUIDE));
				check(hasGuide, "every hunter arrives with the guide");
			});
			context.takeScreenshot("arrival");

			// ── Every material weapon exists, with its branch and sounds ──
			for (life.shizune.mistinn.weapon.WeaponStyle style : life.shizune.mistinn.weapon.WeaponStyle.values()) {
				for (life.shizune.mistinn.weapon.WeaponMaterial material : life.shizune.mistinn.weapon.WeaponMaterial.values()) {
					net.minecraft.world.item.Item item = MistinnItems.WEAPONS.get(style).get(material);
					life.shizune.mistinn.weapon.Weapons.Profile profile = life.shizune.mistinn.weapon.Weapons.profile(item);
					check(profile != null && profile.style() == style && profile.material() == material, "profile of " + item);
				}
			}

			// ── Weapons: held models and swings ─────────────────────
			for (String weapon : WEAPONS) {
				world.getServer().runCommand("item replace entity @a weapon.mainhand with mistinn:" + weapon);
				context.waitTicks(10);
				context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
				context.waitTicks(5);
				context.takeScreenshot("weapon-" + weapon + "-held");
				context.runOnClient(mc -> mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getAttackAnimation(), false));
				context.waitTicks(3);
				context.takeScreenshot("weapon-" + weapon + "-swing");
				context.waitTicks(20);
				context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
				context.waitTicks(5);
				context.runOnClient(mc -> mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getAttackAnimation(), false));
				context.waitTicks(3);
				context.takeScreenshot("weapon-" + weapon + "-swing-third");
				context.waitTicks(20);
			}
			context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));

			// ── Golden bell: rest, then die and come back ───────────
			BlockPos bellPos = context.computeOnClient(mc -> mc.player.blockPosition().offset(3, 0, 0));
			world.getServer().runCommand("setblock " + bellPos.getX() + " " + bellPos.getY() + " " + bellPos.getZ() + " mistinn:golden_bell");
			world.getServer().runCommand("setblock " + (bellPos.getX() + 2) + " " + bellPos.getY() + " " + bellPos.getZ() + " mistinn:ore_bell");
			context.waitTicks(5);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				bellRules(player, bellPos.offset(0, 8, 0));
				player.teleportTo(player.level(), bellPos.getX() - 1.5, bellPos.getY(), bellPos.getZ() + 0.5, java.util.Set.of(), -90.0F, 20.0F, true);
				ringBell(player, bellPos);
				SaltService.set(player, 1234);
				// carried into death: worn gear, a hotbar item, a pocket, a backpack with something in it
				player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new ItemStack(MistinnItems.HELMETS.get(2)));
				player.getInventory().setItem(2, new ItemStack(Items.IRON_SWORD));
				GridService.set(player, GridService.get(player).withBackpack(new ItemStack(MistinnItems.BACKPACKS.get(1))).withMask(new ItemStack(MistinnItems.MASKS.get(1))));
				GridService.insert(player, new ItemStack(Items.GOLD_INGOT, 7));
				GridService.insert(player, new ItemStack(Items.DIAMOND_ORE));
			});
			context.waitTicks(30);
			context.takeScreenshot("bell-rest");

			// walk away so the bell is off the map's centre, then die
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.teleportTo(bellPos.getX() + 20.5, player.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, bellPos.getX() + 20, bellPos.getZ()
					+ 12), bellPos.getZ() + 12.5);
			});
			context.waitTicks(20);
			// killed by a creature: an iron golem beside the hunter, which the scene hides
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				net.minecraft.world.entity.animal.golem.IronGolem golem = net.minecraft.world.entity.EntityTypes.IRON_GOLEM.create(server.overworld(),
					net.minecraft.world.entity.EntitySpawnReason.COMMAND);
				golem.snapTo(player.getX() + 2.5, player.getY(), player.getZ() + 1.0, 0.0F, 0.0F);
				server.overworld().addFreshEntity(golem);
			});
			context.waitTicks(10);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				net.minecraft.world.entity.animal.golem.IronGolem golem =
					server.overworld().getEntitiesOfClass(net.minecraft.world.entity.animal.golem.IronGolem.class, player.getBoundingBox().inflate(6.0)).getFirst();
				for (int i = 0; i < 12 && player.isAlive(); i++) {
					player.damageCooldownTime = 0;
					player.hurtServer(server.overworld(), player.damageSources().mobAttack(golem), 60.0F);
				}
			});
			context.waitForScreen(DeathScreen.class);
			check(context.computeOnClient(mc -> life.shizune.mistinn.client.death.DeathScene.cause() == life.shizune.mistinn.client.death.DeathScene.Cause.CREATURE),
				"the scene knows a creature did it");
			check(context.computeOnClient(mc -> mc.gui.screen() instanceof life.shizune.mistinn.client.death.MissionEndScreen), "death opens the mission-end screen");
			context.waitTicks(20);
			context.takeScreenshot("death-scene-kneel");
			context.waitTicks(24);
			context.takeScreenshot("death-scene-fallen");
			context.waitTicks(14);
			context.takeScreenshot("death-scene-smoke");
			context.waitTicks(52);
			context.takeScreenshot("mission-end");
			world.getServer().runOnServer(server -> server.overworld().getEntities(net.minecraft.world.entity.EntityTypes.IRON_GOLEM, g -> true).forEach(net.minecraft.world.entity.Entity::discard));
			DeathMark mark = context.computeOnClient(mc -> mc.player.getAttached(MistinnAttachments.DEATH_MARK));
			check(mark != null, "the client knows where the hunter fell");
			int residue = world.getServer().computeOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				GlobalPos at = player.getAttached(MistinnAttachments.DEATH_MARK).pos();
				check(server.overworld().getBlockState(at.pos()).is(MistinnBlocks.GRAVESTONE), "a gravestone stands where the hunter fell");
				GravestoneBlockEntity stone = (GravestoneBlockEntity) server.overworld().getBlockEntity(at.pos());
				check(SaltService.get(player) == 0, "the salt left the hunter");
				// nothing fell to the ground: it is all in the stone
				check(server.overworld().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at.pos()).inflate(8.0)).isEmpty(),
					"nothing the hunter carried lies on the ground");
				java.util.List<life.shizune.mistinn.residue.Kept> kept = stone.items();
				check(kept.stream().anyMatch(k -> k.stack().is(MistinnItems.HELMETS.get(2))), "the stone keeps the worn helmet: " + kept);
				check(kept.stream().anyMatch(k -> k.where().equals(life.shizune.mistinn.residue.Kept.SLOT) && k.index() == 2 && k.stack().is(Items.IRON_SWORD)), "and the sword from hotbar slot 3");
				check(kept.stream().anyMatch(k -> k.where().equals(life.shizune.mistinn.residue.Kept.BACKPACK)), "and the backpack");
				check(kept.stream().anyMatch(k -> k.stack().is(Items.GOLD_INGOT) && k.stack().getCount() == 7), "and the gold from the pockets");
				check(GridService.get(player).backpack().isEmpty() && GridService.get(player).pockets().isEmpty(), "the hunter carries none of it");
				return stone.salt();
			});
			check(residue == 1234, "the gravestone holds all 1234 salt, got " + residue);

			returnToMission(context);
			context.waitTicks(40);
			connection.waitForChunksRender();
			double distanceToBell = context.computeOnClient(mc -> Math.sqrt(mc.player.blockPosition().distSqr(bellPos)));
			check(distanceToBell < 3.0, "the hunter came back at the bell, distance " + distanceToBell);
			context.takeScreenshot("respawn-at-bell-minimap");

			// ── Take the residue back ───────────────────────────────
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos stone = player.getAttached(MistinnAttachments.DEATH_MARK).pos().pos();
				player.teleportTo(player.level(), stone.getX() - 1.5, stone.getY(), stone.getZ() + 0.5, java.util.Set.of(), -90.0F, 25.0F, true);
			});
			context.waitTicks(40);
			context.takeScreenshot("gravestone");
			int recovered = world.getServer().computeOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos stone = player.getAttached(MistinnAttachments.DEATH_MARK).pos().pos();
				ResidueService.open(player, stone);
				check(server.overworld().getBlockState(stone).isAir(), "the gravestone is gone once opened");
				check(player.getAttached(MistinnAttachments.DEATH_MARK) == null, "the map mark is cleared");
				// everything back where it was
				check(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(MistinnItems.HELMETS.get(2)), "the helmet is worn again");
				check(player.getInventory().getItem(2).is(Items.IRON_SWORD), "the sword is back in its slot");
				check(GridService.get(player).backpack().is(MistinnItems.BACKPACKS.get(1)) && GridService.get(player).mask().is(MistinnItems.MASKS.get(1)), "the backpack and mask are worn again");
				int gold = 0;
				for (Area area : new Area[] {Area.POCKETS, Area.RIG, Area.BACKPACK}) {
					for (Placed placed : GridService.get(player).items(area)) {
						if (placed.stack().is(Items.GOLD_INGOT)) {
							gold += placed.stack().getCount();
						}
					}
				}
				check(gold == 7, "the gold is back in the grid: " + gold);
				// clear the test gear again
				player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, ItemStack.EMPTY);
				player.getInventory().setItem(2, ItemStack.EMPTY);
				return SaltService.get(player);
			});
			// and the first residue taken back is an achievement, which pays its own salt
			check(recovered == 1234 + life.shizune.mistinn.achievement.Achievement.RESIDUE.reward, "all salt came back, with the achievement's, got " + recovered);
			context.waitTicks(10);
			context.takeScreenshot("residue-recovered");

			ClientGridChecks.run(context, world);
			ClientBodyChecks.run(context, world);
			ClientLighthouseChecks.run(context, world);
		}
	}

	/** The golden bell stands on the ground; the lamp room floor is this far above it. */
	static final int LAMP_DROP = Lighthouse.LAMP_ROOM;

	/** The left button as the game numbers it; GLFW's 0 is not the left button here. */
	static final int LEFT = com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;

	/** Window position of a hotbar slot of the open screen. */
	static double[] slotCentre(final ClientGameTestContext context, final int hotbarIndex) {
		return context.computeOnClient(mc -> {
			net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.gui.screen();
			net.minecraft.world.inventory.Slot slot = screen.getMenu().slots.stream()
				.filter(s -> s.container instanceof net.minecraft.world.entity.player.Inventory && s.getContainerSlot() == hotbarIndex).findFirst().orElseThrow();
			double[] gui = GridPanel.slotCentre(slot);
			double scale = mc.getWindow().getGuiScale();
			return new double[] {gui[0] * scale, gui[1] * scale};
		});
	}

	/** Window position of any slot of the open screen's menu, by menu index. */
	static double[] menuSlot(final ClientGameTestContext context, final int index) {
		return context.computeOnClient(mc -> {
			net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> screen = (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.gui.screen();
			double[] gui = GridPanel.slotCentre(screen.getMenu().slots.get(index));
			double scale = mc.getWindow().getGuiScale();
			return new double[] {gui[0] * scale, gui[1] * scale};
		});
	}

	static void socket(final ClientGameTestContext context, final GridPanel.Socket socket) {
		double[] at = context.computeOnClient(mc -> {
			double[] gui = GridPanel.socketCentre(socket);
			check(gui != null, "the screen shows the " + socket + " socket");
			double scale = mc.getWindow().getGuiScale();
			return new double[] {gui[0] * scale, gui[1] * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(2);
	}

	private static void bellRules(final ServerPlayer player, final BlockPos first) {
		ServerLevel level = player.level();
		BlockPos second = first.east(2);
		BlockPos ore = first.east(4);
		level.setBlockAndUpdate(first, MistinnBlocks.GOLDEN_BELL.defaultBlockState());
		level.setBlockAndUpdate(second, MistinnBlocks.GOLDEN_BELL.defaultBlockState());
		level.setBlockAndUpdate(ore, MistinnBlocks.ORE_BELL.defaultBlockState());
		Body injured = BodyService.damage(Body.FULL, BodyPart.LEFT_LEG, 24.0F);
		Wounds wounded = Wounds.NONE.with(BodyPart.LEFT_LEG, Wounds.Wound.NONE.fractured(true));
		BodyService.set(player, injured);
		WoundService.set(player, wounded);
		float health = player.getHealth();
		player.getFoodData().setFoodLevel(11);
		player.getFoodData().setSaturation(2.0F);
		ringBell(player, first);
		check(GlobalPos.of(level.dimension(), first).equals(player.getAttached(MistinnAttachments.BELL)), "ringing a ready golden bell binds it");
		check(!injured.equals(BodyService.get(player)) && !WoundService.get(player).any() && player.getFoodData().getFoodLevel() == 20,
			"a ready bell restores the hunter: parts whole, wounds closed, fed (" + health + " before)");
		ringBell(player, second);
		GlobalPos secondBell = GlobalPos.of(level.dimension(), second);
		check(secondBell.equals(player.getAttached(MistinnAttachments.BELL)), "a different golden bell can be rung immediately");
		ringBell(player, first);
		check(GlobalPos.of(level.dimension(), first).equals(player.getAttached(MistinnAttachments.BELL)), "a cooling bell can be the hunter's checkpoint again");
		player.setAttached(MistinnAttachments.BELL, secondBell);
		BodyService.set(player, injured);
		BlockEntity bell = level.getBlockEntity(first);
		check(bell != null, "the physical bell holds its own cooldown");
		CompoundTag saved = bell.saveWithFullMetadata(level.registryAccess());
		level.removeBlockEntity(first);
		level.setBlockEntity(java.util.Objects.requireNonNull(BlockEntity.loadStatic(first, level.getBlockState(first), saved, level.registryAccess())));
		ringBell(player, first);
		check(injured.equals(BodyService.get(player)), "a cooling bell stays on cooldown after reloading its saved data, and mends no one");
		player.setAttached(MistinnAttachments.BELL, secondBell);
		check(!Block.getDrops(level.getBlockState(ore), level, ore, level.getBlockEntity(ore)).isEmpty(), "an unclaimed one-time bell drops when broken");
		BodyService.set(player, injured);
		WoundService.set(player, wounded);
		ringBell(player, ore);
		check(GlobalPos.of(level.dimension(), ore).equals(player.getAttached(MistinnAttachments.BELL)), "a one-time bell binds on its first ring");
		check(!injured.equals(BodyService.get(player)) && !WoundService.get(player).any(), "and restores the hunter as well");
		check(Block.getDrops(level.getBlockState(ore), level, ore, level.getBlockEntity(ore)).isEmpty(), "a claimed one-time bell cannot be picked up to reset it");
		player.setAttached(MistinnAttachments.BELL, secondBell);
		BodyService.set(player, injured);
		ringBell(player, ore);
		check(GlobalPos.of(level.dimension(), ore).equals(player.getAttached(MistinnAttachments.BELL)), "a one-time bell still holds its owner after they rested elsewhere");
		check(injured.equals(BodyService.get(player)), "but mends no one twice");
		level.setBlockAndUpdate(first, Blocks.AIR.defaultBlockState());
		level.setBlockAndUpdate(second, Blocks.AIR.defaultBlockState());
		level.setBlockAndUpdate(ore, Blocks.AIR.defaultBlockState());
		BodyService.restoreAll(player);
		WoundService.clearAll(player);
		player.getFoodData().setFoodLevel(20);
		player.getFoodData().setSaturation(5.0F);
	}

	private static void ringBell(final ServerPlayer player, final BlockPos pos) {
		ServerLevel level = player.level();
		level.getBlockState(pos).useWithoutItem(level, player, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}

	/** The use's sounds were played, each at least once. */
	static void heard(final ClientGameTestContext context, final String what, final String... sounds) {
		java.util.List<String> log = context.computeOnClient(mc -> java.util.List.copyOf(life.shizune.mistinn.client.medical.TreatmentSounds.LOG));
		for (String sound : sounds) {
			check(log.contains(sound), what + " plays " + sound + ", heard " + log);
		}
	}

	/** Picks "> Return to the mission" on the mission-end screen with the real mouse. */
	static void returnToMission(final ClientGameTestContext context) {
		double[] at = context.computeOnClient(mc -> {
			double[] gui = ((life.shizune.mistinn.client.death.MissionEndScreen) mc.gui.screen()).choiceCentre(0);
			double scale = mc.getWindow().getGuiScale();
			return new double[] {gui[0] * scale, gui[1] * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(LEFT);
	}

	static void mouse(final ClientGameTestContext context, final Area area, final int section, final int cx, final int cy) {
		double[] at = context.computeOnClient(mc -> {
			double[] gui = GridPanel.cellCentre(area, section, cx, cy);
			check(gui != null, "the grid panel shows " + area + " " + section);
			double scale = mc.getWindow().getGuiScale();
			return new double[] {gui[0] * scale, gui[1] * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(2);
	}

	static void carried(final TestSingleplayerContext world, final net.minecraft.world.item.Item item, final String what) {
		world.getServer().runOnServer(server -> {
			ItemStack carried = server.getPlayerList().getPlayers().getFirst().containerMenu.getCarried();
			check(carried.is(item), what + ", cursor holds " + carried);
		});
	}

	static void at(final TestSingleplayerContext world, final Area area, final int section, final net.minecraft.world.item.Item item, final String what) {
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			GridInventory inv = GridService.get(player);
			check(inv.items(area).stream().anyMatch(p -> p.section() == section && p.stack().is(item)), what + ": " + inv.items(area) + ", cursor " + player.containerMenu.getCarried());
		});
	}

	static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
	}
}

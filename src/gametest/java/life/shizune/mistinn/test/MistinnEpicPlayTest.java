package life.shizune.mistinn.test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.client.epic.EpicNameScreen;
import life.shizune.mistinn.client.epic.Legacy;
import life.shizune.mistinn.client.epic.LegacyScreen;
import life.shizune.mistinn.client.guide.HunterGuideScreen;
import life.shizune.mistinn.client.story.StoryCardScreen;
import life.shizune.mistinn.epic.EpicService;
import life.shizune.mistinn.epic.EpicState;
import life.shizune.mistinn.epic.EpicStep;
import life.shizune.mistinn.epic.UnsentLetterItem;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.station.StaffRole;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.udasru.Udasru;
import life.shizune.mistinn.udasru.UdasruPlaces;
import life.shizune.mistinn.udasru.UdasruSites;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The epic as a player's own hands play it, not through the test hooks: a tower bell rung with a right-click and a
 * weapon in hand, a letter read by using it, the save closed and opened again on the way (nothing undone, nothing given
 * twice, nothing built twice), the name typed into the Chronicler's screen and written with its button, and the pack
 * sealed from the guide's button. Every button inside the epic clicks with the epic's own sound.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnEpicPlayTest implements FabricClientGameTest {
	private static final UdasruPlaces.Tower FIRST = UdasruPlaces.Tower.ANCHOR_HILLS;
	/** The mouse's buttons, as the game numbers them. */
	private static final int LEFT = com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;
	private static final int RIGHT = com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		Path pack = Path.of("epic_play_pack.dat").toAbsolutePath();
		context.runOnClient(mc -> {
			Legacy.override = pack;
			Legacy.reread();
		});
		try {
			Files.deleteIfExists(pack);
		} catch (java.io.IOException ignored) {
			// replaced when sealed
		}
		List<String> heard = new CopyOnWriteArrayList<>();
		SoundEventListener listener = (sound, events, range) -> heard.add(sound.getIdentifier().toString());
		context.runOnClient(mc -> mc.getSoundManager().addListener(listener));

		// every use of a block, as early as any handler sees it, on either side
		List<String> uses = new CopyOnWriteArrayList<>();
		net.minecraft.resources.Identifier early = life.shizune.mistinn.Mistinn.id("epic_play_early");
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.addPhaseOrdering(early, net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE);
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register(early, (player, level, hand, hit) -> {
			uses.add((level.isClientSide() ? "client " : "server ") + hand + " " + hit.getBlockPos() + " " + player.getItemInHand(hand).getItem());
			return net.minecraft.world.InteractionResult.PASS;
		});
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.addPhaseOrdering(early, net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE);
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register(early, (player, level, hand, entity, hit) -> {
			uses.add((level.isClientSide() ? "client " : "server ") + "entity " + entity + " " + player.getItemInHand(hand).getItem());
			return net.minecraft.world.InteractionResult.PASS;
		});
		net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.addPhaseOrdering(early, net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE);
		net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register(early, (player, level, hand) -> {
			uses.add((level.isClientSide() ? "client " : "server ") + "item " + player.getItemInHand(hand).getItem());
			return net.minecraft.world.InteractionResult.PASS;
		});
		WorldMode.choose(WorldMode.EPIC);
		Hardship.choose(Hardship.HUNTER);
		TestWorldSave save;
		BlockPos[] bell = new BlockPos[1];
		List<String> builtBefore = new ArrayList<>();
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setWorldType(
			new WorldCreationUiState.WorldTypeEntry(s.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(Udasru.PRESET))))
			.create()) {
			save = world.getWorldSave();
			context.waitTicks(100);
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("weather clear");
			// a fall before any tower is rung: the Hunter's rule keeps everything, and 3412 wakes at the inn
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				EpicService.heard(player, StaffRole.INNKEEPER, "wake");
				go(player, -200, 1440);
				life.shizune.mistinn.salt.SaltService.set(player, 500);
			});
			fall(context, world);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				BlockPos inn = server.overworld().getAttached(EpicService.INN);
				check(player.blockPosition().distSqr(inn) < 24 * 24, "before any tower, 3412 wakes at the inn: " + player.blockPosition() + " by " + inn);
				kept(server, player, "a fall before any tower");
			});
			// out of the inn and the fog (the road's own steps), up to the first tower's belfry
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				EpicService.heard(player, StaffRole.INNKEEPER, "wake");
				go(player, FIRST.x, UdasruPlaces.OUT_OF_THE_FOG_Z - 40);
				EpicService.look(server);
				check(EpicService.state(server).at() == EpicStep.FIRST_TOWER, "out of the fog: " + EpicService.state(server).at());
				build(server, "tower_" + FIRST.id);
				ServerLevel level = server.overworld();
				bell[0] = towerBell(level);
				check(level.getBlockState(bell[0]).is(Blocks.BELL), "the tower's bell hangs: " + bell[0]);
				// a mark left in the belfry, to see the tower is not built over again
				level.setBlockAndUpdate(bell[0].offset(3, -5, 3), Blocks.GOLD_BLOCK.defaultBlockState());
				player.teleportTo(level, bell[0].getX() + 2.5, bell[0].getY() - 4, bell[0].getZ() + 0.5, Set.of(), 90.0F, 0.0F, true);
			});
			// the tower's chunks reach the hunter's own game
			// (a story card pauses a single-player world, chunks and all: the hunter reads it and puts it away first)
			for (int i = 0; i < 60 && !context.computeOnClient(mc -> mc.level.getBlockState(bell[0]).is(Blocks.BELL)); i++) {
				context.runOnClient(mc -> {
					if (mc.gui.screen() != null) {
						mc.gui.screen().onClose();
					}
				});
				context.waitTicks(10);
			}
			String client = context.computeOnClient(mc -> "client at " + mc.player.position() + ", has chunk " + mc.level.hasChunk(bell[0].getX() >> 4, bell[0].getZ() >> 4)
				+ ", bell " + mc.level.getBlockState(bell[0]) + ", floor " + mc.level.getBlockState(bell[0].below(5)) + ", shaft " + mc.level.getBlockState(bell[0].offset(4, -10, 0))
				+ ", ground " + mc.level.getBlockState(bell[0].offset(0, -40, 10)));
			String served = world.getServer().computeOnServer(sv -> "server floor " + sv.overworld().getBlockState(bell[0].below(5)) + ", shaft "
				+ sv.overworld().getBlockState(bell[0].offset(4, -10, 0)) + ", player " + player(sv).position());
			check(context.computeOnClient(mc -> mc.level.getBlockState(bell[0]).is(Blocks.BELL)), "the hunter's game sees the tower: " + client + " / " + served);
			context.waitTicks(10);
			closeScreens(context);
			// a weapon in hand, as 3412 always has, and the bell rung with a right-click
			context.getInput().pressKey(o -> o.keyHotbarSlots[0]);
			context.getInput().lookAt(bell[0]);
			context.waitTicks(2);
			check(context.computeOnClient(mc -> life.shizune.mistinn.weapon.WeaponStyle.of(mc.player.getMainHandItem()) != null), "a weapon in hand");
			String seen = context.computeOnClient(mc -> mc.player.position() + " yaw " + mc.player.getYRot() + " pitch " + mc.player.getXRot() + " sees "
				+ (mc.hitResult instanceof BlockHitResult hit ? mc.level.getBlockState(hit.getBlockPos()) + " at " + hit.getBlockPos() : String.valueOf(mc.hitResult)));
			check(context.computeOnClient(mc -> mc.hitResult instanceof BlockHitResult hit && mc.level.getBlockState(hit.getBlockPos()).is(Blocks.BELL)),
				"looking at the bell: " + seen);
			String before = context.computeOnClient(mc -> "screen " + mc.gui.screen() + ", using " + mc.player.isUsingItem() + ", aim " + mc.hitResult.getType()
				+ (mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult e ? " " + e.getEntity() : "") + ", delay " + mc.player.getAttackStrengthScale(0.0F));
			context.getInput().pressMouse(RIGHT);
			context.waitTicks(10);
			world.getServer().runOnServer(server -> {
				EpicState state = EpicService.state(server);
				uses.add(before);
				check(state.rungTower(FIRST.bit()) && state.at() == EpicStep.CAPITAL, "the first tower rung by hand: " + state + "; uses " + uses);
				ServerPlayer player = player(server);
				check(player.getRespawnConfig() != null && player.getRespawnConfig().respawnData().pos().distSqr(new BlockPos(FIRST.x, player.getRespawnConfig()
					.respawnData().pos().getY(), FIRST.z)) < 12 * 12, "and 3412 will wake at it: " + player.getRespawnConfig());
				// a letter in hand, read by using it, looking out over the wall
				player.getInventory().setItem(8, UnsentLetterItem.letter(FIRST.ordinal()));
				builtBefore.addAll(UdasruSites.built(server));
			});
			context.waitTicks(5);
			closeScreens(context);
			context.getInput().pressKey(o -> o.keyHotbarSlots[8]);
			context.getInput().lookAt(-90.0F, 0.0F);
			context.waitTicks(2);
			context.getInput().pressMouse(RIGHT);
			context.waitTicks(10);
			world.getServer().runOnServer(server -> check(EpicService.state(server).letters() == 1, "the letter read by using it: " + EpicService.state(server)));
			// out of the fog, the anchor hills told by name, once
			context.waitTicks(25);
			world.getServer().runOnServer(server -> check((player(server).getAttachedOrElse(life.shizune.mistinn.epic.EpicRegions.SEEN, 0)
				& 1 << life.shizune.mistinn.udasru.UdasruRegion.ANCHOR_HILLS.ordinal()) != 0, "the anchor hills shown by name as 3412 came into them"));
		}

		// the save opened again, half way along the road
		try (TestSingleplayerContext world = save.open()) {
			context.waitTicks(80);
			world.getServer().runOnServer(server -> {
				check(WorldMode.of(server) == WorldMode.EPIC && Hardship.of(server) == Hardship.HUNTER, "still the epic, at the Hunter's hardship");
				EpicState state = EpicService.state(server);
				check(state.at() == EpicStep.CAPITAL && state.rungTower(FIRST.bit()) && state.letters() == 1, "the road kept: " + state);
				ServerPlayer player = player(server);
				check(player.blockPosition().distSqr(bell[0]) < 12 * 12, "3412 opens the save where they stood, not back in bed: " + player.blockPosition());
				int weapons = 0;
				for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
					if (life.shizune.mistinn.weapon.WeaponStyle.of(player.getInventory().getItem(i)) != null) {
						weapons++;
					}
				}
				check(weapons == life.shizune.mistinn.weapon.WeaponStyle.values().length, "and is not dressed a second time: " + weapons + " weapons");
				check(server.overworld().getBlockState(bell[0].offset(3, -5, 3)).is(Blocks.GOLD_BLOCK), "the tower not built over again");
				check(UdasruSites.built(server).containsAll(builtBefore), "nothing built forgotten");
				check(player.getRespawnConfig() != null && player.getRespawnConfig().respawnData().pos().distSqr(new BlockPos(FIRST.x, player.getRespawnConfig()
					.respawnData().pos().getY(), FIRST.z)) < 12 * 12, "still waking at the rung tower");
			});
			// the tower's bell, rung by hand, earned the epic's achievement for it (and its salt; the fall must take none of
			// what is held now)
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(life.shizune.mistinn.achievement.AchievementService.has(player, life.shizune.mistinn.achievement.Achievement.EPIC_FIRST_TOWER),
					"the first tower's bell earns its achievement");
				life.shizune.mistinn.salt.SaltService.set(player, 500);
			});
			fall(context, world);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(Math.abs(player.getX() - FIRST.x) < 4 && Math.abs(player.getZ() - (FIRST.z + 6)) < 4, "a fall wakes 3412 at the rung tower's door: "
					+ player.blockPosition());
				kept(server, player, "a fall after the tower");
				// into the capital, on foot as far as the road can tell
				go(player, 0, 40);
			});
			context.waitTicks(30);
			check(world.getServer().computeOnServer(server -> EpicService.state(server).at()) == EpicStep.CHRONICLER, "in the capital, the Chronicler waits");
			talk(context, world, "capital_library", StaffRole.CHRONICLER, EpicStep.REGENT);
			talk(context, world, "capital_palace", StaffRole.REGENT, EpicStep.BELLS);
			// from the palace, the map: M, zoomed all the way out, dragged until the first tower shows, and clicked
			closeScreens(context);
			context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.getKey("key.keyboard.m"));
			context.waitForScreen(life.shizune.mistinn.client.worldmap.ExploredMapScreen.class);
			double scale = context.computeOnClient(mc -> (double) mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth());
			double[] middle = context.computeOnClient(mc -> new double[] {mc.getWindow().getScreenWidth() / 2.0, mc.getWindow().getScreenHeight() / 2.0});
			context.getInput().setCursorPos(middle[0], middle[1]);
			for (int i = 0; i < 6; i++) {
				context.getInput().scroll(-1.0);
				context.waitTicks(1);
			}
			context.getInput().holdMouse(LEFT);
			for (int i = 0; i < 10; i++) {
				context.getInput().moveCursor(0.0, -9.0 * scale);
				context.waitTicks(1);
			}
			context.getInput().releaseMouse(LEFT);
			context.waitTicks(2);
			double[] tower = context.computeOnClient(mc -> {
				double[] gui = ((life.shizune.mistinn.client.worldmap.ExploredMapScreen) mc.gui.screen()).toScreen(FIRST.x + 0.5, FIRST.z + 0.5);
				check(gui[0] > 4 && gui[1] > 4 && gui[0] < mc.gui.screen().width - 4 && gui[1] < mc.gui.screen().height - 4, "the rung tower shows on the map: " + gui[0] + "," + gui[1]);
				return new double[] {gui[0] * scale, gui[1] * scale};
			});
			context.getInput().setCursorPos(tower[0], tower[1]);
			context.waitTicks(2);
			context.getInput().pressMouse(LEFT);
			context.waitTicks(40);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(Math.abs(player.getX() - FIRST.x) < 4 && Math.abs(player.getZ() - FIRST.z) < 12, "a click on the map, and the bell carries 3412 to the tower: "
					+ player.blockPosition());
			});
			world.getServer().runOnServer(server -> {
				// to the last page: the Chronicler asks for the name
				server.overworld().setAttached(EpicService.STATE, EpicService.state(server).at(EpicStep.NAME));
				ServerPlayNetworking.send(player(server), new EpicService.AskNamePayload(true));
			});
			context.waitFor(mc -> {
				if (mc.gui.screen() instanceof StoryCardScreen card) {
					card.onClose();
				}
				return mc.gui.screen() instanceof EpicNameScreen;
			}, 2400);
			context.getInput().typeChars("小石頭");
			heard.clear();
			click(context, "epic.mistinn.name.write");
			context.waitTicks(10);
			check(context.computeOnClient(mc -> heard.contains(MistinnSounds.EPIC_CLICK.location().toString())), "a button in the epic clicks with its own sound: " + heard);
			world.getServer().runOnServer(server -> {
				EpicState state = EpicService.state(server);
				check(state.at() == EpicStep.ENDED && state.name().equals("小石頭"), "the name typed and written: " + state);
				check(carries(player(server), MistinnItems.LEGACY_SEAL), "the pack seal given, in the pack or the pockets");
			});
			context.waitFor(mc -> {
				if (mc.gui.screen() instanceof StoryCardScreen card) {
					card.onClose();
				} else if (mc.gui.screen() instanceof life.shizune.mistinn.client.story.SapphireStarScreen star) {
					star.onClose();
				}
				EpicState seen = mc.level.getAttached(EpicService.STATE);
				return seen != null && seen.at() == EpicStep.ENDED && mc.gui.screen() == null;
			}, 2400);
			// the pack sealed from the guide's own button
			context.setScreen(HunterGuideScreen::new);
			context.waitTicks(5);
			check(context.computeOnClient(mc -> HunterGuideScreen.pageKey(61).endsWith(".epic") && HunterGuideScreen.pageKey(2).endsWith(".2")),
				"in the epic the guide is the library's copy: Udasru where the station's book says the zone is empty");
			click(context, "epic.mistinn.legacy.title");
			context.waitForScreen(LegacyScreen.class);
			click(context, "epic.mistinn.legacy.seal");
			context.waitTicks(10);
			int sealed = context.computeOnClient(mc -> Legacy.pack().size());
			check(sealed >= 14, "the pack sealed from the guide: " + sealed);
			context.runOnClient(mc -> mc.gui.setScreen(null));
		}
		context.runOnClient(mc -> {
			mc.getSoundManager().removeListener(listener);
			Legacy.override = null;
			Legacy.reread();
		});
	}

	/** 3412 falls (a heavy blow, again and again), the scene plays, and "return to the mission" is picked with the mouse. */
	private static void fall(final ClientGameTestContext context, final TestSingleplayerContext world) {
		closeScreens(context);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			for (int i = 0; i < 40 && player.isAlive(); i++) {
				player.damageCooldownTime = 0;
				player.hurtServer(server.overworld(), player.damageSources().generic(), 200.0F);
			}
			check(!player.isAlive(), "3412 falls");
		});
		context.waitFor(mc -> mc.gui.screen() instanceof life.shizune.mistinn.client.death.MissionEndScreen, 600);
		// its choices answer only once the scene has played
		context.waitTicks(130);
		double[] at = context.computeOnClient(mc -> {
			double[] gui = ((life.shizune.mistinn.client.death.MissionEndScreen) mc.gui.screen()).choiceCentre(0);
			double scale = (double) mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth();
			return new double[] {gui[0] * scale, gui[1] * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(2);
		context.getInput().pressMouse(LEFT);
		context.waitFor(mc -> mc.player != null && mc.player.isAlive() && !(mc.gui.screen() instanceof life.shizune.mistinn.client.death.MissionEndScreen), 600);
		context.waitTicks(20);
	}

	/** After a fall: no stone left, nothing taken: the salt, every worn piece, the pack's contents and an arm of every kind. */
	private static void kept(final MinecraftServer server, final ServerPlayer player, final String when) {
		check(life.shizune.mistinn.salt.SaltService.get(player) == 500, when + ": the salt kept: " + life.shizune.mistinn.salt.SaltService.get(player));
		check(!player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).isEmpty() && !player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST).isEmpty()
			&& !player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.LEGS).isEmpty() && !player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).isEmpty(),
			when + ": still dressed head to foot");
		life.shizune.mistinn.grid.GridInventory grid = life.shizune.mistinn.grid.GridService.get(player);
		check(!grid.mask().isEmpty() && !grid.rig().isEmpty() && !grid.backpack().isEmpty(), when + ": mask, rig and pack still worn");
		int carried = 0;
		for (life.shizune.mistinn.grid.Area area : life.shizune.mistinn.grid.GridService.ORDER) {
			carried += grid.items(area).size();
		}
		check(carried > 0, when + ": the pack's contents kept");
		int weapons = 0;
		for (int i = 0; i < 9; i++) {
			if (life.shizune.mistinn.weapon.WeaponStyle.of(player.getInventory().getItem(i)) != null) {
				weapons++;
			}
		}
		check(weapons == life.shizune.mistinn.weapon.WeaponStyle.values().length, when + ": an arm of every kind in hand: " + weapons);
		boolean stone = false;
		life.shizune.mistinn.residue.DeathMark mark = player.getAttached(life.shizune.mistinn.registry.MistinnAttachments.DEATH_MARK);
		if (mark != null) {
			stone = server.overworld().getBlockState(mark.pos().pos()).is(life.shizune.mistinn.registry.MistinnBlocks.GRAVESTONE);
		}
		check(!stone, when + ": no gravestone left behind");
	}

	/** Walks up to someone of this post, right-clicks them, and clicks through what they say until the road moves on. */
	private static void talk(final ClientGameTestContext context, final TestSingleplayerContext world, final String site, final StaffRole role, final EpicStep next) {
		BlockPos[] eye = new BlockPos[1];
		world.getServer().runOnServer(server -> {
			build(server, site);
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			UdasruSites.Site where = UdasruSites.sites().get(site);
			net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(where.minX(), level.getMinY(), where.minZ(), where.maxX() + 1, level.getMaxY(),
				where.maxZ() + 1);
			List<life.shizune.mistinn.station.StationHand> found = level.getEntitiesOfClass(life.shizune.mistinn.station.StationHand.class, box, h -> h.role() == role);
			check(!found.isEmpty(), "someone keeps the " + role + "'s post at " + site);
			life.shizune.mistinn.station.StationHand hand = found.getFirst();
			// standing still to be spoken to (only so the test's aim holds)
			hand.setNoAi(true);
			net.minecraft.world.phys.Vec3 front = hand.position().add(net.minecraft.world.phys.Vec3.directionFromRotation(0.0F, hand.getYRot()).scale(2.2));
			player.teleportTo(level, front.x, hand.getY(), front.z, Set.of(), 0.0F, 0.0F, true);
			eye[0] = BlockPos.containing(hand.getEyePosition());
		});
		// put any card away (it would pause the world) and let the place reach the hunter's own game
		for (int i = 0; i < 60 && context.computeOnClient(mc -> mc.level.getBlockState(eye[0].below(2)).isAir()); i++) {
			context.runOnClient(mc -> {
				if (mc.gui.screen() != null) {
					mc.gui.screen().onClose();
				}
			});
			context.waitTicks(5);
		}
		closeScreens(context);
		context.waitTicks(10);
		context.getInput().lookAt(eye[0]);
		context.waitTicks(2);
		String aim = context.computeOnClient(mc -> String.valueOf(mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult e ? e.getEntity() : mc.hitResult.getType()));
		context.getInput().pressMouse(RIGHT);
		context.waitFor(mc -> mc.gui.screen() instanceof life.shizune.mistinn.client.station.StationTalkScreen, 100);
		// a click anywhere finishes a line, the next goes on
		double[] middle = context.computeOnClient(mc -> new double[] {mc.getWindow().getScreenWidth() / 2.0, mc.getWindow().getScreenHeight() / 4.0});
		context.getInput().setCursorPos(middle[0], middle[1]);
		for (int i = 0; i < 40 && world.getServer().computeOnServer(server -> EpicService.state(server).at()) != next; i++) {
			context.getInput().pressMouse(LEFT);
			context.waitTicks(3);
		}
		check(world.getServer().computeOnServer(server -> EpicService.state(server).at()) == next, role + " heard out by hand (aimed at " + aim + "): the road at " + next);
		closeScreens(context);
	}

	/** Clicks the button on the screen showing this text, with the mouse, where it is drawn. */
	private static void click(final ClientGameTestContext context, final String key) {
		double[] at = context.computeOnClient(mc -> {
			Screen screen = mc.gui.screen();
			check(screen != null, "a screen to click on for " + key);
			for (GuiEventListener child : screen.children()) {
				if (child instanceof AbstractWidget widget && widget.getMessage().getString().equals(Component.translatable(key).getString())) {
					check(widget.active && widget.visible, key + " can be pressed");
					check(widget.getY() + widget.getHeight() <= screen.height && widget.getX() + widget.getWidth() <= screen.width, key + " is on the screen");
					double scale = (double) mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth();
					return new double[] {(widget.getX() + widget.getWidth() / 2.0) * scale, (widget.getY() + widget.getHeight() / 2.0) * scale};
				}
			}
			throw new AssertionError("no button for " + key + " on " + screen);
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(1);
		context.getInput().pressMouse(LEFT);
		context.waitTicks(2);
	}

	/** Closes whatever card or screen the road has put up, so the hands are free. */
	private static void closeScreens(final ClientGameTestContext context) {
		// cards wait in line: put each away until none is left and none comes up a moment later
		for (int quiet = 0; quiet < 10;) {
			boolean clear = context.computeOnClient(mc -> {
				Screen screen = mc.gui.screen();
				if (screen != null) {
					screen.onClose();
				}
				return mc.gui.screen() == null && life.shizune.mistinn.client.story.StoryClient.idle();
			});
			quiet = clear ? quiet + 1 : 0;
			context.waitTicks(1);
		}
	}

	/** Whether the hunter carries one of these, in the pockets or the grid pack. */
	private static boolean carries(final ServerPlayer player, final net.minecraft.world.item.Item item) {
		if (player.getInventory().contains(new ItemStack(item))) {
			return true;
		}
		life.shizune.mistinn.grid.GridInventory grid = life.shizune.mistinn.grid.GridService.get(player);
		for (life.shizune.mistinn.grid.Area area : life.shizune.mistinn.grid.GridService.ORDER) {
			for (life.shizune.mistinn.grid.Placed placed : grid.items(area)) {
				if (placed.stack().is(item)) {
					return true;
				}
			}
		}
		return false;
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void go(final ServerPlayer player, final int x, final int z) {
		ServerLevel level = player.level();
		for (int cx = (x >> 4) - 3; cx <= (x >> 4) + 3; cx++) {
			for (int cz = (z >> 4) - 3; cz <= (z >> 4) + 3; cz++) {
				level.getChunk(cx, cz);
			}
		}
		int y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
		player.teleportTo(level, x + 0.5, y, z + 0.5, Set.of(), 0.0F, 0.0F, true);
	}

	private static void build(final MinecraftServer server, final String id) {
		UdasruSites.Site site = UdasruSites.sites().get(id);
		ServerLevel level = server.overworld();
		for (String before : site.after()) {
			build(server, before);
		}
		for (int cx = (site.minX() >> 4) - 1; cx <= (site.maxX() >> 4) + 1; cx++) {
			for (int cz = (site.minZ() >> 4) - 1; cz <= (site.maxZ() >> 4) + 1; cz++) {
				level.getChunk(cx, cz);
			}
		}
		for (int i = 0; i < 80 && !UdasruSites.built(server).contains(id); i++) {
			UdasruSites.tick(server);
		}
		check(UdasruSites.built(server).contains(id), "built " + id);
	}

	private static BlockPos towerBell(final ServerLevel level) {
		for (int y = level.getMaxY(); y > level.getMinY(); y--) {
			BlockPos at = new BlockPos(FIRST.x, y, FIRST.z);
			if (level.getBlockState(at).is(Blocks.BELL)) {
				return at;
			}
		}
		return new BlockPos(FIRST.x, 0, FIRST.z);
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
		life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn epic play] ok: {}", what);
	}
}

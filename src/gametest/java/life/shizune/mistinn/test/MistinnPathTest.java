package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.client.title.ModeSelectScreen;
import life.shizune.mistinn.food.RustAnchorFood;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.path.PathMemorials;
import life.shizune.mistinn.path.PathService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.terra.Settlements;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import life.shizune.mistinn.path.PathChronicle;

/**
 * 憧憬的屍之道: picked on the mode screen it is always Rust Anchor; the world starts at the
 * highland nearest spawn, the hunter one of its tillers by the unlit hub with a stone spear and
 * bread; their food does not go damp; six crystal dust opens the first chapter; a death hands
 * the way to the next of the settlement, by the hub; and when the twelfth falls the way is cut.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnPathTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		// the mode screen: the path is always Rust Anchor (its hardship screen shows that card alone)
		WorldMode[] mode = new WorldMode[1];
		Hardship[] hardship = new Hardship[1];
		context.setScreen(() -> new ModeSelectScreen((m, h) -> {
			mode[0] = m;
			hardship[0] = h;
		}, () -> { }));
		context.waitTicks(5);
		context.runOnClient(mc -> ((ModeSelectScreen) mc.gui.screen()).pick(WorldMode.PATH));
		context.waitForScreen(life.shizune.mistinn.client.title.HardshipScreen.class);
		check(context.computeOnClient(mc -> ((life.shizune.mistinn.client.title.HardshipScreen) mc.gui.screen()).lit(Hardship.RUST_ANCHOR)),
			"the path's one card, Rust Anchor, is lit");
		context.runOnClient(mc -> ((life.shizune.mistinn.client.title.HardshipScreen) mc.gui.screen()).pick(Hardship.RUST_ANCHOR));
		context.setScreen(net.minecraft.client.gui.screens.TitleScreen::new);
		check(mode[0] == WorldMode.PATH && hardship[0] == Hardship.RUST_ANCHOR, "picking the path goes on at Rust Anchor: " + hardship[0]);
		check(ModeSelectScreen.offered(WorldMode.PATH).equals(java.util.List.of(Hardship.RUST_ANCHOR)), "and its hardship screen offers Rust Anchor alone");

		WorldMode.choose(WorldMode.PATH);
		Hardship.choose(Hardship.RUST_ANCHOR);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			// (not until all the land is drawn: the prologue's card may be there first, and holds the game still)
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("weather clear");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runOnServer(server -> {
				check(WorldMode.of(server) == WorldMode.PATH, "the world walks the path");
				check(Hardship.of(server) == Hardship.RUST_ANCHOR, "at Rust Anchor");
				check(PathService.line(server) != null, "the way starts from a highland");
				check(PathService.line(server).stage() == PathService.Step.GRIT, "with the prologue");
			});

			// the settlement rises and the hunter is set down by its hub
			boolean placed = false;
			for (int i = 0; i < 180 && !placed; i++) {
				context.waitTicks(20);
				placed = world.getServer().computeOnServer(server -> player(server).getAttachedOrElse(PathService.PLACED, false));
			}
			check(placed, "the hunter is brought to the settlement once it stands");
			context.waitTicks(10);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				Settlements.Settlement home = Settlements.of(server, PathService.line(server).domain());
				check(home != null && !home.lit(), "the settlement stands, its hub unlit");
				check(near(player, home.hub(), 6.0), "the hunter is by the hub: " + player.blockPosition() + " / " + home.hub());
				check(player.getInventory().countItem(MistinnItems.WEAPONS.get(WeaponStyle.THRUST).get(WeaponMaterial.STONE)) == 1, "with a stone spear");
				check(player.getInventory().countItem(net.minecraft.world.item.Items.BREAD) == 6, "and bread");
				check(!RustAnchorFood.applies(player), "a tiller's food does not go damp");
				life.shizune.mistinn.terra.Elders.Crown crown = life.shizune.mistinn.terra.Elders.crown(server, home.domain());
				check(crown == null || !crown.out(), "the crown elder sleeps on, though the hub is near its heart");
				// the settlement's people are kin, and speak of the way
				net.minecraft.network.chat.Component said = PathChronicle.kin(player, net.minecraft.util.RandomSource.create(1L));
				check(said != null && said.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents words
					&& words.getKey().startsWith("path.mistinn.kin."), "the settlement's people speak of the way: " + said);
				for (int i = 0; i < 40; i++) {
					String key = ((net.minecraft.network.chat.contents.TranslatableContents) PathChronicle.kin(player, net.minecraft.util.RandomSource.create(i))
						.getContents()).getKey();
					check(!key.equals("path.mistinn.kin.3") && !key.equals("path.mistinn.kin.4"), "and remember no one before anyone has fallen: " + key);
				}
			});
			check(context.computeOnClient(mc -> mc.player.getAttached(PathService.VIEW) != null), "the client is told of the way");
			// the prologue opens on its card: a tiller at the field's edge, looking at the fog
			context.waitFor(mc -> card(mc, "path.mistinn.chapter.0"), 200);
			context.waitTicks(60);
			context.takeScreenshot("path-card-fields");
			closeCard(context);
			String[] firstLook = new String[1];
			firstLook[0] = context.computeOnClient(mc -> mc.player.getSkin().body().texturePath().getPath());
			check(firstLook[0].contains("tiller"), "the hunter wears a tiller's clothes: " + firstLook[0]);
			// each tiller is someone: a strength and a flaw, worn on the body and shown on the panel
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				PathService.Line line = PathService.line(server);
				long seed = life.shizune.mistinn.path.PathTraits.seed(player, line);
				life.shizune.mistinn.path.PathTraits.Strength strength = life.shizune.mistinn.path.PathTraits.strength(seed, 0);
				check(strength == life.shizune.mistinn.path.PathTraits.Strength.NIGHT_EYED || life.shizune.mistinn.path.PathTraits.carries(player),
					"the first tiller's strength is on them: " + strength);
				check(strength == life.shizune.mistinn.path.PathTraits.strength(seed, 0)
					&& life.shizune.mistinn.path.PathTraits.flaw(seed, 0) == life.shizune.mistinn.path.PathTraits.flaw(seed, 0), "the same tiller, the same every time");
			});
			check(context.computeOnClient(mc -> mc.player.getAttached(PathService.VIEW).strength() >= 0 && mc.player.getAttached(PathService.VIEW).flaw() >= 0),
				"and the panel knows them");
			context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
			context.waitTicks(10);
			context.takeScreenshot("path-look");
			context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			world.getConnection().waitForChunksRender();
			context.waitTicks(40);
			context.takeScreenshot("path-start");

			// six crystal dust, carried, opens the first chapter
			world.getServer().runOnServer(server -> player(server).getInventory().add(new ItemStack(MistinnItems.CRYSTAL_DUST, PathService.GRIT)));
			context.waitTicks(30);
			check(stage(world) == PathService.Step.LIGHT, "six dust moves on to lighting the hub: " + stage(world));
			check(context.computeOnClient(mc -> mc.player.getAttached(PathService.VIEW).stage() == PathService.Step.LIGHT), "and the panel shows it");

			// chapters come one at a time: a step already done waits its turn
			world.getServer().runOnServer(server -> {
				PathService.Line line = PathService.line(server);
				server.overworld().setAttached(PathService.LINE,
					new PathService.Line(line.domain(), line.fallen(), line.walker(), PathService.Step.RUIN.ordinal(), line.tide()));
				life.shizune.mistinn.achievement.AchievementService.grant(player(server), life.shizune.mistinn.achievement.Achievement.RUIN_OPENED);
			});
			context.waitTicks(40);
			check(stage(world) == PathService.Step.RUIN, "a ruin opened long before still waits for its chapter: " + stage(world));
			context.waitTicks(PathService.PACE);
			check(stage(world) == PathService.Step.SIEGE, "and then counts: " + stage(world));
			context.waitFor(mc -> card(mc, "path.mistinn.chapter.2"), 200);
			context.waitTicks(60);
			context.takeScreenshot("path-card-record");
			closeCard(context);
			world.getServer().runOnServer(server -> {
				PathService.Line line = PathService.line(server);
				server.overworld().setAttached(PathService.LINE,
					new PathService.Line(line.domain(), line.fallen(), line.walker(), PathService.Step.LIGHT.ordinal(), line.tide()));
			});

			// the walker falls: the next of the settlement takes up the way, at the hub
			die(context, world);
			world.getServer().runOnServer(server -> {
				PathService.Line line = PathService.line(server);
				check(line.fallen().equals(List.of(0)) && line.walker() == 1, "the first has fallen, the second walks: " + line);
				check(line.stage() == PathService.Step.LIGHT, "from where the way had come");
				// with one gone, the settlement sees only that the second holds the spear as the first did
				List<String> noticed = keys(PathChronicle.noticed(player(server), line, net.minecraft.util.RandomSource.create(1L)));
				check(noticed.equals(List.of("path.mistinn.kin.notice.grip")), "the settlement notices the grip, and nothing more yet: " + noticed);
				Settlements.Settlement home = Settlements.of(server, line.domain());
				check(near(player(server), home.hub(), 6.0), "the successor sets out from the hub: " + player(server).blockPosition());
				check(player(server).getInventory().countItem(MistinnItems.WEAPONS.get(WeaponStyle.THRUST).get(WeaponMaterial.STONE)) >= 1, "with a spear of their own");
				check(player(server).gameMode() != GameType.SPECTATOR, "and walks it");
				// the way, laid in stone: the fallen one's name on a memorial, out past the deck toward the highland's edge
				net.minecraft.core.BlockPos stone = memorial(server, home, 0);
				check(stone != null && server.overworld().getBlockState(stone).is(net.minecraft.world.level.block.Blocks.PALE_OAK_SIGN),
					"the fallen one's name stands on a memorial sign outside the homestead");
				double[] way = PathMemorials.outward(home, life.shizune.mistinn.domain.DomainService.get(server, line.domain()));
				double out = (stone.getX() - home.hub().getX()) * way[0] + (stone.getZ() - home.hub().getZ()) * way[1];
				check(out >= Settlements.CLEAR, "past the deck, out toward the highland's edge: " + out);
			});
			context.waitTicks(20);
			check(context.computeOnClient(mc -> mc.player.getAttached(PathService.VIEW).fallen() == 1), "the panel counts the fallen");
			// kneeling at the first one's memorial, the second takes up their strength, once
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				Settlements.Settlement home = Settlements.of(server, PathService.line(server).domain());
				net.minecraft.core.BlockPos stone = memorial(server, home, 0);
				check(server.overworld().getBlockEntity(stone) instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign && PathService.memorialOf(sign) == 0,
					"the memorial names the first to fall");
				long seed = life.shizune.mistinn.path.PathTraits.seed(player, PathService.line(server));
				boolean differs = life.shizune.mistinn.path.PathTraits.strength(seed, 0) != life.shizune.mistinn.path.PathTraits.strength(seed, 1);
				check(PathService.inherit(player, 0), "the second kneels at it");
				check(life.shizune.mistinn.achievement.AchievementService.has(player, life.shizune.mistinn.achievement.Achievement.INHERITED), "and taking it up is remembered");
				check(PathService.line(server).legacy() == (differs ? 0 : -1), "and takes up the first one's strength (unless it is already theirs): "
					+ PathService.line(server).legacy());
				check(!PathService.inherit(player, 5), "no one's strength comes from a name that has not fallen");
			});
			context.waitTicks(5);
			check(context.computeOnClient(mc -> {
				PathService.View view = mc.player.getAttached(PathService.VIEW);
				return view.walker() == 1 && view.strength() >= 0;
			}), "the panel shows the second tiller's own");
			String nextLook = context.computeOnClient(mc -> mc.player.getSkin().body().texturePath().getPath());
			check(nextLook.contains("tiller") && !nextLook.equals(firstLook[0]), "and the successor is plainly someone else: " + nextLook);
			context.takeScreenshot("path-fallen");
			// K opens the way's record here: the chapters, and the names of the fallen
			check(context.computeOnClient(mc -> life.shizune.mistinn.client.path.PathClient.journal(mc) instanceof life.shizune.mistinn.client.path.PathJournalScreen),
				"the journal key opens the way's record");
			context.runOnClient(mc -> mc.gui.setScreen(life.shizune.mistinn.client.path.PathClient.journal(mc)));
			context.waitTicks(10);
			context.takeScreenshot("path-journal");
			context.runOnClient(mc -> mc.gui.setScreen(null));
			// look out from the hub along the memorials
			world.getServer().runOnServer(server -> {
				Settlements.Settlement home = Settlements.of(server, PathService.line(server).domain());
				double[] way = PathMemorials.outward(home, life.shizune.mistinn.domain.DomainService.get(server, home.domain()));
				float yaw = (float) Math.toDegrees(Math.atan2(-way[0], way[1]));
				net.minecraft.core.BlockPos from = home.hub().offset((int) Math.round(way[0] * (Settlements.CLEAR - 4)), 0, (int) Math.round(way[1] * (Settlements.CLEAR - 4)));
				player(server).teleportTo(server.overworld(), from.getX() + 0.5, home.deck() + 1.0, from.getZ() + 0.5, java.util.Set.of(), yaw, 12.0F, true);
			});
			world.getConnection().waitForChunksRender();
			context.waitTicks(20);
			context.takeScreenshot("path-memorial");

			// a fall before ever reaching the homestead is no one's: the way is as it was, and the hunter is brought to it again
			// (in one go: the tick would bring an unplaced hunter to the hub before a later kill)
			world.getServer().runOnServer(server -> {
				player(server).setAttached(PathService.PLACED, false);
				player(server).kill(server.overworld());
			});
			afterDeath(context);
			context.waitTicks(40);
			world.getServer().runOnServer(server -> {
				PathService.Line line = PathService.line(server);
				check(line.fallen().equals(List.of(0)) && line.walker() == 1, "no one of the settlement fell: " + line);
				check(player(server).getAttachedOrElse(PathService.PLACED, false)
					&& near(player(server), Settlements.of(server, line.domain()).hub(), 6.0), "and the hunter is by the hub again: " + player(server).blockPosition());
			});
			context.waitFor(mc -> card(mc, "path.mistinn.chapter.0"), 200);
			closeCard(context);

			// the way comes to the sea: out past the highland, on a beach
			int[] shore = new int[3];
			world.getServer().runOnServer(server -> {
				PathService.Line line = PathService.line(server);
				server.overworld().setAttached(PathService.LINE,
					new PathService.Line(line.domain(), line.fallen(), line.walker(), PathService.Step.SEA.ordinal(), line.tide()));
				life.shizune.mistinn.domain.Domain home = life.shizune.mistinn.domain.DomainService.get(server, line.domain());
				shore[0] = home.centre().getX() + home.radius() + PathService.BEYOND + 60;
				shore[1] = home.centre().getZ();
				server.overworld().getChunk(shore[0] >> 4, shore[1] >> 4);
				shore[2] = server.overworld().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, shore[0], shore[1]);
			});
			world.getServer().runCommand("tp @a " + shore[0] + " " + shore[2] + " " + shore[1]);
			world.getConnection().waitForChunksRender();
			context.waitTicks(30);
			check(stage(world) == PathService.Step.SEA, "far out on plain ground is not the sea yet");
			world.getServer().runCommand("fillbiome " + (shore[0] - 8) + " " + (shore[2] - 2) + " " + (shore[1] - 8) + " "
				+ (shore[0] + 8) + " " + (shore[2] + 8) + " " + (shore[1] + 8) + " minecraft:beach");
			context.waitTicks(30);
			check(stage(world) == PathService.Step.ENDED, "a beach past the highland ends the way: " + stage(world));
			check(world.getServer().computeOnServer(server -> life.shizune.mistinn.achievement.AchievementService.has(player(server),
				life.shizune.mistinn.achievement.Achievement.SEA_SEEN)), "and the sea is remembered");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				check(life.shizune.mistinn.achievement.AchievementService.has(player, life.shizune.mistinn.achievement.Achievement.THE_LAND)
					&& !life.shizune.mistinn.achievement.AchievementService.has(player, life.shizune.mistinn.achievement.Achievement.XIRANG),
					"one fell on the way: the land, not the earth that grows of itself");
				// after the sea the kin ask its colour, or tell of the elder whose grandfather never came back from the fog
				// one source drawn from again and again, as the game does (fresh sources on nearby seeds all draw alike first)
				java.util.Set<String> afterSea = new java.util.HashSet<>();
				net.minecraft.util.RandomSource talk = net.minecraft.util.RandomSource.create(7L);
				for (int i = 0; i < 16; i++) {
					afterSea.add(((net.minecraft.network.chat.contents.TranslatableContents) PathChronicle.kin(player, talk).getContents()).getKey());
				}
				check(afterSea.equals(java.util.Set.of("path.mistinn.kin.ended", "path.mistinn.kin.ended.elder")),
					"after the sea the kin speak of it, and of the elder: " + afterSea);
				PathService.Line none = new PathService.Line(0, List.of(), 0, PathService.Step.ENDED.ordinal(), -1L);
				check(PathChronicle.seaHonour(none) == life.shizune.mistinn.achievement.Achievement.XIRANG, "with no one fallen, it is 息壤");
				String[] weights = {"one", "few", "few", "few", "half", "half", "half", "half", "most", "most", "most"};
				for (int fell = 1; fell <= 11; fell++) {
					String key = ((net.minecraft.network.chat.contents.TranslatableContents) PathChronicle.land(fell).getContents()).getKey();
					check(key.endsWith("." + weights[fell - 1]), "大地 weighs " + fell + " fallen as " + weights[fell - 1] + ": " + key);
				}
			});
			// the sea's card first, then the names
			context.waitFor(mc -> card(mc, "path.mistinn.chapter.5"), 300);
			context.waitTicks(60);
			context.takeScreenshot("path-card-sea");
			closeCard(context);
			context.waitFor(mc -> mc.gui.screen() instanceof life.shizune.mistinn.client.path.PathEndScreen end && end.sea(), 100);
			context.waitTicks(130);
			check(context.computeOnClient(mc -> mc.getSituationalMusic() == life.shizune.mistinn.client.path.PathClient.END), "the end has its own music");
			context.takeScreenshot("path-sea-end");
			// the rest comes up at a click: the voice that moved them, leaving, and then only the walker's own
			context.runOnClient(mc -> ((life.shizune.mistinn.client.path.PathEndScreen) mc.gui.screen()).advance());
			context.waitTicks(20);
			context.takeScreenshot("path-sea-end-own");
			check(context.computeOnClient(mc -> mc.gui.screen() instanceof life.shizune.mistinn.client.path.PathEndScreen), "a first click shows the rest of the end");
			context.runOnClient(mc -> ((life.shizune.mistinn.client.path.PathEndScreen) mc.gui.screen()).advance());
			context.waitTicks(2);
			check(context.computeOnClient(mc -> mc.gui.screen() == null), "the end closes once all of it has come up");
			context.runOnClient(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.advancements.AdvancementsScreen(mc.player.connection.getAdvancements())));
			context.waitTicks(20);
			context.takeScreenshot("path-advancements");
			context.runOnClient(mc -> mc.gui.setScreen(null));

			// eleven down, the last falls: the way is cut
			world.getServer().runOnServer(server -> {
				PathService.Line line = PathService.line(server);
				List<Integer> eleven = new ArrayList<>();
				for (int i = 0; i < PathService.PEOPLE - 1; i++) {
					eleven.add(i);
				}
				server.overworld().setAttached(PathService.LINE,
					new PathService.Line(line.domain(), List.copyOf(eleven), PathService.PEOPLE - 1, PathService.Step.LIGHT.ordinal(), line.tide()));
				// what the walkers before learned has stayed with whoever walks now, and the settlement sees it
				ServerPlayer player = player(server);
				life.shizune.mistinn.bestiary.Bestiary.Entry lizard = life.shizune.mistinn.bestiary.Bestiary.of(life.shizune.mistinn.registry.MistinnEntities.CRYSTAL_LIZARD);
				player.setAttached(life.shizune.mistinn.registry.MistinnAttachments.BESTIARY,
					life.shizune.mistinn.bestiary.BestiaryService.get(player).with(lizard.id(), life.shizune.mistinn.bestiary.Bestiary.TELL_KILLS));
				player.setAttached(life.shizune.mistinn.registry.MistinnAttachments.SKILLS,
					life.shizune.mistinn.skill.SkillService.get(player).with(life.shizune.mistinn.skill.SkillTree.ROOT));
				List<net.minecraft.network.chat.Component> noticed = PathChronicle.noticed(player, PathService.line(server), net.minecraft.util.RandomSource.create(1L));
				List<String> keys = keys(noticed);
				check(keys.containsAll(List.of("path.mistinn.kin.notice.grip", "path.mistinn.kin.notice.knew", "path.mistinn.kin.notice.slide",
					"path.mistinn.kin.notice.afraid", "path.mistinn.kin.uneasy.0")), "with most gone, the settlement has noticed all of it: " + keys);
				net.minecraft.network.chat.Component knew = noticed.get(keys.indexOf("path.mistinn.kin.notice.knew"));
				check(((net.minecraft.network.chat.contents.TranslatableContents) knew.getContents()).getArgs()[2] instanceof net.minecraft.network.chat.Component creature
					&& creature.getString().equals(lizard.type().getDescription().getString()), "the creature only the fallen had fought, by name: " + knew.getString());
				boolean spoken = false;
				for (int i = 0; i < 40 && !spoken; i++) {
					spoken = keys(List.of(PathChronicle.kin(player, net.minecraft.util.RandomSource.create(i)))).getFirst().startsWith("path.mistinn.kin.notice.");
				}
				check(spoken, "and now and then says so");
			});
			die(context, world);
			world.getServer().runOnServer(server -> {
				PathService.Line line = PathService.line(server);
				check(line.stage() == PathService.Step.CUT && line.fallen().size() == PathService.PEOPLE, "the twelfth falls and the way is cut: " + line);
				check(player(server).gameMode() == GameType.SPECTATOR, "the world can only be watched");
				check(life.shizune.mistinn.achievement.AchievementService.has(player(server), life.shizune.mistinn.achievement.Achievement.TWELVE_SLAIN),
					"and all twelve fallen is remembered, mockingly");
			});
			// one who comes back to a cut way in survival is set to watching again
			world.getServer().runCommand("gamemode survival @a");
			context.waitTicks(30);
			check(world.getServer().computeOnServer(server -> player(server).gameMode() == GameType.SPECTATOR), "a cut way stays watched");
			context.waitFor(mc -> mc.gui.screen() instanceof life.shizune.mistinn.client.path.PathEndScreen end && !end.sea(), 300);
			context.waitTicks(250);
			context.takeScreenshot("path-cut-end");
		}
	}

	private static void die(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runCommand("kill @a");
		afterDeath(context);
	}

	private static void afterDeath(final ClientGameTestContext context) {
		context.waitFor(mc -> mc.gui.screen() instanceof life.shizune.mistinn.client.death.MissionEndScreen, 400);
		context.waitFor(mc -> life.shizune.mistinn.client.death.DeathScene.seconds() > life.shizune.mistinn.client.death.DeathScene.SCREEN + 1.8F, 400);
		context.waitTicks(5);
		// a tiller fell, not a hunter: their own last thought, and going on means the next of them
		check(context.computeOnClient(mc -> mc.gui.screen() instanceof life.shizune.mistinn.client.death.MissionEndScreen end
			&& end.quoteKey().startsWith("death.mistinn.quote.path.") && end.onwardKey().startsWith("death.mistinn.return.path")),
			"the death screen is a tiller's: " + context.computeOnClient(mc -> mc.gui.screen() instanceof life.shizune.mistinn.client.death.MissionEndScreen end
				? end.quoteKey() + " / " + end.onwardKey() : String.valueOf(mc.gui.screen())));
		// the mission-end screen's own button is pressed in the hardship test; here only what follows matters
		context.runOnClient(mc -> mc.player.respawn());
		context.waitFor(mc -> mc.player != null && mc.player.isAlive(), 200);
		context.waitTicks(10);
	}

	private static boolean card(final net.minecraft.client.Minecraft mc, final String title) {
		return mc.gui.screen() instanceof life.shizune.mistinn.client.story.StoryCardScreen screen
			&& screen.getTitle().getString().equals(net.minecraft.network.chat.Component.translatable(title).getString());
	}

	private static void closeCard(final ClientGameTestContext context) {
		context.runOnClient(mc -> mc.gui.screen().onClose());
		context.waitTicks(5);
	}

	/** Where the memorial of the {@code index}th to fall stands: a sign near the homestead bearing their name. */
	private static net.minecraft.core.@org.jspecify.annotations.Nullable BlockPos memorial(final MinecraftServer server, final Settlements.Settlement home, final int index) {
		String name = PathChronicle.name(PathService.line(server).fallen().get(index)).getString();
		for (int cx = (home.hub().getX() >> 4) - 4; cx <= (home.hub().getX() >> 4) + 4; cx++) {
			for (int cz = (home.hub().getZ() >> 4) - 4; cz <= (home.hub().getZ() >> 4) + 4; cz++) {
				for (net.minecraft.world.level.block.entity.BlockEntity entity : server.overworld().getChunk(cx, cz).getBlockEntities().values()) {
					if (entity instanceof net.minecraft.world.level.block.entity.SignBlockEntity sign
						&& sign.getText(net.minecraft.world.level.block.entity.SignTextSlot.FRONT).getMessages(false).get(1).getString().equals(name)) {
						return entity.getBlockPos();
					}
				}
			}
		}
		return null;
	}

	private static List<String> keys(final List<net.minecraft.network.chat.Component> said) {
		return said.stream().map(line -> ((net.minecraft.network.chat.contents.TranslatableContents) line.getContents()).getKey()).toList();
	}

	private static PathService.Step stage(final TestSingleplayerContext world) {
		return world.getServer().computeOnServer(server -> PathService.line(server).stage());
	}

	private static boolean near(final ServerPlayer player, final BlockPos at, final double reach) {
		return Math.hypot(player.getX() - (at.getX() + 0.5), player.getZ() - (at.getZ() + 0.5)) <= reach;
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn path] ok: " + what);
	}
}

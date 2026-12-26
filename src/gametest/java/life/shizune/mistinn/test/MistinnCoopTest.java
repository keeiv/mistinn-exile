package life.shizune.mistinn.test;

import com.mojang.blaze3d.platform.NativeImage;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.body.Wounds;
import life.shizune.mistinn.client.combat.HurtDirection;
import life.shizune.mistinn.client.team.TeamClient;
import life.shizune.mistinn.client.team.TeamHud;
import life.shizune.mistinn.epic.EpicService;
import life.shizune.mistinn.epic.EpicState;
import life.shizune.mistinn.epic.EpicStep;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.team.TeamPayload;
import life.shizune.mistinn.team.TeamService;
import life.shizune.mistinn.udasru.Udasru;
import life.shizune.mistinn.udasru.UdasruPlaces;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.entity.monster.zombie.Zombie;

/**
 * Playing together: the other hunters show under the minimap (colour, name, health, the way to them; one who is down in
 * red with the seconds they have left; one in another world says so), a blow shows which way it came from (and a fall
 * shows nothing), and a hunter who joins the epic once it is under way comes in by a rung tower, not at the far inn.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnCoopTest implements FabricClientGameTest {
	private static final int HEALTH = 0xD8483C;
	private static final int DOWN = 0xE0503A;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		// what is sent of another hunter comes through whole
		TeamPayload.Member sent = new TeamPayload.Member(UUID.randomUUID(), "mate", 0x55FF55, Identifier.parse("minecraft:overworld"), 12.5, -40.0, 90.0F,
			true, 0.25F, 41, TeamPayload.BLEEDING | TeamPayload.LOST);
		ByteBuf buf = Unpooled.buffer();
		TeamPayload.Member.CODEC.encode(buf, sent);
		check(TeamPayload.Member.CODEC.decode(buf).equals(sent), "another hunter's health and bleeding time come through the wire");

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("gamerule advance_time false");
			context.waitTicks(20);
			// the panel: one hunter well, one down, one in another world
			double[] at = context.computeOnClient(mc -> new double[] {mc.player.getX(), mc.player.getZ()});
			context.runOnClient(mc -> TeamClient.show(List.of(
				new TeamPayload.Member(UUID.randomUUID(), "Rin", 0x55FFFF, mc.player.level().dimension().identifier(), at[0] + 30, at[1] - 30, 0.0F, false, 0.8F, 0, 7),
				new TeamPayload.Member(UUID.randomUUID(), "Haku", 0xFFAA00, mc.player.level().dimension().identifier(), at[0] - 12, at[1] + 5, 0.0F, true, 0.0F,
					37, 0),
				new TeamPayload.Member(UUID.randomUUID(), "Sixteen_Letters_", 0xFF55FF, Identifier.parse("minecraft:the_nether"), 0, 0, 0.0F, false, 0.5F, 0, TeamPayload.BROKEN))));
			context.waitTicks(5);
			Path shot = context.takeScreenshot(TestScreenshotOptions.of("team-panel").disableCounterPrefix().withDestinationDir(Path.of("coop")));
			int[] seen = colours(shot);
			check(context.computeOnClient(mc -> TeamHud.name(mc.font, "Sixteen_Letters_", 0)).equals("Sixteen_Letters_"), "a name with room for it is whole");
			context.runOnClient(mc -> {
				String cut = TeamHud.name(mc.font, "Sixteen_Letters_", 60);
				check(cut.endsWith("…") && "Sixteen_Letters_".startsWith(cut.substring(0, cut.length() - 1)) && mc.font.width(cut) <= 51,
					"one without ends in an ellipsis, short of what is beside it: " + cut);
			});
			check(seen[0] > 20, "the health bars under the minimap: " + seen[0] + " pixels");
			check(seen[1] > 10, "and the one who is down, in red: " + seen[1] + " pixels");
			context.runOnClient(mc -> TeamClient.show(List.of()));

			// what is wrong with one of them is told, until it is seen to
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
				check(TeamService.hurt(player) == 0, "a sound hunter has nothing to show");
				WoundService.inflict(player, BodyPart.LEFT_ARM, true, true);
				check(TeamService.hurt(player) == (TeamPayload.BLEEDING | TeamPayload.BROKEN), "an arm broken and bleeding: " + TeamService.hurt(player));
				WoundService.set(player, Wounds.NONE);
				check(TeamService.hurt(player) == 0, "and nothing once it is seen to");
			});

			// a blow from a zombie behind: an arc shows; a fall: none
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
				Zombie zombie = EntityTypes.ZOMBIE.create(player.level(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
				zombie.snapTo(player.getX() - Math.sin(Math.toRadians(-player.getYRot())) * -3, player.getY(), player.getZ() - Math.cos(Math.toRadians(player.getYRot())) * 3,
					0.0F, 0.0F);
				player.level().addFreshEntity(zombie);
				player.damageCooldownTime = 0;
				player.hurtServer((ServerLevel) player.level(), player.damageSources().mobAttack(zombie), 1.0F);
				zombie.discard();
			});
			boolean arc = false;
			for (int t = 0; t < 20 && !arc; t++) {
				context.waitTicks(1);
				arc = context.computeOnClient(mc -> HurtDirection.showing() > 0);
			}
			check(arc, "a blow from a creature shows which way it came from");
			context.waitTicks(40);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.damageCooldownTime = 0;
				player.hurtServer((ServerLevel) player.level(), player.damageSources().fall(), 1.0F);
			});
			context.waitTicks(10);
			check(context.computeOnClient(mc -> HurtDirection.showing()) == 0, "a fall, from nowhere in particular, shows nothing");
		}

		// the epic under way: a hunter who comes now comes in by the rung tower, not at the inn
		WorldMode.choose(WorldMode.EPIC);
		Hardship.choose(Hardship.HUNTER);
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setWorldType(
			new WorldCreationUiState.WorldTypeEntry(s.getSettings().worldgenLoadContext().lookupOrThrow(Registries.WORLD_PRESET).getOrThrow(Udasru.PRESET))))
			.create()) {
			context.waitTicks(60);
			world.getServer().runOnServer(server -> {
				UdasruPlaces.Tower tower = UdasruPlaces.Tower.ANCHOR_HILLS;
				server.overworld().setAttached(EpicService.STATE, EpicState.FRESH.withTower(tower.bit()).at(EpicStep.BELLS));
				ServerPlayer player = player(server);
				player.removeAttached(EpicService.DRESSED);
				EpicService.arrive(player);
				double off = Math.hypot(player.getX() - tower.x, player.getZ() - (tower.z + 9));
				check(off < 2.0, "a late hunter comes in before the rung tower's door: " + player.blockPosition() + ", " + off + " off");
				check(player.getRespawnConfig() != null && player.getRespawnConfig().respawnData().pos().closerThan(player.blockPosition(), 2.0),
					"and wakes there after a fall");
				check(player.getAttachedOrElse(EpicService.DRESSED, false), "dressed as 3412 like every hunter of the epic");
			});
			// the ground round them loads as they stand there, and with it the horse tied for them
			context.waitTicks(60);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				List<Horse> horses = player.level().getEntitiesOfClass(Horse.class, player.getBoundingBox().inflate(12.0));
				check(!horses.isEmpty() && horses.getFirst().isTamed(), "with the old horse tied beside them");
			});
		}
		WorldMode.choose(null);
		Hardship.choose(null);
	}

	/** How many pixels are the health bar's red and the downed red. */
	private static int[] colours(final Path shot) {
		try (NativeImage image = NativeImage.read(java.nio.file.Files.newInputStream(shot))) {
			int[] count = new int[2];
			for (int y = 0; y < image.getHeight(); y++) {
				for (int x = image.getWidth() / 2; x < image.getWidth(); x++) {
					int rgb = image.getPixel(x, y) & 0xFFFFFF;
					int bgr = (rgb & 0xFF) << 16 | rgb & 0xFF00 | rgb >> 16 & 0xFF;
					if (rgb == HEALTH || bgr == HEALTH) {
						count[0]++;
					}
					if (rgb == DOWN || bgr == DOWN) {
						count[1]++;
					}
				}
			}
			return count;
		} catch (java.io.IOException error) {
			throw new AssertionError(error);
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError(what);
		}
		life.shizune.mistinn.Mistinn.LOGGER.info("[mistinn coop] ok: {}", what);
	}
}

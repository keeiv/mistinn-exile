package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.hunt.Departure;
import life.shizune.mistinn.hunt.Firstborn;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntTrip;
import life.shizune.mistinn.hunt.Letter;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.trial.Trial;
import life.shizune.mistinn.trial.Trials;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldBuilder;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.Music;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A letter answered in the open, from the table to home again: it is not there too soon, its beast is found and goes for the hunter, and there is a keepsake and somewhere to go back to. */
final class LetterHunt {
	/** How long it is given by itself in such country, in ticks, and how often it is looked at. */
	private static final int LEFT_TO_IT = 900;
	private static final int LOOKS = 30;

	private final Letter letter;
	private final Letter other;
	private final Item keepsake;
	private final Predicate<Entity> fights;
	private final Supplier<@Nullable Music> plays;
	private final Set<Music> fighting;
	private final Music requiem;
	private final String name;

	/** {@code letter} is the one gone after, {@code other} one of the rest, and {@code fights} whether its beast has begun on somebody. */
	LetterHunt(final Letter letter, final Letter other, final Item keepsake, final Predicate<Entity> fights, final Supplier<@Nullable Music> plays, final Set<Music> fighting, final Music requiem) {
		this.letter = letter;
		this.other = other;
		this.keepsake = keepsake;
		this.fights = fights;
		this.plays = plays;
		this.fighting = fighting;
		this.requiem = requiem;
		this.name = letter.kind();
	}

	void run(final ClientGameTestContext context) {
		boolean hidden = context.computeOnClient(mc -> mc.gui.hud.isHidden());
		TestWorldBuilder builder = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(creator -> {
			creator.setSeed("-3412");
			creator.setGameMode(net.minecraft.client.gui.screens.worldselection.WorldCreationUiState.SelectedGameMode.CREATIVE);
		});
		try (TestSingleplayerContext world = builder.create()) {
			world.getConnection().waitForChunksRender();
			for (String command : new String[] {"gamerule spawn_mobs false", "gamerule advance_time false", "gamerule advance_weather false", "difficulty normal", "weather clear", "time set 1800"}) {
				world.getServer().runCommand(command);
			}
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			Vec3 from = world.getServer().computeOnServer(server -> {
				ServerPlayer hunter = hunter(server);
				server.overworld().setAttached(WorldMode.ATTACHMENT, WorldMode.STORY);
				check(Departure.ask(hunter, BlockPos.ZERO, this.letter.kind(), 0, false) == Departure.Result.CLOSED, "the letter is there too soon");
				for (Trial trial : Trial.values()) {
					Trials.give(hunter, trial, false);
				}
				check(Departure.ask(hunter, BlockPos.ZERO, this.letter.kind(), 0, true) == Departure.Result.CLOSED, "it begins a run of hunts");
				Vec3 at = hunter.position();
				check(Departure.ask(hunter, hunter.blockPosition(), this.letter.kind(), 0, false) == Departure.Result.GONE, "nobody sets out");
				check(Departure.ask(hunter, hunter.blockPosition(), this.other.kind(), 0, false) == Departure.Result.BUSY, "both letters at once");
				return at;
			});
			for (int i = 0; i < 260 && world.getServer().computeOnServer(server -> HuntTrip.quarry(hunter(server)) == null); i++) {
				context.waitTicks(10);
			}
			check(world.getServer().computeOnServer(server -> HuntTrip.quarry(hunter(server)) != null), "nowhere was found for it, in all that time");
			this.goesAbout(context, world);
			this.falls(context, world, from);
		} finally {
			context.runOnClient(mc -> {
				if (mc.gui.hud.isHidden() != hidden) {
					mc.gui.hud.toggle();
				}
			});
		}
	}

	/** It is about, calls, comes upon the hunter and goes for them, over whatever there is in the way. */
	private void goesAbout(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = hunter(server);
			Entity there = HuntTrip.quarry(hunter);
			Mistinn.LOGGER.info("[{} hunt] met over {}, {} off", this.name, there.level().getBlockState(there.blockPosition().below()), Math.round(there.distanceTo(hunter)));
			check(HuntTrip.quarry(hunter) instanceof Firstborn one && !one.visiting() && one.beast().kind().equals(this.name), "the letter leads to " + HuntTrip.quarry(hunter));
			this.looksAt(hunter, HuntTrip.quarry(hunter).position(), 30.0, 10.0);
			hunter.setGameMode(GameType.SPECTATOR);
		});
		context.waitTicks(90);
		shot(context, this.name + "-hunt-calls");
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = hunter(server);
			hunter.setGameMode(GameType.SURVIVAL);
			hunter.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 100000, 4, false, false));
			Vec3 at = HuntTrip.quarry(hunter).position();
			BlockPos near = server.overworld().getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing(at.add(26.0, 0.0, 0.0)));
			hunter.teleportTo(server.overworld(), near.getX() + 0.5, near.getY(), near.getZ() + 0.5, Set.of(), 90.0F, 0.0F, true);
		});
		int fought = 0;
		double went = 0.0;
		Vec3 was = null;
		for (int i = 0; i < LEFT_TO_IT / LOOKS; i++) {
			context.waitTicks(LOOKS);
			fought += world.getServer().computeOnServer(server -> this.fights.test(HuntTrip.quarry(hunter(server))) ? 1 : 0);
			Vec3 now = world.getServer().computeOnServer(server -> HuntTrip.quarry(hunter(server)).position());
			went += was == null ? 0.0 : now.distanceTo(was);
			was = now;
			if (i == 12 || i == 20) {
				shot(context, this.name + "-hunt-" + i);
			}
		}
		Mistinn.LOGGER.info("[{} hunt] in the open: at them {} of {} times it was looked at, and went {} blocks", this.name, fought, LEFT_TO_IT / LOOKS, Math.round(went));
		check(fought > 10, "it was at them no more than " + fought + " times it was looked at");
		check(went > 60.0, "it has gone no more than " + went + " blocks");
		context.runOnClient(mc -> check(this.fighting.contains(this.plays.get()), "nothing is played of it"));
	}

	/** Brought down it lies there, one keepsake is theirs, and they are taken home. */
	private void falls(final ClientGameTestContext context, final TestSingleplayerContext world, final Vec3 from) {
		world.getServer().runOnServer(server -> {
			ServerPlayer hunter = hunter(server);
			GreatBeast beast = (GreatBeast) HuntTrip.quarry(hunter);
			beast.hurtServer(server.overworld(), hunter.damageSources().playerAttack(hunter), 100000.0F);
			check(beast.isDeadOrDying(), "whoever the letter sent cannot bring it down");
			check(GridService.get(hunter).pockets().stream().anyMatch(slot -> slot.stack().is(this.keepsake))
				|| hunter.getInventory().countItem(this.keepsake) == 1, "there is no keepsake");
			this.looksAt(hunter, beast.position(), 20.0, 6.0);
			hunter.setGameMode(GameType.SPECTATOR);
		});
		context.waitTicks(20);
		context.runOnClient(mc -> check(this.plays.get() == this.requiem, "nothing is played over it"));
		context.waitTicks(230);
		shot(context, this.name + "-hunt-lies");
		context.waitTicks(HuntTrip.LINGER);
		world.getServer().runOnServer(server -> check(!HuntTrip.on(hunter(server)) && hunter(server).position().distanceTo(from) < 12.0,
			"they are not home: " + hunter(server).position()));
		context.runOnClient(mc -> check(this.plays.get() == null, "it is heard as far as home"));
	}

	private void looksAt(final ServerPlayer hunter, final Vec3 at, final double off, final double up) {
		Vec3 from = at.add(off * 0.8, up, off * 0.6);
		hunter.teleportTo(hunter.level(), from.x, from.y, from.z, Set.of(), 0.0F, 0.0F, true);
		hunter.lookAt(EntityAnchorArgument.Anchor.EYES, at.add(0.0, 4.0, 0.0));
	}

	private static ServerPlayer hunter(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void shot(final ClientGameTestContext context, final String name) {
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withSize(1280, 720).withDestinationDir(Path.of("letter-shots")));
	}

	private static void check(final boolean result, final String what) {
		if (!result) {
			throw new AssertionError(what);
		}
	}
}

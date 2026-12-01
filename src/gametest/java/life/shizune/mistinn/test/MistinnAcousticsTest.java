package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.client.ClientSettings;
import life.shizune.mistinn.client.sound.Acoustics;
import life.shizune.mistinn.client.sound.Deafness;
import life.shizune.mistinn.client.sound.Muffle;
import life.shizune.mistinn.client.sound.Reverb;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The acoustics, measured rather than heard (the tests run silent). The numbers first: a closed stone room rings for
 * seconds, a woollen one hardly, the open field barely; a wall dulls a sound and a thicker one more. Then in a world: the
 * listener's lines find a sealed stone room closed all round and the open platform half open; a wall one block thick
 * puts a sound about one block deep, three blocks thick about three, and a doorway beside it lets the sound round with
 * little lost. A sound played behind the wall is muffled from the moment it starts, one played in the listener's head is
 * left alone, taking the wall away clears it within a second, a blast close by deafens and the hearing comes back
 * (a wall between turns the same blast into a thud), switching the acoustics off lets every sound go and on
 * again takes them back; the sound device gives back no error throughout. Last, what it costs.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnAcousticsTest implements FabricClientGameTest {
	private static final int Y = 200;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		numbers();
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode creative @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			context.runOnClient(mc -> ClientSettings.set(ClientSettings.ACOUSTICS, true));
			BlockPos[] at = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				at[0] = player.blockPosition().atY(Y);
				fill(level, at[0], -16, -1, -16, 16, -1, 16, Blocks.STONE);
				fill(level, at[0], -16, 0, -16, 16, 12, 16, Blocks.AIR);
				player.getAbilities().flying = true;
				player.onUpdateAbilities();
				player.teleportTo(level, at[0].getX() + 0.5, Y, at[0].getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(20);
			BlockPos p = at[0];

			// a sealed stone room, a woollen one, and the open platform
			box(context, world, p, Blocks.STONE);
			Reverb.Room stone = context.computeOnClient(mc -> {
				Acoustics.place(mc.level, mc.player.getEyePosition());
				return Acoustics.room();
			});
			check(stone.enclosed() > 0.95F && stone.bounced() > 0.95F, "the lines find the stone room closed all round: " + stone);
			box(context, world, p, Blocks.WOOL.white());
			Reverb.Room wool = context.computeOnClient(mc -> {
				Acoustics.place(mc.level, mc.player.getEyePosition());
				return Acoustics.room();
			});
			check(Reverb.of(wool).decay() < Reverb.of(stone).decay() / 3.0F, "the woollen room rings far shorter: " + Reverb.of(wool) + " against " + Reverb.of(stone));
			box(context, world, p, Blocks.AIR);
			Reverb.Room open = context.computeOnClient(mc -> {
				Acoustics.place(mc.level, mc.player.getEyePosition());
				return Acoustics.room();
			});
			check(open.enclosed() > 0.3F && open.enclosed() < 0.6F, "the open platform is about half closed (the floor): " + open);
			check(Reverb.of(open).wet() < 0.3F && Reverb.of(open).decay() < Reverb.of(stone).decay() / 3.0F, "and barely rings: " + Reverb.of(open));

			// walls between a sound and the listener
			Vec3 sound = new Vec3(p.getX() + 0.5, Y + 1.5, p.getZ() + 9.5);
			wall(context, world, p, 1, false);
			float one = depth(context, sound);
			check(one > 0.9F && one < 1.2F, "a wall one block thick puts a sound one block deep: " + one);
			wall(context, world, p, 3, false);
			float three = depth(context, sound);
			check(three > 2.8F, "three blocks thick, three deep: " + three);
			wall(context, world, p, 1, true);
			float door = depth(context, sound);
			check(door < 0.7F, "a doorway beside it lets the sound round: " + door);
			// a sound sent from absurdly far off, or from nowhere, is not walked to
			long far = context.computeOnClient(mc -> {
				long start = System.nanoTime();
				Acoustics.depth(mc.level, mc.player.getEyePosition(), new Vec3(3.0e7, Y, 3.0e7));
				Acoustics.depth(mc.level, mc.player.getEyePosition(), new Vec3(Double.NaN, Y, 0.0));
				return System.nanoTime() - start;
			});
			check(far < 5_000_000L, "a sound from thirty million blocks off costs nothing: " + far / 1.0e6 + " ms");

			// a sound playing behind the wall, through the sound device
			wall(context, world, p, 3, false);
			if (!context.computeOnClient(mc -> Acoustics.ready())) {
				System.out.println("[mistinn acoustics] this sound device has no effects extension: what it is told is not checked");
			} else {
				SoundInstance behind = new SimpleSoundInstance(SoundEvents.NOTE_BLOCK_HARP.value().location(), SoundSource.BLOCKS, 1.0F, 1.0F,
					RandomSource.create(), true, 0, SoundInstance.Attenuation.LINEAR, sound.x, sound.y, sound.z, false);
				SoundInstance click = SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F);
				Muffle first = context.computeOnClient(mc -> {
					mc.getSoundManager().play(behind);
					mc.getSoundManager().play(click);
					return Acoustics.heard(behind);
				});
				check(first != null && first.gainHf() < 0.05F, "muffled from the moment it starts: " + first);
				check(context.computeOnClient(mc -> Acoustics.heard(click)) == null, "a click in the listener's head is left alone");
				check(context.computeOnClient(mc -> Acoustics.ringing()), "the device lends the sound a way into the ring");
				wall(context, world, p, 0, false);
				check(eventually(context, () -> context.computeOnClient(mc -> {
					Muffle now = Acoustics.heard(behind);
					return now != null && now.gainHf() > 0.95F;
				}), 30), "the wall taken away, it clears: " + context.computeOnClient(mc -> Acoustics.heard(behind)));

				// a blast three blocks off: the ears go half deaf, the sound playing comes dull, and the hearing comes back
				blast(context, world, new Vec3(p.getX() + 0.5, Y + 1.0, p.getZ() + 3.5));
				check(eventually(context, () -> context.computeOnClient(mc -> Deafness.now(mc) > 0.5F)),
					"a blast three blocks off leaves the ears half deaf: " + context.computeOnClient(mc -> Deafness.now(mc)));
				check(eventually(context, () -> context.computeOnClient(mc -> {
					Muffle now = Acoustics.heard(behind);
					return now != null && now.gainHf() < 0.3F;
				})), "and the sound playing comes dull: " + context.computeOnClient(mc -> Acoustics.heard(behind)));
				check(eventually(context, () -> context.computeOnClient(mc -> Deafness.now(mc) <= 0.0F), 260), "the hearing comes back");
				// the same blast further off: a thud behind three blocks of stone, a deafening without them
				Vec3 further = new Vec3(p.getX() + 0.5, Y + 1.0, p.getZ() + 8.5);
				wall(context, world, p, 3, false);
				blast(context, world, further);
				context.waitTicks(3);
				float walled = context.computeOnClient(mc -> Deafness.now(mc));
				check(walled < 0.05F, "behind three blocks of stone, a blast eight blocks off is a thud: " + walled);
				wall(context, world, p, 0, false);
				blast(context, world, further);
				check(eventually(context, () -> context.computeOnClient(mc -> Deafness.now(mc) > 0.1F)),
					"in the open it still dulls the ears: " + context.computeOnClient(mc -> Deafness.now(mc)));
				context.runOnClient(mc -> Deafness.clear());
				// a gust the size of a wind charge's, a block off: loud, not deafening
				blast(context, world, new Vec3(p.getX() + 0.5, Y + 1.0, p.getZ() + 1.5), 1.2F);
				context.waitTicks(3);
				check(context.computeOnClient(mc -> Deafness.now(mc)) == 0.0F, "a wind charge's gust beside the hunter does not deafen");
				context.runOnClient(mc -> ClientSettings.set(ClientSettings.ACOUSTICS, false));
				context.waitTicks(2);
				check(context.computeOnClient(mc -> Acoustics.heard(behind)) == null, "switched off, the sound is let go");
				context.runOnClient(mc -> ClientSettings.set(ClientSettings.ACOUSTICS, true));
				check(eventually(context, () -> context.computeOnClient(mc -> Acoustics.heard(behind) != null)), "and switched on, taken back");
				context.runOnClient(mc -> mc.getSoundManager().stop(behind));
				context.waitTicks(2);
				int errors = context.computeOnClient(mc -> Acoustics.errors());
				check(errors == 0, "the sound device gave back no error: " + errors);
			}

			// what it costs: looking at the place, and one sound's way
			wall(context, world, p, 1, true);
			double[] cost = context.computeOnClient(mc -> {
				Vec3 ear = mc.player.getEyePosition();
				long start = System.nanoTime();
				for (int i = 0; i < 200; i++) {
					Acoustics.place(mc.level, ear);
				}
				long placed = System.nanoTime();
				for (int i = 0; i < 200; i++) {
					Acoustics.depth(mc.level, ear, sound);
				}
				long done = System.nanoTime();
				return new double[] {(placed - start) / 200.0e6, (done - placed) / 200.0e6};
			});
			System.out.printf("[mistinn acoustics] looking at the place: %.3f ms; one sound's way: %.3f ms%n", cost[0], cost[1]);
			check(cost[0] < 3.0 && cost[1] < 0.5, "cheap enough to do every few ticks");
		}
	}

	private static void numbers() {
		Reverb cave = Reverb.of(new Reverb.Room(1.0F, 1.0F, 5.0F, 8.0F, 0.93F));
		Reverb woollen = Reverb.of(new Reverb.Room(1.0F, 1.0F, 3.0F, 4.0F, 0.12F));
		Reverb field = Reverb.of(new Reverb.Room(0.5F, 0.05F, 3.0F, 3.5F, 0.42F));
		Reverb cliff = Reverb.of(new Reverb.Room(0.3F, 0.1F, 40.0F, 40.0F, 0.93F));
		check(cave.decay() > 1.5F, "a stone cave rings for seconds: " + cave);
		check(woollen.decay() < 0.3F, "a woollen room hardly: " + woollen);
		check(field.wet() < 0.2F, "the open field barely: " + field);
		check(cliff.reflectionsDelay() > 0.2F, "a far cliff answers late, as an echo: " + cliff);
		check(Reverb.of(Reverb.Room.OPEN).equals(Reverb.NONE), "nothing found, no ring");
		check(Muffle.of(0.0F, false).equals(Muffle.CLEAR), "nothing in the way, nothing taken");
		Muffle one = Muffle.of(1.0F, false);
		Muffle three = Muffle.of(3.0F, false);
		check(one.gainHf() < 0.4F && one.gain() > 0.6F, "one block dulls more than it quietens: " + one);
		check(three.gainHf() < one.gainHf() && three.gain() < one.gain(), "a thicker wall more: " + three);
		check(Muffle.of(0.0F, true).gainHf() < 0.2F, "under water everything is dull");
	}

	/** A closed room of a block round the listener (seven across, four high inside), or none (air). */
	private static void box(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos p, final Block block) {
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			fill(level, p, -4, -1, -4, 4, 4, 4, block);
			fill(level, p, -3, 0, -3, 3, 3, 3, Blocks.AIR);
			fill(level, p, -4, -1, -4, 4, -1, 4, block == Blocks.AIR ? Blocks.STONE : block);
		});
		context.waitTicks(5);
	}

	/** A stone wall across the way ahead, so many blocks thick (none takes it away), with or without a doorway beside. */
	private static void wall(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos p, final int thick,
		final boolean doorway) {
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			fill(level, p, -8, 0, 3, 8, 6, 7, Blocks.AIR);
			if (thick > 0) {
				fill(level, p, -8, 0, 4, 8, 6, 3 + thick, Blocks.STONE);
			}
			if (doorway) {
				fill(level, p, 1, 0, 4, 3, 2, 3 + thick, Blocks.AIR);
			}
		});
		context.waitTicks(5);
	}

	/** A blast of a charge's size at a point, that breaks nothing. */
	private static void blast(final ClientGameTestContext context, final TestSingleplayerContext world, final Vec3 at) {
		blast(context, world, at, 4.0F);
	}

	/** A blast of a radius at a point, that breaks nothing. */
	private static void blast(final ClientGameTestContext context, final TestSingleplayerContext world, final Vec3 at, final float radius) {
		world.getServer().runOnServer(server -> server.overworld().explode(null, at.x, at.y, at.z, radius, Level.ExplosionInteraction.NONE));
		context.waitTicks(2);
	}

	private static float depth(final ClientGameTestContext context, final Vec3 sound) {
		return context.computeOnClient(mc -> {
			Acoustics.place(mc.level, mc.player.getEyePosition());
			return Acoustics.depth(mc.level, mc.player.getEyePosition(), sound);
		});
	}

	private static void fill(final ServerLevel level, final BlockPos p, final int x0, final int y0, final int z0, final int x1, final int y1,
		final int z1, final Block block) {
		for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
			for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
				for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
					level.setBlock(p.offset(x, y, z), block.defaultBlockState(), 2);
				}
			}
		}
	}

	private static boolean eventually(final ClientGameTestContext context, final java.util.function.BooleanSupplier test) {
		return eventually(context, test, 20);
	}

	private static boolean eventually(final ClientGameTestContext context, final java.util.function.BooleanSupplier test, final int ticks) {
		for (int i = 0; i < ticks; i++) {
			if (test.getAsBoolean()) {
				return true;
			}
			context.waitTick();
		}
		return test.getAsBoolean();
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean ok, final String what) {
		if (!ok) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn acoustics] ok: " + what);
	}
}

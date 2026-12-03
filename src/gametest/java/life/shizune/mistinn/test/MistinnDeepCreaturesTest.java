package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.deep.DeepPlaces;
import life.shizune.mistinn.deep.DeepService;
import life.shizune.mistinn.deep.DeepSpawner;
import life.shizune.mistinn.deep.RustJelly;
import life.shizune.mistinn.deep.SaltMimic;
import life.shizune.mistinn.registry.MistinnEntities;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The deep places' creatures. The salt mimic lies hidden until a hunter walks up on it, lets one creeping by crouched
 * pass close, takes a blow landed before it stirs twice over and marks the hunter who saw through it, and after a bite
 * that stiffens the hunter it runs off and lies down again. The rust jelly winds a hunter under its bell in its
 * tendrils, slowing them and taking away whatever kept them up; struck, it lets go and rises away; brought down while it
 * held the hunter, that is marked. The Salt Embers set mimics down hidden on their floor, and the Rust Reef jellies in
 * its open air over the islands, a few at a time; one photo of each is taken where it lives.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnDeepCreaturesTest implements FabricClientGameTest {
	/** The stage the hunter and the creatures stand on: its height, how far east it runs and how wide it is. */
	private static final int STAGE_Y = 200;
	private static final int STAGE = 40;
	private static final int WIDE = 12;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("weather clear");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("gamerule spawn_mobs false");
			mimic(context, world);
			jelly(context, world);
			embers(context, world);
			reef(context, world);
		}
	}

	private static void mimic(final ClientGameTestContext context, final TestSingleplayerContext world) {
		// how close a hunter comes before it rises, as they move
		world.getServer().runOnServer(server -> {
			ServerPlayer player = ground(server);
			player.setGameMode(GameType.SURVIVAL);
			check(SaltMimic.wakes(player) == SaltMimic.WAKES, "a hunter walking up wakes a salt mimic a few steps off");
			crouch(player, true);
			check(SaltMimic.wakes(player) == SaltMimic.CREEP_WAKES, "one creeping by crouched only right beside it");
			crouch(player, false);
			player.setGameMode(GameType.CREATIVE);
			check(SaltMimic.wakes(player) == 0.0, "a hunter out of play is not noticed");
			player.setGameMode(GameType.SURVIVAL);
		});

		// a hunter walking up: it rises out of the salt
		int walked = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			SaltMimic mimic = mimic(server.overworld(), player, 3.0, 0.0);
			check(mimic.hidden(), "a salt mimic is set down lying hidden");
			return mimic.getId();
		});
		context.waitTicks(10);
		world.getServer().runOnServer(server -> {
			SaltMimic mimic = (SaltMimic) server.overworld().getEntity(walked);
			check(mimic != null && !mimic.hidden() && mimic.hunting(), "a hunter walking up within three steps sets it rising, and after them");
			mimic.discard();
		});

		// creeping by crouched, it lies still; struck before it stirs, the blow lands twice over and is marked
		int crept = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			crouch(player, true);
			return mimic(server.overworld(), player, 3.0, 0.0).getId();
		});
		context.waitTicks(10);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			ServerLevel level = server.overworld();
			SaltMimic mimic = (SaltMimic) level.getEntity(crept);
			check(mimic != null && mimic.hidden(), "a hunter creeping by crouched three steps off does not wake it");
			check(!AchievementService.has(player, Achievement.SEEN_THROUGH), "nothing is marked before the blow");
			float before = mimic.getHealth();
			mimic.hurtServer(level, player.damageSources().playerAttack(player), 2.0F);
			float unaware = before - mimic.getHealth();
			check(!mimic.hidden(), "struck, it rises");
			check(AchievementService.has(player, Achievement.SEEN_THROUGH), "and the hunter who saw through it is marked");
			mimic.discard();
			SaltMimic up = mimic(level, player, -3.0, 0.0);
			up.rise(null);
			float upBefore = up.getHealth();
			up.hurtServer(level, player.damageSources().playerAttack(player), 2.0F);
			float aware = upBefore - up.getHealth();
			check(aware > 0.0F && unaware > aware * 1.8F, "a blow before it stirs lands twice over: " + unaware + " against " + aware);
			up.discard();
			crouch(player, false);
		});

		// its bite stiffens the hunter; then it runs off across the salt and lies down again
		int bit = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			ServerLevel level = server.overworld();
			SaltMimic mimic = mimic(level, player, 2.0, 0.0);
			mimic.rise(player);
			check(mimic.doHurtTarget(level, player), "it bites");
			check(player.hasEffect(MobEffects.SLOWNESS) && player.hasEffect(MobEffects.MINING_FATIGUE), "its bite crusts the wound with salt and the hunter stiffens");
			check(!mimic.hunting() && !mimic.hidden(), "and it is off at once, not standing to fight");
			return mimic.getId();
		});
		Vec3 bitAt = world.getServer().computeOnServer(server -> server.overworld().getEntity(bit).position());
		boolean hid = false;
		for (int i = 0; i < 20 && !hid; i++) {
			context.waitTicks(10);
			hid = world.getServer().computeOnServer(server -> server.overworld().getEntity(bit) instanceof SaltMimic m && m.hidden());
		}
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			SaltMimic mimic = (SaltMimic) server.overworld().getEntity(bit);
			check(mimic != null && mimic.hidden(), "it lies down again somewhere else");
			check(mimic.position().distanceTo(bitAt) > 3.0, "away from where it bit: " + mimic.position().distanceTo(bitAt));
			mimic.discard();
			player.removeAllEffects();
			player.setHealth(player.getMaxHealth());
		});
	}

	private static void jelly(final ClientGameTestContext context, final TestSingleplayerContext world) {
		// a hunter under its bell is held: slowed, and whatever kept them up is taken away
		int held = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200));
			return jelly(server.overworld(), player, 0.0, 2.4, 0.0).getId();
		});
		context.waitTicks(4);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			RustJelly jelly = (RustJelly) server.overworld().getEntity(held);
			check(jelly != null && jelly.holding() == 1, "a rust jelly's tendrils wind round a hunter under its bell");
			MobEffectInstance slow = player.getEffect(MobEffects.SLOWNESS);
			check(slow != null && slow.getAmplifier() == 2, "the hunter is slowed hard");
			check(!player.hasEffect(MobEffects.SLOW_FALLING), "and what kept them from falling is taken away");
		});

		// struck, it lets go and rises away
		double heldY = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			ServerLevel level = server.overworld();
			RustJelly jelly = (RustJelly) level.getEntity(held);
			jelly.hurtServer(level, player.damageSources().playerAttack(player), 1.0F);
			check(jelly.isAlive() && jelly.fleeing(), "struck, it draws its tendrils up");
			return jelly.getY();
		});
		context.waitTicks(20);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			RustJelly jelly = (RustJelly) server.overworld().getEntity(held);
			check(jelly != null && jelly.holding() == 0, "it lets the hunter go");
			check(jelly.getY() > heldY + 0.8, "and rises away: " + (jelly.getY() - heldY));
			check(!AchievementService.has(player, Achievement.CHAIN_CUT), "nothing is marked for a jelly left alive");
			jelly.discard();
			player.removeAllEffects();
		});

		// brought down away from the hunter, nothing; brought down while it holds them, marked
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			ServerLevel level = server.overworld();
			RustJelly far = jelly(level, player, 10.0, 2.4, 0.0);
			far.hurtServer(level, player.damageSources().playerAttack(player), 100.0F);
			check(!far.isAlive() && !AchievementService.has(player, Achievement.CHAIN_CUT), "a jelly brought down from afar is nothing to mark");
		});
		int cut = world.getServer().computeOnServer(server -> jelly(server.overworld(), player(server), 0.0, 2.4, 0.0).getId());
		context.waitTicks(4);
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			ServerLevel level = server.overworld();
			RustJelly jelly = (RustJelly) level.getEntity(cut);
			check(jelly != null && jelly.holding() == 1, "another one holds the hunter");
			jelly.hurtServer(level, player.damageSources().playerAttack(player), 100.0F);
			check(!jelly.isAlive() && AchievementService.has(player, Achievement.CHAIN_CUT), "brought down while its tendrils hold the hunter, it is marked");
			player.removeAllEffects();
		});
	}

	private static void embers(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runCommand("gamemode spectator @a");
		long seed = world.getServer().computeOnServer(server -> server.overworld().getSeed());
		DeepPlaces.Place embers = DeepPlaces.of(seed, DeepPlaces.Kind.SALT_EMBERS).getFirst();
		arrive(context, world, Level.NETHER, embers, 70);
		BlockPos open = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			ServerLevel nether = server.getLevel(Level.NETHER);
			BlockPos at = openFloor(nether, embers.centre(70));
			check(at != null, "there is open floor in the Salt Embers to stand on");
			player.teleportTo(nether, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
			nether.getEntitiesOfClass(SaltMimic.class, player.getBoundingBox().inflate(DeepSpawner.NEAR)).forEach(SaltMimic::discard);
			int set = 0;
			for (int i = 0; i < 30; i++) {
				if (DeepSpawner.tryOnce(player) instanceof SaltMimic mimic) {
					set++;
					mimic.setNoAi(true);
					double across = Math.hypot(mimic.getX() - player.getX(), mimic.getZ() - player.getZ());
					check(across >= DeepSpawner.CLOSEST - 1 && across <= DeepSpawner.FARTHEST + 1.5, "a mimic is set down out at the edge of sight: " + across);
					check(mimic.hidden(), "lying hidden");
					BlockPos below = mimic.blockPosition().below();
					check(nether.getBlockState(below).isFaceSturdy(nether, below, Direction.UP), "on the floor");
				}
			}
			check(set == DeepSpawner.CAP, "the Salt Embers set mimics down a few at a time, no more: " + set);
			nether.getEntitiesOfClass(SaltMimic.class, player.getBoundingBox().inflate(DeepSpawner.NEAR)).forEach(SaltMimic::discard);
			return at;
		});
		// one lying hidden and one risen, for the photo
		world.getServer().runOnServer(server -> {
			ServerLevel nether = server.getLevel(Level.NETHER);
			SaltMimic hidden = MistinnEntities.SALT_MIMIC.create(nether, EntitySpawnReason.COMMAND);
			hidden.snapTo(open.getX() + 0.5, open.getY(), open.getZ() - 0.5, 200.0F, 0.0F);
			hidden.setNoAi(true);
			nether.addFreshEntity(hidden);
			SaltMimic risen = MistinnEntities.SALT_MIMIC.create(nether, EntitySpawnReason.COMMAND);
			risen.snapTo(open.getX() + 1.5, open.getY(), open.getZ() + 1.5, 250.0F, 0.0F);
			risen.setNoAi(true);
			nether.addFreshEntity(risen);
			risen.rise(null);
		});
		photo(context, world, new Vec3(open.getX() - 1.6, open.getY() + 1.5, open.getZ() + 0.5), new Vec3(open.getX() + 1.0, open.getY() + 0.2, open.getZ() + 0.5),
			"deep-creature-mimic");
	}

	private static void reef(final ClientGameTestContext context, final TestSingleplayerContext world) {
		long seed = world.getServer().computeOnServer(server -> server.overworld().getSeed());
		DeepPlaces.Place reef = DeepPlaces.anchorReef(seed);
		arrive(context, world, Level.END, reef, 70);
		Vec3 shown = world.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			ServerLevel end = server.getLevel(Level.END);
			player.teleportTo(end, reef.x() + 0.5, 52, reef.z() + 0.5, Set.of(), 0.0F, 0.0F, true);
			end.getEntitiesOfClass(RustJelly.class, player.getBoundingBox().inflate(DeepSpawner.NEAR)).forEach(RustJelly::discard);
			List<RustJelly> set = new ArrayList<>();
			for (int i = 0; i < 40; i++) {
				if (DeepSpawner.tryOnce(player) instanceof RustJelly jelly) {
					set.add(jelly);
					jelly.setNoAi(true);
					BlockPos at = jelly.blockPosition();
					check(end.getBlockState(at.below()).isAir() && end.getBlockState(at.below(2)).isAir(), "a jelly is set down with room for its tendrils");
					boolean over = false;
					for (int dy = 3; dy <= DeepSpawner.OVER; dy++) {
						over |= !end.getBlockState(at.below(dy)).isAir();
					}
					check(over, "drifting over the islands, not out over the open void");
				}
			}
			check(!set.isEmpty() && set.size() <= DeepSpawner.CAP, "the Rust Reef sets jellies down in its open air, a few at a time: " + set.size());
			return set.getFirst().position();
		});
		photo(context, world, shown.add(2.6, 0.4, 0.9), shown.add(0.0, -0.5, 0.0), "deep-creature-jelly");
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.level().getEntitiesOfClass(RustJelly.class, player.getBoundingBox().inflate(DeepSpawner.NEAR + 16)).forEach(RustJelly::discard);
		});
		world.getServer().runCommand("forceload remove all");
	}

	/** One photo from a camera point toward another, HUD hidden. */
	private static void photo(final ClientGameTestContext context, final TestSingleplayerContext world, final Vec3 from, final Vec3 to, final String name) {
		Vec3 d = to.subtract(from);
		float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
		float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.teleportTo((ServerLevel) player.level(), from.x, from.y - player.getEyeHeight(), from.z, Set.of(), yaw, pitch, true);
			player.setDeltaMovement(Vec3.ZERO);
		});
		world.getConnection().waitForChunksRender();
		context.runOnClient(mc -> mc.gui.hud.toggle());
		context.waitTicks(60);
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(Path.of("photos")));
		context.runOnClient(mc -> mc.gui.hud.toggle());
	}

	/** Goes to a place, keeps its chunks loaded and waits until every one of them is shaped. */
	private static void arrive(final ClientGameTestContext context, final TestSingleplayerContext world, final ResourceKey<Level> dimension,
		final DeepPlaces.Place place, final int y) {
		String in = "execute in " + dimension.identifier();
		world.getServer().runCommand("forceload remove all");
		world.getServer().runCommand(in + " run tp @a " + place.x() + " " + y + " " + place.z());
		context.waitFor(mc -> mc.level != null && mc.level.dimension() == dimension, 600);
		int r = Math.min(place.radius(), 40) + 8;
		world.getServer().runCommand(in + " run forceload add " + (place.x() - r) + " " + (place.z() - r) + " " + (place.x() + r) + " " + (place.z() + r));
		world.getConnection().waitForChunksRender();
		for (int i = 0; i < 240; i++) {
			context.waitTicks(10);
			if (i > 4 && world.getServer().computeOnServer(server -> DeepService.waiting() == 0)) {
				break;
			}
		}
		context.waitTicks(20);
	}

	/**
	 * Open floor near the middle of the Salt Embers with room round it for two mimics and a camera a few steps back:
	 * air from four steps west to two east and two either side, three high, over solid floor under the mimics' spots.
	 */
	private static BlockPos openFloor(final ServerLevel level, final BlockPos middle) {
		for (int r = 0; r < 40; r += 2) {
			for (int y = 110; y > 32; y--) {
				BlockPos at = middle.offset(r, y - middle.getY(), r / 2);
				if (open(level, at)) {
					return at;
				}
			}
		}
		return null;
	}

	private static boolean open(final ServerLevel level, final BlockPos at) {
		for (BlockPos pos : BlockPos.betweenClosed(at.offset(-4, 0, -2), at.offset(2, 2, 2))) {
			if (!level.getBlockState(pos).isAir()) {
				return false;
			}
		}
		for (BlockPos spot : new BlockPos[] {at.offset(0, -1, -1), at.offset(1, -1, 1), at.below()}) {
			if (!level.getBlockState(spot).isFaceSturdy(level, spot, Direction.UP) || !level.getFluidState(spot).isEmpty()) {
				return false;
			}
		}
		return true;
	}

	private static SaltMimic mimic(final ServerLevel level, final ServerPlayer player, final double dx, final double dz) {
		SaltMimic mimic = MistinnEntities.SALT_MIMIC.create(level, EntitySpawnReason.COMMAND);
		mimic.snapTo(Math.floor(player.getX() + dx) + 0.5, player.getY(), Math.floor(player.getZ() + dz) + 0.5, 90.0F, 0.0F);
		level.addFreshEntity(mimic);
		return mimic;
	}

	private static RustJelly jelly(final ServerLevel level, final ServerPlayer player, final double dx, final double dy, final double dz) {
		RustJelly jelly = MistinnEntities.RUST_JELLY.create(level, EntitySpawnReason.COMMAND);
		jelly.snapTo(player.getX() + dx, player.getY() + dy, player.getZ() + dz, 0.0F, 0.0F);
		level.addFreshEntity(jelly);
		return jelly;
	}

	private static void crouch(final ServerPlayer player, final boolean down) {
		player.setShiftKeyDown(down);
		player.setPose(down ? Pose.CROUCHING : Pose.STANDING);
	}

	/** The hunter, set down on a flat open stage high above the ground, with room for a mimic to run off and hide. */
	private static ServerPlayer ground(final MinecraftServer server) {
		ServerPlayer player = player(server);
		ServerLevel level = server.overworld();
		int x = player.getBlockX();
		int z = player.getBlockZ();
		for (int dx = -STAGE / 2; dx <= STAGE; dx++) {
			for (int dz = -WIDE; dz <= WIDE; dz++) {
				level.setBlockAndUpdate(new BlockPos(x + dx, STAGE_Y, z + dz), Blocks.STONE.defaultBlockState());
				for (int dy = 1; dy <= 4; dy++) {
					level.setBlockAndUpdate(new BlockPos(x + dx, STAGE_Y + dy, z + dz), Blocks.AIR.defaultBlockState());
				}
			}
		}
		player.teleportTo(level, x + 0.5, STAGE_Y + 1, z + 0.5, Set.of(), 0.0F, 0.0F, true);
		return player;
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn deep creatures] ok: " + what);
	}
}

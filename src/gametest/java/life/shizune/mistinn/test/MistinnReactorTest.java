package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.reactor.NetherReactor;
import life.shizune.mistinn.reactor.NetherReactorBlock;
import life.shizune.mistinn.reactor.NetherReactorBlockEntity;
import life.shizune.mistinn.reactor.ReactorPattern;
import life.shizune.mistinn.reactor.ReactorSpire;
import life.shizune.mistinn.reactor.ReactorStage;
import life.shizune.mistinn.reactor.ReactorWaves;
import life.shizune.mistinn.registry.ReactorBlocks;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * The nether reactor: a frame built wrong is refused and so is a hunter standing off; built right, a second tap lights it,
 * the tower rises around it with the cobblestone glowing, the gold catches at the overload, the creatures come and carry
 * the reactor's mark, the reaction survives being saved and loaded mid-run, and a great beast comes at the last whose fall
 * cools the frame to obsidian, darkens the core and pays out. Lit again, a core crowded by creatures melts down and takes
 * them all away; and a core broken out mid-run stops everything and leaves the frame glowing.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnReactorTest implements FabricClientGameTest {
	/** Where the close shots of the core are taken from: beside the frame's open side, feet on the core's lowest layer. */
	private static final Vec3 CLOSE = new Vec3(-3.0, -1.5, 0.0);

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
			world.getServer().runCommand("time set day");
			BlockPos[] core = new BlockPos[1];
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100000, 4, false, false));
				player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100000, 3, false, false));
				player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 100000, 0, false, false));
				ServerLevel level = server.overworld();
				BlockPos column = player.blockPosition().offset(24, 0, 0);
				BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
				core[0] = ground.above();
				refusals(level, player, core[0]);
			});
			frame(context, world, core[0], "reactor_core_ready", CLOSE);
			light(context, world, core[0]);
			rise(context, world, core[0]);
			reload(world, core[0]);
			beast(context, world, core[0]);
			meltdown(world, core[0]);
			brokenOut(world, core[0]);
		}
	}

	/** A frame one block wrong is refused as the wrong pattern; built right, a hunter standing off is refused too. */
	private static void refusals(final ServerLevel level, final ServerPlayer player, final BlockPos core) {
		frame(level, core);
		level.setBlockAndUpdate(core.offset(1, -1, 1), Blocks.COBBLESTONE.defaultBlockState());
		stand(level, player, core.offset(-8, -1, 0));
		check("pattern".equals(NetherReactor.refusal(level, core, player)), "a gold corner turned to cobblestone is the wrong pattern");
		level.setBlockAndUpdate(core.offset(1, -1, 1), Blocks.GOLD_BLOCK.defaultBlockState());
		check("level".equals(NetherReactor.refusal(level, core, player)), "eight blocks off, the hunter is refused as standing off");
		stand(level, player, core.offset(-3, -1, 0));
		check(NetherReactor.refusal(level, core, player) == null, "beside it and level with it, the hunter may light it: "
			+ NetherReactor.refusal(level, core, player));
	}

	/** The first tap only warns, however long it is held; a second press lights it, and the cobblestone glows at once. */
	private static void light(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos core) {
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			NetherReactorBlockEntity reactor = reactor(level, core);
			reactor.tap(level, player(server));
			check(reactor.phase() == NetherReactorBlockEntity.Phase.IDLE, "the first tap only warns");
			reactor.tap(level, player(server));
			check(reactor.phase() == NetherReactorBlockEntity.Phase.IDLE, "the same press held down is no answer to the warning");
		});
		context.waitTicks(20);
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			NetherReactorBlockEntity reactor = reactor(level, core);
			reactor.tap(level, player(server));
			check(reactor.phase() == NetherReactorBlockEntity.Phase.RISING, "the second tap lights it");
			check(level.getBlockState(core).getValue(NetherReactorBlock.STAGE) == ReactorStage.INITIALIZED, "the core burns red");
			for (BlockPos at : ReactorPattern.parts(core, ReactorPattern.Part.COBBLE)) {
				check(level.getBlockState(at).is(ReactorBlocks.GLOWING_OBSIDIAN), "the cobblestone glows at " + at);
			}
			for (BlockPos at : ReactorPattern.parts(core, ReactorPattern.Part.GOLD)) {
				check(level.getBlockState(at).is(Blocks.GOLD_BLOCK), "the gold has not caught yet");
			}
		});
	}

	/** The tower rises around the reactor, the heat brings piglins, and at the overload the gold catches. */
	private static void rise(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos core) {
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			NetherReactorBlockEntity reactor = reactor(level, core);
			run(level, core, reactor, NetherReactorBlockEntity.HEAT_AT);
			check(reactor.phase() == NetherReactorBlockEntity.Phase.HEAT, "risen, it is heating: " + reactor.phase());
			check(level.getBlockState(core.offset(ReactorSpire.HALL, 3, 0)).is(Blocks.NETHERRACK), "the hall has its wall");
			check(level.getBlockState(core.above(ReactorSpire.TOP)).is(Blocks.NETHERRACK), "and the tower its point");
			check(level.getBlockState(core.offset(5, 2, 5)).isAir(), "and the hall is empty");
			run(level, core, reactor, 200);
			check(ReactorWaves.count(level, core, EntityTypes.ZOMBIFIED_PIGLIN) > 0, "the heat brings piglins");
			check(ReactorWaves.alive(level, core, Mob.class).stream().allMatch(mob -> mob.isPersistenceRequired()),
				"and they do not wander off");
		});
		frame(context, world, core, "reactor_tower", new Vec3(-60.0, 10.0, -40.0));
		frame(context, world, core, "reactor_hall", new Vec3(-9.0, 0.0, -9.0));
		frame(context, world, core, "reactor_core_burning", CLOSE);
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			NetherReactorBlockEntity reactor = reactor(level, core);
			run(level, core, reactor, NetherReactorBlockEntity.SURGE_AT - reactor.ticks());
			check(reactor.phase() == NetherReactorBlockEntity.Phase.SURGE, "then the overload: " + reactor.phase());
			for (BlockPos at : ReactorPattern.parts(core, ReactorPattern.Part.GOLD)) {
				check(level.getBlockState(at).is(ReactorBlocks.GLOWING_OBSIDIAN), "and the gold has caught at " + at);
			}
		});
	}

	/** Saved and loaded mid-run, the reaction is where it was. */
	private static void reload(final TestSingleplayerContext world, final BlockPos core) {
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			NetherReactorBlockEntity reactor = reactor(level, core);
			int ticks = reactor.ticks();
			CompoundTag saved = reactor.saveWithFullMetadata(level.registryAccess());
			BlockEntity loaded = BlockEntity.loadStatic(core, level.getBlockState(core), saved, level.registryAccess());
			check(loaded instanceof NetherReactorBlockEntity again && again.phase() == NetherReactorBlockEntity.Phase.SURGE
				&& again.ticks() == ticks, "loaded again, it is still overloading at the same tick");
		});
	}

	/** At the last a great beast comes; brought down, the frame cools to obsidian, the core goes dark and it pays. */
	private static void beast(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos core) {
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			NetherReactorBlockEntity reactor = reactor(level, core);
			for (Mob mob : ReactorWaves.alive(level, core, Mob.class)) {
				mob.discard();
			}
			run(level, core, reactor, NetherReactorBlockEntity.CORE_AT - reactor.ticks() + 1);
			check(reactor.phase() == NetherReactorBlockEntity.Phase.CORE, "the core wakes: " + reactor.phase());
			check(ReactorWaves.alive(level, core, GreatBeast.class).size() == 1, "and a great beast comes into the hall");
		});
		frame(context, world, core, "reactor_beast", new Vec3(9.0, 1.0, -9.0));
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			NetherReactorBlockEntity reactor = reactor(level, core);
			for (GreatBeast beast : ReactorWaves.alive(level, core, GreatBeast.class)) {
				beast.kill(level);
			}
			run(level, core, reactor, 40);
			check(reactor.phase() == NetherReactorBlockEntity.Phase.IDLE, "with the beast down, the reaction is over");
			check(level.getBlockState(core).getValue(NetherReactorBlock.STAGE) == ReactorStage.FINISHED, "the core is spent");
			for (BlockPos at : ReactorPattern.parts(core, ReactorPattern.Part.COBBLE)) {
				check(level.getBlockState(at).is(Blocks.OBSIDIAN), "the frame cools to obsidian at " + at);
			}
			check(!level.getEntitiesOfClass(ItemEntity.class, ReactorWaves.hall(core), item -> item.getItem().is(net.minecraft.world.item.Items.ANCIENT_DEBRIS))
				.isEmpty(), "and it pays, ancient debris among it");
			check(ReactorWaves.alive(level, core, Mob.class).isEmpty(), "nothing it brought is left standing");
		});
		// the reaction ends at nightfall; the spent core is shown by day
		world.getServer().runCommand("time set noon");
		frame(context, world, core, "reactor_core_spent", CLOSE);
	}

	/** Lit again, a core crowded by creatures shakes apart: the reaction melts down for nothing and takes them away. */
	private static void meltdown(final TestSingleplayerContext world, final BlockPos core) {
		world.getServer().runCommand("time set midnight");
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			NetherReactorBlockEntity reactor = reactor(level, core);
			long night = level.getOverworldClockTime();
			reactor.light(level);
			run(level, core, reactor, NetherReactorBlockEntity.HEAT_AT + 1);
			for (int i = 0; i < 24; i++) {
				Mob piglin = EntityTypes.ZOMBIFIED_PIGLIN.create(level, EntitySpawnReason.EVENT);
				piglin.snapTo(core.getX() + 0.5 + (i % 3 - 1) * 1.6, core.getY() - 1, core.getZ() + 2.5 + (i / 3 % 2), 0.0F, 0.0F);
				piglin.setNoAi(true);
				piglin.addTag(ReactorWaves.TAG);
				level.addFreshEntity(piglin);
			}
			run(level, core, reactor, 20 * 12);
			check(reactor.phase() == NetherReactorBlockEntity.Phase.IDLE, "crowded, the core melted down: " + reactor.steadiness());
			check(ReactorWaves.alive(level, core, Mob.class).isEmpty(), "and took away all it brought");
			check(level.getBlockState(core).getValue(NetherReactorBlock.STAGE) == ReactorStage.NORMAL, "a melted core is not a finished one");
			check(level.getOverworldClockTime() == night, "over by night, it does not skip the day after: " + (level.getOverworldClockTime() - night));
		});
	}

	/** Broken out mid-run, the core stops everything where it is, and the frame keeps its glow. */
	private static void brokenOut(final TestSingleplayerContext world, final BlockPos core) {
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			frame(level, core);
			NetherReactorBlockEntity reactor = reactor(level, core);
			reactor.light(level);
			run(level, core, reactor, NetherReactorBlockEntity.HEAT_AT + 100);
			level.removeBlock(core, false);
			check(ReactorWaves.alive(level, core, Mob.class).isEmpty(), "broken out, nothing it brought is left");
			for (BlockPos at : ReactorPattern.parts(core, ReactorPattern.Part.COBBLE)) {
				check(level.getBlockState(at).is(ReactorBlocks.GLOWING_OBSIDIAN), "and the frame keeps its glow at " + at);
			}
		});
	}

	private static void run(final ServerLevel level, final BlockPos core, final NetherReactorBlockEntity reactor, final int ticks) {
		for (int i = 0; i < ticks && reactor.phase() != NetherReactorBlockEntity.Phase.IDLE; i++) {
			NetherReactorBlockEntity.tick(level, core, level.getBlockState(core), reactor);
		}
	}

	/** Builds the frame afresh around the core and puts a cold core in it. */
	private static void frame(final ServerLevel level, final BlockPos core) {
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					ReactorPattern.Part part = ReactorPattern.at(dx, dy, dz);
					BlockPos at = core.offset(dx, dy, dz);
					if (part == null) {
						if (!level.getBlockState(at).is(ReactorBlocks.CORE)) {
							level.setBlockAndUpdate(at, ReactorBlocks.CORE.defaultBlockState());
						}
						continue;
					}
					level.setBlockAndUpdate(at, switch (part) {
						case GOLD -> Blocks.GOLD_BLOCK.defaultBlockState();
						case COBBLE -> Blocks.COBBLESTONE.defaultBlockState();
						case EMPTY -> Blocks.AIR.defaultBlockState();
					});
				}
			}
		}
		for (int dx = -4; dx <= 4; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				if (Math.abs(dx) > 1 || Math.abs(dz) > 1) {
					level.setBlockAndUpdate(core.offset(dx, -2, dz), Blocks.STONE.defaultBlockState());
					level.setBlockAndUpdate(core.offset(dx, -1, dz), Blocks.AIR.defaultBlockState());
					level.setBlockAndUpdate(core.offset(dx, 0, dz), Blocks.AIR.defaultBlockState());
					level.setBlockAndUpdate(core.offset(dx, 1, dz), Blocks.AIR.defaultBlockState());
				}
			}
		}
	}

	private static void frame(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos core, final String name,
		final Vec3 offset) {
		world.getServer().runOnServer(server -> {
			for (Mob mob : ReactorWaves.alive(server.overworld(), core, Mob.class)) {
				mob.setNoAi(true);
			}
			Vec3 at = Vec3.atCenterOf(core);
			Vec3 from = at.add(offset);
			double dx = at.x - from.x;
			double dz = at.z - from.z;
			double dy = at.y - (from.y + 1.62);
			player(server).teleportTo(server.overworld(), from.x, from.y, from.z, Set.of(), (float) Math.toDegrees(Math.atan2(-dx, dz)),
				(float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))), true);
		});
		context.runOnClient(mc -> mc.gui.hud.getChat().clearMessages(false));
		context.waitTicks(30);
		context.takeScreenshot(TestScreenshotOptions.of(name).disableCounterPrefix().withDestinationDir(java.nio.file.Path.of("reactor")));
		world.getServer().runOnServer(server -> {
			for (Mob mob : ReactorWaves.alive(server.overworld(), core, Mob.class)) {
				mob.setNoAi(false);
			}
		});
	}

	private static void stand(final ServerLevel level, final ServerPlayer player, final BlockPos feet) {
		player.teleportTo(level, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
	}

	private static NetherReactorBlockEntity reactor(final ServerLevel level, final BlockPos core) {
		BlockEntity entity = level.getBlockEntity(core);
		check(entity instanceof NetherReactorBlockEntity, "the core has its block entity");
		return (NetherReactorBlockEntity) entity;
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
	}
}

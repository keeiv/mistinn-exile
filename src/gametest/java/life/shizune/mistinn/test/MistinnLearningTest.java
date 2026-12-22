package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.cunning.Arming;
import life.shizune.mistinn.cunning.Budget;
import life.shizune.mistinn.cunning.Cunning;
import life.shizune.mistinn.cunning.Guard;
import life.shizune.mistinn.cunning.Laid;
import life.shizune.mistinn.cunning.Mason;
import life.shizune.mistinn.cunning.Moves;
import life.shizune.mistinn.cunning.Omens;
import life.shizune.mistinn.cunning.Rod;
import life.shizune.mistinn.cunning.RodHook;
import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.enemy.PackService;
import life.shizune.mistinn.enemy.StaggerService;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.registry.MistinnAttachments;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 狡詐: the creatures learn as the days go by, and stay fair while they do.
 * <ul>
 * <li>Nothing is learnt before the tenth day, all of it by the hundredth.</li>
 * <li>Weapons come from the fifteenth day, the other hand from the twenty-fifth; a drowned only ever has a shield, a
 * child nothing in its other hand, a zombified piglin nothing new.</li>
 * <li>The walking dead roll from an arrow and charge their blows from the twentieth day, never before.</li>
 * <li>A shield goes up at a swing and takes a blade from in front; an axe knocks it aside and rocks the creature.</li>
 * <li>A rod reels in a hunter on high ground.</li>
 * <li>Blocks: one laid to climb to a hunter two up, none for three; a gap of two bridged; all of it crumbles.</li>
 * <li>Each marked day is told once, and only the latest.</li>
 * </ul>
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnLearningTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		if (Boolean.getBoolean("mistinn.photo") || Boolean.getBoolean("mistinn.animsheet")
			|| Boolean.getBoolean("mistinn.reel") || Boolean.getBoolean("mistinn.medreel") || Boolean.getBoolean("mistinn.bossreel")) {
			return;
		}
		curve();
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("gamerule spawn_mobs false");
			context.waitTicks(10);
			world.getServer().runOnServer(server -> server.overworld().setAttached(Hardship.WORLD, Hardship.NORMAL));
			BlockPos arena = world.getServer().computeOnServer(MistinnLearningTest::arena);
			try {
				omens(context, world);
				arming(context, world, arena);
				roll(context, world, arena);
				charge(context, world, arena);
				guard(context, world, arena);
				rod(context, world, arena);
				climb(context, world, arena);
				bridge(context, world, arena);
			} finally {
				Cunning.force(null);
				Moves.forceRoll(null);
				Moves.forceCharge(null);
				Guard.force(null);
			}
		}
	}

	private static void curve() {
		check(Cunning.learnt(1) == 0.0F && Cunning.learnt(Cunning.WAKES) == 0.0F, "nothing should be learnt by the tenth day");
		check(Cunning.learnt(Cunning.PEAK) == 1.0F && Cunning.learnt(400) == 1.0F, "all should be learnt by the hundredth day");
		check(Math.abs(Cunning.learnt(55) - 0.5F) < 0.01F, "half should be learnt halfway, was " + Cunning.learnt(55));
		check(Cunning.learnt(20) < 0.05F, "the twentieth day should still be early in the learning, was " + Cunning.learnt(20));
		int day = 24000;
		check(Cunning.shown(60, 0) == 0.0F && Cunning.shown(60, day) == 0.0F, "a hunter new to an old world meets creatures as they were made");
		check(Cunning.shown(60, 10 * day) == Cunning.learnt(41) && Cunning.shown(60, 15 * day) == Cunning.learnt(60), "and catches up four days at a time");
		check(Cunning.shown(60, 90 * day) == Cunning.learnt(60), "and never gets ahead of the world");
		check(Cunning.reaction(0.0F) == Cunning.SLOW_REACTION && Cunning.reaction(1.0F) == Cunning.QUICK_REACTION,
			"reaction should go from slow to quick, never instant");
	}

	/** A long flat floor high in open air: the hunter at z = 0, creatures out along +z. */
	private static BlockPos arena(final MinecraftServer server) {
		BlockPos pos = player(server).blockPosition().above(40).immutable();
		ServerLevel level = server.overworld();
		for (BlockPos air : BlockPos.betweenClosed(pos.offset(-8, -1, -8), pos.offset(8, 6, 30))) {
			level.setBlockAndUpdate(air, Blocks.AIR.defaultBlockState());
		}
		floor(level, pos);
		return pos;
	}

	private static void floor(final ServerLevel level, final BlockPos pos) {
		for (BlockPos floor : BlockPos.betweenClosed(pos.offset(-8, -1, -8), pos.offset(8, -1, 30))) {
			level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
		}
		for (BlockPos air : BlockPos.betweenClosed(pos.offset(-8, 0, -8), pos.offset(8, 6, 30))) {
			level.setBlockAndUpdate(air, Blocks.AIR.defaultBlockState());
		}
	}

	/** Clears the floor of creatures and laid blocks, forgets every trick, and sets the day. */
	private static void reset(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena, final int day) {
		world.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			for (Entity entity : level.getEntities((Entity) null, new AABB(arena).inflate(60.0), e -> !(e instanceof ServerPlayer))) {
				entity.discard();
			}
			Laid.crumble(level, true);
			floor(level, arena);
			NoiseService.forgetAll();
			PackService.forgetAll();
			Budget.forgetAll();
			Moves.forgetAll();
			Guard.forgetAll();
			Rod.forgetAll();
			Mason.forgetAll();
			Cunning.force(day);
			ServerPlayer player = player(server);
			keepWhole(player);
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			player.teleportTo(level, arena.getX() + 0.5, arena.getY(), arena.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
		});
		context.waitTicks(2);
	}

	private static void keepWhole(final ServerPlayer player) {
		BodyService.restoreAll(player);
		player.removeAttached(MistinnAttachments.WOUNDS);
		player.setHealth(player.getMaxHealth());
	}

	/** Sets a creature hunting the hunter at (dx, dz), facing them; {@code fit} gears it before it enters the world. */
	private static int creature(final TestSingleplayerContext world, final BlockPos arena, final EntityType<? extends Mob> type, final double dx,
		final double dy, final double dz, final Consumer<Mob> fit) {
		return world.getServer().computeOnServer(server -> {
			Mob mob = type.create(server.overworld(), EntitySpawnReason.COMMAND);
			mob.setPersistenceRequired();
			mob.snapTo(arena.getX() + 0.5 + dx, arena.getY() + dy, arena.getZ() + 0.5 + dz, 180.0F, 0.0F);
			mob.setYHeadRot(180.0F);
			fit.accept(mob);
			server.overworld().addFreshEntity(mob);
			mob.setTarget(player(server));
			return mob.getId();
		});
	}

	/** Geared by hand: the world's own looking-over is marked done, so only what the test gives is held. */
	private static Consumer<Mob> holding(final Arming.Craft craft) {
		return mob -> {
			mob.setAttached(Arming.LOOKED, 2);
			if (craft != null) {
				Arming.give(mob, craft);
			}
		};
	}

	private static Mob mob(final MinecraftServer server, final int id) {
		return (Mob) server.overworld().getEntity(id);
	}

	// ── The marked days ───────────────────────────────────────────

	private static void omens(final ClientGameTestContext context, final TestSingleplayerContext world) {
		Cunning.force(12);
		context.waitTicks(110);
		int told = world.getServer().computeOnServer(server -> server.overworld().getAttachedOrElse(Omens.TOLD, 0));
		check(told == Cunning.WAKES, "the tenth day should be told on the twelfth, told " + told);
		Cunning.force(30);
		context.waitTicks(110);
		told = world.getServer().computeOnServer(server -> server.overworld().getAttachedOrElse(Omens.TOLD, 0));
		check(told == Cunning.OFF_HAND, "a world come to the thirtieth day should hear only the twenty-fifth, told " + told);
	}

	// ── What they carry ───────────────────────────────────────────

	private static void arming(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		int[] early = gear(context, world, arena, 14, EntityTypes.ZOMBIE, 40);
		check(early[0] == 0 && early[1] == 0, "nothing should be carried before the fifteenth day, saw " + early[0] + " weapons");
		int[] armed = gear(context, world, arena, 22, EntityTypes.ZOMBIE, 40);
		check(armed[0] > 0 && armed[1] == 0, "the twenty-second day should bring weapons and nothing in the other hand, saw "
			+ armed[0] + " weapons and " + armed[1] + " other hands");
		int[] peak = gear(context, world, arena, 100, EntityTypes.ZOMBIE, 40);
		check(peak[0] > armed[0] && peak[1] > 0, "the hundredth day should bring more weapons and other hands, saw " + peak[0] + " and " + peak[1]);
		int[] drowned = gear(context, world, arena, 100, EntityTypes.DROWNED, 30);
		check(drowned[1] > 0 && drowned[2] == drowned[1], "a drowned should only ever carry a shield, saw " + drowned[2] + " of " + drowned[1]);
		int[] piglins = gear(context, world, arena, 100, EntityTypes.ZOMBIFIED_PIGLIN, 10);
		check(piglins[1] == 0, "a zombified piglin should be given nothing");
		reset(context, world, arena, 100);
		int baby = world.getServer().computeOnServer(server -> {
			int held = 0;
			for (int i = 0; i < 30; i++) {
				Mob mob = EntityTypes.ZOMBIE.create(server.overworld(), EntitySpawnReason.COMMAND);
				mob.setBaby(true);
				mob.snapTo(arena.getX() + 0.5 + i % 10 - 5, arena.getY(), arena.getZ() + 10.5 + i / 10, 0.0F, 0.0F);
				server.overworld().addFreshEntity(mob);
				held += Arming.held(mob) == null ? 0 : 1;
			}
			return held;
		});
		check(baby == 0, "a child should never be given a shield, a rod or blocks, saw " + baby);
	}

	/** Spawns creatures on a day and counts weapons, other hands, and shields among them. */
	private static int[] gear(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena, final int day,
		final EntityType<? extends Mob> type, final int count) {
		reset(context, world, arena, day);
		return world.getServer().computeOnServer(server -> {
			int[] seen = new int[3];
			for (int i = 0; i < count; i++) {
				Mob mob = type.create(server.overworld(), EntitySpawnReason.COMMAND);
				if (mob instanceof net.minecraft.world.entity.monster.zombie.Zombie zombie) {
					zombie.setBaby(false);
				}
				mob.snapTo(arena.getX() + 0.5 + i % 10 - 5, arena.getY(), arena.getZ() + 10.5 + i / 10, 0.0F, 0.0F);
				ItemStack before = mob.getMainHandItem().copy();
				server.overworld().addFreshEntity(mob);
				seen[0] += before.isEmpty() && !mob.getMainHandItem().isEmpty() ? 1 : 0;
				// only what the learning gives counts: a flashbang in a zombie's other hand is another story
				seen[1] += Arming.held(mob) == null ? 0 : 1;
				seen[2] += Arming.held(mob) == Arming.Craft.SHIELD ? 1 : 0;
			}
			return seen;
		});
	}

	// ── The roll and the charge ───────────────────────────────────

	private static void roll(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		check(!rolledFromArrow(context, world, arena, 19), "the walking dead should not roll before the twentieth day");
		check(rolledFromArrow(context, world, arena, 30), "the walking dead should roll aside from an arrow on the thirtieth day");
	}

	private static boolean rolledFromArrow(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena,
		final int day) {
		reset(context, world, arena, day);
		Moves.forceRoll(true);
		Moves.forceCharge(false);
		int id = creature(world, arena, EntityTypes.ZOMBIE, 0.0, 0.0, 6.0, holding(null));
		context.waitTicks(5);
		world.getServer().runOnServer(server -> {
			Mob mob = mob(server, id);
			ServerPlayer player = player(server);
			Vec3 from = mob.position().add(0.0, 1.2, -4.0);
			Arrow arrow = new Arrow(server.overworld(), player, new ItemStack(Items.ARROW), null);
			arrow.setPos(from);
			Vec3 to = mob.getBoundingBox().getCenter().subtract(from);
			arrow.shoot(to.x, to.y, to.z, 0.8F, 0.0F);
			server.overworld().addFreshEntity(arrow);
		});
		boolean rolled = false;
		for (int t = 0; t < 8 && !rolled; t++) {
			context.waitTicks(1);
			rolled = world.getServer().computeOnServer(server -> Moves.rolling(mob(server, id)));
		}
		if (rolled && day >= Cunning.MOVES) {
			// halfway through the tumble, for the eye
			context.waitTicks(Moves.ROLL / 2 + 2);
			context.takeScreenshot("cunning-roll");
		}
		Moves.forceRoll(null);
		Moves.forceCharge(null);
		return rolled;
	}

	private static void charge(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		reset(context, world, arena, 30);
		Moves.forceRoll(false);
		Moves.forceCharge(true);
		int id = creature(world, arena, EntityTypes.ZOMBIE, 0.0, 0.0, 1.5, holding(null));
		boolean charged = false;
		for (int t = 0; t < 100 && !charged; t += 2) {
			context.waitTicks(2);
			charged = world.getServer().computeOnServer(server -> {
				keepWhole(player(server));
				return Moves.charging(mob(server, id));
			});
		}
		if (charged) {
			context.waitTicks(4);
			context.takeScreenshot("cunning-charge");
		}
		Moves.forceRoll(null);
		Moves.forceCharge(null);
		check(charged, "a zombie on the thirtieth day should draw a blow back for a charge");
	}

	// ── The shield ────────────────────────────────────────────────

	private static void guard(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		reset(context, world, arena, 30);
		Guard.force(true);
		int id = creature(world, arena, EntityTypes.ZOMBIE, 0.0, 0.0, 3.0, holding(Arming.Craft.SHIELD).andThen(mob -> mob.setNoAi(true)));
		world.getServer().runOnServer(server -> {
			ServerPlayer player = player(server);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
			player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
		});
		boolean raised = false;
		for (int t = 0; t < 6 && !raised; t++) {
			context.waitTicks(1);
			raised = world.getServer().computeOnServer(server -> Guard.guarding(mob(server, id)));
		}
		check(raised, "a shield should go up at a blade swung from in front");
		context.waitTicks(6);
		context.takeScreenshot("cunning-shield");
		float[] blade = world.getServer().computeOnServer(server -> {
			Mob mob = mob(server, id);
			float before = mob.getHealth();
			mob.setInvulnerableTime(0);
			mob.hurtServer(server.overworld(), server.overworld().damageSources().playerAttack(player(server)), 4.0F);
			return new float[] {before, mob.getHealth()};
		});
		check(blade[1] == blade[0], "a raised shield should take a blade from in front, health went " + blade[0] + " to " + blade[1]);
		boolean[] axe = world.getServer().computeOnServer(server -> {
			Mob mob = mob(server, id);
			ServerPlayer player = player(server);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
			float before = mob.getHealth();
			mob.setInvulnerableTime(0);
			mob.hurtServer(server.overworld(), server.overworld().damageSources().playerAttack(player), 4.0F);
			return new boolean[] {Guard.guarding(mob), StaggerService.staggered(mob), mob.getHealth() < before};
		});
		Guard.force(null);
		check(!axe[0] && axe[1] && axe[2], "an axe should knock the shield aside, rock the creature and land whole, saw guarding "
			+ axe[0] + ", rocked " + axe[1] + ", hurt " + axe[2]);
	}

	// ── The rod ───────────────────────────────────────────────────

	private static void rod(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		reset(context, world, arena, 30);
		// the hunter up on a ledge two high, out of the creature's reach
		world.getServer().runOnServer(server -> {
			for (BlockPos ledge : BlockPos.betweenClosed(arena.offset(-1, 0, -1), arena.offset(1, 1, 1))) {
				server.overworld().setBlockAndUpdate(ledge, Blocks.STONE.defaultBlockState());
			}
			player(server).teleportTo(server.overworld(), arena.getX() + 0.5, arena.getY() + 2, arena.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
		});
		context.waitTicks(2);
		int id = creature(world, arena, EntityTypes.ZOMBIE, 0.0, 0.0, 12.0, holding(Arming.Craft.ROD));
		double startZ = world.getServer().computeOnServer(server -> player(server).getZ());
		boolean reeled = false;
		boolean shot = false;
		for (int t = 0; t < 120 && !reeled; t += 2) {
			context.waitTicks(2);
			if (!shot && world.getServer().computeOnServer(server -> Rod.casts > 0)) {
				// the hook in the air, the line back to the rod
				context.takeScreenshot("cunning-cast");
				shot = true;
			}
			reeled = world.getServer().computeOnServer(server -> RodHook.reels > 0);
		}
		check(world.getServer().computeOnServer(server -> Rod.casts) > 0, "a rod should be cast at a hunter up on a ledge");
		check(reeled, "the hook should catch the hunter and reel them in");
		// the creature goes, so only the pull and the fall are left to weigh
		world.getServer().runOnServer(server -> mob(server, id).discard());
		context.waitTicks(40);
		double[] after = world.getServer().computeOnServer(server -> new double[] {player(server).getZ(), player(server).getHealth(), player(server).getMaxHealth()});
		double moved = after[0] - startZ;
		check(moved > 1.5 && moved < 6.0, "the hunter should be pulled some four blocks toward the creature, moved " + moved);
		check(after[1] >= after[2], "the pull off the ledge should do no harm, health " + after[1] + " of " + after[2]);
	}

	// ── Blocks ────────────────────────────────────────────────────

	private static void climb(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		check(climbs(context, world, arena, 2) >= 1, "a block should be laid to reach a hunter two up, laid " + Mason.laid);
		check(climbs(context, world, arena, 3) == 0, "nothing should be laid for a hunter three up: a wall that high holds, laid " + Mason.laid);
		// two of them together against a wall three high: neither climbs on the other's block
		reset(context, world, arena, 30);
		BlockPos ledge = arena.offset(0, 0, 10);
		world.getServer().runOnServer(server -> {
			for (BlockPos stone : BlockPos.betweenClosed(ledge.offset(-1, 0, -1), ledge.offset(1, 2, 1))) {
				server.overworld().setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
			}
			player(server).teleportTo(server.overworld(), ledge.getX() + 0.5, ledge.getY() + 3, ledge.getZ() + 0.5, Set.of(), 180.0F, 0.0F, true);
		});
		context.waitTicks(2);
		int a = creature(world, arena, EntityTypes.ZOMBIE, -0.5, 0.0, 8.0, holding(Arming.Craft.BLOCKS));
		int b = creature(world, arena, EntityTypes.ZOMBIE, 0.5, 0.0, 8.0, holding(Arming.Craft.BLOCKS));
		double highest = 0.0;
		for (int t = 0; t < 160; t += 4) {
			context.waitTicks(4);
			highest = Math.max(highest, world.getServer().computeOnServer(server -> {
				keepWhole(player(server));
				return Math.max(mob(server, a).getY(), mob(server, b).getY()) - arena.getY();
			}));
		}
		check(highest < 2.5, "two together should not get up a wall three high, one rose " + highest);
	}

	/** A hunter on a ledge {@code high} blocks up beside the creature; returns how many blocks it laid. */
	private static int climbs(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena, final int high) {
		reset(context, world, arena, 30);
		BlockPos ledge = arena.offset(0, 0, 10);
		world.getServer().runOnServer(server -> {
			for (BlockPos stone : BlockPos.betweenClosed(ledge.offset(-1, 0, -1), ledge.offset(1, high - 1, 1))) {
				server.overworld().setBlockAndUpdate(stone, Blocks.STONE.defaultBlockState());
			}
			player(server).teleportTo(server.overworld(), ledge.getX() + 0.5, ledge.getY() + high, ledge.getZ() + 0.5, Set.of(), 180.0F, 0.0F, true);
		});
		context.waitTicks(2);
		creature(world, arena, EntityTypes.ZOMBIE, 0.0, 0.0, 8.0, holding(Arming.Craft.BLOCKS));
		for (int t = 0; t < 160; t += 4) {
			context.waitTicks(4);
			world.getServer().runOnServer(server -> keepWhole(player(server)));
		}
		return world.getServer().computeOnServer(server -> Mason.laid);
	}

	private static void bridge(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos arena) {
		reset(context, world, arena, 30);
		// a gap two wide across the whole floor, the hunter beyond it
		world.getServer().runOnServer(server -> {
			for (BlockPos gap : BlockPos.betweenClosed(arena.offset(-8, -1, 6), arena.offset(8, -1, 7))) {
				server.overworld().setBlockAndUpdate(gap, Blocks.AIR.defaultBlockState());
			}
			player(server).teleportTo(server.overworld(), arena.getX() + 0.5, arena.getY(), arena.getZ() + 10.5, Set.of(), 180.0F, 0.0F, true);
		});
		context.waitTicks(2);
		int id = creature(world, arena, EntityTypes.ZOMBIE, 0.0, 0.0, 2.0, holding(Arming.Craft.BLOCKS));
		boolean crossed = false;
		for (int t = 0; t < 240 && !crossed; t += 4) {
			context.waitTicks(4);
			crossed = world.getServer().computeOnServer(server -> {
				keepWhole(player(server));
				Mob mob = mob(server, id);
				return mob.getZ() > arena.getZ() + 8.0 && mob.getY() > arena.getY() - 0.5;
			});
		}
		check(Mason.laid >= 2, "a gap of two should be bridged a block at a time, laid " + Mason.laid);
		check(crossed, "the creature should cross its bridge");
		List<BlockPos> stones = world.getServer().computeOnServer(server -> {
			List<BlockPos> at = new ArrayList<>();
			for (Laid.Stone stone : server.overworld().getAttachedOrElse(Laid.LAID, List.<Laid.Stone>of())) {
				at.add(stone.pos());
			}
			Laid.crumble(server.overworld(), true);
			return at;
		});
		check(!stones.isEmpty(), "the laid blocks should be written down");
		boolean gone = world.getServer().computeOnServer(server -> stones.stream().allMatch(pos -> server.overworld().getBlockState(pos).isAir()));
		check(gone, "every laid block should crumble away");
	}

	static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}

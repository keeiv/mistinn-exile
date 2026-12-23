package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Everything the mod adds, handled the way a player might and in ways nobody thought of: every block in every state is
 * ticked, used, struck, saved and mined; every item is used on nothing, on the ground and on a cow, finished, thrown out
 * and shot from a dispenser; every creature is saved, fed every effect and every kind of damage, touched and killed. None
 * of it may break. What can be mined and leaves nothing is written to the log.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnEverythingTest implements FabricClientGameTest {
	private static final BlockPos STAND = new BlockPos(0, 100, 0);
	private static final BlockPos AT = new BlockPos(0, 100, 3);
	private static final int BATCH = 24;
	private static final int STATES = 48;
	private static final List<String> BROKEN = new ArrayList<>();

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		BROKEN.clear();
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("difficulty normal");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule spawn_monsters false");
			world.getServer().runCommand("gamerule keep_inventory true");
			world.getServer().runCommand("gamerule immediate_respawn true");
			world.getServer().runCommand("gamerule max_command_sequence_length 65536");
			world.getServer().runOnServer(MistinnEverythingTest::reset);
			context.waitTicks(20);
			each(context, world, BuiltInRegistries.BLOCK.stream().filter(b -> ours(BuiltInRegistries.BLOCK.getKey(b))).toList(), MistinnEverythingTest::block);
			each(context, world, BuiltInRegistries.ITEM.stream().filter(i -> ours(BuiltInRegistries.ITEM.getKey(i))).toList(), MistinnEverythingTest::item);
			for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE.stream().filter(t -> ours(BuiltInRegistries.ENTITY_TYPE.getKey(t))).toList()) {
				world.getServer().runOnServer(server -> creature(server, type));
				context.waitTicks(6);
				world.getServer().runOnServer(MistinnEverythingTest::reset);
				context.waitTicks(1);
			}
		}
		BROKEN.forEach(line -> Mistinn.LOGGER.error("[everything] BROKE {}", line));
		if (!BROKEN.isEmpty()) {
			throw new AssertionError(BROKEN.size() + " things broke, the first " + BROKEN.getFirst());
		}
	}

	/** A handful at a time, with the world left to run a little between. */
	private static <T> void each(final ClientGameTestContext context, final TestSingleplayerContext world, final List<T> all, final Try<T> what) {
		for (int from = 0; from < all.size(); from += BATCH) {
			List<T> some = all.subList(from, Math.min(all.size(), from + BATCH));
			world.getServer().runOnServer(server -> {
				for (T one : some) {
					reset(server);
					what.on(server, one);
				}
			});
			context.waitTicks(3);
		}
	}

	private interface Try<T> {
		void on(MinecraftServer server, T what);
	}

	private static boolean ours(final Identifier id) {
		return id.getNamespace().equals(Mistinn.MOD_ID);
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	/** Does it, and writes down what it was and where it broke if it does. */
	private static void attempt(final String what, final Runnable deed) {
		try {
			deed.run();
		} catch (RuntimeException | Error e) {
			String where = "";
			for (StackTraceElement at : e.getStackTrace()) {
				if (at.getClassName().startsWith("life.shizune.mistinn.") && !at.getClassName().contains(".test.")) {
					where = at.toString();
					break;
				}
			}
			BROKEN.add(what + ": " + e + " at " + (where.isEmpty() && e.getStackTrace().length > 0 ? e.getStackTrace()[0] : where));
		}
	}

	/** Bare stone under a hunter in good health with nothing on them, and nobody else about. */
	private static void reset(final MinecraftServer server) {
		ServerPlayer player = player(server);
		ServerLevel level = server.overworld();
		player.closeContainer();
		player.stopUsingItem();
		player.stopRiding();
		for (Entity entity : level.getEntitiesOfClass(Entity.class, new AABB(STAND).inflate(64.0), e -> !(e instanceof Player))) {
			entity.discard();
		}
		for (BlockPos pos : BlockPos.betweenClosed(-7, 99, -7, 7, 104, 7)) {
			BlockState wanted = pos.getY() == 99 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState();
			if (level.getBlockState(pos) != wanted) {
				level.setBlock(pos, wanted, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
			}
		}
		player.getInventory().clearContent();
		player.setAttached(life.shizune.mistinn.registry.MistinnAttachments.GRID, life.shizune.mistinn.grid.GridInventory.EMPTY);
		player.removeAllEffects();
		player.clearFire();
		player.setHealth(player.getMaxHealth());
		player.getFoodData().setFoodLevel(16);
		player.teleportTo(level, STAND.getX() + 0.5, STAND.getY(), STAND.getZ() + 0.5, java.util.Set.of(), 0.0F, 20.0F, true);
	}

	private static BlockHitResult hit(final BlockPos pos) {
		return new BlockHitResult(Vec3.atCenterOf(pos).add(0.0, 0.5, 0.0), Direction.UP, pos, false);
	}

	private static void hold(final ServerPlayer player, final ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
	}

	private static void block(final MinecraftServer server, final Block block) {
		ServerLevel level = server.overworld();
		ServerPlayer player = player(server);
		String id = BuiltInRegistries.BLOCK.getKey(block).getPath();
		boolean leaves = false;
		boolean minable = false;
		List<BlockState> states = block.getStateDefinition().getPossibleStates();
		int step = Math.max(1, states.size() / STATES);
		for (int i = 0; i < states.size(); i += step) {
			BlockState state = states.get(i);
			String what = "block " + state;
			attempt(what + " set", () -> level.setBlock(AT, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
			if (level.getBlockState(AT).getBlock() != block) {
				continue;
			}
			attempt(what + " ticked", () -> {
				state.randomTick(level, AT, level.getRandom());
				state.tick(level, AT, level.getRandom());
			});
			if (level.getBlockState(AT).getBlock() != block) {
				level.setBlock(AT, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
			BlockEntity inside = level.getBlockEntity(AT);
			if (inside != null) {
				attempt(what + " saved", () -> inside.saveWithFullMetadata(level.registryAccess()));
			}
			minable |= state.getDestroySpeed(level, AT) >= 0.0F;
			for (Item tool : List.of(Items.NETHERITE_PICKAXE, Items.NETHERITE_AXE, Items.NETHERITE_SHOVEL, Items.NETHERITE_HOE, Items.SHEARS)) {
				leaves |= !Block.getDrops(state, level, AT, inside, player, new ItemStack(tool)).isEmpty();
			}
			if (i < step * 6) {
				for (Item in : List.of(Items.AIR, Items.WATER_BUCKET, Items.FLINT_AND_STEEL, Items.BONE_MEAL)) {
					hold(player, new ItemStack(in));
					attempt(what + " used with " + in, () -> player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit(AT)));
					player.closeContainer();
				}
				if (level.getBlockState(AT).getBlock() == block) {
					hold(player, new ItemStack(Items.NETHERITE_PICKAXE));
					attempt(what + " struck", () -> level.getBlockState(AT).attack(level, AT, player));
					attempt(what + " mined", () -> player.gameMode.destroyBlock(AT));
				}
			}
			level.setBlock(AT, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
			level.setBlock(AT.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
			level.setBlock(AT.below(), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
		if (minable && !leaves) {
			Mistinn.LOGGER.info("[everything] {} can be mined and leaves nothing", id);
		}
	}

	private static void item(final MinecraftServer server, final Item item) {
		ServerLevel level = server.overworld();
		ServerPlayer player = player(server);
		String what = "item " + BuiltInRegistries.ITEM.getKey(item).getPath();
		hold(player, new ItemStack(item));
		attempt(what + " used", () -> player.gameMode.useItem(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND));
		attempt(what + " let go", player::releaseUsingItem);
		player.closeContainer();
		hold(player, new ItemStack(item));
		attempt(what + " used up", () -> player.getMainHandItem().finishUsingItem(level, player));
		hold(player, new ItemStack(item));
		attempt(what + " used on the ground", () -> player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit(AT.below())));
		player.stopUsingItem();
		player.closeContainer();
		LivingEntity cow = (LivingEntity) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.withDefaultNamespace("cow")).create(level, EntitySpawnReason.COMMAND);
		cow.snapTo(0.5, 100.0, 2.5);
		level.addFreshEntity(cow);
		hold(player, new ItemStack(item));
		attempt(what + " used on a cow", () -> player.interactOn(cow, InteractionHand.MAIN_HAND, cow.position()));
		attempt(what + " struck with", () -> player.attack(cow));
		attempt(what + " mined with", () -> player.getMainHandItem().mineBlock(level, Blocks.STONE.defaultBlockState(), AT.below(), player));
		attempt(what + " thrown out", () -> player.drop(false));
		BlockPos box = new BlockPos(4, 100, 0);
		level.setBlockAndUpdate(box, Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING, Direction.EAST));
		if (level.getBlockEntity(box) instanceof DispenserBlockEntity dispenser) {
			dispenser.setItem(0, new ItemStack(item));
			attempt(what + " dispensed", () -> level.getBlockState(box).tick(level, box, level.getRandom()));
		}
		player.closeContainer();
	}

	private static void creature(final MinecraftServer server, final EntityType<?> type) {
		ServerLevel level = server.overworld();
		ServerPlayer player = player(server);
		String what = "creature " + BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
		Entity[] made = new Entity[1];
		Consumer<Double> make = x -> {
			made[0] = type.create(level, EntitySpawnReason.COMMAND);
			if (made[0] != null) {
				made[0].snapTo(x, 100.0, 5.5);
				if (made[0] instanceof Mob mob) {
					mob.finalizeSpawn(level, level.getCurrentDifficultyAt(AT), EntitySpawnReason.COMMAND, null);
				}
				level.addFreshEntity(made[0]);
			}
		};
		attempt(what + " made", () -> make.accept(0.5));
		Entity entity = made[0];
		if (entity == null) {
			return;
		}
		attempt(what + " saved", () -> entity.saveWithoutId(TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess())));
		for (Item in : List.of(Items.AIR, Items.LEAD, Items.NAME_TAG, Items.SHEARS, Items.WATER_BUCKET)) {
			hold(player, new ItemStack(in));
			attempt(what + " touched with " + in, () -> player.interactOn(entity, InteractionHand.MAIN_HAND, entity.position()));
			player.closeContainer();
		}
		player.stopRiding();
		if (entity instanceof LivingEntity living) {
			for (Holder<MobEffect> effect : level.registryAccess().lookupOrThrow(Registries.MOB_EFFECT).listElements().toList()) {
				attempt(what + " under " + effect.getRegisteredName(), () -> living.addEffect(new MobEffectInstance(effect, 40, 1)));
			}
			living.removeAllEffects();
		}
		for (Holder<DamageType> kind : level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).listElements().toList()) {
			attempt(what + " hurt by " + kind.getRegisteredName(), () -> {
				entity.setPermanentlyInvulnerable(false);
				entity.setInvulnerableTime(0);
				entity.hurtServer(level, new DamageSource(kind), 0.5F);
				entity.hurtServer(level, new DamageSource(kind, player), 0.5F);
			});
		}
		if (entity instanceof LivingEntity living) {
			attempt(what + " killed", () -> {
				living.setInvulnerableTime(0);
				living.hurtServer(level, level.damageSources().playerAttack(player), 100000.0F);
			});
			int left = level.getEntitiesOfClass(ItemEntity.class, new AABB(AT).inflate(24.0)).size();
			Mistinn.LOGGER.info("[everything] {} alive {} left {} stacks", what, living.isAlive(), left);
		}
		attempt(what + " made again", () -> make.accept(3.5));
	}
}

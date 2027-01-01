package life.shizune.mistinn.test;

import com.mojang.logging.LogUtils;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.fix.DeathSnapshot;
import life.shizune.mistinn.fix.HolderCycles;
import life.shizune.mistinn.mixin.ServerLevelEntitiesAccessor;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.SleepInBed;
import net.minecraft.world.entity.ai.behavior.ValidateNearbyPoi;
import net.minecraft.world.entity.ai.behavior.VillagerGoalPackages;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CreakingHeartBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.SpeleothemBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SpeleothemThickness;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.RandomizedIntStateProvider;
import net.minecraft.world.level.levelgen.material.condition.ConditionEvaluator;
import net.minecraft.world.level.levelgen.material.condition.MaterialCondition;
import net.minecraft.world.level.levelgen.material.condition.NotCondition;
import net.minecraft.world.level.levelgen.material.rule.BlockRule;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import net.minecraft.world.level.levelgen.material.rule.RuleEvaluator;
import net.minecraft.world.level.levelgen.material.rule.SequenceRule;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * Vanilla's own faults the mod mends, checked on a dedicated server. A furnace that remembers a recipe that is no
 * cooking recipe no longer throws when it pays out (MC-313398). Accepting a code of conduct waits for the server
 * thread (MC-312695). A data pack's material rule that names itself
 * (MC-313752) used to overflow the stack the moment a chunk generated; now the loop is cut where it closes, a rule that
 * merely names another twice still compiles whole, and the guard is left empty for the next chunk. A block a data pack
 * puts in a tag it does not fit is read as outside it (MC-313342, MC-313449, MC-313474), and a sampled number a block
 * cannot take leaves it as it was (MC-313484).
 */
public final class MistinnVanillaFixTest {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final HolderOwner<MaterialRule> RULES = new HolderOwner<>() {
	};
	private static final HolderOwner<MaterialCondition> CONDITIONS = new HolderOwner<>() {
	};

	/** A rule that names itself, directly or through another, compiles and places what comes before the loop. */
	@GameTest(maxTicks = 20)
	public void ruleLoopsAreCut(final GameTestHelper helper) {
		BlockRule stone = new BlockRule(Blocks.STONE.defaultBlockState());

		Holder.Reference<MaterialRule> self = rule("self");
		bind(self, new SequenceRule(List.of(new MaterialRule.HolderHolder(self), stone)));
		RuleEvaluator selfCompiled = new MaterialRule.HolderHolder(self).compile(null);
		helper.assertTrue(selfCompiled.tryApply(0, 0, 0) == stone.resultState(), "a rule that names itself still places what follows the loop");

		Holder.Reference<MaterialRule> a = rule("a");
		Holder.Reference<MaterialRule> b = rule("b");
		bind(a, new SequenceRule(List.of(new MaterialRule.HolderHolder(b), stone)));
		bind(b, new SequenceRule(List.of(new MaterialRule.HolderHolder(a))));
		RuleEvaluator pair = new MaterialRule.HolderHolder(a).compile(null);
		helper.assertTrue(pair.tryApply(0, 0, 0) == stone.resultState(), "two rules naming each other compile, and the first still places stone");
		helper.assertTrue(HolderCycles.idle(), "nothing is left on the guard once a loop has been cut");

		// the same rule named twice in a row is no loop: both places compile in full
		Holder.Reference<MaterialRule> shared = rule("shared");
		bind(shared, stone);
		Holder.Reference<MaterialRule> twice = rule("twice");
		bind(twice, new SequenceRule(List.of(new MaterialRule.HolderHolder(shared), new MaterialRule.HolderHolder(shared))));
		RuleEvaluator both = new MaterialRule.HolderHolder(twice).compile(null);
		helper.assertTrue(both.tryApply(0, 0, 0) == stone.resultState(), "a rule naming another twice compiles whole");
		helper.assertTrue(HolderCycles.idle(), "and leaves the guard empty");
		helper.succeed();
	}

	/** A condition that names itself through a negation reads as false at the loop instead of overflowing. */
	@GameTest(maxTicks = 20)
	public void conditionLoopsAreCut(final GameTestHelper helper) {
		Holder.Reference<MaterialCondition> self = condition("self");
		bind(self, new NotCondition(new MaterialCondition.HolderHolder(self)));
		ConditionEvaluator compiled = new MaterialCondition.HolderHolder(self).compile(null);
		// the inner reference is cut to false, so the outer negation reads true
		helper.assertTrue(compiled.test(), "a condition that negates itself compiles, the loop read as false");
		helper.assertTrue(HolderCycles.idle(), "and leaves the guard empty");
		helper.succeed();
	}

	/**
	 * The code of conduct's accept hops onto the server thread (MC-312695). Nothing in a test server opens a connection,
	 * so the listener is loaded here by hand: a mixin that failed to apply would stop the class loading at all.
	 */
	@GameTest(maxTicks = 20)
	public void codeOfConductWaitsForTheServerThread(final GameTestHelper helper) {
		boolean hops;
		try {
			Class<?> listener = Class.forName("net.minecraft.server.network.ServerConfigurationPacketListenerImpl");
			hops = Arrays.stream(listener.getDeclaredMethods()).anyMatch(m -> m.getName().endsWith("onServerThread"));
		} catch (ClassNotFoundException e) {
			throw new IllegalStateException("the configuration listener is missing", e);
		}
		helper.assertTrue(hops, "accepting the code of conduct first moves onto the server thread");
		helper.succeed();
	}

	/**
	 * A death written down with the world (MC-63). Asked for with -Dmistinn.deathKill=ticks[,unload][,vanilla], it kills
	 * the whole server that many ticks after a player's death, as a crash would, for a script to read the player's file
	 * and the region the drops fell in; with unload the drops' chunk is stored first, as when the player respawns far
	 * off, and with vanilla the save after a death is turned off. Without the property it only checks the save comes, within the test's time.
	 */
	@GameTest(maxTicks = 4000)
	public void deathIsWrittenWithTheWorld(final GameTestHelper helper) {
		String kill = System.getProperty("mistinn.deathKill");
		List<String> parts = kill == null ? List.of() : List.of(kill.split(","));
		DeathSnapshot.enable(!parts.contains("vanilla"));
		ServerPlayer player = MockHunter.in(helper);
		player.snapTo(helper.absoluteVec(new Vec3(1.5, 2, 1.5)));
		player.getInventory().add(new ItemStack(Items.DIAMOND, 37));
		MinecraftServer server = helper.getLevel().getServer();
		// as if the player had left and come back: their file and the world hold the diamonds in the bag
		server.saveEverything(true, true, true);
		helper.runAfterDelay(5, () -> {
			// the mock is still inside its spawn grace, so the death is dealt directly
			player.setHealth(0.0F);
			player.die(helper.getLevel().damageSources().genericKill());
			helper.assertTrue(player.isDeadOrDying(), "the player died");
			helper.assertTrue(DeathSnapshot.pending() == !parts.contains("vanilla"), "and the death asked for the world and the players to be written");
			helper.assertTrue(player.getInventory().isEmpty(), "the diamonds fell out of the bag");
			if (kill == null) {
				// the world's writes land when the disk gets to them, which on a busy machine can take seconds
				helper.succeedWhen(() -> {
					if (DeathSnapshot.pending()) {
						Tidy.breathe();
					}
					helper.assertFalse(DeathSnapshot.pending(), "the save after the death has landed");
				});
				return;
			}
			int ticks = Integer.parseInt(parts.getFirst());
			if (parts.contains("unload")) {
				helper.runAfterDelay(2, () -> ((ServerLevelEntitiesAccessor) helper.getLevel()).mistinn$entities().autoSave());
			}
			helper.runAfterDelay(ticks, () -> {
				LOGGER.info("[mistinn deathkill] world={} player={} chunk={} ticks={}", server.getWorldPath(LevelResource.ROOT).toAbsolutePath(),
					player.getUUID(), player.chunkPosition(), kill);
				Runtime.getRuntime().halt(0);
			});
		});
	}

	/** A furnace that remembers a crafting recipe pays out its smelting and lets the stranger go (MC-313398). */
	@GameTest(maxTicks = 20)
	public void furnaceLetsStrangeRecipesGo(final GameTestHelper helper) {
		BlockPos at = new BlockPos(1, 2, 1);
		helper.setBlock(at, Blocks.FURNACE);
		AbstractFurnaceBlockEntity furnace = helper.getBlockEntity(at, AbstractFurnaceBlockEntity.class);
		RecipeHolder<?> crafting = recipe(helper, "crafting_table");
		RecipeHolder<?> smelting = recipe(helper, "iron_ingot_from_smelting_raw_iron");
		furnace.setRecipeUsed(crafting);
		furnace.setRecipeUsed(smelting);
		List<RecipeHolder<?>> paid = furnace.getRecipesToAwardAndPopExperience(helper.getLevel(), helper.absoluteVec(new Vec3(1.5, 2.5, 1.5)));
		helper.assertTrue(paid.size() == 1 && paid.getFirst() == smelting, "only the smelting recipe is paid out: " + paid);
		helper.succeed();
	}

	/**
	 * A data pack may put any block in a tag vanilla reads a block's shape off: stone among the pale oak logs
	 * (MC-313342) or the speleothems (MC-313449), a composter among the beds villagers sleep on (MC-313474). Each is
	 * tried with the block in the tag for the length of the check only, and is read as not of the tag instead of crashing.
	 */
	@GameTest(maxTicks = 20)
	public void blocksInStrangeTagsAreNotMisread(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		BlockPos heart = new BlockPos(1, 3, 1);
		helper.setBlock(heart.below(), Blocks.STONE);
		helper.setBlock(heart.above(), Blocks.STONE);
		BlockState upright = Blocks.CREAKING_HEART.defaultBlockState().setValue(CreakingHeartBlock.AXIS, Direction.Axis.Y);
		boolean logs = tagged(Blocks.STONE, BlockTags.PALE_OAK_LOGS, () -> {
			helper.assertTrue(Blocks.STONE.defaultBlockState().is(BlockTags.PALE_OAK_LOGS), "the stone is in the pale oak logs tag for the check");
			return CreakingHeartBlock.hasRequiredLogs(upright, level, helper.absolutePos(heart));
		});
		helper.assertFalse(logs, "a creaking heart between two such stones stands between no logs");

		// dripstone pointing up, stone under it and over it
		BlockPos drip = new BlockPos(3, 3, 1);
		helper.setBlock(drip.below(), Blocks.STONE);
		helper.setBlock(drip.above(), Blocks.STONE);
		BlockState pointing = Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(SpeleothemBlock.TIP_DIRECTION, Direction.UP);
		BlockState grown = tagged(Blocks.STONE, BlockTags.SPELEOTHEMS, () -> Block.updateFromNeighbourShapes(pointing, level, helper.absolutePos(drip)));
		helper.assertTrue(grown.is(Blocks.POINTED_DRIPSTONE) && grown.getValue(SpeleothemBlock.THICKNESS) == SpeleothemThickness.TIP,
			"dripstone against stone in the speleothems tag is a lone tip: " + grown);

		// a composter where a villager might work, called a bed
		BlockPos job = new BlockPos(5, 2, 1);
		helper.setBlock(job, Blocks.COMPOSTER);
		BlockPos at = helper.absolutePos(job);
		LivingEntity villager = helper.spawn(EntityTypes.VILLAGER, new BlockPos(5, 2, 2));
		villager.getBrain().setMemory(MemoryModuleType.HOME, GlobalPos.of(level.dimension(), at));
		boolean bed = tagged(Blocks.COMPOSTER, BlockTags.VILLAGERS_CAN_SLEEP_ON_BED, () ->
			(boolean) call(ValidateNearbyPoi.class, null, "bedIsOccupied", new Class<?>[] {ServerLevel.class, BlockPos.class, LivingEntity.class}, level, at, villager)
				|| (boolean) call(VillagerGoalPackages.class, null, "validateBedPoi", new Class<?>[] {ServerLevel.class, BlockPos.class}, level, at)
				|| (boolean) call(SleepInBed.class, new SleepInBed(), "checkExtraStartConditions", new Class<?>[] {ServerLevel.class, LivingEntity.class}, level, villager));
		helper.assertFalse(bed, "a composter in the beds tag is no bed to be kept, chosen or lain in");
		helper.succeed();
	}

	/** A randomized-int provider that samples a number its block cannot take leaves the block as it was (MC-313484). */
	@GameTest(maxTicks = 20)
	public void randomizedIntKeepsToTheBlock(final GameTestHelper helper) {
		BlockPos at = helper.absolutePos(new BlockPos(1, 2, 1));
		BlockState over = new RandomizedIntStateProvider(BlockStateProvider.holderOf(Blocks.WHEAT), "age", ConstantInt.of(12))
			.getState(helper.getLevel(), helper.getLevel().getRandom(), at);
		helper.assertTrue(over == Blocks.WHEAT.defaultBlockState(), "an age wheat cannot have leaves the wheat as it was: " + over);
		BlockState within = new RandomizedIntStateProvider(BlockStateProvider.holderOf(Blocks.WHEAT), "age", ConstantInt.of(5))
			.getState(helper.getLevel(), helper.getLevel().getRandom(), at);
		helper.assertTrue(within.getValue(CropBlock.AGE) == 5, "an age it can have is still given: " + within);
		helper.succeed();
	}

	/** Runs {@code check} with {@code block} put in {@code tag} for its length only, as a data pack would have it, and takes it out again. */
	private static <R> R tagged(final Block block, final TagKey<Block> tag, final Supplier<R> check) {
		Holder.Reference<Block> holder = block.builtInRegistryHolder();
		List<TagKey<Block>> had = holder.tags().toList();
		List<TagKey<Block>> more = new ArrayList<>(had);
		more.add(tag);
		bindTags(holder, more);
		try {
			return check.get();
		} finally {
			bindTags(holder, had);
		}
	}

	private static <T> void bindTags(final Holder.Reference<T> holder, final Collection<TagKey<T>> tags) {
		try {
			Method bind = Holder.Reference.class.getDeclaredMethod("bindTags", Collection.class);
			bind.setAccessible(true);
			bind.invoke(holder, tags);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("could not put a block in a tag for the test", e);
		}
	}

	/** Calls a method vanilla keeps to itself, as the game would; what it throws is thrown on. */
	private static Object call(final Class<?> owner, final Object on, final String name, final Class<?>[] types, final Object... args) {
		try {
			Method method = owner.getDeclaredMethod(name, types);
			method.setAccessible(true);
			return method.invoke(on, args);
		} catch (InvocationTargetException e) {
			throw new IllegalStateException(name + " threw " + e.getCause(), e.getCause());
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("no " + name + " to call", e);
		}
	}

	private static RecipeHolder<?> recipe(final GameTestHelper helper, final String name) {
		return helper.getLevel().recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, Identifier.withDefaultNamespace(name)))
			.orElseThrow(() -> new IllegalStateException("no recipe " + name));
	}

	private static Holder.Reference<MaterialRule> rule(final String name) {
		return Holder.Reference.createStandAlone(RULES, ResourceKey.create(Registries.MATERIAL_RULE, Mistinn.id("test_" + name)));
	}

	private static Holder.Reference<MaterialCondition> condition(final String name) {
		return Holder.Reference.createStandAlone(CONDITIONS, ResourceKey.create(Registries.MATERIAL_CONDITION, Mistinn.id("test_" + name)));
	}

	private static <T> void bind(final Holder.Reference<T> holder, final T value) {
		try {
			Method bind = Holder.Reference.class.getDeclaredMethod("bindValue", Object.class);
			bind.setAccessible(true);
			bind.invoke(holder, value);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("could not bind a test holder", e);
		}
	}
}

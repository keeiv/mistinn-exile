package life.shizune.mistinn.test;

import java.lang.reflect.Method;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.fix.HolderCycles;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.material.condition.ConditionEvaluator;
import net.minecraft.world.level.levelgen.material.condition.MaterialCondition;
import net.minecraft.world.level.levelgen.material.condition.NotCondition;
import net.minecraft.world.level.levelgen.material.rule.BlockRule;
import net.minecraft.world.level.levelgen.material.rule.MaterialRule;
import net.minecraft.world.level.levelgen.material.rule.RuleEvaluator;
import net.minecraft.world.level.levelgen.material.rule.SequenceRule;

/**
 * Vanilla's own faults the mod mends, checked on a dedicated server. A data pack's material rule that names itself
 * (MC-313752) used to overflow the stack the moment a chunk generated; now the loop is cut where it closes, a rule that
 * merely names another twice still compiles whole, and the guard is left empty for the next chunk.
 */
public final class MistinnVanillaFixTest {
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

package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.world.damagesource.DamageType;

/**
 * Whatever kills a hunter has words for it in every way the game may ask: one that nobody dealt is told anew where a
 * fight had just been going on, and one that somebody dealt is told anew where they held something with a name of its own.
 */
public final class MistinnDeathWordsTest {
	/** What kills by itself, with nobody named behind it. */
	private static final Set<String> NOBODY = Set.of("bled_out", "lost_afar", "salt_burst", "crystal_shards", "crystal_squall", "hirari");

	@GameTest
	public void everyDeathIsTold(final GameTestHelper helper) {
		int told = 0;
		for (Holder.Reference<DamageType> kind : helper.getLevel().registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).listElements().toList()) {
			if (!kind.key().identifier().getNamespace().equals(Mistinn.MOD_ID)) {
				continue;
			}
			String words = "death.attack." + kind.value().msgId();
			String more = words + (NOBODY.contains(kind.key().identifier().getPath()) ? ".player" : ".item");
			helper.assertTrue(Language.getInstance().has(words), "no words for " + words);
			helper.assertTrue(Language.getInstance().has(more), "no words for " + more);
			told++;
		}
		helper.assertTrue(told >= NOBODY.size() + 1, "the mod's own ways to die are looked at: " + told);
		helper.succeed();
	}
}

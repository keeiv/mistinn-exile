package life.shizune.mistinn.test;

import java.util.List;
import java.util.stream.Stream;
import life.shizune.mistinn.enemy.PackService;
import life.shizune.mistinn.epic.EpicHunts;
import life.shizune.mistinn.hunt.HuntKinds;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * What a hunter leaves behind them. A pack whose hunter has left the game is no longer held to its places round them; a
 * great beast remembers who wore it down over a save; and a quarry of the land whose hunt has run out while nobody was near
 * is gone when it comes back into the world, its hunter there or not.
 */
public final class MistinnLeftBehindTest {
	/** Four zombies round a hunter, who leaves: turned on a villager, every one of them may strike. */
	@GameTest(maxTicks = 80)
	public void packLetsGo(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		Vec3 middle = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 2, 4)));
		for (int x = 0; x < 9; x++) {
			for (int z = 0; z < 9; z++) {
				helper.setBlock(x, 1, z, net.minecraft.world.level.block.Blocks.STONE);
			}
		}
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.snapTo(middle.x, middle.y, middle.z);
		List<Mob> pack = Stream.of(new Vec3(2, 0, 0), new Vec3(-2, 0, 0), new Vec3(0, 0, 2), new Vec3(0, 0, -2)).map(off -> {
			Mob one = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.COMMAND);
			one.snapTo(middle.x + off.x, middle.y, middle.z + off.z);
			level.addFreshEntity(one);
			after(one, hunter);
			return (Mob) one;
		}).toList();
		helper.runAfterDelay(12, () -> {
			long waiting = pack.stream().filter(one -> !PackService.mayStrike(one)).count();
			helper.assertTrue(waiting > 0, "some of a pack of four wait their turn: " + waiting);
			Villager other = EntityTypes.VILLAGER.create(level, EntitySpawnReason.COMMAND);
			other.snapTo(middle.x + 1.0, middle.y, middle.z + 1.0);
			level.addFreshEntity(other);
			level.getServer().getPlayerList().remove(hunter);
			pack.forEach(one -> after(one, other));
			helper.runAfterDelay(12, () -> {
				long held = pack.stream().filter(one -> !PackService.mayStrike(one)).count();
				pack.forEach(Entity::discard);
				other.discard();
				helper.assertTrue(held == 0, "with their hunter gone from the game none is still held back: " + held);
				helper.succeed();
			});
		});
	}

	private static void after(final Mob one, final LivingEntity quarry) {
		((life.shizune.mistinn.mixin.MobTargetsAccessor) one).mistinn$targetSelector().removeAllGoals(goal -> true);
		one.setTarget(quarry);
	}

	/** A beast struck, saved and read back still has the hunter's share of it. */
	@GameTest(maxTicks = 40)
	public void beastRemembersWhoWoreItDown(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Mob beast = HuntKinds.byId("rockjaw").type().create(level, EntitySpawnReason.COMMAND);
		Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 2, 4)));
		beast.snapTo(at.x, at.y, at.z);
		level.addFreshEntity(beast);
		float before = beast.getHealth();
		beast.hurtServer(level, level.damageSources().playerAttack(hunter), 30.0F);
		float dealt = before - beast.getHealth();
		TagValueOutput out = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
		beast.saveWithoutId(out);
		beast.discard();
		Mob back = HuntKinds.byId("rockjaw").type().create(level, EntitySpawnReason.COMMAND);
		back.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), out.buildResult()));
		TagValueOutput again = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
		back.saveWithoutId(again);
		float kept = again.buildResult().getCompoundOrEmpty("dealt").getFloatOr(hunter.getUUID().toString(), 0.0F);
		level.getServer().getPlayerList().remove(hunter);
		helper.assertTrue(dealt > 1.0F && Math.abs(kept - dealt) < 0.01F, "its share of the hunter's work is saved with it: " + kept + " of " + dealt);
		helper.succeed();
	}

	/** One whose hunt is over does not come back; one whose hunt is not, and whose hunter may only be away, does. */
	@GameTest(maxTicks = 40)
	public void quarryWandersOff(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer other = MockHunter.in(helper, GameType.CREATIVE);
		boolean late = comesBack(helper, level.getGameTime() - 1L);
		boolean early = comesBack(helper, level.getGameTime() + 1000L);
		level.getServer().getPlayerList().remove(other);
		helper.assertTrue(!late, "a quarry whose hunt ran out while it lay unloaded has wandered off");
		helper.assertTrue(early || level.getServer().isSingleplayer(), "one whose hunt is still on waits for its hunter");
		helper.succeed();
	}

	private static boolean comesBack(final GameTestHelper helper, final long over) {
		Mob quarry = EntityTypes.HUSK.create(helper.getLevel(), EntitySpawnReason.COMMAND);
		Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(new BlockPos(4, 2, 4)));
		quarry.snapTo(at.x, at.y, at.z);
		quarry.addTag(EpicHunts.TAG);
		quarry.setAttached(EpicHunts.OVER, over);
		helper.getLevel().addFreshEntity(quarry);
		boolean stays = !quarry.isRemoved();
		quarry.discard();
		return stays;
	}
}

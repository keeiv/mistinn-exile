package life.shizune.mistinn.test;

import life.shizune.mistinn.enemy.Cover;
import life.shizune.mistinn.enemy.Mud;
import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.registry.HomeBlocks;
import life.shizune.mistinn.registry.MistinnBlocks;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.commands.FillBiomeCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** What the world takes off a hunter's noise and scent. The weather is the whole world's: it is turned and turned back within one tick, so no other test ever sees it. */
public final class MistinnCoverTest {
	/** A hunter standing on plain ground on the test's own spot. */
	private static ServerPlayer hunter(final GameTestHelper helper) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		helper.setBlock(new BlockPos(2, 1, 2), Blocks.DIRT);
		Vec3 at = helper.absoluteVec(new Vec3(2.5, 2.0, 2.5));
		hunter.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		return hunter;
	}

	private static double radius(final ServerPlayer hunter, final NoiseService.Noise noise) {
		return NoiseService.radius(hunter, noise);
	}

	/** Rain drowns out part of a noise and washes off part of a scent, a storm more, and a bell is heard over both. */
	@GameTest(maxTicks = 20)
	public void rainCoversSteps(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer hunter = hunter(helper);
		// the ground the tests stand on is a desert, where it never rains
		BlockPos here = hunter.blockPosition();
		FillBiomeCommand.fill(level, here.offset(-2, -2, -2), here.offset(2, 2, 2), level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS));
		float rain = level.getRainLevel(1.0F);
		float thunder = level.getThunderLevel(1.0F);
		try {
			// a storm of the world's own may be going on, and it covers more than rain does
			level.setThunderLevel(0.0F);
			level.setRainLevel(0.0F);
			double dry = radius(hunter, NoiseService.Noise.SPRINT);
			double scent = radius(hunter, NoiseService.Noise.BLOOD);
			double bell = radius(hunter, NoiseService.Noise.BELL);
			level.setRainLevel(1.0F);
			near(helper, radius(hunter, NoiseService.Noise.SPRINT), dry * Cover.RAIN, "a run in the rain");
			near(helper, radius(hunter, NoiseService.Noise.BLOOD), scent, "blood under a roof");
			hunter.snapTo(hunter.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING, here.getX(), here.getZ()), hunter.getZ(), 0.0F, 0.0F);
			FillBiomeCommand.fill(level, hunter.blockPosition().offset(-2, -2, -2), hunter.blockPosition().offset(2, 2, 2),
				level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS));
			near(helper, radius(hunter, NoiseService.Noise.BLOOD), scent * Cover.WASHED, "blood in the open rain");
			hunter.snapTo(here.getX() + 0.5, here.getY(), here.getZ() + 0.5, 0.0F, 0.0F);
			near(helper, radius(hunter, NoiseService.Noise.BELL), bell, "a bell in the rain");
			level.setThunderLevel(1.0F);
			near(helper, radius(hunter, NoiseService.Noise.SPRINT), dry * Cover.STORM, "a run in a storm");
			BlockPos deep = hunter.blockPosition().below(Cover.RAIN_DEPTH + 2);
			helper.assertTrue(Cover.rain(level, deep) == 1.0, "deep under the ground nothing is heard of it");
			// crouched as well, the noise is still there
			hunter.setShiftKeyDown(true);
			helper.assertTrue(radius(hunter, NoiseService.Noise.SPRINT) >= NoiseService.Noise.SPRINT.radius * Math.min(0.5, Cover.LEAST) - 0.01, "never less than its floor");
		} finally {
			level.setRainLevel(rain);
			level.setThunderLevel(thunder);
			level.getServer().getPlayerList().remove(hunter);
		}
		helper.succeed();
	}

	/** While thunder rolls nothing the hunter does is heard but a bell, and it is over soon. */
	@GameTest(maxTicks = 120)
	public void thunderCoversBlows(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerPlayer hunter = hunter(helper);
		double blow = radius(hunter, NoiseService.Noise.HEAVY);
		helper.assertTrue(blow > 0.0, "a heavy blow is heard");
		LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
		bolt.setVisualOnly(true);
		// high above, so that the tests round about hear as well as ever
		bolt.snapTo(hunter.getX(), hunter.getY() + Cover.THUNDER_REACH - 0.5, hunter.getZ(), 0.0F, 0.0F);
		level.addFreshEntity(bolt);
		helper.assertTrue(radius(hunter, NoiseService.Noise.HEAVY) == 0.0, "not while the thunder rolls");
		helper.assertTrue(radius(hunter, NoiseService.Noise.BELL) > 0.0, "a bell is");
		helper.assertFalse(Cover.thunder(level, hunter.position().add(Cover.THUNDER_REACH + 20.0, 0.0, 0.0)), "nor is it over the next valley");
		helper.runAfterDelay(Cover.ROLLS + 5, () -> {
			near(helper, radius(hunter, NoiseService.Noise.HEAVY), blow, "a blow after the thunder");
			level.getServer().getPlayerList().remove(hunter);
			helper.succeed();
		});
	}

	/** The same run is quieter on moss, a hide and snow, louder on gravel, iron and in the shallows; a blow is a blow on any of them. */
	@GameTest(maxTicks = 20)
	public void theGroundUnderfoot(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		BlockPos under = new BlockPos(2, 1, 2);
		double plain = radius(hunter, NoiseService.Noise.SPRINT);
		double blow = radius(hunter, NoiseService.Noise.HEAVY);
		for (Block soft : new Block[] {Blocks.MOSS_BLOCK, Blocks.SNOW_BLOCK, Blocks.WOOL.white(), MistinnBlocks.TIDE_MOSS}) {
			helper.setBlock(under, soft);
			near(helper, radius(hunter, NoiseService.Noise.SPRINT), plain * Cover.SOFT, "a run on " + soft);
		}
		for (Block loud : new Block[] {Blocks.GRAVEL, Blocks.IRON_BLOCK, Blocks.GLASS, MistinnBlocks.ANCHOR_IRON}) {
			helper.setBlock(under, loud);
			near(helper, radius(hunter, NoiseService.Noise.SPRINT), plain * Cover.LOUD, "a run on " + loud);
			near(helper, radius(hunter, NoiseService.Noise.HEAVY), blow, "a blow on " + loud);
		}
		// a hide over the iron
		helper.setBlock(under.above(), HomeBlocks.rugs().getFirst());
		near(helper, radius(hunter, NoiseService.Noise.SPRINT), plain * Cover.SOFT, "a run on a hide");
		hunter.level().getServer().getPlayerList().remove(hunter);
		helper.succeed();
	}

	/** Mud rubbed on with empty hands hides the smell of blood, and water takes it off. */
	@GameTest(maxTicks = 60)
	public void mudHidesTheScent(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper);
		BlockPos under = new BlockPos(2, 1, 2);
		helper.setBlock(under, Blocks.MUD);
		double bare = radius(hunter, NoiseService.Noise.BLOOD);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
		rub(helper, hunter, under);
		helper.assertTrue(Mud.left(hunter) == 0L, "not with something in the hand");
		hunter.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		rub(helper, hunter, under);
		helper.assertTrue(Mud.left(hunter) == Mud.LASTS, "with both empty the mud goes on");
		near(helper, radius(hunter, NoiseService.Noise.BLOOD), bare * Mud.SCENT, "blood under mud");
		helper.setBlock(under.above(), Blocks.WATER);
		helper.succeedWhen(() -> {
			// a stand-in does not notice the water by itself
			hunter.doTick();
			helper.assertTrue(Mud.left(hunter) == 0L, "standing in water, it comes off");
			near(helper, radius(hunter, NoiseService.Noise.BLOOD), bare, "blood once it is off");
			hunter.level().getServer().getPlayerList().remove(hunter);
		});
	}

	private static void rub(final GameTestHelper helper, final ServerPlayer hunter, final BlockPos pos) {
		BlockPos at = helper.absolutePos(pos);
		UseBlockCallback.EVENT.invoker().interact(hunter, helper.getLevel(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
	}

	private static void near(final GameTestHelper helper, final double found, final double wanted, final String what) {
		helper.assertTrue(Math.abs(found - wanted) < 0.01, what + " carries " + found + ", not " + wanted);
	}
}

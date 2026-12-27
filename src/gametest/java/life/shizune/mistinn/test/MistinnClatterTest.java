package life.shizune.mistinn.test;

import life.shizune.mistinn.enemy.NoiseService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;

/** What a hunter does to the world is heard as well: a hard landing, a door, an arrow where it strikes. */
public final class MistinnClatterTest {
	private static ServerPlayer hunter(final GameTestHelper helper, final Vec3 where) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		Vec3 at = helper.absoluteVec(where);
		hunter.snapTo(at.x, at.y, at.z, 0.0F, 0.0F);
		return hunter;
	}

	/** One that listens, a few blocks off. */
	private static Mob listener(final GameTestHelper helper, final Vec3 where) {
		// one with its will taken listens to nothing
		return helper.spawn(EntityTypes.ZOMBIE, where);
	}

	private static void floor(final GameTestHelper helper) {
		BlockPos.betweenClosed(0, 1, 0, 7, 1, 7).forEach(pos -> helper.setBlock(pos, Blocks.DIRT));
	}

	private static void gone(final ServerPlayer hunter) {
		hunter.level().getServer().getPlayerList().remove(hunter);
	}

	/** A step down is not heard, a long drop is, and from further still the longer it was. */
	@GameTest(maxTicks = 20)
	public void aHardLandingIsHeard(final GameTestHelper helper) {
		floor(helper);
		ServerPlayer hunter = hunter(helper, new Vec3(1.5, 2.0, 1.5));
		Mob near = listener(helper, new Vec3(6.5, 2.0, 1.5));
		land(hunter, 2.0);
		helper.assertTrue(NoiseService.heard(near) == null, "a step down is not heard");
		land(hunter, 9.0);
		helper.assertTrue(NoiseService.heard(near) != null, "a long drop is");
		gone(hunter);
		helper.succeed();
	}

	/** A door is heard opened, thrown open at a run from further, eased open crouched hardly; one a lever works is not. */
	@GameTest(maxTicks = 40)
	public void aDoorIsHeard(final GameTestHelper helper) {
		floor(helper);
		BlockPos door = new BlockPos(1, 2, 2);
		helper.setBlock(door, Blocks.SPRUCE_DOOR.defaultBlockState());
		helper.setBlock(door.above(), Blocks.SPRUCE_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
		ServerPlayer hunter = hunter(helper, new Vec3(1.5, 2.0, 1.2));
		Mob near = listener(helper, new Vec3(1.5, 2.0, 7.2));
		DoorBlock leaf = (DoorBlock) Blocks.SPRUCE_DOOR;
		BlockPos at = helper.absolutePos(door);
		leaf.setOpen(null, helper.getLevel(), helper.getLevel().getBlockState(at), at, true);
		helper.assertTrue(NoiseService.heard(near) == null, "one that opens by itself gives nobody away");
		hunter.setShiftKeyDown(true);
		leaf.setOpen(hunter, helper.getLevel(), helper.getLevel().getBlockState(at), at, false);
		helper.assertTrue(NoiseService.heard(near) == null, "eased shut, it is not heard six blocks off");
		hunter.setShiftKeyDown(false);
		helper.runAfterDelay(NoiseService.REPEAT + 1, () -> {
			near.setTarget(null);
			NoiseService.forget(near);
			hunter.snapTo(helper.absoluteVec(new Vec3(1.5, 2.0, 1.2)));
			near.snapTo(helper.absoluteVec(new Vec3(1.5, 2.0, 7.2)));
			leaf.setOpen(hunter, helper.getLevel(), helper.getLevel().getBlockState(at), at, true);
			helper.assertTrue(NoiseService.heard(near) != null, "opened as anyone opens a door, it is");
			gone(hunter);
			helper.succeed();
		});
	}

	/** An arrow is heard where it strikes and one that passes it by looks there; one buried in moss, or somebody else's, is not. */
	@GameTest(maxTicks = 20)
	public void anArrowIsHeardWhereItStrikes(final GameTestHelper helper) {
		floor(helper);
		ServerPlayer hunter = hunter(helper, new Vec3(1.5, 2.0, 1.5));
		Mob near = listener(helper, new Vec3(1.5, 2.0, 6.5));
		BlockPos struck = new BlockPos(6, 1, 6);
		Arrow arrow = new Arrow(helper.getLevel(), hunter, new ItemStack(Items.ARROW), null);
		helper.setBlock(struck, Blocks.MOSS_BLOCK);
		strike(helper, arrow, struck);
		helper.assertTrue(NoiseService.heard(near) == null, "five blocks off, in moss, it is not heard");
		helper.setBlock(struck, Blocks.STONE);
		Arrow stray = new Arrow(EntityTypes.ARROW, helper.getLevel());
		strike(helper, stray, struck);
		helper.assertTrue(NoiseService.heard(near) == null, "one that no hunter loosed is nothing to it");
		strike(helper, arrow, struck);
		NoiseService.Heard heard = NoiseService.heard(near);
		helper.assertTrue(heard != null && heard.at().closerThan(Vec3.atCenterOf(helper.absolutePos(struck)), 3.0), "on stone it is, and it looks where the arrow struck: " + heard);
		gone(hunter);
		helper.succeed();
	}

	private static void strike(final GameTestHelper helper, final Arrow arrow, final BlockPos where) {
		BlockPos at = helper.absolutePos(where);
		helper.getLevel().gameEvent(GameEvent.PROJECTILE_LAND, at, GameEvent.Context.of(arrow, helper.getLevel().getBlockState(at)));
	}

	private static void land(final ServerPlayer hunter, final double fell) {
		hunter.fallDistance = fell;
		hunter.level().gameEvent(GameEvent.HIT_GROUND, hunter.position(), GameEvent.Context.of(hunter, hunter.getBlockStateOn()));
		hunter.resetFallDistance();
	}
}

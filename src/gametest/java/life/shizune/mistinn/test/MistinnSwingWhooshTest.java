package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.client.anim.SwingWhoosh;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * A swing at nothing is heard. A hunter with a sword, fully drawn, swings at the open sky and hears it cut the air, full;
 * swung again at once there is too little in it to be heard; half drawn it is heard, thinner. The same full swing that
 * lands on a pig makes no such sound: the blow has its own.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnSwingWhooshTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("gamerule spawn_mobs false");
			// a hunter with a sword on a platform in the air, a pig two steps to the south
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				ServerLevel level = server.overworld();
				BlockPos pos = player.blockPosition().above(12).immutable();
				for (BlockPos floor : BlockPos.betweenClosed(pos.offset(-4, -1, -4), pos.offset(4, -1, 4))) {
					level.setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
				}
				Pig pig = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
				pig.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 2.5, 180.0F, 0.0F);
				pig.setNoAi(true);
				pig.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 6000, 4));
				level.addFreshEntity(pig);
				player.setGameMode(GameType.SURVIVAL);
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.values()[0]).get(WeaponMaterial.IRON)));
				// facing north, up at the open sky
				player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), 180.0F, -40.0F, true);
			});
			context.runOnClient(mc -> mc.mouseHandler.grabMouse());
			context.waitTicks(40);

			// fully drawn, at the sky
			int before = context.computeOnClient(mc -> SwingWhoosh.whooshes());
			swing(context);
			context.waitTicks(2);
			check(context.computeOnClient(mc -> SwingWhoosh.whooshes()) == before + 1, "a full swing at the sky cuts the air");
			check(context.computeOnClient(mc -> SwingWhoosh.lastStrength()) > 0.9F, "and full: " + context.computeOnClient(mc -> SwingWhoosh.lastStrength()));

			// swung again at once: too little in it
			swing(context);
			context.waitTicks(2);
			check(context.computeOnClient(mc -> SwingWhoosh.whooshes()) == before + 1, "swung again at once, there is too little in it to be heard");

			// half drawn: heard, thinner
			context.waitTicks(5);
			swing(context);
			context.waitTicks(2);
			check(context.computeOnClient(mc -> SwingWhoosh.whooshes()) == before + 2, "half drawn, it is heard");
			float half = context.computeOnClient(mc -> SwingWhoosh.lastStrength());
			check(half < 0.9F && half >= SwingWhoosh.LEAST, "and thinner: " + half);

			// fully drawn, at the pig: the blow has its own sound
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.teleportTo(server.overworld(), player.getX(), player.getY(), player.getZ(), Set.of(), 0.0F, 30.0F, true);
			});
			context.waitTicks(40);
			check(context.computeOnClient(mc -> mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult), "the hunter looks at the pig");
			swing(context);
			context.waitTicks(2);
			check(context.computeOnClient(mc -> SwingWhoosh.whooshes()) == before + 2, "a full swing that lands makes no such sound");
		}
	}

	private static void swing(final ClientGameTestContext context) {
		context.runOnClient(mc -> KeyMapping.click(KeyMappingHelper.getBoundKeyOf(mc.options.keyAttack)));
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn swing whoosh] ok: " + what);
	}
}

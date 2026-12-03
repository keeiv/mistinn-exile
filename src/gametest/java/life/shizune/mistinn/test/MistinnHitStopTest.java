package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.client.anim.HitStop;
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
 * 頓挫: a hunter's blow that lands catches the weapon a moment at the point of contact. A full blow holds a frame of the
 * first-person swing still for {@link HitStop#FULL}; a blow swung again at once, weak, holds only a little. A heavy blow
 * that meets the pig holds longer; one let go into the air sweeps on through.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnHitStopTest implements FabricClientGameTest {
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
			// a pig that does not wander, two steps to the south of a hunter with a sword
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
				player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), 0.0F, 30.0F, true);
			});
			context.runOnClient(mc -> mc.mouseHandler.grabMouse());
			context.waitTicks(40);
			check(context.computeOnClient(mc -> mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult), "the hunter looks at the pig");

			// a full blow
			context.runOnClient(mc -> KeyMapping.click(KeyMappingHelper.getBoundKeyOf(mc.options.keyAttack)));
			boolean held = false;
			for (int i = 0; i < 30 && !held; i++) {
				context.waitTick();
				held = context.computeOnClient(mc -> HitStop.held() >= 0.0F);
			}
			check(held, "a full blow holds the swing still a moment where the weapon meets the pig");
			check(context.computeOnClient(mc -> HitStop.hold() == HitStop.FULL), "a full blow holds for the full time");
			float at = context.computeOnClient(mc -> HitStop.held());
			check(at > 0.1F && at < 0.9F, "it holds part way through the swing, not at its ends: " + at);

			// swung again at once: a weak blow, a short catch
			context.waitTicks(1);
			context.runOnClient(mc -> KeyMapping.click(KeyMappingHelper.getBoundKeyOf(mc.options.keyAttack)));
			context.waitTicks(2);
			check(context.computeOnClient(mc -> HitStop.hold() < HitStop.FULL), "a weak blow catches only a little");

			// a heavy blow, charged full and let go at the pig: it catches longer
			context.waitTicks(40);
			heavy(context);
			held = false;
			for (int i = 0; i < 60 && !held; i++) {
				context.waitTick();
				held = context.computeOnClient(mc -> HitStop.held() >= 0.0F && HitStop.hold() == HitStop.HEAVY);
			}
			check(held, "a heavy blow that meets the pig catches a moment, longer");

			// a heavy blow into the air: it sweeps on through
			world.getServer().runOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.teleportTo(server.overworld(), player.getX(), player.getY(), player.getZ(), Set.of(), 180.0F, -20.0F, true);
			});
			context.waitTicks(40);
			heavy(context);
			context.waitTicks(60);
			check(context.computeOnClient(mc -> HitStop.held() < 0.0F), "a heavy blow into the air does not catch");
		}
	}

	/** Holds the use key until the blow is fully drawn back, then lets it go. */
	private static void heavy(final ClientGameTestContext context) {
		context.runOnClient(mc -> mc.options.keyUse.setDown(true));
		context.waitTicks(WeaponStyle.values()[0].chargeTicks + 10);
		context.runOnClient(mc -> mc.options.keyUse.setDown(false));
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn hit stop] ok: " + what);
	}
}

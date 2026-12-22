package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import life.shizune.mistinn.client.anim.Blow;
import life.shizune.mistinn.client.anim.SwingChain;
import life.shizune.mistinn.client.anim.WeaponSwings;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/**
 * 連段: a branch's light swings follow one another as they are struck, one after the last while it is still coming home,
 * and from the first again after a rest or with another weapon in the hand. Picked by itself
 * ({@code -PonlyTest=MistinnSwingChainTest}) it films them struck on the walk as well, from behind and through the
 * hunter's own eyes, a frame to a tick, into {@code swingplay/}.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnSwingChainTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		boolean film = getClass().getSimpleName().equals(System.getProperty("mistinn.only"));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			for (String command : new String[] {"time set 6000", "gamerule advance_time false", "gamerule spawn_mobs false"}) {
				world.getServer().runCommand(command);
			}
			BlockPos start = world.getServer().computeOnServer(server -> {
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos pos = player.blockPosition().above(20).immutable();
				for (BlockPos floor : BlockPos.betweenClosed(pos.offset(-6, -1, -4), pos.offset(6, -1, 40))) {
					player.level().setBlockAndUpdate(floor, Blocks.SMOOTH_STONE.defaultBlockState());
				}
				// no stamina to run out of, nor hunger
				player.setGameMode(GameType.CREATIVE);
				player.getAbilities().flying = false;
				player.teleportTo(player.level(), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
				return pos;
			});
			context.runOnClient(mc -> mc.mouseHandler.grabMouse());
			for (WeaponStyle style : WeaponStyle.values()) {
				hold(context, world, style);
				int steps = WeaponSwings.steps(style);
				check(steps >= 2, style + " has more than one light swing: " + steps);
				List<Integer> seen = new ArrayList<>();
				for (int i = 0; i <= steps; i++) {
					seen.add(strike(context));
					context.waitTicks(drawn(style) - 2);
				}
				List<Integer> wanted = new ArrayList<>();
				for (int i = 0; i <= steps; i++) {
					wanted.add(i % steps);
				}
				check(seen.equals(wanted), style + ": the swings follow one another and come round: " + seen);
				context.waitTicks(style.swingTicks + 25);
				check(context.computeOnClient(mc -> SwingChain.sample(mc.player, 0.0F) == null), style + ": a swing is over once it has come home");
				check(strike(context) == 0, style + ": after a rest the first swing comes first");
				context.waitTicks(style.swingTicks);
			}
			// the place in the chain is the weapon's, not the hand's
			hold(context, world, WeaponStyle.SLASH);
			strike(context);
			world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setItemInHand(InteractionHand.MAIN_HAND, weapon(WeaponStyle.FLURRY)));
			context.waitTicks(WeaponStyle.SLASH.swingTicks);
			check(strike(context) == 0, "another weapon starts its own chain");
			if (film) {
				for (WeaponStyle style : WeaponStyle.values()) {
					for (CameraType camera : new CameraType[] {CameraType.THIRD_PERSON_BACK, CameraType.FIRST_PERSON}) {
						hold(context, world, style);
						film(context, world, start, style, camera);
					}
				}
			}
		}
	}

	/** The chain struck on the walk, a frame to a tick, the attack key pressed as soon as the weapon is drawn again. */
	private static void film(final ClientGameTestContext context, final TestSingleplayerContext world, final BlockPos start, final WeaponStyle style,
		final CameraType camera) {
		String view = camera == CameraType.FIRST_PERSON ? "1p" : "3p";
		world.getServer().runOnServer(server -> {
			ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
			player.teleportTo(player.level(), start.getX() + 0.5, start.getY(), start.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
		});
		context.runOnClient(mc -> mc.options.setCameraType(camera));
		context.waitTicks(20);
		context.runOnClient(mc -> mc.options.keyUp.setDown(true));
		int pace = drawn(style);
		int all = pace * WeaponSwings.steps(style) + 24;
		long from = context.computeOnClient(mc -> mc.level.getGameTime());
		int struck = 0;
		int at = 0;
		// a picture can cost more than a tick: the key goes by the game's own time
		for (int i = 0; at < all; i++) {
			at = (int) (context.computeOnClient(mc -> mc.level.getGameTime()) - from);
			if (at >= struck * pace && struck < WeaponSwings.steps(style)) {
				struck++;
				context.runOnClient(mc -> KeyMapping.click(KeyMappingHelper.getBoundKeyOf(mc.options.keyAttack)));
			}
			// a picture taken is a tick gone by
			context.takeScreenshot(TestScreenshotOptions.of("%s-%s-%03d".formatted(style.id, view, i)).disableCounterPrefix().withDestinationDir(Path.of("swingplay")));
		}
		context.runOnClient(mc -> {
			mc.options.keyUp.setDown(false);
			mc.options.setCameraType(CameraType.FIRST_PERSON);
		});
		context.waitTicks(20);
	}

	/** How long after one swing the weapon is drawn for the next, in ticks. */
	private static int drawn(final WeaponStyle style) {
		return (int) Math.ceil(20.0 / style.attacksPerSecond) + 1;
	}

	private static ItemStack weapon(final WeaponStyle style) {
		return new ItemStack(MistinnItems.WEAPONS.get(style).get(WeaponMaterial.IRON));
	}

	private static void hold(final ClientGameTestContext context, final TestSingleplayerContext world, final WeaponStyle style) {
		world.getServer().runOnServer(server -> server.getPlayerList().getPlayers().getFirst().setItemInHand(InteractionHand.MAIN_HAND, weapon(style)));
		context.waitTicks(50);
	}

	/** Strikes once with the attack key, and says which of the chain it was. */
	private static int strike(final ClientGameTestContext context) {
		context.runOnClient(mc -> KeyMapping.click(KeyMappingHelper.getBoundKeyOf(mc.options.keyAttack)));
		context.waitTicks(2);
		return context.computeOnClient(mc -> {
			Blow blow = SwingChain.sample(mc.player, 0.0F);
			if (blow == null) {
				return -1;
			}
			// struck out of the last swing or not, it is seen from its own beginning
			check(blow.tick() < 4.0F, "a swing just struck is seen just begun: " + blow.tick());
			return SwingChain.step(mc.player);
		});
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn swing chain] ok: " + what);
	}
}

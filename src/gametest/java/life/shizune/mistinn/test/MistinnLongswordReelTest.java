package life.shizune.mistinn.test;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import life.shizune.mistinn.client.anim.Clip;
import life.shizune.mistinn.client.anim.SwingChain;
import life.shizune.mistinn.client.anim.WeaponSwings;
import life.shizune.mistinn.client.flow.FlowClient;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import life.shizune.mistinn.weapon.flow.FlowMove;
import life.shizune.mistinn.weapon.flow.Spirit;
import life.shizune.mistinn.weapon.flow.SpiritService;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import org.jspecify.annotations.Nullable;

/**
 * 太刀膠卷: every move of the long sword in the order they follow each other, frozen frame by frame on two bodies from
 * outside and then through the hunter's own eyes. Not a pass or fail: the pictures are the result, in {@code flowreel/}.
 * Runs only when picked by its own name; {@code mistinn.reel.rate} is the frames to a tick and {@code mistinn.reel.moves}
 * narrows it to some of the moves.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnLongswordReelTest implements FabricClientGameTest {
	private static final Path OUT = Path.of("flowreel");
	private static final int PER_TICK = Integer.getInteger("mistinn.reel.rate", 1);
	private static final String ONLY = System.getProperty("mistinn.reel.moves", "");

	/** A move, and the clip and tick it is come to from. */
	private record Take(FlowMove move, @Nullable String from, float at, String name) {
		Take(final FlowMove move, final @Nullable String from, final float at) {
			this(move, from, at, move.id);
		}
	}

	private static final List<Take> TAKES = List.of(new Take(FlowMove.SPIRIT_1, null, 0.0F), new Take(FlowMove.SPIRIT_2, "flow/spirit_1", 12.0F),
		new Take(FlowMove.SPIRIT_3, "flow/spirit_2", 12.0F), new Take(FlowMove.WHIRL, "flow/spirit_3", 15.0F), new Take(FlowMove.FADE, null, 0.0F),
		new Take(FlowMove.FORESIGHT, null, 0.0F), new Take(FlowMove.FALTER, null, 0.0F), new Take(FlowMove.BACKSTEP, null, 0.0F),
		new Take(FlowMove.IAI, "flow/backstep", 14.0F), new Take(FlowMove.SHEATHE, "flow/spirit_1", 12.0F), new Take(FlowMove.IAI_SPIRIT, "flow/sheathe", 10.0F),
		new Take(FlowMove.THRUST, "flow/spirit_1", 12.0F), new Take(FlowMove.FALL, "flow/thrust", 8.0F), new Take(FlowMove.SILK_FALL, "flow/sheathe", 10.0F),
		new Take(FlowMove.FORESIGHT, "flow/spirit_1", 12.0F, "foresight_in"), new Take(FlowMove.WHIRL, "flow/foresight", 16.0F, "whirl_in"),
		new Take(FlowMove.FADE, "flow/spirit_2", 12.0F, "fade_in"));

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!getClass().getSimpleName().equals(System.getProperty("mistinn.only"))) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set 5000");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("weather clear");
			ItemStack weapon = new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.DRAW).get(WeaponMaterial.IRON));
			BlockPos floor = world.getServer().computeOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				BlockPos at = player.blockPosition().above(30).immutable();
				for (BlockPos stone : BlockPos.betweenClosed(at.offset(-6, -1, -8), at.offset(10, -1, 8))) {
					level.setBlockAndUpdate(stone, Blocks.SMOOTH_STONE.defaultBlockState());
				}
				body(level, at.getX() + 4.9, at.getY(), at.getZ() - 1.6, 0.0F, weapon);
				body(level, at.getX() + 4.9, at.getY(), at.getZ() + 1.85, 130.0F, weapon);
				player.setGameMode(GameType.SPECTATOR);
				player.teleportTo(level, at.getX() + 1.8, at.getY() - 0.35, at.getZ() + 0.1, Set.of(), -90.0F, 4.0F, true);
				return at;
			});
			context.runOnClient(mc -> {
				if (!mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			context.waitTicks(40);
			shot(context, "carry-3p", 0);
			takes(context, "3p");
			worn(context, world);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
				player.setGameMode(GameType.CREATIVE);
				player.setItemInHand(InteractionHand.MAIN_HAND, weapon.copy());
				player.teleportTo(level, floor.getX() + 0.5, floor.getY(), floor.getZ() - 5.5, Set.of(), 90.0F, 4.0F, true);
				Husk husk = EntityTypes.HUSK.create(level, EntitySpawnReason.COMMAND);
				husk.setNoAi(true);
				husk.snapTo(floor.getX() - 2.4, floor.getY(), floor.getZ() - 5.5, -90.0F, 0.0F);
				level.addFreshEntity(husk);
			});
			context.waitTicks(30);
			shot(context, "carry-1p", 0);
			takes(context, "1p");
			context.runOnClient(mc -> {
				if (mc.gui.hud.isHidden()) {
					mc.gui.hud.toggle();
				}
			});
			world.getServer().runCommand("gamemode survival @a");
			for (int level = 0; level <= Spirit.KEENEST; level++) {
				Spirit spirit = new Spirit(15.0F + 28.0F * level, level, Long.MAX_VALUE);
				world.getServer().runOnServer(server -> {
					SpiritService.gain(server.getPlayerList().getPlayers().getFirst(), 1.0F);
					SpiritService.set(server.getPlayerList().getPlayers().getFirst(), spirit);
				});
				context.waitTicks(20);
				shot(context, "gauge", level);
			}
		}
	}

	private static void takes(final ClientGameTestContext context, final String view) {
		if (ONLY.isEmpty() || Set.of(ONLY.split(",")).contains("light")) {
			lights(context, view);
		}
		for (Take take : TAKES) {
			if (!ONLY.isEmpty() && !Set.of(ONLY.split(",")).contains(take.name)) {
				continue;
			}
			for (int i = 0; i <= take.move.beat.length() * PER_TICK; i++) {
				float tick = Math.min(take.move.beat.length() - 0.01F, i / (float) PER_TICK);
				context.runOnClient(mc -> FlowClient.preview = new FlowClient.Flowing(take.move, FlowClient.clip(take.move), tick,
					take.from == null ? null : Clip.get(take.from), take.at, false, 2, true));
				shot(context, take.name + "-" + view, i);
			}
		}
		context.runOnClient(mc -> FlowClient.preview = null);
	}

	/** The scabbard beside everything else a hunter may have on them. */
	private static void worn(final ClientGameTestContext context, final TestSingleplayerContext world) {
		world.getServer().runOnServer(server -> {
			for (net.minecraft.world.entity.Entity entity : server.overworld().getAllEntities()) {
				if (entity instanceof Mannequin body) {
					body.setAttached(MistinnAttachments.WORN_BACKPACK, 6);
					body.setAttached(MistinnAttachments.WORN_RIG, 6);
					body.setAttached(MistinnAttachments.WORN_CASE, 2);
				}
			}
		});
		context.waitTicks(10);
		shot(context, "gear-3p", 0);
		int shown = 1;
		for (FlowMove move : List.of(FlowMove.SPIRIT_1, FlowMove.SHEATHE, FlowMove.FORESIGHT)) {
			context.runOnClient(mc -> FlowClient.preview = new FlowClient.Flowing(move, FlowClient.clip(move), move.beat.length() * 0.7F, null, 0.0F, false, 2, true));
			shot(context, "gear-3p", shown++);
		}
		context.runOnClient(mc -> FlowClient.preview = null);
		world.getServer().runOnServer(server -> {
			for (net.minecraft.world.entity.Entity entity : server.overworld().getAllEntities()) {
				if (entity instanceof Mannequin body) {
					body.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
					body.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
					body.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
					body.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
				}
			}
		});
		context.waitTicks(10);
		shot(context, "gear-3p", shown++);
		// from behind, and in the other hand
		for (int turn = 0; turn < 3; turn++) {
			int at = turn;
			world.getServer().runOnServer(server -> {
				for (net.minecraft.world.entity.Entity entity : server.overworld().getAllEntities()) {
					if (entity instanceof Mannequin body) {
						float yaw = at == 0 ? -90.0F : at == 1 ? 90.0F : -45.0F;
						body.snapTo(body.getX(), body.getY(), body.getZ(), yaw, 0.0F);
						body.setYHeadRot(yaw);
						body.setYBodyRot(yaw);
						if (at > 0) {
							body.setMainArm(HumanoidArm.LEFT);
						}
					}
				}
			});
			context.waitTicks(20);
			shot(context, "gear-3p", shown++);
		}
		for (FlowMove move : List.of(FlowMove.SPIRIT_1, FlowMove.SHEATHE, FlowMove.BACKSTEP)) {
			context.runOnClient(mc -> FlowClient.preview = new FlowClient.Flowing(move, FlowClient.clip(move), move.beat.length() * 0.7F, null, 0.0F, false, 2, true));
			shot(context, "gear-3p", shown++);
		}
		context.runOnClient(mc -> FlowClient.preview = null);
	}

	private static void lights(final ClientGameTestContext context, final String view) {
		for (int step = 0; step < WeaponSwings.steps(WeaponStyle.DRAW); step++) {
			int at = step;
			for (int i = 0; i <= WeaponStyle.DRAW.swingTicks * PER_TICK; i++) {
				float p = Math.max(0.001F, i / (float) (WeaponStyle.DRAW.swingTicks * PER_TICK));
				context.runOnClient(mc -> {
					for (net.minecraft.world.entity.Entity entity : mc.level.entitiesForRendering()) {
						if ((view.equals("1p") ? entity == mc.player : entity instanceof net.minecraft.client.entity.ClientMannequin)
							&& entity instanceof net.minecraft.world.entity.LivingEntity living && !living.isSwinging()) {
							living.swing(InteractionHand.MAIN_HAND, living.getMainHandItem().getAttackAnimation(), false);
						}
					}
					SwingChain.previewStep = at;
					WeaponSwings.preview = p;
				});
				shot(context, "light" + step + "-" + view, i);
			}
		}
		context.runOnClient(mc -> {
			WeaponSwings.preview = -1.0F;
			SwingChain.previewStep = 0;
		});
		context.waitTicks(30);
	}

	private static void body(final ServerLevel level, final double x, final double y, final double z, final float yaw, final ItemStack weapon) {
		Mannequin body = EntityTypes.MANNEQUIN.create(level, EntitySpawnReason.COMMAND);
		body.setNoGravity(true);
		body.snapTo(x, y, z, yaw, 0.0F);
		body.setYHeadRot(yaw);
		body.setYBodyRot(yaw);
		body.setItemSlot(EquipmentSlot.MAINHAND, weapon.copy());
		level.addFreshEntity(body);
	}

	private static void shot(final ClientGameTestContext context, final String name, final int frame) {
		context.waitTicks(1);
		context.takeScreenshot(TestScreenshotOptions.of(name + "-" + String.format(Locale.ROOT, "%03d", frame)).withSize(1280, 720).disableCounterPrefix().withDestinationDir(OUT));
	}
}

package life.shizune.mistinn.wild;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BaseTorchBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.RedstoneTorchBlock;

/**
 * 沼氣: the fen's mire breathes a gas that a bare flame catches. A hunter standing in the mire with a torch, a flare, a
 * campfire or a bucket of lava in hand now and then hears the mud hiss and bubble round their feet; a second later, if
 * they are still in it and the flame is still out, the gas goes up round them in a burst of fire. A lantern keeps its
 * flame behind glass and never catches it.
 */
public final class FenGas {
	/** The odds, each second, that the mire round a bare flame starts to hiss, and how long it hisses before it goes up. */
	public static final int ODDS = 5;
	public static final int HISS = 24;
	/** How hard the burst hits, how long it sets a hunter alight, and how long before the mire round them hisses again. */
	public static final float BURST = 4.0F;
	private static final int ALIGHT = 60;
	private static final int REST = 200;

	/** Hunters whose mire is hissing (ticks left), and those it has just gone up round (ticks of rest left). */
	private static final Map<UUID, Integer> HISSING = new HashMap<>();
	private static final Map<UUID, Integer> RESTING = new HashMap<>();
	/** For tests: always hiss when a bare flame is held in the mire. */
	public static boolean certain;

	private FenGas() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(FenGas::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			UUID id = handler.getPlayer().getUUID();
			HISSING.remove(id);
			RESTING.remove(id);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			HISSING.clear();
			RESTING.clear();
		});
	}

	/** Whether a thing held is a bare flame: a torch (not a redstone one), a campfire, a flare, or lava. */
	public static boolean bare(final ItemStack stack) {
		if (stack.is(MistinnItems.FLARE) || stack.is(Items.LAVA_BUCKET)) {
			return true;
		}
		return stack.getItem() instanceof BlockItem item && (item.getBlock() instanceof BaseTorchBlock && !(item.getBlock() instanceof RedstoneTorchBlock)
			|| item.getBlock() instanceof CampfireBlock);
	}

	/** Whether a hunter stands in the mire. */
	public static boolean inMire(final ServerPlayer player) {
		BlockPos feet = player.blockPosition();
		return player.level().getBlockState(feet).is(MistinnBlocks.FEN_MIRE) || player.level().getBlockState(feet.below()).is(MistinnBlocks.FEN_MIRE)
			&& player.getY() - feet.getY() < 0.2;
	}

	private static boolean flame(final ServerPlayer player) {
		// one who lies there cannot put the flame away
		return !player.isInWater() && !life.shizune.mistinn.team.DownService.isDown(player) && (bare(player.getMainHandItem()) || bare(player.getOffhandItem()));
	}

	private static void tick(final MinecraftServer server) {
		RESTING.replaceAll((id, left) -> left - 1);
		RESTING.values().removeIf(left -> left <= 0);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!(player.level() instanceof ServerLevel level) || player.isSpectator()) {
				continue;
			}
			UUID id = player.getUUID();
			Integer hissing = HISSING.get(id);
			if (hissing != null) {
				hiss(level, player);
				if (hissing <= 1) {
					HISSING.remove(id);
					if (inMire(player) && flame(player)) {
						burst(level, player);
					}
				} else {
					HISSING.put(id, hissing - 1);
				}
				continue;
			}
			// the flame first: a look at the ground can bring a whole chunk in, and hardly anyone holds one
			if (server.getTickCount() % 20 == 0 && !RESTING.containsKey(id) && flame(player) && inMire(player)
				&& (certain || level.getRandom().nextInt(ODDS) == 0)) {
				HISSING.put(id, HISS);
				player.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("message.mistinn.fen_gas.hiss")
					.withStyle(net.minecraft.ChatFormatting.GOLD));
				level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.7F, 0.6F);
				level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS, 1.0F, 0.7F);
			}
		}
	}

	/** The mud bubbles and smokes round the hunter's feet. */
	private static void hiss(final ServerLevel level, final ServerPlayer player) {
		level.sendParticles(ParticleTypes.BUBBLE_POP, player.getX(), player.getY() + 0.1, player.getZ(), 6, 0.7, 0.05, 0.7, 0.02);
		level.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 0.2, player.getZ(), 3, 0.6, 0.05, 0.6, 0.015);
		if (level.getRandom().nextInt(4) == 0) {
			level.sendParticles(ParticleTypes.SMALL_FLAME, player.getX(), player.getY() + 0.15, player.getZ(), 1, 0.5, 0.02, 0.5, 0.005);
		}
	}

	/** The gas goes up round the hunter. */
	private static void burst(final ServerLevel level, final ServerPlayer player) {
		RESTING.put(player.getUUID(), REST);
		level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.6, player.getZ(), 40, 0.8, 0.6, 0.8, 0.06);
		level.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 1.0, player.getZ(), 12, 0.6, 0.6, 0.6, 0.02);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 1.2F, 0.7F);
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 0.5F, 1.6F);
		player.hurtServer(level, level.damageSources().inFire(), BURST);
		player.igniteForTicks(ALIGHT);
		player.push(0.0, 0.35, 0.0);
		player.syncVelocity = true;
	}

	/** Whether the mire round a hunter is hissing now, for tests. */
	public static boolean hissing(final ServerPlayer player) {
		return HISSING.containsKey(player.getUUID());
	}
}

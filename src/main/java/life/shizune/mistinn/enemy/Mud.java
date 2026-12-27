package life.shizune.mistinn.enemy;

import com.mojang.serialization.Codec;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.net.Synced;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 抹泥: a hunter with empty hands can take wet mud and rub it on themselves, and for a few minutes the smell of their
 * blood hardly gets through. It shows on them. Water takes it off again, and so does rain: a hunter has the one or the
 * other to hide the smell, not both.
 */
public final class Mud {
	/** How long it stays on before it has dried and fallen off, in ticks. */
	public static final int LASTS = 4800;
	/** How much of the smell of blood gets through it. */
	public static final double SCENT = 0.25;
	/** What can be rubbed on. */
	public static final TagKey<Block> SMEARS = TagKey.create(Registries.BLOCK, Mistinn.id("smears"));
	/** With more than this left on, there is no need of another handful. */
	private static final int FRESH = LASTS - 200;
	private static final int EVERY = 10;

	/** Until when it is on them (game time); everyone near sees it. Death ends it. */
	public static final AttachmentType<Long> UNTIL = Synced.of(AttachmentRegistry.<Long>create(Mistinn.id("mud_until"), builder -> builder
		.persistent(Codec.LONG)
		.syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.all())), ByteBufCodecs.VAR_LONG, Synced.Reach.ALL);

	private Mud() {
	}

	public static void register() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> smear(player, level, hand, hit.getBlockPos()));
		ServerTickEvents.END_SERVER_TICK.register(Mud::tick);
	}

	/** How much longer it stays on this one, in ticks; 0 for one who has none on. */
	public static long left(final Player player) {
		Long until = player.getAttached(UNTIL);
		return until == null ? 0L : Math.max(0L, until - player.level().getGameTime());
	}

	private static InteractionResult smear(final Player player, final Level level, final InteractionHand hand, final BlockPos pos) {
		BlockState mud = level.getBlockState(pos);
		if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty() || !player.getOffhandItem().isEmpty() || player.isSpectator()
			|| !mud.is(SMEARS) || !BodyService.applies(player) || left(player) > FRESH) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer hunter) {
			ServerLevel here = hunter.level();
			if (wet(hunter)) {
				hunter.sendOverlayMessage(Component.translatable("message.mistinn.mud.wet"));
				return InteractionResult.SUCCESS;
			}
			hunter.setAttached(UNTIL, here.getGameTime() + LASTS);
			here.playSound(null, pos, SoundEvents.MUD_BREAK, SoundSource.PLAYERS, 1.0F, 0.8F);
			crumbs(hunter, mud, 14);
			hunter.sendOverlayMessage(Component.translatable("message.mistinn.mud.on"));
		}
		return InteractionResult.SUCCESS;
	}

	private static boolean wet(final ServerPlayer hunter) {
		return hunter.isInWater() || hunter.level().isRainingAt(BlockPos.containing(hunter.getEyePosition()));
	}

	private static void tick(final MinecraftServer server) {
		if (server.getTickCount() % EVERY != 0) {
			return;
		}
		for (ServerPlayer hunter : server.getPlayerList().getPlayers()) {
			if (hunter.hasAttached(UNTIL)) {
				wear(hunter);
			}
		}
	}

	/** What water or time does to it. */
	static void wear(final ServerPlayer hunter) {
		boolean washed = wet(hunter);
		if (!washed && left(hunter) > 0L) {
			return;
		}
		hunter.removeAttached(UNTIL);
		crumbs(hunter, Blocks.MUD.defaultBlockState(), washed ? 20 : 8);
		hunter.level().playSound(null, hunter.getX(), hunter.getY(), hunter.getZ(), washed ? SoundEvents.GENERIC_SPLASH : SoundEvents.PACKED_MUD_BREAK, SoundSource.PLAYERS, 0.4F, 1.2F);
		hunter.sendOverlayMessage(Component.translatable(washed ? "message.mistinn.mud.washed" : "message.mistinn.mud.dry"));
	}

	private static void crumbs(final ServerPlayer hunter, final BlockState mud, final int count) {
		hunter.level().sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, mud), hunter.getX(), hunter.getY(0.6), hunter.getZ(), count, 0.3, 0.45, 0.3, 0.02);
	}
}

package life.shizune.mistinn.gear;

import com.mojang.serialization.Codec;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.tier.Tiers;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

/**
 * 閃盲: the night-vision goggles burst on a hunter's face (a blow wore them through). Sparks spray from the tube, a flash
 * goes straight into the eyes, and for {@link #DURATION} the hunter is flash-blind: the bleached eyes still answer to a
 * straight, still edge, a wall's corner, the ground's seams, a block's ridge, and nothing else. A living thing has no
 * straight edge (it is soft, and never quite still even standing), so in what is left of sight the creatures are gone
 * into the dark. In the pack nothing can be seen either: each thing has to be felt for, and some cannot be told by feel.
 * Sight comes back over the last {@link #RECOVER}.
 *
 * <p>Only the hunter's own client draws it (they alone are told); the server says when it began and ends.
 */
public final class FlashBlind {
	/** How long the eyes are gone, and how long of that sight takes to come back. */
	public static final int DURATION = 2400;
	public static final int RECOVER = 400;
	/** When this hunter's eyes are their own again (game time); absent when they see. Saved: a rejoin does not cure it. Death ends it. */
	public static final AttachmentType<Long> UNTIL = Synced.of(AttachmentRegistry.<Long>create(Mistinn.id("flash_blind"), builder -> builder
		.persistent(Codec.LONG)
		.syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.targetOnly())), ByteBufCodecs.VAR_LONG, Synced.Reach.SELF);

	private FlashBlind() {
	}

	/** Loads the class as the mod starts, so the synced attachment is offered to every connection. */
	public static void register() {
		java.util.Objects.requireNonNull(UNTIL);
	}

	/** Whether this hunter is flash-blind now (on either side). */
	public static boolean blind(final Player player) {
		Long until = player.getAttached(UNTIL);
		return until != null && player.level().getGameTime() < until;
	}

	/**
	 * The goggles burst on the hunter's face: sparks and smoke from the tube, the pop heard round, the flash in the eyes.
	 * A second burst while still blind starts the two minutes over.
	 */
	public static void burst(final ServerPlayer player) {
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		// a little in front of the face, so the hunter sees the sparks fly before the flash takes their sight (nearer,
		// they would fill the whole view in a few huge blots)
		Vec3 front = eye.add(player.getLookAngle().scale(0.8));
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, front.x, front.y, front.z, 40, 0.22, 0.16, 0.22, 0.35);
		level.sendParticles(ParticleTypes.SMALL_FLAME, front.x, front.y, front.z, 3, 0.08, 0.06, 0.08, 0.01);
		level.sendParticles(ParticleTypes.SMOKE, front.x, front.y + 0.05, front.z, 10, 0.12, 0.1, 0.12, 0.02);
		level.playSound(null, eye.x, eye.y, eye.z, MistinnSounds.NIGHT_VISION_BURST, SoundSource.PLAYERS, 1.0F, 0.95F + player.getRandom().nextFloat() * 0.1F);
		level.playSound(null, eye.x, eye.y, eye.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.5F, 1.5F);
		player.setAttached(UNTIL, level.getGameTime() + DURATION);
		player.sendSystemMessage(Component.translatable("message.mistinn.flash_blind").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
	}

	/**
	 * 摸不出: whether a thing cannot be told by feel. It goes by the thing alone (the same thing is always as hard to
	 * tell): about one in seven of the commonest things, more of the finer ones (half again for each tier).
	 */
	public static boolean unfelt(final Item item) {
		// by the thing itself (no stack: this is asked before a world's components are bound, too)
		int tier = Tiers.of(item, net.minecraft.world.item.Rarity.COMMON).ordinal();
		int hash = net.minecraft.util.Mth.murmurHash3Mixer(BuiltInRegistries.ITEM.getKey(item).toString().hashCode());
		return Math.floorMod(hash, 100) < 15 + 5 * tier;
	}
}

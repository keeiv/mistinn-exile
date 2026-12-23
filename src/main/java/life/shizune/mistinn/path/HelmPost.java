package life.shizune.mistinn.path;

import java.util.UUID;
import life.shizune.mistinn.epic.EpicBeasts;
import life.shizune.mistinn.team.DownService;
import life.shizune.mistinn.udasru.UdasruPlaces;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/**
 * The Helm's post: the deck of the anchor's crown, which it does not leave. A hunter knocked off it, or keeping off it, is
 * not followed down the chain: the Helm goes back to the middle and waits, looking at them, or turns to another who is
 * still up there. While they keep off, the anchor takes most of what they throw at it. Should it ever come off the deck
 * all the same, the chain hauls it back. A Helm stood up anywhere else has no post.
 */
final class HelmPost {
	/** How far the deck reaches from its middle, how far past it a hunter still counts as on it, and how far below it. */
	private static final double DECK = 7.5;
	private static final double EDGE = 1.0;
	private static final double UNDER = 1.5;
	/** How near the crown a Helm has to be for it to be its post. */
	private static final double NEAR = 64.0;
	/** Ticks off the deck before the chain hauls it back. */
	private static final int HAULS = 30;
	/** What a blow from off the deck does, of what it would do. */
	static final float FROM_OFF = 0.1F;
	/** Ticks between being told why. */
	private static final int TELLS = 100;

	/** How far the Helm looks for a hunter to fight. */
	private static final double SEES = 48.0;

	private final RustApostle self;
	private int off;
	private int told;

	HelmPost(final RustApostle self) {
		this.self = self;
	}

	/** The middle of the deck, the first block over its floor; null for anyone but the Helm on its crown. */
	private @Nullable BlockPos deck() {
		BlockPos crown = UdasruPlaces.ANCHOR_CROWN;
		return this.self.helm() && this.self.level() instanceof ServerLevel level && level == level.getServer().overworld()
			&& Math.hypot(this.self.getX() - crown.getX(), this.self.getZ() - crown.getZ()) < NEAR ? EpicBeasts.crownDeck(level) : null;
	}

	/** Whom the Helm fights: the one it is on while they are alive and near, else the nearest; null when there is nobody. */
	@Nullable UUID nearest(final ServerLevel level, final @Nullable UUID on) {
		if (on != null && level.getServer().getPlayerList().getPlayer(on) instanceof ServerPlayer kept && kept.isAlive() && !kept.isSpectator() && !DownService.isDown(kept)
			&& kept.distanceToSqr(this.self) <= SEES * SEES) {
			return on;
		}
		return level.getNearestPlayer(this.self.getX(), this.self.getY(), this.self.getZ(), SEES,
			p -> p instanceof ServerPlayer s && s.isAlive() && !s.isSpectator() && !s.isCreative() && !DownService.isDown(s)) instanceof ServerPlayer s ? s.getUUID() : null;
	}

	private static boolean on(final BlockPos deck, final Entity who) {
		return who.getY() >= deck.getY() - UNDER && Math.abs(who.getX() - deck.getX() - 0.5) <= DECK + EDGE && Math.abs(who.getZ() - deck.getZ() - 0.5) <= DECK + EDGE;
	}

	/** Minds its post for a tick. True when that is all it does: nobody to fight up there, or itself on its way back. */
	boolean keeps(final ServerLevel level, final ServerPlayer target) {
		BlockPos deck = this.deck();
		if (deck == null) {
			return false;
		}
		this.off = on(deck, this.self) ? 0 : this.off + 1;
		if (this.off > HAULS) {
			this.haul(level, deck);
		}
		if (on(deck, target)) {
			return false;
		}
		for (ServerPlayer other : level.players()) {
			if (other.isAlive() && !other.isSpectator() && !other.isCreative() && !DownService.isDown(other) && on(deck, other)) {
				this.self.hunt(other);
				return false;
			}
		}
		if (this.self.move() != null) {
			// the blow in hand is finished first
			return false;
		}
		if (this.self.distanceToSqr(deck.getX() + 0.5, deck.getY(), deck.getZ() + 0.5) > 4.0) {
			this.self.getNavigation().moveTo(deck.getX() + 0.5, deck.getY(), deck.getZ() + 0.5, 1.0);
		} else {
			this.self.getNavigation().stop();
		}
		this.self.getLookControl().setLookAt(target, 30.0F, 30.0F);
		return true;
	}

	/** Hauled up by the chain, to the middle of the deck. */
	private void haul(final ServerLevel level, final BlockPos deck) {
		this.off = 0;
		this.self.getNavigation().stop();
		level.playSound(null, this.self.blockPosition(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 1.6F, 0.5F);
		this.self.teleportTo(deck.getX() + 0.5, deck.getY(), deck.getZ() + 0.5);
		this.self.setDeltaMovement(0.0, 0.0, 0.0);
		level.playSound(null, deck, SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 2.0F, 0.5F);
		level.playSound(null, deck, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.8F, 0.6F);
		level.sendParticles(ParticleTypes.CLOUD, deck.getX() + 0.5, deck.getY() + 0.2, deck.getZ() + 0.5, 24, 0.6, 0.1, 0.6, 0.05);
	}

	/** What a blow does of what it would do: little from one who keeps off the deck, and they are told so. */
	float share(final ServerLevel level, final @Nullable Entity from) {
		BlockPos deck = from instanceof ServerPlayer ? this.deck() : null;
		if (deck == null || on(deck, from)) {
			return 1.0F;
		}
		level.playSound(null, this.self.blockPosition(), SoundEvents.CHAIN_HIT, SoundSource.HOSTILE, 1.4F, 0.6F);
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.self.getX(), this.self.getY(0.6), this.self.getZ(), 10, 0.3, 0.4, 0.3, 0.2);
		if (this.self.tickCount - this.told >= TELLS || this.told == 0) {
			this.told = this.self.tickCount;
			((ServerPlayer) from).sendSystemMessage(Component.translatable("message.mistinn.helm.off_deck"), true);
		}
		return FROM_OFF;
	}
}

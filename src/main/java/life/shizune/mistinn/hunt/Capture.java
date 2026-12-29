package life.shizune.mistinn.hunt;

import com.mojang.serialization.Codec;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.bestiary.BestiaryService;
import life.shizune.mistinn.epic.EpicBeasts;
import life.shizune.mistinn.epic.EpicHunts;
import life.shizune.mistinn.salt.Spoils;
import life.shizune.mistinn.terra.CommissionProgress;
import life.shizune.mistinn.trial.BoonBlows;
import life.shizune.mistinn.trial.Trials;
import life.shizune.mistinn.weapon.SpentArrows;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 捕獲: a great beast taken alive. Worn down to its last fifth, with {@link #DOSES} clouds of hushsmoke in it and a trap
 * about it, whichever comes last, it goes under: it lies there asleep and past waking while the smoke gathers over it, and
 * is gone. Everyone with a share in it is paid as for one brought down, with less to draw and more of its plain hide for
 * sure; of their records only its size is for this to change. One that no trap can hold cannot be taken.
 */
public final class Capture {
	/** How many clouds it takes, and how long one stays in it, in ticks. */
	public static final int DOSES = 2;
	public static final int WEARS_OFF = 600;
	/** How long it lies there before it is gone, in ticks, and over how much of that the smoke gathers. */
	public static final int LIES = 160;
	private static final int GATHERS = 50;
	/** How far off its hunters are told of it, in blocks. */
	private static final double TOLD = 48.0;

	/** One taken, kept with it: should its world close before it is gone, it is gone when the world opens. */
	public static final AttachmentType<Boolean> TAKEN = AttachmentRegistry.create(Mistinn.id("beast_taken"), builder -> builder.persistent(Codec.BOOL));

	/** What a cloud of it does to a beast. */
	public enum Breath {
		/** Nothing at all: it is down, or taken, or too much for any trap. */
		NEVER("never"),
		/** Nothing yet: there is too much life in it. */
		LIVELY("lively"),
		/** It is in it, and one more is wanted. */
		ONE("one"),
		/** It has enough in it, and only wants holding still. */
		LOOSE("loose"),
		/** It is taken. */
		TAKEN("taken");

		private final String id;

		Breath(final String id) {
			this.id = id;
		}
	}

	private final GreatBeast beast;
	private int doses;
	private int stays;
	private @Nullable UUID captor;
	private int left;

	Capture(final GreatBeast beast) {
		this.beast = beast;
	}

	public static void register() {
		// asleep for good and as good as gone: nobody gets another blow in
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> !taken(entity));
	}

	/** Whether this is a beast that has been taken. */
	public static boolean taken(final @Nullable Entity beast) {
		return beast instanceof GreatBeast && beast.getAttachedOrElse(TAKEN, false);
	}

	/** Whether there is little enough life in it for the smoke to tell. */
	public boolean weak() {
		return this.beast.getHealth() <= this.beast.getMaxHealth() * GreatBeast.LIMP_AT;
	}

	/** It breathes in a cloud of the smoke that {@code by} threw. */
	public Breath breathe(final ServerLevel level, final @Nullable Entity by) {
		Breath breath = this.breath();
		if (breath == Breath.ONE) {
			this.doses++;
			this.stays = WEARS_OFF;
			this.captor = by == null ? this.captor : by.getUUID();
			breath = this.doses < DOSES ? Breath.ONE : this.beast.ailments().traps().in() == null ? Breath.LOOSE : Breath.TAKEN;
			BeastElement.SLEEP.trail(level, this.beast.ahead(this.beast.length() * 0.35, 1.2), 14, 0.7);
		}
		if (breath == Breath.TAKEN) {
			this.take(level);
		}
		this.tell(level, breath, by);
		return breath;
	}

	private Breath breath() {
		if (!this.beast.isAlive() || taken(this.beast) || BeastTraps.crushes(this.beast)) {
			return Breath.NEVER;
		}
		return this.weak() ? Breath.ONE : Breath.LIVELY;
	}

	/** What came of it, to everyone at the hunt; what came to nothing, only to whoever threw it. */
	private void tell(final ServerLevel level, final Breath breath, final @Nullable Entity by) {
		Component said = Component.translatable("message.mistinn.capture." + breath.id, this.beast.getDisplayName())
			.withStyle(breath.ordinal() < Breath.ONE.ordinal() ? ChatFormatting.GRAY : ChatFormatting.GOLD);
		if (breath.ordinal() < Breath.ONE.ordinal()) {
			if (by instanceof ServerPlayer hunter) {
				hunter.sendOverlayMessage(said);
			}
			return;
		}
		for (ServerPlayer hunter : level.getEntitiesOfClass(ServerPlayer.class, this.beast.getBoundingBox().inflate(TOLD))) {
			hunter.sendOverlayMessage(said);
		}
	}

	/** Each tick it is up; whether it has been taken, and does nothing more. */
	boolean tick(final ServerLevel level) {
		if (!taken(this.beast)) {
			if (this.stays > 0 && --this.stays == 0) {
				this.doses = 0;
			}
			if (this.doses < DOSES || this.beast.ailments().traps().in() == null || !this.weak()) {
				return false;
			}
			this.take(level);
			this.tell(level, Breath.TAKEN, null);
		}
		this.beast.getNavigation().stop();
		this.beast.setDeltaMovement(0.0, Math.min(0.0, this.beast.getDeltaMovement().y), 0.0);
		if (this.left % 16 == 0) {
			BeastElement.SLEEP.trail(level, this.beast.ahead(this.beast.length() * 0.35, 1.2), 4, 0.4);
		}
		if (this.left <= GATHERS && this.left % 2 == 0) {
			double wide = this.beast.getBbWidth() * 0.55;
			Vec3 middle = this.beast.position();
			level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, middle.x, middle.y + this.beast.getBbHeight() * 0.35, middle.z, 14, wide, this.beast.getBbHeight() * 0.25, wide, 0.008);
		}
		if (--this.left <= 0) {
			this.beast.playSound(SoundEvents.FIRE_EXTINGUISH, 1.4F, 0.5F);
			this.beast.discard();
		}
		return true;
	}

	private void take(final ServerLevel level) {
		this.beast.setAttached(TAKEN, true);
		this.left = LIES;
		this.beast.ailments().traps().let();
		this.beast.setMove(0);
		this.beast.lie();
		ServerPlayer hunter = this.captor == null ? null : level.getServer().getPlayerList().getPlayer(this.captor);
		if (hunter == null && this.beast.getLastHurtByPlayer() instanceof ServerPlayer struck) {
			hunter = struck;
		}
		if (hunter != null) {
			// what life it had left is theirs, as with a killing blow
			this.beast.dealt.merge(hunter.getUUID(), this.beast.getHealth(), Float::sum);
		}
		HuntRewards.pay(level, this.beast, this.beast.dealt, this.beast.getMaxHealth() * GreatBeast.SHARE);
		ExperienceOrb.award(level, this.beast.position(), this.beast.getExperienceReward(level, hunter));
		SpentArrows.shed(this.beast);
		EpicBeasts.brought(this.beast);
		EpicHunts.brought(level, this.beast, hunter);
		if (hunter != null) {
			Spoils.pay(hunter, this.beast);
			BestiaryService.killed(hunter, this.beast);
			CommissionProgress.killed(hunter, this.beast);
			AchievementService.killed(hunter, true);
			Trials.killed(hunter, this.beast);
			BoonBlows.brought(hunter, this.beast);
		}
	}
}

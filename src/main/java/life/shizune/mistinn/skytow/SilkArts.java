package life.shizune.mistinn.skytow;

import io.netty.buffer.ByteBuf;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.enemy.Foes;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.weapon.HeavyNumbers;
import life.shizune.mistinn.weapon.HeavyService;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A hunter at full charge lets bugs guide the blow. Only the server may take the bugs and commit the strike. */
public final class SilkArts {
	/** Bugs a leap on silk with a long sword takes, and how long each is away for it, in ticks; and with a bow drawn, one. */
	public static final int LIFTS = 2;
	private static final int LIFT_REST = 440;
	private static final int LEAP_REST = 240;

	private SilkArts() {
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(AskPayload.TYPE, AskPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(DrawPayload.TYPE, DrawPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(AskPayload.TYPE, (payload, context) -> cast(context.player(), payload.art()));
	}

	/** Check the hand, its charge and the case afresh. The request carries neither a target nor a damage amount. */
	public static boolean cast(final ServerPlayer hunter, final int asked) {
		SilkArt art = SilkArt.winding(hunter);
		if (art == null || art.ordinal() != asked || !SkytowService.canCast(hunter)) {
			return false;
		}
		Skytow bugs = Skytow.of(hunter);
		ItemStack weapon = hunter.getMainHandItem();
		int full = HeavyNumbers.fullAt(hunter, art.style());
		// the press follows the start of use over the same connection, allowing for the jitter a roll or a guard is allowed
		if (hunter.getTicksUsingItem() + life.shizune.mistinn.stamina.RollService.SLACK < full || bugs.ready() < art.bugs()
			|| !SilkArt.rested(hunter) || HeavyNumbers.refusal(hunter, weapon) != HeavyService.Refusal.NONE) {
			return false;
		}
		if (!HeavyService.release(hunter, weapon, HeavyNumbers.chargeTicks(hunter, art.style()), art)) {
			return false;
		}
		hunter.stopUsingItem();
		if (!weapon.isEmpty()) {
			hunter.getCooldowns().addCooldown(weapon, art.shape().strikeTicks());
		}
		for (int i = 0; i < art.bugs(); i++) {
			bugs = bugs.spend(life.shizune.mistinn.comrade.ComradeSongs.rests(hunter, art.seconds() * 20));
		}
		hunter.setAttached(Skytow.BUGS, bugs);
		hunter.level().playSound(null, hunter.blockPosition(), MistinnSounds.SKYTOW_CAST, SoundSource.PLAYERS, 0.8F, art.bugs() == 1 ? 1.3F : 0.8F);
		DrawPayload draw = new DrawPayload(hunter.getId(), asked);
		for (ServerPlayer watcher : PlayerLookup.tracking(hunter)) {
			if (watcher != hunter && ServerPlayNetworking.canSend(watcher, DrawPayload.TYPE)) {
				ServerPlayNetworking.send(watcher, draw);
			}
		}
		return true;
	}

	/** 蟲絲兜割: takes the hunter up on two bugs' silk; whether there were any to take them. */
	public static boolean lift(final ServerPlayer hunter) {
		return lift(hunter, LIFTS, LIFT_REST);
	}

	/** 騰空射: the same with a hunting bow drawn, on one. */
	public static boolean leap(final ServerPlayer hunter) {
		return lift(hunter, 1, LEAP_REST);
	}

	private static boolean lift(final ServerPlayer hunter, final int count, final int rest) {
		Skytow bugs = Skytow.of(hunter);
		if (!SkytowService.canCast(hunter) || bugs.ready() < count) {
			return false;
		}
		for (int i = 0; i < count; i++) {
			bugs = bugs.spend(life.shizune.mistinn.comrade.ComradeSongs.rests(hunter, rest));
		}
		hunter.setAttached(Skytow.BUGS, bugs);
		hunter.level().playSound(null, hunter.blockPosition(), MistinnSounds.SKYTOW_CAST, SoundSource.PLAYERS, 0.8F, 0.8F);
		return true;
	}

	/** The two cuts whose silk has work left to do when the weapon lands. */
	public static void contact(final ServerPlayer hunter, final SilkArt art, final boolean last, final boolean struck) {
		if (art == SilkArt.SHEAR) {
			shear(hunter);
			life.shizune.mistinn.training.TrainingService.silkArt(hunter, struck);
		}
		if (art == SilkArt.RETURN && last && struck && hunter.onGround() && SkytowService.free(hunter)) {
			Vec3 back = Vec3.directionFromRotation(0.0F, hunter.getYRot()).scale(-1.0);
			// the silk gives a step, never a teleport, and does not pull a hunter off an edge into empty air
			AABB step = hunter.getBoundingBox().move(back.scale(1.6));
			if (hunter.level().noCollision(hunter, step) && !hunter.level().noCollision(hunter, step.move(0.0, -0.6, 0.0))) {
				hunter.setDeltaMovement(back.scale(0.78));
				hunter.syncVelocity = true;
			}
		}
	}

	/** Sever hostile shafts moving towards the hunter across the blade's sweep, on this side of any wall. */
	private static void shear(final ServerPlayer hunter) {
		Vec3 front = Vec3.directionFromRotation(0.0F, hunter.getYRot());
		double reach = hunter.entityInteractionRange() + SilkArt.SHEAR.shape().reach();
		double edge = Math.cos(Math.toRadians(SilkArt.SHEAR.shape().arc() / 2.0));
		for (AbstractArrow arrow : hunter.level().getEntitiesOfClass(AbstractArrow.class, hunter.getBoundingBox().inflate(reach, 0.35, reach))) {
			if (arrow instanceof net.minecraft.world.entity.projectile.arrow.ThrownTrident || !Foes.is(arrow.getOwner()) || hunter.isAlliedTo(arrow.getOwner())) {
				continue;
			}
			Vec3 offset = arrow.position().subtract(hunter.getBoundingBox().getCenter());
			if (offset.horizontalDistanceSqr() > reach * reach || arrow.getDeltaMovement().dot(offset) >= 0.0
				|| front.dot(offset) < edge * offset.horizontalDistance() || !hunter.hasLineOfSight(arrow)) {
				continue;
			}
			arrow.discard();
			hunter.level().sendParticles(ParticleTypes.CRIT, arrow.getX(), arrow.getY(), arrow.getZ(), 6, 0.1, 0.1, 0.1, 0.05);
			hunter.level().playSound(null, arrow.blockPosition(), MistinnSounds.SKYTOW_SNAP, SoundSource.PLAYERS, 0.7F, 1.5F);
		}
	}

	/** A request to release the charge with the art on the weapon in hand. */
	public record AskPayload(int art) implements CustomPacketPayload {
		public static final Type<AskPayload> TYPE = new Type<>(Mistinn.id("silk_art"));
		public static final StreamCodec<ByteBuf, AskPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, AskPayload::art, AskPayload::new);

		@Override
		public Type<AskPayload> type() {
			return TYPE;
		}
	}

	/** The silk accompanying the ordinary heavy swing, for those watching. */
	public record DrawPayload(int hunter, int art) implements CustomPacketPayload {
		public static final Type<DrawPayload> TYPE = new Type<>(Mistinn.id("silk_draw"));
		public static final StreamCodec<ByteBuf, DrawPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, DrawPayload::hunter, ByteBufCodecs.VAR_INT, DrawPayload::art, DrawPayload::new);

		@Override
		public Type<DrawPayload> type() {
			return TYPE;
		}
	}
}

package life.shizune.mistinn.weapon;

import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.Blows;
import life.shizune.mistinn.enemy.StaggerService;
import life.shizune.mistinn.living.LivingBeast;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.trial.Boon;
import life.shizune.mistinn.trial.BoonSteps;
import life.shizune.mistinn.trial.Boons;
import life.shizune.mistinn.trial.TrialFeet;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 格擋: the hunter raises their weapon across the body for a moment. A melee blow from in front,
 * struck at arm's length, that lands in the guard's first few ticks is parried: it is turned aside whole, the attacker
 * rocks back on its heels, now and then without its weapon, and some of the stamina comes back. Later in the guard the blow is only
 * blocked, half of it coming through. A great foe's blow is never turned aside whole: a parry
 * takes seven tenths off it and, on a keeper, wears at its balance as a full heavy blow does; a great beast stumbles
 * at the third in a row. A slow connection is given a few ticks more ({@link life.shizune.mistinn.net.Latency}).
 * An arrow from in front is knocked aside by a guard timed to it, and by nothing less; a breeze's wind goes back to it.
 * The guard wants a weapon in hand, costs stamina and has a cooldown. The client asks; the server
 * keeps the guard's time and shows it to everyone watching.
 */
public final class ParryService {
	/** Ticks the guard is held. */
	public static final int GUARD = 12;
	/** Ticks from raising it in which a blow is parried, not blocked. */
	public static final int PERFECT = 5;
	/** Ticks from raising the guard before it can be raised again. */
	public static final int COOLDOWN = 20;
	/** Stamina the guard costs, and what a parry gives back. */
	public static final float COST = 10.0F;
	public static final float REFUND = 18.0F;
	/** Ticks a parried creature is rocked back. */
	public static final int STAGGER = 30;
	/** Share of a blow that comes through a guard raised too soon, and through a great foe's parry. */
	public static final float BLOCKED = 0.5F;
	public static final float GREAT = 0.3F;
	/** How nearly in front of the hunter the attacker must stand (the cosine of the guard's half-arc). */
	public static final double FRONT = 0.25;
	/** How far apart, body edge to body edge, a blow may be struck from and still be met: arm's length and a lunge. */
	public static final double REACH = 3.0;

	/** How fast a breeze's wind goes back to it, in blocks a tick. */
	private static final double RETURNED = 1.5;

	/** What a guard met, for the watchers' animation. */
	public static final int RAISED = 0;
	public static final int PARRIED = 1;
	public static final int BLOCKED_BLOW = 2;
	/** The guard came down before its time. */
	public static final int PUT_DOWN = 3;

	/** Counts and the last blow met (for tests). */
	public static int perfects;
	public static int blocks;
	public static int turned;
	public static float lastFull;
	public static float lastTaken;

	/** When each hunter's guard went up, in the server's ticks. */
	private static final Map<UUID, Integer> UP = new HashMap<>();
	/** Whose guard came down early, for something else they did; when it may go up again is counted from its raising as ever. */
	private static final Set<UUID> LOWERED = new HashSet<>();
	/** While a met blow's share is being let through, the guard does not meet it again. */
	private static boolean passing;
	/** And whether that share is what a guard timed to the blow could not turn aside. */
	private static boolean timed;

	private ParryService() {
	}

	/** Raises the hunter's guard: returns whether it went up. */
	public static boolean raise(final ServerPlayer player) {
		if (life.shizune.mistinn.enemy.ExecutionService.gripped(player)) {
			// in a creature's hold the same key is the way out of it, not a guard
			life.shizune.mistinn.enemy.BreakFree.attempt(player);
			return false;
		}
		if (WeaponStyle.of(player.getMainHandItem()) == WeaponStyle.DRAW) {
			// a long sword has no guard: its key is a step out of the blow's way, asked for as one of its moves
			return false;
		}
		if (!StaminaService.applies(player) || player.isDeadOrDying() || life.shizune.mistinn.path.Floored.bound(player)
			|| WeaponStyle.of(player.getMainHandItem()) == null || life.shizune.mistinn.board.BoardService.playing(player)) {
			// nor their guard: a place is struck as the board strikes it
			return false;
		}
		if (life.shizune.mistinn.stamina.RollService.dodging(player) || life.shizune.mistinn.skill.SlideService.sliding(player)
			|| !life.shizune.mistinn.body.UsableBody.swings(player)) {
			return false;
		}
		int now = player.level().getServer().getTickCount();
		Integer up = UP.get(player.getUUID());
		if (up != null && now - up < COOLDOWN - life.shizune.mistinn.stamina.RollService.SLACK || !StaminaService.has(player, COST)) {
			return false;
		}
		StaminaService.spend(player, COST);
		UP.put(player.getUUID(), now);
		LOWERED.remove(player.getUUID());
		// raising the weapon across the body breaks off a heavy blow being charged, and wants both hands
		HeavyService.breakCharge(player);
		life.shizune.mistinn.body.Hands.free(player);
		putDown(player);
		show(player, RAISED);
		return true;
	}

	/** The other hand comes to the weapon: a shield is put down for the length of the guard, a meal for good. */
	public static void putDown(final Player player) {
		if (player.isUsingItem() && player.getUsedItemHand() == InteractionHand.OFF_HAND) {
			player.stopUsingItem();
		}
	}

	/** Whether the hunter's guard is up right now. */
	public static boolean guarding(final Player player) {
		return held(player) >= 0;
	}

	/** Ticks the guard has been up, or -1 when it is down. */
	private static int held(final Player player) {
		Integer up = UP.get(player.getUUID());
		if (up == null || LOWERED.contains(player.getUUID()) || player.level().getServer() == null) {
			return -1;
		}
		int held = player.level().getServer().getTickCount() - up;
		return held < GUARD ? held : -1;
	}

	/** A great foe: one whose blows are never turned aside whole. */
	public static boolean great(final LivingEntity foe) {
		return foe instanceof life.shizune.mistinn.keeper.Keeper || foe instanceof life.shizune.mistinn.rift.RiftHerald
			|| foe instanceof life.shizune.mistinn.terra.CrystalElder || foe instanceof EnderDragon || foe instanceof WitherBoss
			|| foe instanceof Warden || foe instanceof ElderGuardian || foe instanceof life.shizune.mistinn.path.RustApostle
			|| foe instanceof life.shizune.mistinn.terra.GateSentry || foe instanceof life.shizune.mistinn.rift.RiftChild
			|| foe instanceof life.shizune.mistinn.hunt.GreatBeast;
	}

	/** Whether what reaches a hunter now is only what is left of a great foe's blow turned aside as well as it can be. */
	public static boolean lettingThrough() {
		return passing && timed;
	}

	/**
	 * A blow reaches a hunter: when their guard meets it, returns what the hurt comes to (the share
	 * that comes through, dealt here); null lets it through as it is.
	 */
	public static @Nullable Boolean meet(final ServerPlayer player, final ServerLevel level, final DamageSource source, final float damage) {
		if (passing || damage <= 0.0F) {
			return null;
		}
		int held = held(player);
		if (held < 0 || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return null;
		}
		if (source.is(DamageTypes.ARROW) && source.getDirectEntity() instanceof AbstractArrow arrow) {
			return perfect(player, held) && turn(player, level, arrow) ? false : null;
		}
		if (!Blows.byHand(source)) {
			return null;
		}
		// struck by the one who means it, at arm's length: a keeper's wave or charge from across the floor is no blow to meet
		if (!(source.getDirectEntity() instanceof LivingEntity attacker) || source.getEntity() != attacker) {
			return null;
		}
		Vec3 look = player.getLookAngle().multiply(1.0, 0.0, 1.0);
		// a creature with a body in it strikes from where its tooth or its foot is
		boolean far = attacker instanceof LivingBeast;
		Vec3 toward = (far ? ((LivingBeast) attacker).blowFrom() : attacker.position()).subtract(player.position()).multiply(1.0, 0.0, 1.0);
		if (toward.length() - ((far ? 0.0F : attacker.getBbWidth()) + player.getBbWidth()) / 2.0 > REACH) {
			return null;
		}
		if (look.lengthSqr() < 1.0E-6 || toward.lengthSqr() < 1.0E-6 || !Boons.has(player, Boon.ALL_ROUND) && look.normalize().dot(toward.normalize()) < FRONT) {
			return null;
		}
		boolean perfect = perfect(player, held);
		boolean great = great(attacker);
		float share = perfect ? (great && !Boons.has(player, Boon.NOTHING_THROUGH) ? GREAT : 0.0F) : BLOCKED;
		lastFull = damage;
		lastTaken = damage * share;
		Vec3 at = player.getEyePosition().add(toward.normalize().scale(0.7)).add(0.0, -0.35, 0.0);
		if (perfect) {
			perfects++;
			life.shizune.mistinn.dragon.DragonHunt.met(player, attacker);
			life.shizune.mistinn.skill.Masteries.parried(player);
			life.shizune.mistinn.achievement.AchievementService.grant(player, life.shizune.mistinn.achievement.Achievement.PARRY_PERFECT);
			StaminaService.restore(player, REFUND);
			if (attacker instanceof life.shizune.mistinn.keeper.Keeper keeper) {
				keeper.takeHeavyBlow(level);
			} else if (attacker instanceof life.shizune.mistinn.hunt.GreatBeast beast) {
				life.shizune.mistinn.hunt.BeastBalance.parried(beast, level);
				life.shizune.mistinn.awakening.TraitSteps.parried(player);
			} else if (!great && attacker instanceof Mob mob) {
				life.shizune.mistinn.enemy.WindupService.interrupt(mob);
				StaggerService.stagger(mob, STAGGER, toward.normalize());
				life.shizune.mistinn.enemy.Disarm.parried(mob, toward.normalize());
			}
			if (!great) {
				HeavyService.shove(attacker, player.getX() - attacker.getX(), player.getZ() - attacker.getZ(), 0.45);
			}
			level.playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 1.0F, 1.5F);
			level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.35F, 1.9F);
			level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 14, 0.15, 0.15, 0.15, 0.35);
			level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 8, 0.1, 0.1, 0.1, 0.2);
			show(player, PARRIED);
		} else {
			blocks++;
			level.playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 0.9F, 0.85F);
			level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 5, 0.1, 0.1, 0.1, 0.15);
			show(player, BLOCKED_BLOW);
		}
		TrialFeet.guarded(player, attacker, perfect);
		if (share <= 0.0F) {
			return false;
		}
		passing = true;
		timed = perfect;
		try {
			return player.hurtServer(level, source, damage * share);
		} finally {
			passing = false;
		}
	}

	private static boolean perfect(final ServerPlayer player, final int held) {
		return held < life.shizune.mistinn.skill.Masteries.perfectGuard(player, PERFECT) + life.shizune.mistinn.net.Latency.grace(player)
			+ (Boons.has(player, Boon.ALL_ROUND) ? BoonSteps.ALL_ROUND : 0);
	}

	/** 撥箭: a guard timed to the arrow knocks it aside, if it comes from the front, and costs nothing. Returns whether it did. */
	private static boolean turn(final ServerPlayer player, final ServerLevel level, final AbstractArrow arrow) {
		Vec3 look = player.getLookAngle().multiply(1.0, 0.0, 1.0);
		Vec3 from = arrow.getDeltaMovement().multiply(-1.0, 0.0, -1.0);
		if (look.lengthSqr() < 1.0E-6 || from.lengthSqr() < 1.0E-6 || !Boons.has(player, Boon.ALL_ROUND) && look.normalize().dot(from.normalize()) < FRONT) {
			return false;
		}
		turned++;
		TrialFeet.knocked(player, arrow);
		StaminaService.restore(player, COST);
		level.playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 0.8F, 1.7F);
		level.sendParticles(ParticleTypes.CRIT, arrow.getX(), arrow.getY(), arrow.getZ(), 8, 0.1, 0.1, 0.1, 0.3);
		show(player, PARRIED);
		return true;
	}

	/** 回風: a guard timed to a breeze's wind sends it back where it came from. Returns how it flies, or null when it is not met. */
	public static @Nullable ProjectileDeflection sendBack(final ServerPlayer player, final Projectile wind) {
		int held = held(player);
		Vec3 look = player.getLookAngle().multiply(1.0, 0.0, 1.0);
		Vec3 from = wind.getDeltaMovement().multiply(-1.0, 0.0, -1.0);
		if (held < 0 || !perfect(player, held) || look.lengthSqr() < 1.0E-6 || from.lengthSqr() < 1.0E-6 || look.normalize().dot(from.normalize()) < FRONT) {
			return null;
		}
		Entity thrower = wind.getOwner();
		Vec3 to = thrower == null ? player.getLookAngle() : thrower.getBoundingBox().getCenter().subtract(wind.position()).normalize();
		// it is the hunter's now, and hurts the one who sent it
		wind.setOwner(player);
		turned++;
		StaminaService.restore(player, COST);
		player.level().playSound(null, player.blockPosition(), SoundEvents.BREEZE_DEFLECT, SoundSource.PLAYERS, 1.2F, 0.9F);
		show(player, PARRIED);
		return (projectile, by, random, power) -> {
			projectile.setDeltaMovement(to.scale(RETURNED));
			projectile.needsSync = true;
		};
	}

	/**
	 * Something neither a blow nor an arrow comes at a hunter from this way: {@link #PARRIED} if their guard was timed to it,
	 * {@link #BLOCKED_BLOW} if it is only up, or -1 when it is not met at all. A shield held up meets it as a guard does.
	 */
	public static int thrown(final ServerPlayer player, final Vec3 from) {
		Vec3 look = player.getLookAngle().multiply(1.0, 0.0, 1.0);
		Vec3 toward = from.subtract(player.position()).multiply(1.0, 0.0, 1.0);
		if (look.lengthSqr() < 1.0E-6 || toward.lengthSqr() < 1.0E-6 || !Boons.has(player, Boon.ALL_ROUND) && look.normalize().dot(toward.normalize()) < FRONT) {
			return -1;
		}
		int held = held(player);
		if (held < 0) {
			return player.isBlocking() ? BLOCKED_BLOW : -1;
		}
		boolean perfect = perfect(player, held);
		if (perfect) {
			turned++;
			StaminaService.restore(player, COST);
		} else {
			blocks++;
		}
		show(player, perfect ? PARRIED : BLOCKED_BLOW);
		return perfect ? PARRIED : BLOCKED_BLOW;
	}

	/** Test hook: the hunter's guard went up this many ticks ago. */
	public static void age(final ServerPlayer player, final int ticks) {
		UP.computeIfPresent(player.getUUID(), (id, up) -> up - ticks);
	}

	/** The hunter's guard comes down for something else they do with their body: a roll, a dive or a charge is not covered by it. */
	public static void lower(final ServerPlayer player) {
		if (guarding(player)) {
			LOWERED.add(player.getUUID());
			show(player, PUT_DOWN);
		}
	}

	/** Lowers and forgets the hunter's guard and its cooldown. */
	public static void forget(final ServerPlayer player) {
		UP.remove(player.getUUID());
		LOWERED.remove(player.getUUID());
	}

	private static void show(final ServerPlayer player, final int kind) {
		GuardPayload payload = new GuardPayload(player.getId(), kind);
		for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
			ServerPlayNetworking.send(watcher, payload);
		}
		ServerPlayNetworking.send(player, payload);
	}

	public static void register() {
		ServerPlayerEvents.JOIN.register(ParryService::forget);
		ServerPlayerEvents.LEAVE.register(ParryService::forget);
		PayloadTypeRegistry.serverboundPlay().register(RaisePayload.TYPE, RaisePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(GuardPayload.TYPE, GuardPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(RaisePayload.TYPE, (payload, context) -> raise(context.player()));
	}

	// ── Payloads ──────────────────────────────────────────────────

	/** The client raised its guard. */
	public record RaisePayload() implements CustomPacketPayload {
		public static final Type<RaisePayload> TYPE = new Type<>(Mistinn.id("parry"));
		public static final StreamCodec<ByteBuf, RaisePayload> CODEC = StreamCodec.unit(new RaisePayload());

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** Shows a hunter's guard to everyone watching: raised, a parry, or a blow blocked. */
	public record GuardPayload(int entity, int kind) implements CustomPacketPayload {
		public static final Type<GuardPayload> TYPE = new Type<>(Mistinn.id("guard"));
		public static final StreamCodec<ByteBuf, GuardPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, GuardPayload::entity,
			ByteBufCodecs.VAR_INT, GuardPayload::kind,
			GuardPayload::new
		);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}

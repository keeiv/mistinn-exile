package life.shizune.mistinn.trial;

import com.mojang.serialization.Codec;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.body.Wounds;
import life.shizune.mistinn.fix.Fleeting;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.ParryService;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;

/** What the challenges' skills take off the harm that reaches a hunter, and what they do for a body that has taken it. */
public final class BoonGuards {
	/** 第一下不算: how long until the next blow that comes to nothing. */
	public static final int NOTHING_EVERY = 900;
	/** 輕裝, where nothing is worn; 貼身, close to a great foe; 心裡有數, from a great beast. */
	public static final float BARE = 0.6F;
	public static final float INSIDE = 0.8F;
	public static final float MEASURED = 0.85F;
	/** 不怕燙 and 血熱. */
	public static final float COOL = 0.3F;
	public static final float THICK = 0.5F;
	/** How close is close, from edge to edge. */
	public static final double CLOSE = 3.0;
	/** 不怕燙: how long a fire lasts at the most, in ticks. */
	private static final int FLAME = 20;
	/** 硬脾氣: how many seconds an open wound bleeds before it closes by itself, and how much faster the body mends. */
	private static final int CLOSES = 20;
	private static final float MENDS = 2.0F;
	/** 有求必應: how long until it answers again, how far foes are thrown back, and how long nothing touches the hunter after. */
	public static final long DAY = 24000L;
	private static final double ROOM = 6.0;
	private static final int BREATH = 60;

	/** When 有求必應 last answered. */
	private static final AttachmentType<Long> ANSWERED = AttachmentRegistry.<Long>create(Mistinn.id("boon_answered"), builder -> builder
		.persistent(Codec.LONG)
		.copyOnDeath());
	private static final Map<UUID, Long> NOTHING = Fleeting.byHunter();
	/** How many seconds a hunter has bled without a stop. */
	private static final Map<UUID, Integer> BLED = Fleeting.byHunter();

	private BoonGuards() {
	}

	static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer hunter : server.getPlayerList().getPlayers()) {
				if (Boons.has(hunter, Boon.COOL_HEAD) && hunter.getRemainingFireTicks() > FLAME) {
					hunter.setRemainingFireTicks(FLAME);
				}
				if (server.getTickCount() % 20 == 0 && Boons.has(hunter, Boon.STUBBORN)) {
					clot(hunter);
				}
				if (Boons.has(hunter, Boon.HEAR)) {
					// the dark takes no sight from whoever listens
					hunter.removeEffect(MobEffects.DARKNESS);
					hunter.removeEffect(MobEffects.BLINDNESS);
				}
			}
		});
	}

	// ── Harm on its way ───────────────────────────────────────────

	/** 第一下不算: whether this blow comes to nothing. Only what someone struck: a fall is no one's first blow. */
	public static boolean nothing(final ServerPlayer hunter, final DamageSource source) {
		if (!Boons.has(hunter, Boon.FIRST_NOTHING) || source.getEntity() == null || source.getEntity() == hunter || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return false;
		}
		long now = hunter.level().getGameTime();
		Long last = NOTHING.get(hunter.getUUID());
		if (last != null && now - last < NOTHING_EVERY && now >= last) {
			return false;
		}
		NOTHING.put(hunter.getUUID(), now);
		hunter.level().sendParticles(ParticleTypes.END_ROD, hunter.getX(), hunter.getY(0.6), hunter.getZ(), 12, 0.3, 0.4, 0.3, 0.06);
		hunter.level().playSound(null, hunter.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.0F, 1.5F);
		return true;
	}

	/** What is left of harm from this source, landing where these pieces would cover it. */
	public static float taken(final ServerPlayer hunter, final DamageSource source, final EquipmentSlot... covering) {
		float taken = 1.0F;
		if (Boons.has(hunter, Boon.BARE) && (source.getDirectEntity() != null || source.is(DamageTypeTags.IS_EXPLOSION))) {
			int bare = 0;
			for (EquipmentSlot slot : covering) {
				bare += hunter.getItemBySlot(slot).isEmpty() ? 1 : 0;
			}
			taken *= 1.0F - (1.0F - BARE) * bare / Math.max(1, covering.length);
		}
		if (source.getEntity() instanceof LivingEntity foe && ParryService.great(foe)) {
			if (Boons.has(hunter, Boon.INSIDE) && close(hunter, foe)) {
				taken *= INSIDE;
			}
			if (foe instanceof GreatBeast && Boons.has(hunter, Boon.MEASURED)) {
				taken *= MEASURED;
			}
		}
		if (source.is(DamageTypeTags.IS_FIRE) && Boons.has(hunter, Boon.COOL_HEAD)) {
			taken *= COOL;
		}
		if (Boons.has(hunter, Boon.THICK_BLOOD) && (source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.IS_FREEZING) || source.is(DamageTypes.WITHER)
			|| source.is(DamageTypes.MAGIC))) {
			taken *= THICK;
		}
		return taken;
	}

	/** Whether these two stand close, edge to edge. */
	static boolean close(final ServerPlayer hunter, final LivingEntity foe) {
		return hunter.distanceTo(foe) - (hunter.getBbWidth() + foe.getBbWidth()) / 2.0 <= CLOSE;
	}

	// ── A body that has taken it ──────────────────────────────────

	/** 硬脾氣: how much more of the body comes back each time it mends. */
	public static float mending(final ServerPlayer hunter) {
		return Boons.has(hunter, Boon.STUBBORN) ? MENDS : 1.0F;
	}

	private static void clot(final ServerPlayer hunter) {
		if (!WoundService.bleeding(hunter)) {
			BLED.remove(hunter.getUUID());
			return;
		}
		if (BLED.merge(hunter.getUUID(), 1, Integer::sum) < CLOSES) {
			return;
		}
		BLED.remove(hunter.getUUID());
		Wounds wounds = WoundService.get(hunter);
		for (BodyPart part : BodyPart.values()) {
			if (wounds.get(part).bleeding() && !wounds.get(part).tied()) {
				wounds = wounds.with(part, wounds.get(part).bleeding(false));
			}
		}
		WoundService.set(hunter, wounds);
		hunter.sendOverlayMessage(Component.translatable("message.mistinn.boon.clotted"));
	}

	/**
	 * 有求必應: a body about to die is whole again instead, once a day; what stands round is thrown back, and for a moment
	 * nothing touches the hunter. Any other body passes through.
	 */
	public static Body answered(final ServerPlayer hunter, final Body body) {
		if (!body.lethal() || !Boons.has(hunter, Boon.ANSWERED)) {
			return body;
		}
		long now = hunter.level().getGameTime();
		long last = hunter.getAttachedOrElse(ANSWERED, Long.MIN_VALUE / 2);
		if (now >= last && now - last < DAY) {
			return body;
		}
		hunter.setAttached(ANSWERED, now);
		WoundService.clearAll(hunter);
		hunter.clearFire();
		hunter.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, BREATH, 4, false, true));
		for (Mob mob : hunter.level().getEntitiesOfClass(Mob.class, hunter.getBoundingBox().inflate(ROOM), each -> each instanceof Enemy)) {
			HeavyService.shove(mob, hunter.getX() - mob.getX(), hunter.getZ() - mob.getZ(), 1.6);
		}
		hunter.level().sendParticles(ParticleTypes.CHERRY_LEAVES, hunter.getX(), hunter.getY() + 1.5, hunter.getZ(), 60, 2.0, 1.0, 2.0, 0.0);
		hunter.level().sendParticles(ParticleTypes.END_ROD, hunter.getX(), hunter.getY(0.5), hunter.getZ(), 40, 0.4, 0.8, 0.4, 0.15);
		hunter.level().playSound(null, hunter.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.5F, 1.4F);
		hunter.sendOverlayMessage(Component.translatable("message.mistinn.boon.answered"));
		return Body.whole(BodyService.max(hunter));
	}

	/** Ticks until it answers again: for the page that shows it, and tests. */
	public static long answersIn(final ServerPlayer hunter) {
		return Math.max(0L, DAY - (hunter.level().getGameTime() - hunter.getAttachedOrElse(ANSWERED, Long.MIN_VALUE / 2)));
	}
}

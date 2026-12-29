package life.shizune.mistinn.trial;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.Blows;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.fix.Fleeting;
import life.shizune.mistinn.hunt.HuntChain;
import life.shizune.mistinn.salt.Spoils;
import life.shizune.mistinn.weapon.ParryService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** What the challenges' skills add to a hunter's blows, and what comes of blows that miss them. */
public final class BoonBlows {
	/** 還影's own blow: no hand strikes it, so nothing that answers a hunter's own blows answers this one. */
	public static final ResourceKey<DamageType> ECHO = ResourceKey.create(Registries.DAMAGE_TYPE, Mistinn.id("echo"));
	/** 老對手, 開場, 換手, and 霧裡行's first cut. */
	public static final float OLD_HAND = 0.2F;
	public static final float OPENING_MINUTE = 0.25F;
	public static final float CHANGING_HANDS = 0.4F;
	public static final float FIRST_CUT = 1.0F;
	/** How long the opening of a fight is, and how long nothing must be struck for the next one to have an opening again. */
	private static final int OPENING = 1200;
	private static final int CALM = 600;
	/** 換手: how soon after changing the blow must fall, and how long until it can be done again. */
	private static final int CHANGED = 60;
	private static final int CHANGE_AGAIN = 160;
	/** 掃尾: under this share of its health an ordinary foe goes down. */
	public static final float SWEEP = 0.15F;
	/** 以戰養戰: what a blow gives back, of a part's 80. */
	public static final float FEED = 1.5F;
	/** 餘光: how much of the body comes back. */
	private static final float AFTER_GLOW = 0.25F;
	/** 還影: what the shadow's blow is worth of the hunter's, how long it takes to come, and how far it reaches. */
	public static final float ECHO_SHARE = 0.6F;
	private static final int ECHO_AFTER = 4;
	private static final double ECHO_REACH = 7.0;
	/** 慢水: how far, how long and how much. */
	private static final double WATER_REACH = 5.0;
	private static final int WATER_TICKS = 30;
	private static final int WATER = 2;
	/** 退件: twice what an archer's arrow does, and how fast it flies. */
	private static final double RETURNED = 4.0;
	private static final float RETURN_SPEED = 2.2F;
	private static final DustParticleOptions SHADOW = new DustParticleOptions(0x54DDE0, 1.0F);

	/** The fight a hunter is in. */
	private record Fight(long began, long last) {
	}

	/** The branch of the last weapon in a hunter's hand, when it last became another, and when that last paid. */
	private record Hand(@Nullable WeaponStyle style, long changed, long spent) {
	}

	/** A shadow about to strike. */
	private record Shadow(ServerPlayer hunter, LivingEntity foe, long at) {
	}

	private static final Map<UUID, Fight> FIGHTS = Fleeting.byHunter();
	private static final Map<UUID, Hand> HANDS = Fleeting.byHunter();
	private static final List<Shadow> SHADOWS = Fleeting.inWorld();
	private static boolean finishing;

	private BoonBlows() {
	}

	static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (taken > 0.0F && striker(source) instanceof ServerPlayer hunter && entity != hunter) {
				landed(hunter, entity);
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			ServerPlayer hunter = striker(source);
			if (hunter != null && entity != hunter) {
				fed(hunter, entity);
			}
			if ((source.getEntity() instanceof ServerPlayer ? source.getEntity() : entity.getLastHurtByPlayer()) instanceof ServerPlayer killer) {
				brought(killer, entity);
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			server.getPlayerList().getPlayers().forEach(BoonBlows::hold);
			SHADOWS.removeIf(shadow -> {
				if (shadow.hunter().level().getGameTime() < shadow.at()) {
					return false;
				}
				strike(shadow.hunter(), shadow.foe());
				return true;
			});
		});
	}

	private static @Nullable ServerPlayer striker(final DamageSource source) {
		return source.getEntity() instanceof ServerPlayer hunter && Blows.byHand(source) ? hunter : null;
	}

	// ── A blow about to land ──────────────────────────────────────

	/** What a blow of the hunter's own hand gains on this one, on top of what the chart gives. */
	public static float bonus(final ServerPlayer hunter, final LivingEntity target) {
		long now = hunter.level().getGameTime();
		float bonus = 0.0F;
		if (Boons.has(hunter, Boon.OLD_HAND) && ParryService.great(target)) {
			bonus += OLD_HAND;
		}
		if (Boons.has(hunter, Boon.OPENING_MINUTE)) {
			Fight fight = FIGHTS.get(hunter.getUUID());
			fight = new Fight(fight == null || now - fight.last() > CALM ? now : fight.began(), now);
			FIGHTS.put(hunter.getUUID(), fight);
			bonus += now - fight.began() <= OPENING ? OPENING_MINUTE : 0.0F;
		}
		if (Boons.has(hunter, Boon.CHANGING_HANDS)) {
			Hand hand = HANDS.get(hunter.getUUID());
			// the same swing reaches several: all of them have it
			if (hand != null && now - hand.changed() <= CHANGED && (hand.spent() == now || now - hand.spent() >= CHANGE_AGAIN && hand.spent() < hand.changed())) {
				HANDS.put(hunter.getUUID(), new Hand(hand.style(), hand.changed(), now));
				bonus += CHANGING_HANDS;
			}
		}
		if (Boons.has(hunter, Boon.FOG_SENSE) && hunter.isShiftKeyDown() && target.getHealth() >= target.getMaxHealth()
			&& !(target instanceof Mob mob && mob.getTarget() == hunter)) {
			bonus += FIRST_CUT;
		}
		return bonus;
	}

	/** Keeps the branch of what is in the hand; anything that is no weapon is not a change of weapon. */
	private static void hold(final ServerPlayer hunter) {
		WeaponStyle style = WeaponStyle.of(hunter.getMainHandItem());
		if (style == null) {
			return;
		}
		Hand hand = HANDS.get(hunter.getUUID());
		if (hand == null) {
			HANDS.put(hunter.getUUID(), new Hand(style, Long.MIN_VALUE / 2, Long.MIN_VALUE / 2));
		} else if (hand.style() != style) {
			HANDS.put(hunter.getUUID(), new Hand(style, hunter.level().getGameTime(), hand.spent()));
		}
	}

	// ── A blow that landed ────────────────────────────────────────

	private static void landed(final ServerPlayer hunter, final LivingEntity struck) {
		fed(hunter, struck);
		if (!finishing && Boons.has(hunter, Boon.SWEEP) && struck instanceof Enemy && !ParryService.great(struck) && struck.isAlive()
			&& struck.getHealth() <= struck.getMaxHealth() * SWEEP && struck.level() instanceof ServerLevel level) {
			finishing = true;
			try {
				Blows.again(level, struck, hunter.damageSources().playerAttack(hunter), struck.getMaxHealth() * 10.0F);
			} finally {
				finishing = false;
			}
			level.sendParticles(ParticleTypes.CRIT, struck.getX(), struck.getY(0.6), struck.getZ(), 10, 0.25, 0.3, 0.25, 0.3);
		}
	}

	private static void fed(final ServerPlayer hunter, final LivingEntity struck) {
		if (!finishing && struck instanceof Enemy && Boons.has(hunter, Boon.FEED) && hunter.isAlive()) {
			BodyService.set(hunter, BodyService.mend(BodyService.get(hunter), FEED, BodyService.max(hunter)));
		}
	}

	/** A great one is out of the way, brought down or taken alive: whoever has the boon for it, and a share in it, is the better for it. */
	public static void brought(final ServerPlayer killer, final LivingEntity great) {
		if (ParryService.great(great)) {
			Spoils.sharers(killer, great, 0.0).stream().filter(each -> each.isAlive() && Boons.has(each, Boon.AFTER_GLOW)).forEach(BoonBlows::glow);
		}
	}

	private static void glow(final ServerPlayer hunter) {
		HuntChain.rested(hunter, AFTER_GLOW);
		hunter.level().sendParticles(ParticleTypes.WAX_ON, hunter.getX(), hunter.getY(0.5), hunter.getZ(), 18, 0.4, 0.6, 0.4, 0.2);
		hunter.level().playSound(null, hunter.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.9F, 0.8F);
	}

	// ── A blow that did not ───────────────────────────────────────

	/** A foe's blow went past the hunter, or was turned aside whole. */
	static void slipped(final ServerPlayer hunter, final LivingEntity foe) {
		if (Boons.has(hunter, Boon.ECHO)) {
			SHADOWS.add(new Shadow(hunter, foe, hunter.level().getGameTime() + ECHO_AFTER));
		}
		if (Boons.has(hunter, Boon.SLOW_WATER)) {
			for (Mob mob : hunter.level().getEntitiesOfClass(Mob.class, hunter.getBoundingBox().inflate(WATER_REACH),
				each -> each.isAlive() && (each == foe || each instanceof Enemy) && each.distanceTo(hunter) - each.getBbWidth() / 2.0 <= WATER_REACH)) {
				mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, WATER_TICKS, WATER, false, false), hunter);
			}
			hunter.level().sendParticles(ParticleTypes.SPLASH, hunter.getX(), hunter.getY() + 0.1, hunter.getZ(), 40, WATER_REACH / 3.0, 0.05, WATER_REACH / 3.0, 0.0);
		}
	}

	/** 退件: an arrow knocked aside goes back to whoever sent it. */
	static void returned(final ServerPlayer hunter, final AbstractArrow arrow) {
		if (!Boons.has(hunter, Boon.RETURNED) || !(arrow.getOwner() instanceof LivingEntity sender) || sender == hunter || !sender.isAlive()
			|| sender.level() != hunter.level()) {
			return;
		}
		Vec3 from = arrow.position();
		Vec3 way = new Vec3(sender.getX(), sender.getY(0.6), sender.getZ()).subtract(from);
		Arrow back = new Arrow(hunter.level(), from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
		back.setOwner(hunter);
		back.pickup = AbstractArrow.Pickup.DISALLOWED;
		back.setBaseDamage(RETURNED);
		// a little above the straight line: it drops on the way
		back.shoot(way.x, way.y + way.horizontalDistance() * 0.06, way.z, RETURN_SPEED, 0.0F);
		hunter.level().addFreshEntity(back);
		arrow.discard();
	}

	private static void strike(final ServerPlayer hunter, final LivingEntity foe) {
		if (!hunter.isAlive() || !foe.isAlive() || foe.level() != hunter.level() || foe.distanceTo(hunter) - foe.getBbWidth() / 2.0 > ECHO_REACH) {
			return;
		}
		ServerLevel level = hunter.level();
		// it comes between the hunter's own blows and takes nothing from them: the foe is as open to the next as it was
		int grace = foe.damageCooldownTime;
		foe.damageCooldownTime = 0;
		foe.hurtServer(level, new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(ECHO), hunter),
			(float) hunter.getAttributeValue(Attributes.ATTACK_DAMAGE) * ECHO_SHARE);
		foe.damageCooldownTime = grace;
		Vec3 toward = foe.position().subtract(hunter.position()).multiply(1.0, 0.0, 1.0).normalize();
		Vec3 at = new Vec3(foe.getX(), foe.getY(0.55), foe.getZ()).subtract(toward.scale(foe.getBbWidth() / 2.0));
		Vec3 side = new Vec3(-toward.z, 0.0, toward.x);
		for (int i = -6; i <= 6; i++) {
			// one cut, drawn across it
			Vec3 on = at.add(side.scale(i * 0.16)).add(0.0, i * 0.09, 0.0).subtract(toward.scale(0.15 * Math.abs(i) / 6.0));
			level.sendParticles(SHADOW, on.x, on.y, on.z, 1, 0.0, 0.0, 0.0, 0.0);
		}
		level.playSound(null, foe.getX(), foe.getY(0.5), foe.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.6F, 1.7F);
	}
}

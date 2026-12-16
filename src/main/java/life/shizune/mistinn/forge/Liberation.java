package life.shizune.mistinn.forge;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.Weapons;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;

/**
 * 潛能: what the liberated pieces carry that the high-carbon gold ones do not.
 * <ul>
 * <li>金碳迸裂 (a liberated weapon): each blow that lands on a creature banks heat in the steel, and every
 * {@link #BURST_EVERY}th lets it go: the blow bites {@link #BURST_SHARE} deeper, sets the creature alight a moment and
 * scorches whatever else hostile stands close; on a great beast it breaks parts twice as hard.</li>
 * <li>回火 (two liberated pieces worn): fire burns out on the hunter twice as fast.</li>
 * <li>不屈 (all four worn): a blow that leaves the hunter under a quarter of their strength is met by the armour giving
 * back its heat: a thick shell of absorption and a stubborn skin a while, once in {@link #UNBOWED_REST}.</li>
 * </ul>
 */
public final class Liberation {
	public static final int BURST_EVERY = 10;
	public static final float BURST_SHARE = 0.4F;
	public static final int BURST_FIRE = 3;
	public static final double BURST_REACH = 2.5;
	public static final float BURST_SCORCH = 4.0F;
	public static final int TEMPER_PIECES = 2;
	public static final float UNBOWED_AT = 0.25F;
	public static final int UNBOWED_TIME = 200;
	public static final int UNBOWED_REST = 3600;
	private static final DustParticleOptions GOLD = new DustParticleOptions(0xFFC14A, 1.2F);
	private static final Map<UUID, Integer> HEAT = new HashMap<>();
	private static final Map<UUID, Long> UNBOWED = new HashMap<>();
	private static boolean bursting;

	private Liberation() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register(Liberation::afterDamage);
		ServerTickEvents.END_SERVER_TICK.register(Liberation::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			HEAT.clear();
			UNBOWED.clear();
		});
	}

	/** Whether this is a liberated weapon. */
	public static boolean weapon(final ItemStack stack) {
		Weapons.Profile profile = Weapons.profile(stack.getItem());
		return profile != null && profile.material() == WeaponMaterial.LIBERATED;
	}

	/** How many liberated pieces the hunter wears. */
	public static int pieces(final LivingEntity wearer) {
		int count = 0;
		for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
			if (HuntItems.LIBERATED_ARMOR.contains(wearer.getItemBySlot(slot).getItem())) {
				count++;
			}
		}
		return count;
	}

	/** How much heat a hunter's blade has banked, for the game test. */
	public static int heat(final ServerPlayer player) {
		return HEAT.getOrDefault(player.getUUID(), 0);
	}

	private static void afterDamage(final LivingEntity entity, final DamageSource source, final float base, final float taken, final boolean blocked) {
		if (bursting || blocked || taken <= 0.0F || !(entity.level() instanceof ServerLevel level)) {
			return;
		}
		if (source.getEntity() instanceof ServerPlayer hunter && source.getDirectEntity() == hunter && entity != hunter && weapon(hunter.getMainHandItem())) {
			int heat = HEAT.merge(hunter.getUUID(), 1, Integer::sum);
			if (heat >= BURST_EVERY) {
				HEAT.put(hunter.getUUID(), 0);
				burst(level, hunter, entity, taken);
			}
		}
		if (entity instanceof ServerPlayer hunter && hunter.isAlive() && hunter.getHealth() < hunter.getMaxHealth() * UNBOWED_AT && pieces(hunter) == 4) {
			long now = level.getGameTime();
			if (now >= UNBOWED.getOrDefault(hunter.getUUID(), 0L)) {
				UNBOWED.put(hunter.getUUID(), now + UNBOWED_REST);
				hunter.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, UNBOWED_TIME, 3));
				hunter.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, UNBOWED_TIME, 1));
				level.playSound(null, hunter.getX(), hunter.getY(), hunter.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.6F, 1.6F);
				level.sendParticles(GOLD, hunter.getX(), hunter.getY() + 1.0, hunter.getZ(), 30, 0.4, 0.6, 0.4, 0.02);
			}
		}
	}

	/** The banked heat goes into this blow. */
	private static void burst(final ServerLevel level, final ServerPlayer hunter, final LivingEntity target, final float taken) {
		float extra = taken * BURST_SHARE;
		bursting = true;
		try {
			target.setInvulnerableTime(0);
			target.hurtServer(level, level.damageSources().playerAttack(hunter), extra);
			target.igniteForSeconds(BURST_FIRE);
			if (target instanceof life.shizune.mistinn.hunt.GreatBeast beast) {
				beast.breakHarder(hunter, taken + extra);
			}
			for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(BURST_REACH),
				e -> e != target && e != hunter && e instanceof Enemy && e.isAlive())) {
				near.hurtServer(level, level.damageSources().playerAttack(hunter), BURST_SCORCH);
			}
		} finally {
			bursting = false;
		}
		double y = target.getY() + target.getBbHeight() * 0.5;
		level.sendParticles(ParticleTypes.LAVA, target.getX(), y, target.getZ(), 8, 0.3, 0.3, 0.3, 0.0);
		level.sendParticles(GOLD, target.getX(), y, target.getZ(), 24, 0.5, 0.5, 0.5, 0.05);
		level.playSound(null, target.getX(), y, target.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.8F, 0.7F);
		level.playSound(null, target.getX(), y, target.getZ(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.5F, 1.4F);
	}

	/** 回火: fire burns out twice as fast on a hunter in two liberated pieces or more. */
	private static void tick(final MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.getRemainingFireTicks() > 1 && pieces(player) >= TEMPER_PIECES) {
				player.setRemainingFireTicks(player.getRemainingFireTicks() - 1);
			}
		}
	}
}

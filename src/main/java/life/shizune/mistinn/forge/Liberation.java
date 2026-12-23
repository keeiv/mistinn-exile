package life.shizune.mistinn.forge;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.body.Blows;
import life.shizune.mistinn.enemy.Foes;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.skill.StrengthPerks;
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
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * 潛能: what the liberated pieces carry that the high-carbon ones do not. The gilded edition's liberated gold runs hot;
 * the frostsilver edition's liberated silver carries the same potential run cold (銀碳霜裂, 凝霜): its burst freezes
 * the creature through and chills what stands close, and two of its pieces let the cold go off the hunter as fast as
 * it comes. Any four liberated pieces together, of either metal, stand unbowed.
 * <ul>
 * <li>金碳迸裂 (a liberated weapon, or a liberated sword or tool): each blow that lands on a creature banks heat in the steel, and every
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
	/** How long a frost burst leaves its creature frozen through and slowed, in ticks. */
	public static final int BURST_FROST = 80;
	public static final float UNBOWED_AT = 0.25F;
	public static final int UNBOWED_TIME = 200;
	public static final int UNBOWED_REST = 3600;
	private static final DustParticleOptions GOLD = new DustParticleOptions(0xFFC14A, 1.2F);
	private static final DustParticleOptions SILVER = new DustParticleOptions(0xD8EEFF, 1.2F);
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

	/** Whether this is a liberated weapon or tool, of either metal. */
	public static boolean weapon(final ItemStack stack) {
		return material(stack) != null;
	}

	/** Whether this is a liberated silver weapon, whose burst runs cold. */
	public static boolean frost(final ItemStack stack) {
		return material(stack) == WeaponMaterial.LIBERATED_SILVER;
	}

	private static @Nullable WeaponMaterial material(final ItemStack stack) {
		// the mod's own weapons, and the vanilla sword and tools forged over
		Weapons.Profile profile = Weapons.profile(stack.getItem());
		WeaponMaterial material = profile != null ? profile.material() : life.shizune.mistinn.registry.HuntTools.material(stack.getItem());
		return material == WeaponMaterial.LIBERATED || material == WeaponMaterial.LIBERATED_SILVER ? material : null;
	}

	/** How many liberated pieces the hunter wears, of either metal. */
	public static int pieces(final LivingEntity wearer) {
		return pieces(wearer, HuntItems.LIBERATED_ARMOR) + pieces(wearer, HuntItems.LIBERATED_SILVER_ARMOR);
	}

	/** How many pieces of this one set the hunter wears. */
	public static int pieces(final LivingEntity wearer, final java.util.List<net.minecraft.world.item.Item> set) {
		int count = 0;
		for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
			if (set.contains(wearer.getItemBySlot(slot).getItem())) {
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
				burst(level, hunter, entity, taken, frost(hunter.getMainHandItem()));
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

	/** Whether banked heat is being let go: it was weighed with the blow it follows, and is not weighed again. */
	public static boolean letting() {
		return bursting;
	}

	/** The banked heat (or, in silver, the banked cold) goes into this blow. */
	private static void burst(final ServerLevel level, final ServerPlayer hunter, final LivingEntity target, final float taken, final boolean frost) {
		float extra = taken * BURST_SHARE;
		bursting = true;
		try {
			// what is let go on top of a blow is no blow of its own in a row of them
			StrengthPerks.heavy(() -> Blows.again(level, target, level.damageSources().playerAttack(hunter), extra));
			if (frost) {
				life.shizune.mistinn.body.Chill.to(target, target.getTicksRequiredToFreeze() + BURST_FROST);
				target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, BURST_FROST, 2));
			} else {
				target.igniteForSeconds(BURST_FIRE);
			}
			if (target instanceof life.shizune.mistinn.hunt.GreatBeast beast) {
				beast.breakHarder(hunter, taken + extra);
			}
			for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(BURST_REACH),
				e -> e != target && e != hunter && Foes.is(e) && e.isAlive())) {
				StrengthPerks.heavy(() -> Blows.again(level, near, level.damageSources().playerAttack(hunter), BURST_SCORCH));
				if (frost) {
					near.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, BURST_FROST / 2, 1));
				}
			}
		} finally {
			bursting = false;
		}
		double y = target.getY() + target.getBbHeight() * 0.5;
		if (frost) {
			level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), y, target.getZ(), 16, 0.4, 0.4, 0.4, 0.04);
			level.sendParticles(SILVER, target.getX(), y, target.getZ(), 24, 0.5, 0.5, 0.5, 0.05);
			level.playSound(null, target.getX(), y, target.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.7F, 0.6F);
		} else {
			level.sendParticles(ParticleTypes.LAVA, target.getX(), y, target.getZ(), 8, 0.3, 0.3, 0.3, 0.0);
			level.sendParticles(GOLD, target.getX(), y, target.getZ(), 24, 0.5, 0.5, 0.5, 0.05);
			level.playSound(null, target.getX(), y, target.getZ(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.8F, 0.7F);
		}
		level.playSound(null, target.getX(), y, target.getZ(), SoundEvents.ANVIL_PLACE, SoundSource.PLAYERS, 0.5F, 1.4F);
	}

	/**
	 * 回火: fire burns out twice as fast on a hunter in two liberated gold pieces or more. 凝霜: on one in two liberated
	 * silver pieces or more, the cold goes off as fast as it comes, so it never sets in.
	 */
	private static void tick(final MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.getRemainingFireTicks() > 1 && pieces(player, HuntItems.LIBERATED_ARMOR) >= TEMPER_PIECES) {
				player.setRemainingFireTicks(player.getRemainingFireTicks() - 1);
			}
			if (player.getTicksFrozen() > 0 && pieces(player, HuntItems.LIBERATED_SILVER_ARMOR) >= TEMPER_PIECES) {
				player.setTicksFrozen(Math.max(0, player.getTicksFrozen() - 2));
			}
		}
	}
}

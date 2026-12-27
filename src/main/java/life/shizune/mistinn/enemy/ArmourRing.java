package life.shizune.mistinn.enemy;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * Steel rings when it is struck. A hunter's blow (or shot) that lands on something wearing hard armour on its body or
 * head rings off the metal with a bright clang and a few sparks from the place it struck, lower and with more sparks the
 * harder the blow; leather and cloth take a blow without a sound of their own. It tells the hunter, before any number
 * does, that the armour took part of that.
 */
public final class ArmourRing {
	/** How much a blow must take to ring deep rather than only tick off the metal. */
	public static final float DEEP = 6.0F;
	private static int rings;

	private ArmourRing() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (!blocked && taken > 0.0F && entity.level() instanceof ServerLevel level) {
				ring(level, entity, source, taken);
			}
		});
	}

	/** Whether a body wears hard armour where a blow would land: on its chest or, failing that, its head. */
	public static boolean hard(final LivingEntity body) {
		return metal(body.getItemBySlot(EquipmentSlot.CHEST)) || metal(body.getItemBySlot(EquipmentSlot.HEAD));
	}

	private static boolean metal(final ItemStack piece) {
		if (piece.isEmpty()) {
			return false;
		}
		String name = BuiltInRegistries.ITEM.getKey(piece.getItem()).getPath();
		// leather, cloth, a pumpkin or a mob's head on the head take a blow quietly
		return (name.endsWith("_helmet") || name.endsWith("_chestplate")) && !name.startsWith("leather") && !name.startsWith("turtle");
	}

	private static void ring(final ServerLevel level, final LivingEntity body, final DamageSource source, final float taken) {
		if (!(source.getEntity() instanceof Player) || CrystalShards.crystal(body) != null || !hard(body)) {
			return;
		}
		Vec3 at = side(body, source);
		boolean deep = taken >= DEEP;
		int sparks = Math.min(16, 3 + (int) taken);
		level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, sparks, 0.08, 0.1, 0.08, deep ? 0.35 : 0.2);
		level.playSound(null, at.x, at.y, at.z, SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, deep ? 0.4F : 0.22F,
			(deep ? 1.35F : 1.85F) + level.getRandom().nextFloat() * 0.15F);
		if (deep) {
			// a heavy blow knocks a little of the metal's dust and flake off too
			level.sendParticles(ParticleTypes.CRIT, at.x, at.y, at.z, 6, 0.15, 0.15, 0.15, 0.25);
		}
		rings++;
	}

	/** The place on a body a blow landed: the side towards whatever dealt it. */
	static Vec3 side(final LivingEntity body, final DamageSource source) {
		Vec3 from = source.getDirectEntity() != null ? source.getDirectEntity().position() : source.getEntity().position();
		Vec3 centre = body.position().add(0.0, body.getBbHeight() * 0.65, 0.0);
		Vec3 toward = from.subtract(centre).multiply(1.0, 0.0, 1.0);
		return toward.lengthSqr() < 1.0E-4 ? centre : centre.add(toward.normalize().scale(body.getBbWidth() * 0.55));
	}

	/** How many times armour has rung, for tests. */
	public static int rings() {
		return rings;
	}
}

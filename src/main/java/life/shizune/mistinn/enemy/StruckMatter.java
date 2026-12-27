package life.shizune.mistinn.enemy;

import java.util.function.Supplier;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What a hunter's blow lands on is heard and seen: bone chips, a shell cracks, wood splinters, salt comes off in flakes, a
 * jelly only gives. It lies over the weapon's own sound, and is lower with more flying off the harder the blow. Flesh is
 * quiet, armour rings before the body under it is reached ({@link ArmourRing}), and crystal breaks in its own way.
 */
public final class StruckMatter {
	/** What a body is made of, for those that are not flesh. */
	public enum Matter {
		BONE("bone", SoundEvents.BONE_BLOCK_HIT, 1.0F, 1.15F, () -> Blocks.BONE_BLOCK),
		SHELL("shell", SoundEvents.TURTLE_EGG_CRACK, 0.8F, 0.8F, () -> Blocks.PACKED_MUD),
		IRON("iron", SoundEvents.METAL_HIT, 1.2F, 0.75F, () -> Blocks.IRON_BLOCK),
		SALT("salt", SoundEvents.CALCITE_HIT, 1.1F, 0.9F, () -> Blocks.CALCITE),
		WOOD("wood", SoundEvents.WOOD_HIT, 1.2F, 0.85F, () -> Blocks.PALE_OAK_WOOD),
		SNOW("snow", SoundEvents.SNOW_HIT, 1.2F, 0.8F, () -> Blocks.SNOW_BLOCK),
		JELLY("jelly", SoundEvents.SLIME_BLOCK_HIT, 0.9F, 0.8F, () -> null);

		private final TagKey<EntityType<?>> made;
		private final SoundEvent sound;
		private final float loud;
		private final float pitch;
		private final Supplier<@Nullable Block> chips;

		Matter(final String id, final SoundEvent sound, final float loud, final float pitch, final Supplier<@Nullable Block> chips) {
			this.made = TagKey.create(Registries.ENTITY_TYPE, Mistinn.id("made_of/" + id));
			this.sound = sound;
			this.loud = loud;
			this.pitch = pitch;
			this.chips = chips;
		}
	}

	private StruckMatter() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (!blocked && taken > 0.0F && source.getEntity() instanceof Player && entity.level() instanceof ServerLevel level) {
				struck(level, entity, source, taken);
			}
		});
		// the blow that brings it down is told of there and nowhere else
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (source.getEntity() instanceof Player && entity.level() instanceof ServerLevel level) {
				struck(level, entity, source, ArmourRing.DEEP);
			}
		});
	}

	/** What a blow on this body lands on, or null for flesh, armour and crystal. */
	public static @Nullable Matter of(final LivingEntity body) {
		if (ArmourRing.hard(body) || CrystalShards.crystal(body) != null) {
			return null;
		}
		for (Matter matter : Matter.values()) {
			if (body.is(matter.made)) {
				return matter;
			}
		}
		return null;
	}

	private static void struck(final ServerLevel level, final LivingEntity body, final DamageSource source, final float taken) {
		Matter matter = of(body);
		if (matter == null || source.getDirectEntity() == null) {
			return;
		}
		Vec3 at = ArmourRing.side(body, source);
		boolean deep = taken >= ArmourRing.DEEP;
		level.playSound(null, at.x, at.y, at.z, matter.sound, SoundSource.HOSTILE, matter.loud * (deep ? 1.0F : 0.6F),
			matter.pitch * (deep ? 0.8F : 1.0F) + level.getRandom().nextFloat() * 0.12F);
		Block chips = matter.chips.get();
		if (chips != null) {
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, chips.defaultBlockState()), at.x, at.y, at.z, Math.min(18, 3 + (int) taken), 0.08, 0.1, 0.08, deep ? 0.12 : 0.05);
		} else {
			level.sendParticles(ParticleTypes.ITEM_SLIME, at.x, at.y, at.z, Math.min(10, 2 + (int) taken), 0.1, 0.1, 0.1, 0.05);
		}
	}
}

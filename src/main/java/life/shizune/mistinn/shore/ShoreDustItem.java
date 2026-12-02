package life.shizune.mistinn.shore;

import java.util.List;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * What the two editions' shore creatures leave, scattered by hand. Each comes off a creature only one edition meets, and
 * each works in anyone's hands, so hunters of the two trade them:
 * <ul>
 * <li>金鱗粉 (the gilt moth's wing dust): thrown into the air, it settles on whatever of the fog's creatures are near,
 * and they shine through the fog for a while, where they stand and where they move;</li>
 * <li>霜鐘殼片 (a shard of the rime hermit's bell): struck, it rings out cold, and whatever of them is close is slowed
 * and starts to freeze.</li>
 * </ul>
 */
public class ShoreDustItem extends Item {
	/** Which of the two it is. */
	public enum Kind {
		GILT_DUST,
		RIME_SHARD
	}

	/** How far the gilt dust carries, and how long what it settles on shines. */
	public static final double DUST_REACH = 10.0;
	public static final int DUST_TICKS = 300;
	/** How far the shard's cold carries, how long it slows, and how much frost it leaves. */
	public static final double RIME_REACH = 5.0;
	public static final int RIME_TICKS = 100;
	public static final int RIME_FROST = 140;
	private static final int COOLDOWN = 40;
	private static final DustParticleOptions GOLD = new DustParticleOptions(0xFFD36A, 1.1F);

	private final Kind kind;

	public ShoreDustItem(final Kind kind, final Properties properties) {
		super(properties);
		this.kind = kind;
	}

	@Override
	public InteractionResult use(final Level level, final Player player, final InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (level instanceof ServerLevel server) {
			spread(server, player, this.kind);
			// a gilded hunter's is the rime shard, a frostsilver one's the gilt dust: each only ever had in trade
			if (player instanceof net.minecraft.server.level.ServerPlayer hunter
				&& (this.kind == Kind.GILT_DUST) == (life.shizune.mistinn.net.Mnp.edition(hunter) == life.shizune.mistinn.edition.Edition.SILVER)) {
				life.shizune.mistinn.achievement.AchievementService.grant(hunter, life.shizune.mistinn.achievement.Achievement.TRADED);
			}
			stack.consume(1, player);
			player.getCooldowns().addCooldown(stack, COOLDOWN);
		}
		return InteractionResult.SUCCESS;
	}

	/** What one of them does where a hunter scatters it; how many creatures it reached (for tests). */
	public static int spread(final ServerLevel level, final Player by, final Kind kind) {
		double reach = kind == Kind.GILT_DUST ? DUST_REACH : RIME_REACH;
		List<LivingEntity> near = level.getEntitiesOfClass(LivingEntity.class, by.getBoundingBox().inflate(reach),
			living -> living instanceof Enemy && living.isAlive() && living.distanceTo(by) <= reach);
		for (LivingEntity living : near) {
			if (kind == Kind.GILT_DUST) {
				living.addEffect(new MobEffectInstance(MobEffects.GLOWING, DUST_TICKS, 0, false, true), by);
				level.sendParticles(GOLD, living.getX(), living.getY() + living.getBbHeight() * 0.6, living.getZ(), 6, 0.3, 0.4, 0.3, 0.01);
			} else {
				living.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, RIME_TICKS, 2, false, true), by);
				living.setTicksFrozen(Math.min(living.getTicksRequiredToFreeze() + 40, living.getTicksFrozen() + RIME_FROST));
				level.sendParticles(ParticleTypes.SNOWFLAKE, living.getX(), living.getY() + living.getBbHeight() * 0.5, living.getZ(), 8, 0.3, 0.4, 0.3, 0.02);
			}
		}
		if (kind == Kind.GILT_DUST) {
			level.sendParticles(GOLD, by.getX(), by.getEyeY(), by.getZ(), 40, 2.0, 0.8, 2.0, 0.02);
			level.playSound(null, by.getX(), by.getEyeY(), by.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.4F);
		} else {
			level.sendParticles(ParticleTypes.SNOWFLAKE, by.getX(), by.getY() + 0.8, by.getZ(), 50, 2.0, 0.4, 2.0, 0.05);
			level.playSound(null, by.getX(), by.getEyeY(), by.getZ(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 0.9F, 1.8F);
		}
		return near.size();
	}
}

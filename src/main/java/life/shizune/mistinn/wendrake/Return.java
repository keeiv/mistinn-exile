package life.shizune.mistinn.wendrake;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** 回來了: a wendrake with its hunter again after a way of its own: it shakes the road off, and has picked something up on it. */
final class Return {
	/** From so far on it is told how far it came, it has brought something, and it is remembered. */
	private static final double TOLD = 120.0;
	private static final double BRINGS = 800.0;
	private static final double LONG = 5000.0;
	private static final ResourceKey<LootTable> FINDS = ResourceKey.create(Registries.LOOT_TABLE, Mistinn.id("gameplay/wendrake_finds"));

	private Return() {
	}

	static void greets(final Wendrake self, final ServerPlayer hunter, final double covered, final int nights) {
		if (!(self.level() instanceof ServerLevel level)) {
			return;
		}
		level.broadcastEntityEvent(self, Wendrake.GREETS);
		self.playSound(MistinnSounds.WENDRAKE_GREET, 1.0F, 1.0F);
		if (covered < TOLD) {
			return;
		}
		dust(self, level);
		int blocks = (int) Math.round(covered);
		hunter.sendSystemMessage(Component.translatable(nights == 0 ? "message.mistinn.wendrake.back" : nights == 1 ? "message.mistinn.wendrake.back_night" : "message.mistinn.wendrake.back_nights",
			self.getDisplayName(), blocks, nights).withStyle(ChatFormatting.GOLD));
		AchievementService.grant(hunter, AchievementService.WENDRAKE_RETURNED);
		if (covered >= LONG) {
			AchievementService.grant(hunter, AchievementService.WENDRAKE_LONG_WAY);
		}
		if (covered >= BRINGS) {
			LootParams with = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, self).withParameter(LootContextParams.ORIGIN, self.position())
				.create(LootContextParamSets.GIFT);
			for (ItemStack stack : level.getServer().reloadableRegistries().getLootTable(FINDS).getRandomItems(with)) {
				self.spawnAtLocation(level, stack);
			}
		}
	}

	/** The dust of whatever ground it stands on comes off it. */
	private static void dust(final Wendrake self, final ServerLevel level) {
		BlockPos under = self.getOnPos();
		BlockState ground = level.getBlockState(under);
		if (ground.getRenderShape() != RenderShape.INVISIBLE) {
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), self.getX(), self.getY() + 1.3, self.getZ(), 40, 0.6, 0.4, 0.6, 0.12);
		}
		level.sendParticles(ParticleTypes.DUST_PLUME, self.getX(), self.getY() + 1.2, self.getZ(), 12, 0.6, 0.4, 0.6, 0.03);
	}
}

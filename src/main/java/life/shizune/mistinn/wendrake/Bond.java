package life.shizune.mistinn.wendrake;

import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Prediction;

/** What passes between a wendrake and hunters before it is anyone's, as it becomes someone's, and if it is ever let go. */
final class Bond {
	/** Told to be off twice within this many ticks, it goes. */
	private static final int AGAIN = 100;
	private static final Map<Wendrake, Long> TOLD = new WeakHashMap<>();

	private Bond() {
	}

	private static void say(final Player player, final MutableComponent words, final ChatFormatting colour) {
		player.sendOverlayMessage(words.withStyle(colour));
	}

	static void fed(final Wendrake self, final ServerPlayer hunter, final int times) {
		if (self.level() instanceof ServerLevel level) {
			level.sendParticles(times >= Wendrake.FEEDS ? ParticleTypes.HEART : ParticleTypes.HAPPY_VILLAGER, self.getX(), self.getEyeY() + 0.3, self.getZ(), 4, 0.4, 0.3, 0.4, 0.0);
		}
		say(hunter, Component.translatable(times >= Wendrake.FEEDS ? "message.mistinn.wendrake.lets_you" : "message.mistinn.wendrake.eats"), ChatFormatting.GRAY);
	}

	static void notYet(final Wendrake self, final ServerPlayer hunter) {
		self.cry(MistinnSounds.WENDRAKE_AMBIENT, 1.0F);
		say(hunter, Component.translatable("message.mistinn.wendrake.not_yet"), ChatFormatting.GRAY);
	}

	static void hasOne(final Wendrake self, final ServerPlayer hunter) {
		self.cry(MistinnSounds.WENDRAKE_AMBIENT, 1.0F);
		say(hunter, Component.translatable("message.mistinn.wendrake.has_one"), ChatFormatting.GRAY);
	}

	static void refuses(final Wendrake self, final Player player) {
		if (!self.level().isClientSide()) {
			self.cry(MistinnSounds.WENDRAKE_ALARM, 0.8F);
			say(player, Component.translatable("message.mistinn.wendrake.not_yours"), ChatFormatting.GRAY);
		}
	}

	static void thrown(final ServerPlayer hunter) {
		say(hunter, Component.translatable("message.mistinn.wendrake.thrown"), ChatFormatting.RED);
	}

	/** It is theirs: it drops a quill, and they have something to call it by. */
	static void made(final Wendrake self, final ServerPlayer hunter) {
		self.cry(MistinnSounds.WENDRAKE_CRY, 1.2F);
		if (self.level() instanceof ServerLevel level) {
			level.sendParticles(ParticleTypes.HEART, self.getX(), self.getEyeY() + 0.2, self.getZ(), 7, 0.5, 0.4, 0.5, 0.0);
		}
		hunter.getInventory().placeItemBackInInventory(new ItemStack(MistinnItems.QUILL_WHISTLE), Prediction.SERVER_ONLY);
		say(hunter, Component.translatable("message.mistinn.wendrake.yours"), ChatFormatting.GOLD);
		AchievementService.grant(hunter, AchievementService.WENDRAKE_RIDDEN);
	}

	/** Told to go: once it only looks at them, and the second time it goes, and leaves what it carried. */
	static void release(final Wendrake self, final ServerPlayer hunter) {
		long now = self.level().getGameTime();
		Long told = TOLD.get(self);
		if (told == null || now - told > AGAIN) {
			TOLD.put(self, now);
			say(hunter, Component.translatable("message.mistinn.wendrake.let_go", self.getDisplayName()), ChatFormatting.RED);
			return;
		}
		TOLD.remove(self);
		self.ejectPassengers();
		ServerLevel level = (ServerLevel) self.level();
		for (ItemStack stack : self.bags().removeAllItems()) {
			self.spawnAtLocation(level, stack);
		}
		ItemStack saddle = self.getItemBySlot(EquipmentSlot.SADDLE);
		if (!saddle.isEmpty()) {
			self.setItemSlot(EquipmentSlot.SADDLE, ItemStack.EMPTY);
			self.spawnAtLocation(level, saddle);
		}
		Keeping.forget(hunter);
		self.goes();
		say(hunter, Component.translatable("message.mistinn.wendrake.gone"), ChatFormatting.GRAY);
	}
}

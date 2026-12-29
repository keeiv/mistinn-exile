package life.shizune.mistinn.awakening;

import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.hunt.Rageheart;
import life.shizune.mistinn.net.AtBlock;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.trial.Trials;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * 覺醒: a step of a liberated weapon's awakening paid for and taken at the stand ({@link UnbindingStandBlock}), with salt and
 * ragehearts, some of them of a kind the weapon asks for. A step already taken is chosen anew for a little salt alone.
 */
public final class Unbinding {
	/** What each step costs: salt, hearts of the kind asked for, and hearts of any. */
	private static final int[][] STEPS = {{1000, 1, 1}, {3000, 1, 3}, {5000, 2, 5}, {9000, 2, 7}, {12000, 3, 8}};
	public static final int MOST = STEPS.length;
	/** What choosing a step anew costs. */
	public static final int ANEW = 500;
	/** How near the stand one must be. */
	private static final double AT = 8.0;

	/** What a trait costs: salt, this many hearts of the kind, and this many of any kind besides. */
	public record Cost(int salt, Rageheart kind, int ofKind, int ofAny) {
	}

	/** What comes of asking. */
	public enum Result {
		DONE, AWAY, WEAPON, CLOSED, SAME, SALT, HEARTS
	}

	private Unbinding() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(OpenPayload.TYPE, OpenPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(AskPayload.TYPE, AskPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(AskPayload.TYPE, (payload, context) -> {
			ServerPlayer hunter = context.player();
			boolean near = AtBlock.is(hunter, payload.stand(), AT, HuntBlocks.UNBINDING_STAND);
			Result result = near ? ask(hunter, payload.trait()) : Result.AWAY;
			if (result != Result.DONE) {
				refuse(hunter, result);
			}
		});
	}

	static void refuse(final ServerPlayer hunter, final Result result) {
		hunter.sendSystemMessage(Component.translatable("message.mistinn.unbinding." + result.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GRAY));
	}

	/** What this trait costs on this weapon. The kind asked for goes round with the weapon's branch and the step. */
	public static Cost cost(final ItemStack weapon, final Trait trait) {
		WeaponStyle style = WeaponStyle.of(weapon);
		Rageheart[] kinds = Rageheart.values();
		Rageheart kind = kinds[((style == null ? WeaponStyle.values().length : style.ordinal()) + trait.step - 1) % kinds.length];
		int[] step = STEPS[trait.step - 1];
		return Awakening.traits(weapon).size() >= trait.step ? new Cost(ANEW, kind, 0, 0) : new Cost(step[0], kind, step[1], step[2]);
	}

	/** Every heart of any kind this hunter has about them. */
	public static int hearts(final Player hunter) {
		return Arrays.stream(Rageheart.values()).mapToInt(heart -> Carried.count(hunter, heart.item())).sum();
	}

	/** Whether this hunter could choose the trait for the weapon in their hand now, or why not. The client asks the same. */
	public static Result allowed(final Player hunter, final Trait trait) {
		ItemStack weapon = hunter.getMainHandItem();
		if (!Awakening.takes(weapon)) {
			return Result.WEAPON;
		}
		List<Trait> traits = Awakening.traits(weapon);
		if (traits.contains(trait)) {
			return Result.SAME;
		}
		if (traits.size() < trait.step - 1) {
			return Result.CLOSED;
		}
		if (hunter.isCreative()) {
			return Result.DONE;
		}
		Cost cost = cost(weapon, trait);
		if (hunter.getAttachedOrElse(MistinnAttachments.SALT, 0) < cost.salt()) {
			return Result.SALT;
		}
		return Carried.count(hunter, cost.kind().item()) < cost.ofKind() || hearts(hunter) < cost.ofKind() + cost.ofAny() ? Result.HEARTS : Result.DONE;
	}

	/** Chooses the trait for the weapon in the hunter's hand and takes what it costs, or says why not. */
	public static Result ask(final ServerPlayer hunter, final Trait trait) {
		Result result = allowed(hunter, trait);
		if (result != Result.DONE) {
			return result;
		}
		ItemStack weapon = hunter.getMainHandItem();
		if (!hunter.isCreative()) {
			pay(hunter, cost(weapon, trait));
		}
		Awakening.choose(weapon, trait);
		AchievementService.grant(hunter, Achievement.UNBOUND);
		if (Awakening.traits(weapon).size() >= MOST) {
			AchievementService.grant(hunter, Achievement.UNBOUND_WHOLE);
		}
		Trials.awakened(hunter, WeaponStyle.of(weapon), Awakening.traits(weapon).size());
		hunter.level().playSound(null, hunter.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 0.7F);
		hunter.level().playSound(null, hunter.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.5F, 0.8F);
		hunter.level().sendParticles(ParticleTypes.CRIMSON_SPORE, hunter.getX(), hunter.getY() + 1.0, hunter.getZ(), 30, 0.5, 0.5, 0.5, 0.0);
		return Result.DONE;
	}

	/** The kind asked for first, then whichever others the hunter has most of. */
	private static void pay(final ServerPlayer hunter, final Cost cost) {
		SaltService.set(hunter, SaltService.get(hunter) - cost.salt());
		Carried.take(hunter, cost.kind().item(), cost.ofKind());
		// the kind the next step asks for goes last of all
		Rageheart next = Rageheart.values()[(cost.kind().ordinal() + 1) % Rageheart.values().length];
		for (int i = 0; i < cost.ofAny(); i++) {
			Arrays.stream(Rageheart.values()).filter(heart -> Carried.count(hunter, heart.item()) > 0)
				.max(Comparator.comparing((Rageheart heart) -> heart != next).thenComparingInt(heart -> Carried.count(hunter, heart.item())))
				.ifPresent(most -> Carried.take(hunter, most.item(), 1));
		}
	}

	/** The stand at this place is open before the hunter. */
	public record OpenPayload(BlockPos stand) implements CustomPacketPayload {
		public static final Type<OpenPayload> TYPE = new Type<>(Mistinn.id("unbinding_stand"));
		public static final StreamCodec<ByteBuf, OpenPayload> CODEC = BlockPos.STREAM_CODEC.map(OpenPayload::new, OpenPayload::stand);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** A hunter chooses this trait at the stand at this place. */
	public record AskPayload(BlockPos stand, Trait trait) implements CustomPacketPayload {
		public static final Type<AskPayload> TYPE = new Type<>(Mistinn.id("unbinding"));
		public static final StreamCodec<ByteBuf, AskPayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, AskPayload::stand, Trait.STREAM_CODEC, AskPayload::trait, AskPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}

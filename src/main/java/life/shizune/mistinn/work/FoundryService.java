package life.shizune.mistinn.work;

import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.Locale;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.awakening.Awakening;
import life.shizune.mistinn.grid.Carried;
import life.shizune.mistinn.hunt.Rageheart;
import life.shizune.mistinn.net.AtBlock;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.salt.SaltService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * What 鑄場 does for those standing at its stake: melts a rageheart into shards, casts one anew as another kind, and moves
 * the whole of a weapon's awakening to another of its branch, leaving the first as it was before.
 */
public final class FoundryService {
	/** The shards a heart melts into: one fewer than make one, so going round costs something. */
	public static final int MELTED = Rageheart.SHARDS - 1;
	public static final int RECAST_SALT = 500;
	public static final int MOVE_SALT = 3000;

	/** What may be done there, each from the stage of its place in the list. */
	public enum Act {
		MELT, RECAST, MOVE;

		static final StreamCodec<ByteBuf, Act> STREAM_CODEC = ByteBufCodecs.idMapper(i -> values()[Math.floorMod(i, values().length)], Act::ordinal);

		/** The stage the foundry must have come to. */
		public int stage() {
			return this.ordinal() + 1;
		}
	}

	/** What comes of it. */
	public enum Result {
		DONE, AWAY, UNBUILT, HEART, SALT, WEAPON
	}

	private static final StreamCodec<ByteBuf, Rageheart> HEART = ByteBufCodecs.idMapper(i -> Rageheart.values()[Math.floorMod(i, Rageheart.values().length)], Rageheart::ordinal);

	private FoundryService() {
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(ActPayload.TYPE, ActPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ActPayload.TYPE, (payload, context) -> {
			ServerPlayer hunter = context.player();
			boolean near = AtBlock.near(hunter, payload.post(), WorkService.AT);
			Result result = near && hunter.level().getBlockEntity(payload.post()) instanceof WorksPostBlockEntity post
				? act(hunter, built(post), payload.act(), payload.from(), payload.to()) : Result.AWAY;
			if (result != Result.DONE) {
				hunter.sendSystemMessage(Component.translatable("message.mistinn.foundry." + result.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GRAY));
			}
		});
	}

	/** How much of a foundry stands at this stake; none if it is for something else. */
	public static int built(final WorksPostBlockEntity post) {
		return post.site() != null && post.site().work() == Work.FOUNDRY ? post.standing() : 0;
	}

	/** Where in a hunter's inventory the weapon is that the awakening of the one in their hand could move to, the one in their other hand first; -1 if there is none. */
	public static int other(final Player hunter) {
		ItemStack held = hunter.getMainHandItem();
		Inventory all = hunter.getInventory();
		if (Awakening.traits(held).isEmpty()) {
			return -1;
		}
		if (fits(held, all.getItem(Inventory.SLOT_OFFHAND))) {
			return Inventory.SLOT_OFFHAND;
		}
		for (int slot = 0; slot < all.getContainerSize(); slot++) {
			if (fits(held, all.getItem(slot))) {
				return slot;
			}
		}
		return -1;
	}

	private static boolean fits(final ItemStack held, final ItemStack each) {
		return each != held && Awakening.takes(each) && Awakening.traits(each).isEmpty() && WeaponStyle.of(each) == WeaponStyle.of(held);
	}

	/** Whether this hunter could do this now at a foundry built this far, or why not. The client asks the same. */
	public static Result allowed(final Player hunter, final int built, final Act act, final Rageheart from, final Rageheart to) {
		if (built < act.stage()) {
			return Result.UNBUILT;
		}
		if (act == Act.MOVE ? other(hunter) < 0 : act == Act.RECAST && from == to || Carried.count(hunter, from.item()) == 0) {
			return act == Act.MOVE ? Result.WEAPON : Result.HEART;
		}
		int salt = act == Act.MOVE ? MOVE_SALT : act == Act.RECAST ? RECAST_SALT : 0;
		return hunter.isCreative() || WorkService.salt(hunter) >= salt ? Result.DONE : Result.SALT;
	}

	public static Result act(final ServerPlayer hunter, final int built, final Act act, final Rageheart from, final Rageheart to) {
		Result result = allowed(hunter, built, act, from, to);
		if (result != Result.DONE) {
			return result;
		}
		if (act == Act.MOVE) {
			ItemStack held = hunter.getMainHandItem();
			hunter.getInventory().getItem(other(hunter)).set(MistinnComponents.AWAKENING, List.copyOf(Awakening.traits(held)));
			held.remove(MistinnComponents.AWAKENING);
			pay(hunter, MOVE_SALT);
		} else {
			Carried.take(hunter, from.item(), 1);
			Carried.give(hunter, act == Act.MELT ? new ItemStack(HuntItems.CORE_SHARD, MELTED) : new ItemStack(to.item()));
			pay(hunter, act == Act.MELT ? 0 : RECAST_SALT);
		}
		hunter.level().playSound(null, hunter.blockPosition(), act == Act.MOVE ? SoundEvents.ANVIL_USE : SoundEvents.LAVA_EXTINGUISH, SoundSource.PLAYERS, 0.6F, 0.8F);
		return Result.DONE;
	}

	private static void pay(final ServerPlayer hunter, final int salt) {
		if (salt > 0 && !hunter.isCreative()) {
			SaltService.set(hunter, SaltService.get(hunter) - salt);
		}
	}

	/** A hunter does this at the foundry of the stake at this place, with a heart of the first kind and towards the second. */
	public record ActPayload(BlockPos post, Act act, Rageheart from, Rageheart to) implements CustomPacketPayload {
		public static final Type<ActPayload> TYPE = new Type<>(Mistinn.id("foundry_act"));
		public static final StreamCodec<ByteBuf, ActPayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, ActPayload::post, Act.STREAM_CODEC, ActPayload::act, HEART, ActPayload::from, HEART, ActPayload::to, ActPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}

package life.shizune.mistinn.weapon.bow;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridAmmo;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.Placed;
import life.shizune.mistinn.registry.MistinnAttachments;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;

/**
 * What the hand on the string can do besides letting go: 收弦, bring it back slack with the arrow still in the fingers, and
 * 換箭, change that arrow for another of those the hunter has. The kind chosen stays the kind the bow takes while any are left.
 */
public final class BowString {
	/** Ticks before a string let down is taken again. */
	public static final int EASED = 5;

	/** The kind each hunter has settled on, and the hunter of this client. */
	private static final Map<UUID, ItemStack> CHOSEN = new HashMap<>();
	private static ItemStack here = ItemStack.EMPTY;

	private BowString() {
	}

	/** The kind of arrow this hunter has settled on, or an empty stack for whichever comes first. */
	public static ItemStack chosen(final Player hunter) {
		return hunter instanceof ServerPlayer ? CHOSEN.getOrDefault(hunter.getUUID(), ItemStack.EMPTY) : hunter.isLocalPlayer() ? here : ItemStack.EMPTY;
	}

	/** On the hunter's own client: the kind they settle on, or an empty stack for none. */
	public static void settle(final ItemStack kind) {
		here = kind.copyWithCount(kind.isEmpty() ? 0 : 1);
	}

	/** The kinds of arrow this hunter has that the bow takes, in the order it would come to them, each with how many there are. */
	public static List<ItemStack> kinds(final Player hunter, final ItemStack bow) {
		if (!(bow.getItem() instanceof ProjectileWeaponItem shooter)) {
			return List.of();
		}
		List<ItemStack> kinds = new ArrayList<>();
		add(kinds, hunter.getOffhandItem(), shooter);
		for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
			add(kinds, hunter.getInventory().getItem(slot), shooter);
		}
		GridInventory grid = hunter.getAttachedOrElse(MistinnAttachments.GRID, GridInventory.EMPTY);
		for (Area area : GridAmmo.ORDER) {
			for (Placed placed : grid.items(area)) {
				add(kinds, placed.stack(), shooter);
			}
		}
		return kinds;
	}

	private static void add(final List<ItemStack> kinds, final ItemStack stack, final ProjectileWeaponItem shooter) {
		if (stack.isEmpty() || !shooter.getAllSupportedProjectiles().test(stack)) {
			return;
		}
		for (ItemStack kind : kinds) {
			if (ItemStack.isSameItemSameComponents(kind, stack)) {
				kind.grow(stack.getCount());
				return;
			}
		}
		kinds.add(stack.copy());
	}

	/** The first arrow that {@code fits}: in the other hand, on the belt, or packed away; empty if there is none. */
	public static ItemStack find(final Player hunter, final Predicate<ItemStack> fits) {
		if (fits.test(hunter.getOffhandItem())) {
			return hunter.getOffhandItem();
		}
		for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
			ItemStack there = hunter.getInventory().getItem(slot);
			if (fits.test(there)) {
				return there;
			}
		}
		return GridAmmo.find(hunter, fits);
	}

	/** What goes on the string of this hunter's bow, where the game would take {@code first}. */
	public static ItemStack pick(final Player hunter, final ItemStack first) {
		ItemStack kind = chosen(hunter);
		if (kind.isEmpty() || ItemStack.isSameItemSameComponents(first, kind)) {
			return first;
		}
		ItemStack found = find(hunter, there -> ItemStack.isSameItemSameComponents(there, kind));
		return found.isEmpty() ? first : found;
	}

	/** Lets the string down, the arrow still in the hand; returns whether it was back at all. */
	public static boolean ease(final Player hunter) {
		if (!BowDraw.drawing(hunter)) {
			return false;
		}
		ItemStack bow = hunter.getUseItem();
		hunter.stopUsingItem();
		hunter.getCooldowns().addCooldown(bow, EASED);
		if (hunter instanceof ServerPlayer server) {
			server.level().playSound(null, server.blockPosition(), SoundEvents.CROSSBOW_LOADING_START.value(), SoundSource.PLAYERS, 0.4F, 0.7F);
		}
		return true;
	}

	/** The client settled on a kind; returns whether the hunter has any of it. */
	public static boolean settle(final ServerPlayer hunter, final ItemStack kind) {
		boolean has = !kind.isEmpty() && kinds(hunter, hunter.getMainHandItem()).stream().anyMatch(each -> ItemStack.isSameItemSameComponents(each, kind));
		if (!has) {
			return false;
		}
		CHOSEN.put(hunter.getUUID(), kind.copyWithCount(1));
		if (BowDraw.drawing(hunter)) {
			hunter.level().playSound(null, hunter.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.25F, 0.8F);
		}
		return true;
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(EasePayload.TYPE, EasePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ChosePayload.TYPE, ChosePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(EasePayload.TYPE, (payload, context) -> ease(context.player()));
		ServerPlayNetworking.registerGlobalReceiver(ChosePayload.TYPE, (payload, context) -> settle(context.player(), payload.kind()));
		ServerPlayerEvents.LEAVE.register(hunter -> CHOSEN.remove(hunter.getUUID()));
	}

	/** The client let the string down. */
	public record EasePayload() implements CustomPacketPayload {
		public static final Type<EasePayload> TYPE = new Type<>(Mistinn.id("bow_ease"));
		public static final StreamCodec<RegistryFriendlyByteBuf, EasePayload> CODEC = StreamCodec.unit(new EasePayload());

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** The client settled on this kind of arrow. */
	public record ChosePayload(ItemStack kind) implements CustomPacketPayload {
		public static final Type<ChosePayload> TYPE = new Type<>(Mistinn.id("bow_arrow"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ChosePayload> CODEC = ItemStack.OPTIONAL_STREAM_CODEC.map(ChosePayload::new, ChosePayload::kind);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}

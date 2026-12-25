package life.shizune.mistinn.epic;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.story.WorldMode;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * 行囊: the epic's gear carried to another world. The server only hands it over: when the epic is written a hunter seals
 * what they wear and the arms in their hands, and the pack goes to their own game, which keeps it outside any world (as
 * the ledger is kept). In another world the hunter's game offers the pack back, a piece at a time, from the guide; the
 * server takes a piece only in the hunter's own single-player world of the story or free exploration (never the path's
 * rules or training, nor another epic), only the mod's gear and arms and a bow, one of each kind for each hunter in a world
 * however often the pack is sealed again, and only where it fits.
 */
public final class LegacyService {
	private LegacyService() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(SealedPayload.TYPE, SealedPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ClaimPayload.TYPE, ClaimPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ClaimedPayload.TYPE, ClaimedPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SealPayload.TYPE, SealPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(DeedsPayload.TYPE, DeedsPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ClaimPayload.TYPE, (payload, context) -> claim(context.player(), payload.index(), payload.stack()));
		ServerPlayNetworking.registerGlobalReceiver(SealPayload.TYPE, (payload, context) -> seal(context.player()));
		ServerPlayNetworking.registerGlobalReceiver(DeedsPayload.TYPE, (payload, context) -> deeds(context.player(), payload.deeds()));
	}

	/** Whether a hunter may seal their pack here: the epic, written. */
	public static boolean sealable(final ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		return EpicService.active(server) && EpicService.state(server).at() == EpicStep.ENDED;
	}

	/** Seals the hunter's pack: what they wear, and every weapon and bow in their hands' reach. */
	public static void seal(final ServerPlayer player) {
		if (!player.isAlive()) {
			return;
		}
		if (!sealable(player)) {
			player.sendSystemMessage(Component.translatable("epic.mistinn.legacy.not_yet").withStyle(ChatFormatting.GRAY), true);
			return;
		}
		List<ItemStack> pack = new ArrayList<>();
		for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
			if (!player.getItemBySlot(slot).isEmpty()) {
				pack.add(player.getItemBySlot(slot).copyWithCount(1));
			}
		}
		GridInventory grid = GridService.get(player);
		for (ItemStack worn : new ItemStack[] {grid.mask(), grid.mouth(), grid.rig(), grid.backpack(), grid.belt(), grid.scabbard()}) {
			if (!worn.isEmpty()) {
				pack.add(empty(worn.copyWithCount(1)));
			}
		}
		for (int i = 0; i < 9; i++) {
			ItemStack held = player.getInventory().getItem(i);
			if (carried(held)) {
				pack.add(held.copyWithCount(1));
			}
		}
		// and what they earned in the epic, to be theirs wherever the pack is opened
		List<String> deeds = new ArrayList<>();
		for (Achievement achievement : Achievement.EPIC) {
			if (AchievementService.has(player, achievement)) {
				deeds.add(achievement.id);
			}
		}
		ServerPlayNetworking.send(player, new SealedPayload(pack, deeds));
		player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 0.8F);
		player.sendSystemMessage(Component.translatable("epic.mistinn.legacy.sealed", pack.size()).withStyle(ChatFormatting.GOLD));
		Mistinn.LOGGER.info("Epic pack sealed: {} pieces, {} deeds", pack.size(), deeds.size());
	}

	/**
	 * The epic's achievements in a hunter's pack, told by their game as they come into a world: recorded where the pack's
	 * gear may be taken out (the same worlds), so the epic's tab goes with its gear. Only the epic's own, and no salt.
	 */
	private static void deeds(final ServerPlayer player, final List<String> deeds) {
		if (!claimable(player)) {
			return;
		}
		int carried = 0;
		for (String id : deeds) {
			if (AchievementService.carried(player, id)) {
				carried++;
			}
		}
		if (carried > 0) {
			player.sendSystemMessage(Component.translatable("epic.mistinn.legacy.deeds", carried).withStyle(ChatFormatting.GOLD));
			Mistinn.LOGGER.info("Epic deeds carried in: {}", carried);
		}
	}

	/** Whether a piece may travel in the pack: the mod's own gear and arms, or a bow. */
	public static boolean carried(final ItemStack stack) {
		if (stack.isEmpty()) {
			return false;
		}
		if (stack.is(Items.BOW)) {
			return true;
		}
		net.minecraft.resources.Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
		return id.getNamespace().equals(Mistinn.MOD_ID) && (life.shizune.mistinn.weapon.WeaponStyle.of(stack) != null
			|| GridInventory.wornOnFace(stack) || GridInventory.rigOf(stack) != null || GridInventory.backpackOf(stack) != null || GridInventory.fitsBelt(stack)
			|| GridInventory.fitsScabbard(stack)
			|| stack.get(net.minecraft.core.component.DataComponents.EQUIPPABLE) != null);
	}

	/** Whether this world takes pieces from a pack: the hunter's own single-player story or free world. */
	public static boolean claimable(final ServerPlayer player) {
		MinecraftServer server = player.level().getServer();
		WorldMode mode = WorldMode.of(server);
		return (mode == WorldMode.STORY || mode == WorldMode.FREE) && server.isSingleplayerOwner(player.nameAndId());
	}

	/** A piece taken out of the pack: given if it may be, and the client told either way. */
	private static void claim(final ServerPlayer player, final int index, final ItemStack stack) {
		if (!player.isAlive() || !claimable(player)) {
			ServerPlayNetworking.send(player, new ClaimedPayload(index, false, "epic.mistinn.legacy.not_here"));
			return;
		}
		if (!carried(stack)) {
			ServerPlayNetworking.send(player, new ClaimedPayload(index, false, "epic.mistinn.legacy.not_gear"));
			return;
		}
		String refused = give(player, stack);
		if (!refused.isEmpty()) {
			ServerPlayNetworking.send(player, new ClaimedPayload(index, false, refused));
			return;
		}
		player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
		ServerPlayNetworking.send(player, new ClaimedPayload(index, true, ""));
	}

	/** A pack is sealed, and handed on, with nothing in it: the bag is the gift, not a second copy of what it held. */
	private static ItemStack empty(final ItemStack piece) {
		piece.remove(life.shizune.mistinn.registry.MistinnComponents.BACKPACK_CONTENTS);
		return piece;
	}

	/** Gives one piece of its kind to the hunter and writes it down; the key of why not when it cannot, or an empty string. */
	public static String give(final ServerPlayer player, final ItemStack stack) {
		String kind = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
		List<String> opened = player.getAttachedOrElse(MistinnAttachments.PACK_OPENED, List.of());
		if (opened.contains(kind)) {
			return "epic.mistinn.legacy.already";
		}
		ItemStack giving = empty(stack.copyWithCount(1));
		GridService.insert(player, giving);
		if (!giving.isEmpty() && !player.getInventory().add(giving)) {
			return "epic.mistinn.legacy.no_room";
		}
		List<String> now = new ArrayList<>(opened);
		now.add(kind);
		player.setAttached(MistinnAttachments.PACK_OPENED, List.copyOf(now));
		return "";
	}

	/** Server to client: the sealed pack, for the hunter's own game to keep. */
	public record SealedPayload(List<ItemStack> pack, List<String> deeds) implements CustomPacketPayload {
		public static final Type<SealedPayload> TYPE = new Type<>(Mistinn.id("epic_pack_sealed"));
		public static final StreamCodec<RegistryFriendlyByteBuf, SealedPayload> CODEC = StreamCodec.composite(
			ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list(32)), SealedPayload::pack, ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(64)),
			SealedPayload::deeds, SealedPayload::new);

		@Override
		public Type<SealedPayload> type() {
			return TYPE;
		}
	}

	/** Client to server: seal my pack (the guide's button). */
	public record SealPayload(boolean seal) implements CustomPacketPayload {
		public static final Type<SealPayload> TYPE = new Type<>(Mistinn.id("epic_pack_seal"));
		public static final StreamCodec<RegistryFriendlyByteBuf, SealPayload> CODEC = ByteBufCodecs.BOOL.<RegistryFriendlyByteBuf>cast()
			.map(SealPayload::new, SealPayload::seal);

		@Override
		public Type<SealPayload> type() {
			return TYPE;
		}
	}

	/** Client to server: the epic's achievements my pack carries, as I come into a world. */
	public record DeedsPayload(List<String> deeds) implements CustomPacketPayload {
		public static final Type<DeedsPayload> TYPE = new Type<>(Mistinn.id("epic_pack_deeds"));
		public static final StreamCodec<RegistryFriendlyByteBuf, DeedsPayload> CODEC = ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list(64))
			.<RegistryFriendlyByteBuf>cast().map(DeedsPayload::new, DeedsPayload::deeds);

		@Override
		public Type<DeedsPayload> type() {
			return TYPE;
		}
	}

	/** Client to server: take this piece (the pack's own index for it) out of my pack. */
	public record ClaimPayload(int index, ItemStack stack) implements CustomPacketPayload {
		public static final Type<ClaimPayload> TYPE = new Type<>(Mistinn.id("epic_pack_claim"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ClaimPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, ClaimPayload::index, ItemStack.STREAM_CODEC, ClaimPayload::stack, ClaimPayload::new);

		@Override
		public Type<ClaimPayload> type() {
			return TYPE;
		}
	}

	/** Server to client: whether the piece was given, and if not, why (a translation key). */
	public record ClaimedPayload(int index, boolean given, String why) implements CustomPacketPayload {
		public static final Type<ClaimedPayload> TYPE = new Type<>(Mistinn.id("epic_pack_claimed"));
		public static final StreamCodec<RegistryFriendlyByteBuf, ClaimedPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, ClaimedPayload::index, ByteBufCodecs.BOOL, ClaimedPayload::given, ByteBufCodecs.STRING_UTF8, ClaimedPayload::why,
			ClaimedPayload::new);

		@Override
		public Type<ClaimedPayload> type() {
			return TYPE;
		}
	}
}

package life.shizune.mistinn.edge;

import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.LostLimbs;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridRules;
import life.shizune.mistinn.grid.Placed;
import life.shizune.mistinn.grid.QuickUse;
import life.shizune.mistinn.medical.TreatmentService;
import life.shizune.mistinn.path.Floored;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.team.DownService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 磨刀: a hunter sits down cross-legged with a blunt weapon of theirs and works a whetstone along it. It is a timed use like
 * any other ({@link TreatmentService}), broken off by the same things, and by being moved from the spot as well. The weapon
 * stays where it lies until the work is done; it is only drawn in the hunter's lap.
 */
public final class Sharpening {
	/** How far the hunter may be pushed before the work is broken off, in blocks. */
	private static final double BUDGED = 0.75;

	/** Where one of the hunter's things is: a slot of the hotbar or the offhand, or, with {@code slot} below 0, a spot in the grid. */
	public record Where(int slot, QuickUse.Spot spot) {
		private static final QuickUse.Spot NOWHERE = new QuickUse.Spot(Area.POCKETS, 0, 0, 0);
		public static final StreamCodec<ByteBuf, Where> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Where::slot, QuickUse.Spot.CODEC, Where::spot, Where::new);

		public static Where slot(final int slot) {
			return new Where(slot, NOWHERE);
		}

		public static Where spot(final QuickUse.Spot spot) {
			return new Where(-1, spot);
		}

		/** What lies there now. */
		public ItemStack in(final Player player) {
			if (this.slot < 0) {
				return QuickUse.at(player, this.spot);
			}
			return this.slot < Inventory.getSelectionSize() || this.slot == Inventory.SLOT_OFFHAND ? player.getInventory().getItem(this.slot) : ItemStack.EMPTY;
		}
	}

	private record Work(Where where, ItemStack blade, Vec3 at) {
	}

	private static final Map<UUID, Work> WORK = new HashMap<>();

	private Sharpening() {
	}

	/** Every weapon about the hunter with some of its edge gone. */
	public static List<Where> worn(final Player player) {
		List<Where> worn = new ArrayList<>();
		for (int slot = 0; slot < Inventory.getSelectionSize(); slot++) {
			if (Edge.lost(player.getInventory().getItem(slot)) > 0) {
				worn.add(Where.slot(slot));
			}
		}
		if (Edge.lost(player.getOffhandItem()) > 0) {
			worn.add(Where.slot(Inventory.SLOT_OFFHAND));
		}
		GridInventory grid = player.getAttachedOrElse(MistinnAttachments.GRID, GridInventory.EMPTY);
		for (Area area : Area.values()) {
			for (Placed placed : grid.items(area)) {
				if (Edge.lost(placed.stack()) > 0) {
					worn.add(Where.spot(QuickUse.Spot.of(area, placed)));
				}
			}
		}
		return worn;
	}

	/** Why the hunter cannot sit down to it now, as a translation key, or null when they can; asked on both sides. */
	public static @Nullable String refusal(final Player player) {
		if (LostLimbs.arms(player) > 0) {
			return "message.mistinn.limb.two_hands";
		}
		return player.onGround() && (player.getPose() == Pose.STANDING || player.getPose() == Pose.CROUCHING)
			&& !player.isPassenger() && !player.isInWater() && !player.isInLava() ? null : "message.mistinn.sharpen.ground";
	}

	/** The weapon a hunter is at work on, or empty. */
	static ItemStack blade(final Player player) {
		Work work = WORK.get(player.getUUID());
		return work == null ? ItemStack.EMPTY : work.blade();
	}

	/** Whether the work can go on: the weapon where it was, and the hunter too. */
	static boolean going(final ServerPlayer player) {
		Work work = WORK.get(player.getUUID());
		if (work == null || refusal(player) != null || player.position().distanceToSqr(work.at()) > BUDGED * BUDGED) {
			return false;
		}
		ItemStack lying = work.where().in(player);
		return ItemStack.isSameItem(lying, work.blade()) && Edge.lost(lying) > 0;
	}

	/** The last stroke: the weapon is as sharp as it ever was. */
	static void finish(final ServerPlayer player) {
		Work work = WORK.remove(player.getUUID());
		if (work == null) {
			return;
		}
		ItemStack blade = work.where().in(player);
		if (work.where().slot() < 0) {
			blade = blade.copy();
			Edge.sharpen(blade);
			QuickUse.put(player, work.where().spot(), blade);
		} else {
			Edge.sharpen(blade);
		}
		player.level().playSound(null, player.getX(), player.getY(), player.getZ(), MistinnSounds.SHARPEN_FINISH, SoundSource.PLAYERS, 0.8F, 1.0F);
		player.sendSystemMessage(Component.translatable("message.mistinn.sharpen.done", blade.getHoverName()), true);
	}

	/** The hunter chose a weapon for this stone. */
	public static void request(final ServerPlayer player, final Where stone, final Where blade) {
		if (!GridRules.usesGrid(player) || !player.isAlive() || DownService.isDown(player) || Floored.bound(player) || TreatmentService.active(player)
			|| QuickUse.eating(player) || player.isUsingItem()) {
			return;
		}
		ItemStack whetstone = stone.in(player);
		ItemStack weapon = blade.in(player);
		if (!(whetstone.getItem() instanceof WhetstoneItem item) || Edge.lost(weapon) == 0) {
			return;
		}
		boolean off = stone.slot() == Inventory.SLOT_OFFHAND;
		boolean held = off || stone.slot() >= 0 && stone.slot() == player.getInventory().getSelectedSlot();
		if (!held && (stone.slot() >= 0 || !QuickUse.REACH.contains(stone.spot().area()))) {
			return;
		}
		String refusal = refusal(player);
		if (refusal != null) {
			player.sendSystemMessage(Component.translatable(refusal).withStyle(ChatFormatting.GRAY), true);
			return;
		}
		WORK.put(player.getUUID(), new Work(blade, weapon.copy(), player.position()));
		BladePayload shown = new BladePayload(player.getId(), weapon.copy());
		for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
			if (watcher != player) {
				ServerPlayNetworking.send(watcher, shown);
			}
		}
		ServerPlayNetworking.send(player, shown);
		if (held) {
			TreatmentService.start(player, off ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, whetstone, item);
		} else {
			TreatmentService.startFrom(player, stone.spot(), whetstone, item);
		}
	}

	public static void register() {
		PayloadTypeRegistry.serverboundPlay().register(ChosenPayload.TYPE, ChosenPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(BladePayload.TYPE, BladePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ChosenPayload.TYPE, (payload, context) -> request(context.player(), payload.stone(), payload.blade()));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> WORK.remove(handler.getPlayer().getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> WORK.clear());
	}

	/** The weapon chosen, and the stone it was chosen for. */
	public record ChosenPayload(Where stone, Where blade) implements CustomPacketPayload {
		public static final Type<ChosenPayload> TYPE = new Type<>(Mistinn.id("sharpen"));
		public static final StreamCodec<ByteBuf, ChosenPayload> CODEC = StreamCodec.composite(Where.CODEC, ChosenPayload::stone, Where.CODEC, ChosenPayload::blade, ChosenPayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}

	/** The weapon a hunter is about to sit down with, for whoever sees them: it may have come out of a pack nobody else can look into. */
	public record BladePayload(int entity, ItemStack blade) implements CustomPacketPayload {
		public static final Type<BladePayload> TYPE = new Type<>(Mistinn.id("sharpen_blade"));
		public static final StreamCodec<RegistryFriendlyByteBuf, BladePayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, BladePayload::entity,
			ItemStack.STREAM_CODEC, BladePayload::blade, BladePayload::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}

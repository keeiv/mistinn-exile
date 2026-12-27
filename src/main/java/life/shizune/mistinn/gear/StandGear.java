package life.shizune.mistinn.gear;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnSounds;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * 架上的裝備: what an armour stand wears beside its armour: a face piece for each half of the face, a chest rig and a backpack. They
 * go on with a click, as armour does. They come off an empty hand's click where they are: the face under the helmet, the rig from
 * in front and the pack from behind, both over the chestplate. A stand that breaks lets go of them all.
 */
public record StandGear(ItemStack mask, ItemStack mouth, ItemStack rig, ItemStack backpack) {
	public static final StandGear NONE = new StandGear(ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
	private static final Codec<StandGear> CODEC = RecordCodecBuilder.create(i -> i.group(
		ItemStack.OPTIONAL_CODEC.optionalFieldOf("mask", ItemStack.EMPTY).forGetter(StandGear::mask),
		ItemStack.OPTIONAL_CODEC.optionalFieldOf("mouth", ItemStack.EMPTY).forGetter(StandGear::mouth),
		ItemStack.OPTIONAL_CODEC.optionalFieldOf("rig", ItemStack.EMPTY).forGetter(StandGear::rig),
		ItemStack.OPTIONAL_CODEC.optionalFieldOf("backpack", ItemStack.EMPTY).forGetter(StandGear::backpack)).apply(i, StandGear::new));

	/** What is hung on a stand. Only the server knows the pieces themselves; a pack keeps to itself what is in it. */
	public static final AttachmentType<StandGear> WORN = AttachmentRegistry.<StandGear>create(Mistinn.id("stand_gear"), builder -> builder.persistent(CODEC));
	/** What of it can be seen. */
	public static final AttachmentType<Look> LOOK = Synced.of(AttachmentRegistry.<Look>create(Mistinn.id("stand_look"), builder -> builder
		.persistent(Look.CODEC)
		.syncWith(Look.STREAM_CODEC, AttachmentSyncPredicate.all())), Look.STREAM_CODEC, Synced.Reach.ALL);

	/** Up from its feet, where a stand's chest begins and where its head does, as armour is taken from it. */
	private static final double CHEST = 0.9;
	private static final double HEAD = 1.6;

	/** One place on a stand. */
	public enum Place {
		MASK, MOUTH, RIG, BACKPACK
	}

	/** What everyone sees on a stand, by the same numbers as on a hunter (-1 for nothing). */
	public record Look(int mask, int mouth, int rig, int backpack) {
		public static final Look NONE = new Look(-1, -1, -1, -1);
		static final Codec<Look> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.fieldOf("mask").forGetter(Look::mask),
			Codec.INT.fieldOf("mouth").forGetter(Look::mouth),
			Codec.INT.fieldOf("rig").forGetter(Look::rig),
			Codec.INT.fieldOf("backpack").forGetter(Look::backpack)).apply(i, Look::new));
		static final StreamCodec<ByteBuf, Look> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Look::mask, ByteBufCodecs.VAR_INT, Look::mouth,
			ByteBufCodecs.VAR_INT, Look::rig, ByteBufCodecs.VAR_INT, Look::backpack, Look::new);

		private boolean has(final Place place) {
			return switch (place) {
				case MASK -> this.mask >= 0;
				case MOUTH -> this.mouth >= 0;
				case RIG -> this.rig >= 0;
				case BACKPACK -> this.backpack >= 0;
			};
		}
	}

	public static void register() {
		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (!(entity instanceof ArmorStand stand) || hit == null || player.isSpectator()) {
				return InteractionResult.PASS;
			}
			return use(player, stand, hand, hit.getLocation().subtract(stand.position()));
		});
	}

	/** A click on a stand, on either side; {@code at} is where, from its feet. Passed on when it is not about any of this. */
	public static InteractionResult use(final Player player, final ArmorStand stand, final InteractionHand hand, final Vec3 at) {
		if (stand.isMarker() || stand.isSmall() || stand.isInvisible()) {
			return InteractionResult.PASS;
		}
		ItemStack held = player.getItemInHand(hand);
		Place place = held.isEmpty() ? pointed(stand, player, at) : placeOf(held);
		if (place == null || held.isEmpty() && hand != InteractionHand.MAIN_HAND) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer hunter) {
			return swap(hunter, stand, hand, place) ? InteractionResult.SUCCESS_SERVER : InteractionResult.FAIL;
		}
		return InteractionResult.SUCCESS;
	}

	/** Where on a stand this belongs, or null for what is not hung there this way. */
	public static @Nullable Place placeOf(final ItemStack stack) {
		if (GridInventory.backpackOf(stack) != null) {
			return Place.BACKPACK;
		}
		if (GridInventory.rigOf(stack) != null) {
			return Place.RIG;
		}
		Gear.Face face = GridInventory.faceOf(stack);
		return face == null ? null : face == Gear.Face.LOWER ? Place.MOUTH : Place.MASK;
	}

	/** What an empty hand would take from there, or null for nothing of this: the stand's armour is left to the game. */
	private static @Nullable Place pointed(final ArmorStand stand, final Player player, final Vec3 at) {
		Look look = stand.getAttachedOrElse(LOOK, Look.NONE);
		double up = at.y / stand.getScale();
		if (up >= HEAD) {
			// the helmet is over the face, and comes off first
			return stand.hasItemInSlot(EquipmentSlot.HEAD) ? null : first(look, Place.MASK, Place.MOUTH);
		}
		if (up < CHEST) {
			return null;
		}
		boolean behind = player.position().subtract(stand.position()).dot(Vec3.directionFromRotation(0.0F, stand.getYRot())) < 0.0;
		return behind ? first(look, Place.BACKPACK, Place.RIG) : first(look, Place.RIG, Place.BACKPACK);
	}

	private static @Nullable Place first(final Look look, final Place one, final Place other) {
		return look.has(one) ? one : look.has(other) ? other : null;
	}

	/** Changes what is in the hand for what is in this place, either of them perhaps nothing. */
	private static boolean swap(final ServerPlayer hunter, final ArmorStand stand, final InteractionHand hand, final Place place) {
		StandGear gear = stand.getAttachedOrElse(WORN, NONE);
		ItemStack held = hunter.getItemInHand(hand);
		if (!held.isEmpty() && (place == Place.MOUTH && GridInventory.faceOf(gear.mask) == Gear.Face.FULL
			|| place == Place.MASK && GridInventory.faceOf(held) == Gear.Face.FULL && !gear.mouth.isEmpty())) {
			hunter.sendOverlayMessage(Component.translatable("message.mistinn.stand.face"));
			return false;
		}
		ItemStack there = gear.at(place);
		if (held.getCount() > 1 && !there.isEmpty()) {
			return false;
		}
		wear(stand, gear.with(place, held.copyWithCount(Math.min(1, held.getCount()))));
		if (held.isEmpty() || held.getCount() == 1 && !(hunter.hasInfiniteMaterials() && there.isEmpty())) {
			hunter.setItemInHand(hand, there.copy());
		} else {
			held.consume(1, hunter);
		}
		SoundEvent sound = switch (place) {
			case MASK, MOUTH -> MistinnSounds.EQUIP_MASK;
			case RIG -> MistinnSounds.EQUIP_RIG;
			case BACKPACK -> MistinnSounds.EQUIP_BACKPACK;
		};
		hunter.level().playSound(null, stand.getX(), stand.getY() + 1.0, stand.getZ(), sound, SoundSource.NEUTRAL, 1.0F, 1.0F);
		GridService.applyWeight(hunter);
		return true;
	}

	/** Hangs these on a stand, and shows them. */
	public static void wear(final ArmorStand stand, final StandGear gear) {
		if (gear.empty()) {
			stand.removeAttached(WORN);
			stand.removeAttached(LOOK);
			return;
		}
		stand.setAttached(WORN, gear);
		stand.setAttached(LOOK, new Look(face(gear.mask), face(gear.mouth), MistinnItems.RIGS.indexOf(gear.rig.getItem()),
			MistinnItems.BACKPACKS.indexOf(gear.backpack.getItem())));
	}

	private static int face(final ItemStack piece) {
		if (Detector.is(piece)) {
			return Detector.WORN;
		}
		if (NightVision.is(piece)) {
			return NightVision.WORN;
		}
		return MouthPlate.is(piece) ? MouthPlate.WORN : MistinnItems.MASKS.indexOf(piece.getItem());
	}

	/** Whatever was hung on a stand falls where it stood. */
	public static void drop(final ServerLevel level, final ArmorStand stand) {
		StandGear gear = stand.removeAttached(WORN);
		stand.removeAttached(LOOK);
		if (gear != null) {
			for (Place place : Place.values()) {
				Block.popResource(level, stand.blockPosition().above(), gear.at(place));
			}
		}
	}

	private boolean empty() {
		return this.mask.isEmpty() && this.mouth.isEmpty() && this.rig.isEmpty() && this.backpack.isEmpty();
	}

	public ItemStack at(final Place place) {
		return switch (place) {
			case MASK -> this.mask;
			case MOUTH -> this.mouth;
			case RIG -> this.rig;
			case BACKPACK -> this.backpack;
		};
	}

	private StandGear with(final Place place, final ItemStack stack) {
		return new StandGear(place == Place.MASK ? stack : this.mask, place == Place.MOUTH ? stack : this.mouth, place == Place.RIG ? stack : this.rig,
			place == Place.BACKPACK ? stack : this.backpack);
	}
}

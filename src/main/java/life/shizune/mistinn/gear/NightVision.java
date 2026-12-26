package life.shizune.mistinn.gear;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.net.Synced;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnSounds;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

/**
 * 夜視儀: cheap goggles worn over the upper face, a little armour for the eyes. With an empty hand and nothing in reach
 * to use, the hunter reaches up and flicks them on, or off: while they are on the world goes dim but stays readable, and
 * every creature in sight stands out white, and every flame. They stay on as long as the hunter likes; only blows to the
 * upper face wear them.
 *
 * <p>Held a moment instead of flicked, they push the tube past its limit: the stalking mode. For {@link #STALK_TIME} the
 * hunter moves quicker and makes no sound underfoot, and no creature takes notice of them, not even close by, until
 * one is struck (and then it fights back). Every blow the hunter deals a creature lands twice as hard, and every blow a
 * creature deals them. The hunter is not hidden: they are there to be seen, only no creature thinks to look. It costs
 * the goggles {@link #STALK_COST} of their wear, and the tube needs {@link #STALK_REST} to cool after. A failing tube
 * (see {@link Wear}) holds the mode {@link #FAILING_CUT} ticks less.
 */
public final class NightVision {
	/** What the worn mask is told as while the goggles are worn and off, and while they are on (the lenses lit). */
	public static final int WORN = 65;
	public static final int WORN_LIT = 66;
	/** The face armour they give, and how many blows to the face they take. */
	public static final int ARMOR = 2;
	public static final int DURABILITY = 160;
	/** The fewest ticks between two flicks, so a held button does not flick them back and forth. */
	private static final int REST = 10;
	/** How long the stalking mode lasts, how long after it the tube must cool, and what it costs the goggles. */
	public static final int STALK_TIME = 300;
	public static final int STALK_REST = 1200;
	public static final int STALK_COST = 10;
	/** What a failing tube takes off the stalking mode. */
	public static final int FAILING_CUT = 60;
	/** How much quicker the hunter moves while stalking, and how much harder blows land both ways. */
	public static final double STALK_SPEED = 0.3;
	public static final float STALK_DAMAGE = 2.0F;
	/** How long a creature struck by a stalking hunter may still go after them. */
	public static final int PROVOKED = 200;
	private static final Identifier STALK_SPEED_ID = Mistinn.id("night_vision_stalk");

	/** Whether this hunter has them switched on (only the hunter needs to know: the others see the lit lenses). A death takes them off. */
	public static final AttachmentType<Boolean> ON = Synced.of(AttachmentRegistry.<Boolean>create(Mistinn.id("night_vision_on"), builder -> builder
		.persistent(Codec.BOOL)
		.syncWith(ByteBufCodecs.BOOL, AttachmentSyncPredicate.targetOnly())), ByteBufCodecs.BOOL, Synced.Reach.SELF);
	/** When they were last flicked (game time), not saved. */
	private static final AttachmentType<Long> FLICKED = AttachmentRegistry.<Long>create(Mistinn.id("night_vision_flicked"));
	/** When this hunter's stalking mode ends (game time); absent when they are not stalking. Not saved: it ends on leaving. */
	public static final AttachmentType<Long> STALKING = Synced.of(AttachmentRegistry.<Long>create(Mistinn.id("night_vision_stalking"), builder -> builder
		.syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.targetOnly())), ByteBufCodecs.VAR_LONG, Synced.Reach.SELF);
	/** How long this hunter's stalking mode was given (ticks), for the time left shown in their view. Not saved. */
	public static final AttachmentType<Integer> STALK_SPAN = Synced.of(AttachmentRegistry.<Integer>create(Mistinn.id("night_vision_stalk_span"), builder -> builder
		.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly())), ByteBufCodecs.VAR_INT, Synced.Reach.SELF);
	/** When the tube may be pushed again (game time). Death ends it. */
	public static final AttachmentType<Long> STALK_READY = Synced.of(AttachmentRegistry.<Long>create(Mistinn.id("night_vision_stalk_ready"), builder -> builder
		.persistent(Codec.LONG)
		.syncWith(ByteBufCodecs.VAR_LONG, AttachmentSyncPredicate.targetOnly())), ByteBufCodecs.VAR_LONG, Synced.Reach.SELF);
	/** Who is stalking now, so the server looks only at them each tick. */
	private static final Set<UUID> STALKERS = new HashSet<>();

	private NightVision() {
	}

	/**
	 * Loads the class, and with it registers its attachments, as the mod starts (a synced attachment registered only once
	 * someone has joined is never offered to that connection); the stalking mode's request and its watch.
	 */
	public static void register() {
		java.util.Objects.requireNonNull(ON);
		java.util.Objects.requireNonNull(FLICKED);
		java.util.Objects.requireNonNull(STALK_SPAN);
		PayloadTypeRegistry.serverboundPlay().register(StalkPayload.TYPE, StalkPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(StalkPayload.TYPE, (payload, context) -> stalk(context.player()));
		ServerTickEvents.END_SERVER_TICK.register(NightVision::tick);
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> STALKERS.remove(handler.getPlayer().getUUID()));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> STALKERS.clear());
	}

	public static boolean is(final ItemStack stack) {
		return stack.is(MistinnItems.NIGHT_VISION);
	}

	/**
	 * The goggles that count for this hunter: a pair in the mask's place, or else a pair lashed to the helmet
	 * ({@link life.shizune.mistinn.forge.MountedGoggles}); an empty stack for none. Either side: give the mask's place as the
	 * side knows it.
	 */
	public static ItemStack tube(final ItemStack mask, final Player player) {
		return is(mask) ? mask : life.shizune.mistinn.forge.MountedGoggles.worn(player);
	}

	/** The goggles that count for this hunter, on the server. */
	public static ItemStack tube(final ServerPlayer player) {
		return tube(GridService.get(player).mask(), player);
	}

	/** Whether this hunter has goggles to use, in the mask's place or on the helmet. */
	public static boolean has(final ServerPlayer player) {
		return !tube(player).isEmpty();
	}

	/** Puts the goggles that count back where they are worn, as they now are (empty: worn through). */
	public static void setTube(final ServerPlayer player, final ItemStack goggles) {
		GridInventory inv = GridService.get(player);
		if (is(inv.mask())) {
			GridService.set(player, inv.withMask(goggles.isEmpty() ? ItemStack.EMPTY : goggles));
		} else {
			life.shizune.mistinn.forge.MountedGoggles.set(player, goggles);
		}
	}

	/**
	 * How worn the tube is, by the wear the goggles have left. Each step keeps the faults of those before it: past three
	 * quarters the view is sound; then faint snow comes now and then; under half the scan lines break and the view
	 * flickers; under a quarter the range finder is gone; under a tenth the picture will not hold, the tube crackles and
	 * the stalking mode runs {@link #FAILING_CUT} ticks short.
	 */
	public enum Wear {
		SOUND, SNOW, SCANLINES, NO_RANGE, FAILING;

		/** Whether this wear has all the faults of {@code other}. */
		public boolean atLeast(final Wear other) {
			return this.ordinal() >= other.ordinal();
		}
	}

	/** What wear the tube is at, for these goggles (read as they are, before a push into the stalking mode). */
	public static Wear wear(final ItemStack goggles) {
		int max = goggles.getMaxDamage();
		if (max <= 0) {
			return Wear.SOUND;
		}
		return wear((max - goggles.getDamageValue()) / (float) max);
	}

	/** What wear the tube is at, with this share of the wear left (1 new, 0 spent). */
	public static Wear wear(final float left) {
		if (left >= 0.75F) {
			return Wear.SOUND;
		}
		if (left >= 0.5F) {
			return Wear.SNOW;
		}
		if (left >= 0.25F) {
			return Wear.SCANLINES;
		}
		return left >= 0.10F ? Wear.NO_RANGE : Wear.FAILING;
	}

	/** How long the stalking mode lasts with these goggles: a failing tube gives out sooner. */
	public static int stalkTime(final ItemStack goggles) {
		return wear(goggles) == Wear.FAILING ? STALK_TIME - FAILING_CUT : STALK_TIME;
	}

	/**
	 * The tube takes {@code wear} of glare (a flare burning in sight, the flash of a shot): worn through, it bursts on the
	 * hunter's face as it does under a blow.
	 */
	public static void strain(final ServerPlayer player, final int wear) {
		ItemStack goggles = tube(player).copy();
		if (goggles.isEmpty()) {
			return;
		}
		goggles.hurtAndBreak(wear, player.level(), player, item -> {
		});
		setTube(player, goggles);
		if (goggles.isEmpty()) {
			FlashBlind.burst(player);
		}
	}

	/** Whether this hunter wears them, switched on. */
	public static boolean on(final Player player) {
		return player.getAttachedOrElse(ON, false);
	}

	/** Whether this hunter is in the stalking mode now (on either side: their own client is told). */
	public static boolean stalking(final Player player) {
		Long until = player.getAttached(STALKING);
		return until != null && player.level().getGameTime() < until;
	}

	/** Whether they are worn by someone with a hand to raise to them: not one down, floored or held in a finisher. */
	private static boolean able(final ServerPlayer player) {
		return player.isAlive() && !player.isSpectator() && has(player) && !life.shizune.mistinn.path.Floored.bound(player);
	}

	/** The hunter touched them: on if they were off, off if they were on. Returns whether they flicked. */
	public static boolean flick(final ServerPlayer player) {
		if (!able(player)) {
			return false;
		}
		long now = player.level().getGameTime();
		if (now - player.getAttachedOrElse(FLICKED, Long.MIN_VALUE / 2) < REST) {
			return false;
		}
		player.setAttached(FLICKED, now);
		boolean on = !on(player);
		if (on) {
			player.setAttached(ON, true);
		} else {
			player.removeAttached(ON);
		}
		GridService.showWorn(player, GridService.get(player));
		reach(player);
		sound(player, on ? MistinnSounds.NIGHT_VISION_ON : MistinnSounds.NIGHT_VISION_OFF);
		return true;
	}

	/**
	 * The hunter held them: the stalking mode, if the goggles are worn, the tube has cooled and they have the wear left to
	 * give. Returns whether it began.
	 */
	public static boolean stalk(final ServerPlayer player) {
		if (!able(player) || stalking(player)) {
			return false;
		}
		long now = player.level().getGameTime();
		long ready = player.getAttachedOrElse(STALK_READY, 0L);
		if (now < ready) {
			player.sendOverlayMessage(Component.translatable("message.mistinn.night_vision.stalk_resting", (ready - now + 19) / 20).withStyle(ChatFormatting.GRAY));
			return false;
		}
		ItemStack goggles = tube(player).copy();
		int time = stalkTime(goggles);
		if (goggles.getMaxDamage() - goggles.getDamageValue() <= STALK_COST) {
			player.sendOverlayMessage(Component.translatable("message.mistinn.night_vision.stalk_worn").withStyle(ChatFormatting.GRAY));
			return false;
		}
		goggles.hurtAndBreak(STALK_COST, player.level(), player, item -> {
		});
		setTube(player, goggles);
		player.setAttached(STALK_SPAN, time);
		player.setAttached(STALKING, now + time);
		player.setAttached(STALK_READY, now + time + STALK_REST);
		STALKERS.add(player.getUUID());
		AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed != null && !speed.hasModifier(STALK_SPEED_ID)) {
			speed.addTransientModifier(new AttributeModifier(STALK_SPEED_ID, STALK_SPEED, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
		}
		// whatever was after the hunter loses them, unless the hunter has just struck it
		AABB round = player.getBoundingBox().inflate(48.0);
		for (Mob mob : player.level().getEntitiesOfClass(Mob.class, round, mob -> mob.getTarget() == player)) {
			if (!provoked(mob, player) && !sees(mob)) {
				mob.setTarget(null);
			}
		}
		GridService.showWorn(player, GridService.get(player));
		reach(player);
		sound(player, MistinnSounds.NIGHT_VISION_STALK);
		return true;
	}

	/** The stalking mode ends: the time is up, the goggles came off or broke, or the hunter fell. */
	public static void endStalk(final ServerPlayer player) {
		STALKERS.remove(player.getUUID());
		boolean was = player.hasAttached(STALKING);
		player.removeAttached(STALKING);
		player.removeAttached(STALK_SPAN);
		AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
		if (speed != null) {
			speed.removeModifier(STALK_SPEED_ID);
		}
		if (was && player.isAlive()) {
			GridService.showWorn(player, GridService.get(player));
			sound(player, MistinnSounds.NIGHT_VISION_STALK_END);
		}
	}

	private static void tick(final MinecraftServer server) {
		if (STALKERS.isEmpty()) {
			return;
		}
		for (UUID id : Set.copyOf(STALKERS)) {
			ServerPlayer player = server.getPlayerList().getPlayer(id);
			if (player == null) {
				STALKERS.remove(id);
				continue;
			}
			if (!stalking(player) || !player.isAlive() || !has(player)) {
				endStalk(player);
			}
		}
	}

	/**
	 * Whether a creature may set its sights on this hunter: always, unless they are stalking; then only one they have just
	 * struck, or one too great to be slipped past (a keeper, the crown elder, the wither, the dragon).
	 */
	public static boolean noticed(final Mob mob, final LivingEntity target) {
		if (!(target instanceof Player player) || !stalking(player) || !(mob instanceof Enemy)) {
			return true;
		}
		return provoked(mob, player) || sees(mob);
	}

	/** Whether the hunter has struck this creature lately. */
	private static boolean provoked(final Mob mob, final Player player) {
		return mob.getLastHurtByMob() == player && mob.tickCount - mob.getLastHurtByMobTimestamp() < PROVOKED;
	}

	/** The great ones are not slipped past. */
	private static boolean sees(final Mob mob) {
		return mob instanceof life.shizune.mistinn.keeper.Keeper || mob instanceof life.shizune.mistinn.terra.CrystalElder
			|| mob instanceof life.shizune.mistinn.hunt.GreatBeast
			|| mob instanceof net.minecraft.world.entity.boss.wither.WitherBoss || mob instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon;
	}

	/**
	 * What the worn mask is told as for goggles in the mask's place (or on the helmet, with the mask's place empty);
	 * switched off (and forgotten) once there are none.
	 */
	public static int worn(final ServerPlayer player, final ItemStack mask) {
		if (tube(mask, player).isEmpty()) {
			if (on(player)) {
				player.removeAttached(ON);
			}
			return -1;
		}
		return on(player) || stalking(player) ? WORN_LIT : WORN;
	}

	/** The hand comes up to them, seen by all. */
	private static void reach(final ServerPlayer player) {
		Detector.ReachPayload reach = new Detector.ReachPayload(player.getId());
		ServerPlayNetworking.send(player, reach);
		for (ServerPlayer watcher : PlayerLookup.tracking(player)) {
			if (watcher != player) {
				ServerPlayNetworking.send(watcher, reach);
			}
		}
	}

	/** The switch and the tube, heard nearby. */
	private static void sound(final ServerPlayer player, final SoundEvent sound) {
		player.level().playSound(null, player.getX(), player.getEyeY(), player.getZ(), sound, SoundSource.PLAYERS, 0.8F,
			0.97F + player.getRandom().nextFloat() * 0.06F);
	}

	/** The hunter held the goggles (an empty hand, nothing in reach) long enough to push them into the stalking mode. */
	public record StalkPayload() implements CustomPacketPayload {
		public static final Type<StalkPayload> TYPE = new Type<>(Mistinn.id("night_vision_stalk"));
		public static final StreamCodec<ByteBuf, StalkPayload> CODEC = StreamCodec.unit(new StalkPayload());

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}

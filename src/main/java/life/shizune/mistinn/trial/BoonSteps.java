package life.shizune.mistinn.trial;

import io.netty.buffer.ByteBuf;
import java.util.Map;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.fix.Fleeting;
import life.shizune.mistinn.path.Floored;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.ParryService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/** What the challenges' skills do for a hunter's footing, breath and load. */
public final class BoonSteps {
	/** 不換氣: the most a hunter waits for their breath, and with none left. */
	private static final int BREATH_WAIT = 4;
	private static final int SPENT_WAIT = 10;
	/** 閒步: how much quicker a walk is, and breath with it. */
	public static final double STROLL = 0.15;
	public static final float STROLL_BREATH = 1.5F;
	/** 認路: what is added to a step to make it a whole block, and what running costs. */
	private static final double STEP = 0.45;
	public static final float ROAD_COST = 0.5F;
	/** 霧裡行: from how far it sees them. */
	public static final double SIGHT = 0.5;
	/** 輕裝上路: what a pack weighs. */
	public static final double PACK = 0.6;
	/** 再一步: what the second jump costs, and how high it goes against the first. */
	public static final float JUMP_COST = 12.0F;
	public static final double JUMP = 1.1;
	/** 四面: how many ticks more a guard turns a blow aside. */
	public static final int ALL_ROUND = 2;

	private static final Identifier STROLL_ID = Mistinn.id("boon_stroll");
	private static final Identifier STEP_ID = Mistinn.id("boon_step");
	private static final Identifier STAND_ID = Mistinn.id("boon_stand");
	/** How often the ground about a hunter is looked at for 貼身. */
	private static final int LOOK = 4;
	/** Whoever has used their second jump and not come down yet. */
	private static final Map<UUID, Boolean> LEAPT = Fleeting.byHunter();

	private BoonSteps() {
	}

	static void register() {
		PayloadTypeRegistry.serverboundPlay().register(LeapPayload.TYPE, LeapPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(LeapPayload.TYPE, (payload, context) -> leap(context.player()));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			for (ServerPlayer hunter : server.getPlayerList().getPlayers()) {
				modify(hunter, Attributes.MOVEMENT_SPEED, STROLL_ID, Boons.has(hunter, Boon.STROLL) && !hunter.isSprinting() ? STROLL : 0.0,
					AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
				if (server.getTickCount() % LOOK == 0) {
					modify(hunter, Attributes.KNOCKBACK_RESISTANCE, STAND_ID, Boons.has(hunter, Boon.INSIDE) && near(hunter) ? 1.0 : 0.0, AttributeModifier.Operation.ADD_VALUE);
				}
				if (hunter.onGround() || hunter.isInWater() || hunter.onClimbable()) {
					LEAPT.remove(hunter.getUUID());
				}
			}
		});
	}

	private static boolean near(final ServerPlayer hunter) {
		return !hunter.level().getEntitiesOfClass(LivingEntity.class, hunter.getBoundingBox().inflate(BoonGuards.CLOSE + 4.0),
			each -> each != hunter && each.isAlive() && ParryService.great(each) && BoonGuards.close(hunter, each)).isEmpty();
	}

	/** Brings what does not change from moment to moment into line with what is in use. */
	static void fit(final ServerPlayer hunter) {
		modify(hunter, Attributes.STEP_HEIGHT, STEP_ID, Boons.has(hunter, Boon.KNOW_THE_ROAD) ? STEP : 0.0, AttributeModifier.Operation.ADD_VALUE);
	}

	private static void modify(final ServerPlayer hunter, final Holder<Attribute> attribute, final Identifier id, final double amount, final AttributeModifier.Operation how) {
		AttributeInstance instance = hunter.getAttribute(attribute);
		if (instance == null) {
			return;
		}
		AttributeModifier now = instance.getModifier(id);
		if (amount == 0.0) {
			if (now != null) {
				instance.removeModifier(id);
			}
		} else if (now == null || now.amount() != amount) {
			instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, how));
		}
	}

	// ── Breath and load ───────────────────────────────────────────

	/** 不換氣: the wait before breath comes back. */
	public static int breathDelay(final Player player, final int ticks, final boolean spent) {
		return Boons.has(player, Boon.NO_PAUSE) ? Math.min(ticks, spent ? SPENT_WAIT : BREATH_WAIT) : ticks;
	}

	/** 閒步: breath back each tick, for one who is not running. */
	public static float breath(final Player player, final float rate) {
		return Boons.has(player, Boon.STROLL) && !player.isSprinting() ? rate * STROLL_BREATH : rate;
	}

	/** 認路: a tick of running. */
	public static float sprintCost(final Player player, final float cost) {
		return Boons.has(player, Boon.KNOW_THE_ROAD) ? cost * ROAD_COST : cost;
	}

	/** 輕裝上路: what a pack takes off the hunter's pace. */
	public static double weight(final Player player, final double weight) {
		return Boons.has(player, Boon.LIGHT_PACK) ? weight * PACK : weight;
	}

	/** 輕裝上路: steps of searching this tick, half again as many. */
	public static int search(final Player player, final int steps, final long now) {
		return Boons.has(player, Boon.LIGHT_PACK) && now % 2L == 0L ? steps * 2 : steps;
	}

	/** 霧裡行: how far off a creature sees the hunter at night, of what it would. */
	public static double sight(final Player hunter) {
		return Boons.has(hunter, Boon.FOG_SENSE) && hunter.level().isDarkOutside() ? SIGHT : 1.0;
	}

	// ── 再一步 ─────────────────────────────────────────────────────

	/** Whether nothing but air is under and about a hunter who has their body to themselves: asked on both sides. */
	public static boolean inAir(final Player player) {
		return StaminaService.applies(player) && !player.isDeadOrDying() && !player.onGround() && !player.isInWater() && !player.isInLava() && !player.onClimbable()
			&& !player.isPassenger() && !player.isFallFlying() && !Floored.bound(player);
	}

	/** Whether this hunter could jump again where they are, if they have not already. Whoever wears wings opens them instead. */
	public static boolean leaps(final Player player) {
		return Boons.has(player, Boon.ONE_MORE_STEP) && inAir(player) && !player.getItemBySlot(EquipmentSlot.CHEST).has(DataComponents.GLIDER)
			&& StaminaService.has(player, JUMP_COST);
	}

	/** The client jumped again; the server charges it, once until they land, and counts the fall from here. */
	private static void leap(final ServerPlayer hunter) {
		if (!leaps(hunter) || LEAPT.put(hunter.getUUID(), true) != null) {
			return;
		}
		StaminaService.spend(hunter, JUMP_COST);
		hunter.resetFallDistance();
		hunter.level().sendParticles(ParticleTypes.CLOUD, hunter.getX(), hunter.getY(), hunter.getZ(), 8, 0.25, 0.02, 0.25, 0.02);
		hunter.level().playSound(hunter, hunter.getX(), hunter.getY(), hunter.getZ(), SoundEvents.WIND_CHARGE_THROW, SoundSource.PLAYERS, 0.4F, 1.6F);
	}

	/** The client has jumped with nothing underfoot. */
	public record LeapPayload() implements CustomPacketPayload {
		public static final Type<LeapPayload> TYPE = new Type<>(Mistinn.id("leap"));
		public static final StreamCodec<ByteBuf, LeapPayload> CODEC = StreamCodec.unit(new LeapPayload());

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return TYPE;
		}
	}
}

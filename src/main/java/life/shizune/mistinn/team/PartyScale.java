package life.shizune.mistinn.team;

import com.mojang.serialization.Codec;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.keeper.Keeper;
import life.shizune.mistinn.mixin.RangedAttributeAccessor;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.rift.RiftChild;
import life.shizune.mistinn.rift.RiftHerald;
import life.shizune.mistinn.story.WorldMode;
import life.shizune.mistinn.terra.CrystalElder;
import life.shizune.mistinn.terra.CrystalLizard;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Scales bosses, hostile packs and nightly events for parties of up to six hunters. Solo play stays
 * untouched (every multiplier is one); each extra hunter adds health and poise rather than raw
 * damage, so fights stay readable without turning into one-shot blows. The Rust Apostle (3412) is
 * never scaled here.
 */
public final class PartyScale {
	/** Extra max-health share added per additional hunter for each boss class and for ordinary foes. */
	public static final double KEEPER_HP = 0.70;
	public static final double ELDER_HP = 0.75;
	public static final double HERALD_HP = 0.65;
	public static final double BEAST_HP = 0.65;
	public static final double FOE_HP = 0.20;
	/** The most health a creature may have. The game stops at 1024, and an elder that six hunters have come for has well over ten thousand. */
	public static final double CEILING = 32768.0;
	/** Extra poise share per additional hunter on a lighthouse keeper (slower than health). */
	public static final float KEEPER_POISE = 0.35F;
	/** How far out hunters count towards an ordinary creature's party size on load. */
	private static final double FOE_RANGE = 64.0;
	private static final Identifier HEALTH_ID = Mistinn.id("party_health");

	/** Party size locked onto a creature once engaged or loaded (1 when solo). */
	public static final AttachmentType<Integer> HUNTERS = AttachmentRegistry.<Integer>create(Mistinn.id("party_scale"), builder -> builder
		.persistent(Codec.INT));

	private PartyScale() {
	}

	public static void register() {
		if (Attributes.MAX_HEALTH.value() instanceof RangedAttribute health && health.getMaxValue() < CEILING) {
			((RangedAttributeAccessor) health).mistinn$setMaxValue(CEILING);
		}
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (!(entity instanceof Mob mob) || mob instanceof RustApostle || !(mob instanceof Enemy) || CrystalLizard.companion(mob)) {
				return;
			}
			if (mob instanceof Keeper || mob instanceof CrystalElder || mob instanceof RiftHerald || mob instanceof RiftChild || mob instanceof GreatBeast
				|| mob instanceof WitherBoss || mob instanceof EnderDragon) {
				reapplyBoss(mob);
				return;
			}
			if (WorldMode.of(level.getServer()).drill()) {
				return;
			}
			if (mob.hasAttached(HUNTERS)) {
				applyHealth(mob, mob.getAttachedOrElse(HUNTERS, 1), FOE_HP, false);
				return;
			}
			int count = nearby(level, mob.position(), FOE_RANGE);
			if (count > 1) {
				mob.setAttached(HUNTERS, count);
				applyHealth(mob, count, FOE_HP, true);
			}
		});
		ServerPlayerEvents.JOIN.register(player -> announce(player.level().getServer(), player.level().getServer().getPlayerCount(), null));
		ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
			int left = Math.max(0, server.getPlayerCount() - 1);
			if (left >= 1 && server.getPlayerCount() >= 2) {
				announce(server, left, handler.getPlayer());
			}
		});
	}

	/** Alive hunters in survival or adventure mode within {@code range} of {@code at}, clamped to [1, 6]. */
	public static int nearby(final ServerLevel level, final Vec3 at, final double range) {
		double rangeSq = range * range;
		int count = 0;
		for (ServerPlayer player : level.players()) {
			if (player.isAlive() && !player.isSpectator() && !player.isCreative() && player.position().distanceToSqr(at) <= rangeSq) {
				count++;
			}
		}
		return Math.max(1, Math.min(TeamService.MAX_HUNTERS, count));
	}

	/**
	 * Locks the party size onto a boss when it first engages a hunter, scaling max health. The lock only grows:
	 * looked at again once a second, hunters who come up after the first blow are counted (the boss keeps the share
	 * of its health it had), and a party that thins, or sends one hunter ahead to start the fight, gets no lighter one.
	 */
	public static int engage(final Mob boss, final ServerLevel level, final double range, final double hpPerExtra) {
		if (boss instanceof RustApostle || WorldMode.of(level.getServer()).drill()) {
			return 1;
		}
		boolean first = !boss.hasAttached(HUNTERS);
		int held = first ? 0 : locked(boss);
		if (!first && boss.tickCount % 20 != 0) {
			return held;
		}
		int count = nearby(level, boss.position(), range);
		if (count <= held) {
			return held;
		}
		lock(boss, count, hpPerExtra);
		return count;
	}

	/** A great beast awake and after a quarry grows for the whole party hunting it, not for who was about when it came. */
	public static void hunted(final GreatBeast beast, final ServerLevel level, final @Nullable LivingEntity quarry) {
		if (quarry != null) {
			engage(beast, level, FOE_RANGE, BEAST_HP);
		}
	}

	/** Sets the party size a creature is scaled for, its health kept at the share it had (for {@link #engage} and tests). */
	public static void lock(final Mob mob, final int hunters, final double hpPerExtra) {
		int count = Math.max(1, Math.min(TeamService.MAX_HUNTERS, hunters));
		mob.setAttached(HUNTERS, count);
		applyHealth(mob, count, hpPerExtra, true);
	}

	/** Party size locked onto this creature (1 when solo or not yet engaged). */
	public static int locked(final Mob mob) {
		return Math.max(1, Math.min(TeamService.MAX_HUNTERS, mob.getAttachedOrElse(HUNTERS, 1)));
	}

	/** Heavy blows needed to break a keeper's poise for {@code hunters} fighting it. */
	public static int poise(final int base, final int hunters) {
		int extra = Math.max(0, hunters - 1);
		return extra == 0 ? base : base + Math.round(base * KEEPER_POISE * extra);
	}

	/** Recovery tempo multiplier for a keeper facing a large party (four or more hunters). */
	public static float recoverScale(final int hunters) {
		return hunters >= 4 ? 1.1F : 1.0F;
	}

	/** Extra drakes called by a Crystal Elder when bloodied, capped at four. */
	public static int elderDrakes(final int hunters) {
		return Math.min(4, 2 + Math.max(0, hunters - 1) / 2);
	}

	/** Fog-tide nearby hostile crowd cap, widened smoothly for grouped hunters. */
	public static int tideCrowd(final int base, final int hunters) {
		return Math.min(40, base + Math.max(0, hunters - 1) * 4);
	}

	private static void reapplyBoss(final Mob mob) {
		if (!mob.hasAttached(HUNTERS)) {
			return;
		}
		int count = locked(mob);
		if (count <= 1) {
			return;
		}
		double share = mob instanceof Keeper ? KEEPER_HP : mob instanceof CrystalElder ? ELDER_HP : mob instanceof GreatBeast ? BEAST_HP : HERALD_HP;
		applyHealth(mob, count, share, false);
	}

	private static void applyHealth(final Mob mob, final int hunters, final double hpPerExtra, final boolean healUp) {
		if (hunters <= 1) {
			return;
		}
		AttributeInstance maxHealth = mob.getAttribute(Attributes.MAX_HEALTH);
		if (maxHealth == null) {
			return;
		}
		float ratio = mob.getMaxHealth() > 0.0F ? mob.getHealth() / mob.getMaxHealth() : 1.0F;
		double bonus = hpPerExtra * (hunters - 1);
		// saved with the creature: its health is read back after its attributes, and would be cut to the unscaled most otherwise
		maxHealth.addOrReplacePermanentModifier(new AttributeModifier(HEALTH_ID, bonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		if (healUp) {
			mob.setHealth(Math.max(1.0F, mob.getMaxHealth() * ratio));
		}
	}

	private static void announce(final MinecraftServer server, final int hunters, final ServerPlayer leaving) {
		if (WorldMode.of(server).drill() || hunters <= 0) {
			return;
		}
		if (hunters == 1 && leaving == null) {
			return;
		}
		Component line = hunters >= 2
			? Component.translatable("message.mistinn.party.scale", Math.min(TeamService.MAX_HUNTERS, hunters)).withStyle(ChatFormatting.GRAY)
			: Component.translatable("message.mistinn.party.solo").withStyle(ChatFormatting.GRAY);
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player != leaving) {
				player.sendSystemMessage(line);
			}
		}
	}
}

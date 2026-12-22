package life.shizune.mistinn.enemy;

import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.hardship.Hardship;
import life.shizune.mistinn.net.Latency;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * 掙脫: in the first moment of a finisher, a hunter with a weapon in hand, an arm to use it and the breath for it can
 * strike the creature off with the guard key. It works once for each time their legs are lost: whoever does not use what
 * it buys them to mend a leg or get away is not let go a second time. An archer's aimed shot is not a hold, and has no way out of it.
 */
public final class BreakFree {
	/** How long after the creature takes hold the hunter can still throw it off; in a Rust Anchor world, less. */
	public static final int WINDOW = 16;
	public static final int WINDOW_RUST_ANCHOR = 11;
	public static final float COST = 25.0F;
	/** How long the creature reels, and how long before any other may take hold. */
	public static final int REEL = 40;
	public static final int RESPITE = 160;

	/** Spent until a leg is back. Only for this session, and gone with death, when both legs are whole again. */
	private static final AttachmentType<Boolean> SPENT = AttachmentRegistry.<Boolean>create(Mistinn.id("break_free_spent"));

	private BreakFree() {
	}

	/** Whether this hunter could throw off a creature taking hold of them now. */
	public static boolean able(final ServerPlayer player) {
		Body body = BodyService.get(player);
		return !player.getAttachedOrElse(SPENT, false) && WeaponStyle.of(player.getMainHandItem()) != null
			&& !(body.destroyed(BodyPart.LEFT_ARM) && body.destroyed(BodyPart.RIGHT_ARM)) && StaminaService.has(player, COST);
	}

	/** A finisher has just begun: whoever can still throw it off is told the key. */
	static void seized(final ServerPlayer player, final ExecutionMove move) {
		if (!move.ranged() && able(player)) {
			player.sendOverlayMessage(Component.translatable("message.mistinn.break_free", Component.keybind("key.mistinn.parry")).withStyle(ChatFormatting.RED));
		}
	}

	/** The guard key, pressed in a creature's hold: returns whether the hunter threw it off. */
	public static boolean attempt(final ServerPlayer player) {
		ExecutionService.Sequence held = player.getAttached(ExecutionService.SEQUENCE);
		if (held == null || held.striker() || held.completed() || held.finisher().ranged() || !able(player)) {
			return false;
		}
		ServerLevel level = player.level();
		int window = (Hardship.rustAnchor(player) ? WINDOW_RUST_ANCHOR : WINDOW) + Latency.grace(player);
		if (level.getGameTime() - held.start() > window || !(level.getEntity(held.counterpart()) instanceof Mob mob)) {
			return false;
		}
		StaminaService.spend(player, COST);
		player.setAttached(SPENT, true);
		ExecutionService.release(player);
		ExecutionService.respite(player, RESPITE);
		Vec3 away = mob.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
		away = away.lengthSqr() < 1.0E-6 ? player.getLookAngle().multiply(1.0, 0.0, 1.0) : away.normalize();
		WindupService.interrupt(mob);
		StaggerService.stagger(mob, REEL, away);
		HeavyService.shove(mob, -away.x, -away.z, 0.7);
		level.playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 1.0F, 0.8F);
		level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.0F, 0.8F);
		player.sendOverlayMessage(Component.translatable("message.mistinn.break_free.done").withStyle(ChatFormatting.GRAY));
		return true;
	}

	/** A hunter with a leg under them again can throw off the next one. */
	static void tick(final ServerPlayer player) {
		if (player.hasAttached(SPENT) && !ExecutionService.downed(BodyService.get(player))) {
			player.removeAttached(SPENT);
		}
	}
}

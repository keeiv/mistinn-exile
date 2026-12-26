package life.shizune.mistinn.gear;

import life.shizune.mistinn.body.Body;
import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.enemy.ExecutionService;
import life.shizune.mistinn.registry.HuntItems;
import life.shizune.mistinn.team.DownService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/**
 * 予願護甲 on a body of six parts. The armour points on a piece say little there: they answer only for the part right
 * under it, the harder the blow the less of it they stop, and nothing at all is worn on the arms or, but for a mask, on
 * the face. These pieces reach past that. The helmet minds the whole head and the face with it, the chestplate the arms
 * as well as the torso, the leggings and the boots half of each leg; and where they reach, what armour let through is
 * cut again and opens fewer wounds. With all four on, no one blow takes more than a small piece of anything, and what
 * it took comes back by itself.
 */
public final class WishArmor {
	/** What is let through where it is covered whole. */
	private static final float THROUGH = 0.25F;
	/** With all four on, the most one blow takes, in part health: a whole part is ten such blows. */
	public static final float MOST = 8.0F;
	/** With all four on, what each living part gets back a second. */
	public static final float MENDS = 0.5F;
	/** Each place, in the order the set is kept in. */
	private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private WishArmor() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(WishArmor::tick);
	}

	private static boolean has(final Player player, final int piece) {
		return player.getItemBySlot(SLOTS[piece]).is(HuntItems.MELLOW_WISH_ARMOR.get(piece));
	}

	/** Whether all four are worn. */
	public static boolean whole(final Player player) {
		return has(player, 0) && has(player, 1) && has(player, 2) && has(player, 3);
	}

	/** How much of a part is covered: 0 to 1. */
	private static float covered(final Player player, final BodyPart part) {
		if (part == BodyPart.HEAD) {
			return has(player, 0) ? 1.0F : 0.0F;
		}
		if (part.isLeg()) {
			return (has(player, 2) ? 0.5F : 0.0F) + (has(player, 3) ? 0.5F : 0.0F);
		}
		return has(player, 1) ? 1.0F : 0.0F;
	}

	/** How much of where a blow landed is covered: over several parts, the mean of them. */
	private static float covered(final Player player, final BodyService.Hit hit) {
		if (hit.whole()) {
			float sum = 0.0F;
			for (BodyPart part : BodyPart.values()) {
				sum += covered(player, part);
			}
			return sum / BodyPart.values().length;
		}
		@Nullable BodyPart part = hit.part();
		return covered(player, hit.legs() ? BodyPart.LEFT_LEG : part == null ? BodyPart.TORSO : part);
	}

	/**
	 * What of a blow is left once these have met it, after everything else that makes it harder or softer. Nothing worn
	 * helps against hunger, want of air, the void, or a finisher's last blow.
	 */
	public static float met(final ServerPlayer player, final DamageSource source, final BodyService.Hit hit, final float damage) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypes.STARVE) || source.is(DamageTypes.DROWN)
			|| ExecutionService.wasExecuted(source)) {
			return damage;
		}
		float left = damage * (1.0F - (1.0F - THROUGH) * covered(player, hit));
		return whole(player) ? Math.min(left, MOST / BodyService.DAMAGE_SCALE) : left;
	}

	/** How often a blow opens a wound or breaks a bone on this part, times: never where it is covered whole. */
	public static float wounds(final Player player, final BodyPart part) {
		return 1.0F - covered(player, part);
	}

	/** Once a second, what is hurt mends a little; a part that is gone, or losing blood, does not. */
	private static void tick(final MinecraftServer server) {
		if (server.getTickCount() % 20 != 0) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!whole(player) || !BodyService.applies(player) || player.isDeadOrDying() || DownService.isDown(player)) {
				continue;
			}
			Body body = BodyService.get(player);
			Body mended = body;
			float most = BodyService.max(player);
			for (BodyPart part : BodyPart.values()) {
				float value = body.get(part);
				if (value > 0.0F && value < most && !WoundService.drains(player, part)) {
					mended = mended.with(part, Math.min(most, value + MENDS));
				}
			}
			if (!mended.equals(body)) {
				BodyService.set(player, mended);
			}
		}
	}
}

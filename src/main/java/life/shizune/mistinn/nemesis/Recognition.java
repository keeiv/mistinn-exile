package life.shizune.mistinn.nemesis;

import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.gear.NightVision;
import life.shizune.mistinn.team.DownService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * A nemesis knows its hunter. It makes them out from further off than its kind would, and with them in plain sight it
 * leaves whoever else it was after. Out of its sight, down, or stalking behind their goggles they are as hidden from it
 * as from any other.
 */
public final class Recognition {
	/** How much further off it makes a hunter out, of its kind's own reach. */
	public static final double FURTHER = 0.5;
	/** How often it looks, and how long it keeps quiet after roaring at them, in ticks. */
	private static final int EVERY = 20;
	private static final int QUIET = 1200;

	private static final Map<Mob, Long> ROARED = new WeakHashMap<>();

	private Recognition() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % EVERY == 7) {
				server.getPlayerList().getPlayers().forEach(hunter -> look(server, hunter));
			}
		});
	}

	private static void look(final MinecraftServer server, final ServerPlayer hunter) {
		NemesisService.Foe foe = NemesisService.of(server, hunter.getUUID());
		if (foe != null && hunter.level().getEntity(foe.creature()) instanceof Mob mob) {
			look(mob, hunter);
		}
	}

	/** It looks about for its hunter, and sets on them if they are there to be seen. Returns whether it is after them. */
	public static boolean look(final Mob mob, final ServerPlayer hunter) {
		if (mob.getTarget() == hunter) {
			return true;
		}
		double reach = mob.getAttributeValue(Attributes.FOLLOW_RANGE);
		if (!mob.isAlive() || mob.isNoAi() || hunter.isCreative() || hunter.isSpectator() || !hunter.isAlive() || DownService.isDown(hunter) || NightVision.stalking(hunter)
			|| mob.distanceToSqr(hunter) > reach * reach || !mob.canAttack(hunter) || !mob.getSensing().hasLineOfSight(hunter)) {
			return false;
		}
		mob.setTarget(hunter);
		long now = mob.level().getGameTime();
		if (mob.getTarget() == hunter && now - ROARED.getOrDefault(mob, -(long) QUIET) >= QUIET) {
			ROARED.put(mob, now);
			mob.level().playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 0.9F, 1.2F);
		}
		return mob.getTarget() == hunter;
	}

	/** It has learnt their look: its eyes are for them from now on. */
	static void learn(final Mob mob) {
		AttributeInstance range = mob.getAttribute(Attributes.FOLLOW_RANGE);
		if (range != null) {
			range.addOrReplacePermanentModifier(new AttributeModifier(Mistinn.id("nemesis_range"), FURTHER, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		}
	}
}

package life.shizune.mistinn.client.team;

import com.mojang.blaze3d.platform.InputConstants;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.skytow.SkytowClient;
import life.shizune.mistinn.skytow.SkytowService;
import life.shizune.mistinn.team.DownService;
import life.shizune.mistinn.team.RescueHands;
import life.shizune.mistinn.team.RescueService;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The rescuer's side: the downed teammate within reach, F held to bring them back where they lie,
 * H to start or stop dragging them. While someone can be rescued, F does not also swap the hands.
 */
public final class RescueClient {
	private static KeyMapping rescue;
	private static KeyMapping drag;
	/** Whom F is held for now, or -1. */
	private static int holding = -1;
	/** Whether the drag key was already down last tick. */
	private static boolean dragging;

	private RescueClient() {
	}

	public static void register(final KeyMapping.Category category) {
		rescue = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.mistinn.rescue", InputConstants.KEY_F, category));
		drag = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.mistinn.drag", InputConstants.KEY_H, category));
		ClientTickEvents.START_CLIENT_TICK.register(RescueClient::tick);
	}

	/** The teammate under the crosshair, otherwise the nearest still waiting. Hands on a body stay there. */
	public static @Nullable Player target(final Minecraft mc) {
		LocalPlayer self = mc.player;
		if (self == null || mc.level == null || DownService.isDown(self) || self.isSpectator() || !self.isAlive()) {
			return null;
		}
		Player held = RescueHands.helping(self);
		if (held != null) {
			return RescueHands.withinReach(self, held) ? held : null;
		}
		SkytowClient.Tow tow = SkytowClient.sample(self.getId());
		int onLine = tow != null && tow.kind() == SkytowService.Kind.RESCUE ? tow.target() : -1;
		Player best = null;
		double bestDistance = Double.MAX_VALUE;
		boolean aimed = false;
		for (Player other : mc.level.players()) {
			if (other == self || onLine >= 0 && other.getId() != onLine || !RescueHands.withinReach(self, other)) {
				continue;
			}
			Vec3 eye = self.getEyePosition();
			Vec3 end = eye.add(self.getViewVector(1.0F).scale(RescueService.REACH + 1.0));
			boolean looking = other.getBoundingBox().inflate(0.25).clip(eye, end).isPresent();
			double distance = self.distanceToSqr(other);
			if (looking && !aimed || looking == aimed && distance < bestDistance) {
				best = other;
				bestDistance = distance;
				aimed = looking;
			}
		}
		return best;
	}

	/** The downed teammate this hunter is helping now (in place or dragging), or null. */
	public static @Nullable Player helping(final Minecraft mc) {
		return mc.player != null && mc.level != null ? RescueHands.helping(mc.player) : null;
	}

	private static void tick(final Minecraft mc) {
		if (mc.player == null || rescue == null) {
			holding = -1;
			return;
		}
		Player target = target(mc);
		if (target != null || holding >= 0) {
			// F is the rescue here, not the hand swap, until it is let go
			while (mc.options.keySwapOffhand.consumeClick()) {
				// dropped
			}
		}
		boolean down = rescue.isDown() && mc.gui.screen() == null;
		if (down && holding < 0 && target != null) {
			holding = target.getId();
			ClientPlayNetworking.send(new RescueService.RescuePayload(RescueService.RescuePayload.HOLD, holding));
		} else if (!down && holding >= 0) {
			// always said, even before the server's answer arrives: a quick tap must not leave a rescue running
			ClientPlayNetworking.send(new RescueService.RescuePayload(RescueService.RescuePayload.RELEASE, holding));
			holding = -1;
		}
		boolean asked = false;
		while (drag.consumeClick()) {
			// a key held down goes on clicking: one press asks once
			asked = true;
		}
		boolean fresh = asked && !dragging;
		dragging = drag.isDown();
		if (fresh) {
			Player helped = helping(mc);
			Player who = helped != null ? helped : target;
			if (who != null) {
				ClientPlayNetworking.send(new RescueService.RescuePayload(RescueService.RescuePayload.DRAG, who.getId()));
			}
		}
	}

	/** The keys as the player has bound them, for the HUD's prompt. */
	static KeyMapping rescueKey() {
		return rescue;
	}

	static KeyMapping dragKey() {
		return drag;
	}

	/** Translation key of a rescue line, for the HUD. */
	static String key(final String name) {
		return "hud." + Mistinn.MOD_ID + ".down." + name;
	}
}

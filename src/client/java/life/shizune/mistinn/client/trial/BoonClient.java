package life.shizune.mistinn.client.trial;

import life.shizune.mistinn.client.flow.FlowClient;
import life.shizune.mistinn.client.move.RollClient;
import life.shizune.mistinn.client.skytow.SkytowClient;
import life.shizune.mistinn.trial.Boon;
import life.shizune.mistinn.trial.BoonSteps;
import life.shizune.mistinn.trial.Boons;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

/** The hunter's own side of the challenges' skills: movement is the client's, and so is what only the hunter can hear. */
public final class BoonClient {
	/** 側耳: how far off a creature is heard. */
	private static final double HEARD = 24.0;
	/** 再一步: ticks off the ground before a press is another jump and not the first come late, and how much of the way it turns. */
	private static final int ALOFT = 3;
	private static final double TURN = 0.18;

	private static int aloft;
	private static boolean leapt;
	private static boolean rolled;
	private static boolean held;

	private BoonClient() {
	}

	public static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			LocalPlayer player = mc.player;
			if (player == null) {
				return;
			}
			if (player.onGround() || player.isInWater() || player.onClimbable()) {
				aloft = 0;
				leapt = false;
				rolled = false;
			} else {
				aloft++;
			}
			boolean pressed = player.input.keyPresses.jump();
			if (pressed && !held && aloft >= ALOFT && !leapt && BoonSteps.leaps(player) && !RollClient.busy() && !FlowClient.holds()
				&& SkytowClient.sample(player.getId()) == null) {
				leap(player);
			}
			held = pressed;
		});
	}

	/** Up again as high as from the ground, and a little toward where the keys point. */
	private static void leap(final LocalPlayer player) {
		leapt = true;
		Vec3 going = player.getDeltaMovement();
		Vec2 keys = player.input.getMoveVector();
		Vec3 toward = new Vec3(keys.x, 0.0, keys.y).scale(TURN).yRot(-player.getYRot() * Mth.DEG_TO_RAD);
		player.setDeltaMovement(going.x + toward.x, player.getAttributeValue(Attributes.JUMP_STRENGTH) * BoonSteps.JUMP, going.z + toward.z);
		player.resetFallDistance();
		player.playSound(SoundEvents.WIND_CHARGE_THROW, 0.4F, 1.6F);
		ClientPlayNetworking.send(new BoonSteps.LeapPayload());
	}

	/** 空翻: whether a roll can begin with nothing underfoot; once until the ground is reached. */
	public static boolean rollsInAir(final LocalPlayer player) {
		return Boons.has(player, Boon.AIR_ROLL) && !rolled && BoonSteps.inAir(player) && SkytowClient.sample(player.getId()) == null;
	}

	public static void rolledInAir() {
		rolled = true;
	}

	/** 側耳: whether this creature is made out by a hunter who crouches and listens. */
	public static boolean hears(final Entity entity) {
		LocalPlayer player = Minecraft.getInstance().player;
		return entity instanceof Enemy && entity instanceof LivingEntity creature && player != null && player.isCrouching() && Boons.has(player, Boon.HEAR)
			&& creature.isAlive() && !creature.isInvisible() && creature.distanceToSqr(player) <= HEARD * HEARD;
	}
}

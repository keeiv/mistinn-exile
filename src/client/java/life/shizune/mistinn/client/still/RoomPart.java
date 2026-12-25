package life.shizune.mistinn.client.still;

import life.shizune.mistinn.registry.MistinnSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A long room, a bed for each and the same number over every one. The hunter is walked down it with their own legs. The
 * lanterns behind go out; there are steps that go on when theirs stop. Three times they look round: at someone, at
 * someone closer, at no one.
 */
final class RoomPart extends StillPart {
	private static final int LAMPS = 12;
	private static final int FIRST_LAMP = 4;
	private static final int LAMP_HEIGHT = 2;
	/** Walking: from, until, how fast. */
	private static final float[][] WALKS = {{24, 176, 0.5F}, {330, 436, 0.5F}, {560, 626, 0.8F}};
	/** The other's steps that are heard while there are none of the hunter's. */
	private static final int[] STRAY = {188, 200, 448, 457, 466};
	private static final Track TURN = Track.of(222, 0, 246, 176, 300, 176, 320, 0, 478, 0, 492, 184, 536, 184, 550, 0, 640, 0, 650, 180, 708, 180, 721, 360);
	private static final Track TILT = Track.of(0, 4, 230, 2, 246, 1, 690, 3, 722, -3);
	/** The first time it is seen, the second, the last. */
	private static final int FIRST = 214;
	private static final int SECOND = 472;
	private static final int THIRD = 638;
	private static final int FACE = 716;
	private static final int STUNG = 718;
	private static final int CUT = 736;
	private static final int LENGTH = 780;

	private @Nullable Figure other;
	private double heard;
	private Vec3 last = Vec3.ZERO;
	private boolean lampsLeft = true;

	@Override
	int length() {
		return LENGTH;
	}

	@Override
	float walks(final int t) {
		for (float[] walk : WALKS) {
			if (t >= walk[0] && t < walk[1]) {
				return walk[2];
			}
		}
		return 0.0F;
	}

	@Override
	void begin(final Minecraft mc) {
		StillClient.sound(MistinnSounds.STILL_ROOM, 0.8F, 1.0F);
		if (mc.player != null) {
			this.last = mc.player.position();
			turn(mc.player, 0.0F, 4.0F);
		}
	}

	@Override
	void end(final Minecraft mc) {
		StillWorld.figures().clear();
		StillClient.silence();
	}

	private static void turn(final LocalPlayer player, final float yaw, final float pitch) {
		player.setYRot(yaw);
		player.setXRot(pitch);
		player.setYHeadRot(yaw);
	}

	@Override
	void tick(final Minecraft mc, final int t) {
		StillInput.taken();
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null) {
			return;
		}
		turn(player, TURN.at(t), TILT.at(t));
		this.steps(player, t);
		this.lamps(mc, player, t);
		if (this.other != null) {
			this.other.keep();
		}
		if (t == FIRST) {
			this.stand(player, 15.0, Motion.CAUGHT);
		} else if (t == FIRST + 106 || t == SECOND + 78) {
			StillWorld.figures().clear();
			this.other = null;
		} else if (t == SECOND) {
			this.stand(player, 5.0, Motion.CLOSER);
		} else if (t == 496) {
			StillClient.sound(MistinnSounds.STILL_SWELL, 0.8F, 1.0F);
		} else if (t == FACE) {
			// it was never behind
			Figure near = new Figure(player.position().add(0.0, 0.0, 0.92), 180.0F, true, 3);
			StillWorld.figures().add(near.in(Motion.GRAB, 0.0F));
			this.other = near;
		} else if (t == STUNG) {
			StillClient.sound(MistinnSounds.STILL_STING, 1.0F, 1.0F);
		} else if (t == CUT) {
			StillClient.silence();
		}
		if (t >= STUNG && t < CUT && this.other != null) {
			this.other.at = this.other.at.add(0.0, 0.0, -0.012);
		}
		if (t == THIRD) {
			StillClient.silence();
		}
	}

	/** Its back to them, stopped in the middle of a step, as if it had been on its way the other way. */
	private void stand(final LocalPlayer player, final double behind, final Motion held) {
		Figure figure = new Figure(player.position().add(0.0, 0.0, -behind), 180.0F, true, 11);
		figure.blank = false;
		StillWorld.figures().add(figure.in(held, 0.0F));
		this.other = figure;
	}

	private void steps(final LocalPlayer player, final int t) {
		this.heard += player.position().subtract(this.last).horizontalDistance();
		this.last = player.position();
		if (this.heard > 1.15) {
			this.heard = 0.0;
			StillClient.sound(MistinnSounds.STILL_STEP, 0.5F, 0.96F + Track.chance(t) * 0.08F);
			if (t > 330) {
				// and once more, a little late
				StillClient.sound(MistinnSounds.STILL_STEP, player.position().add(0.0, 0.0, t > 560 ? -2.5 : -6.0), 0.55F, 0.82F);
			}
		}
		for (int i = 0; i < STRAY.length; i++) {
			if (STRAY[i] == t) {
				StillClient.sound(MistinnSounds.STILL_STEP, player.position().add(0.0, 0.0, i < 2 ? -10.0 : -5.0 + i * 0.6), 0.8F, 0.82F);
			}
		}
	}

	/** One goes out behind them for every one they pass. */
	private void lamps(final Minecraft mc, final LocalPlayer player, final int t) {
		Vec3 room = StillClient.origin();
		if (t % 11 != 0 || mc.level == null) {
			return;
		}
		for (int z = FIRST_LAMP; z < 60; z += LAMPS) {
			BlockPos lamp = BlockPos.containing(room.x, room.y + LAMP_HEIGHT, room.z + z);
			boolean past = room.z + z < player.getZ() - (t < 560 ? 17.0 : 3.0);
			if ((past || t > THIRD && t < FACE - 12 && z > player.getZ() - room.z + 6.0) && mc.level.getBlockState(lamp).is(Blocks.SOUL_LANTERN)) {
				mc.level.setBlock(lamp, Blocks.AIR.defaultBlockState(), 3, 512);
				StillClient.sound(MistinnSounds.STILL_LAMP, Vec3.atCenterOf(lamp), 0.9F, 0.9F + Track.chance(z) * 0.2F);
				return;
			}
		}
	}

	@Override
	void over(final GuiGraphicsExtractor g, final float t) {
		StillText.line(g, "room", t, 60, 150);
		StillText.line(g, "steps", t, 204, 236);
		StillText.line(g, "ahead", t, 340, 420);
		StillText.dark(g, t < 30 ? 1.0F - Track.part(t, 6, 30) : t >= CUT ? 1.0F : 0.0F);
	}
}

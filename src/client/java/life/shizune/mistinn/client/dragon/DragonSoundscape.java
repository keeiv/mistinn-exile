package life.shizune.mistinn.client.dragon;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import life.shizune.mistinn.dragon.DragonMove;
import life.shizune.mistinn.dragon.GhostFire;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.registry.DragonSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What goes on sounding about the white dragon for as long as it goes on: the hum of the lamps nearest the hunter, the wind
 * of one that is coming, and its breath, its wing and its horns while a move has them at it.
 */
public final class DragonSoundscape {
	/** How far off lamps are listened for, and how many of those that only hang are heard at once. */
	private static final double HEARS = 40.0;
	private static final int HUMS = 3;
	/** How near one has to pass to be heard going by. */
	private static final double PASSES = 3.4;

	private static final Map<Entity, Loop> LOOPS = new HashMap<>();
	private static final Set<Integer> PASSED = new HashSet<>();

	private DragonSoundscape() {
	}

	static void tick(final Minecraft mc) {
		if (mc.level == null || mc.player == null) {
			LOOPS.clear();
			PASSED.clear();
			return;
		}
		if (mc.isPaused()) {
			return;
		}
		Map<Entity, SoundEvent> wanted = new HashMap<>();
		List<GhostFire> fires = mc.level.getEntitiesOfClass(GhostFire.class, new AABB(mc.player.blockPosition()).inflate(HEARS), each -> true);
		int hums = 0;
		for (GhostFire fire : fires.stream().sorted(Comparator.comparingDouble(each -> each.distanceToSqr(mc.player))).toList()) {
			SoundEvent sound = sound(fire);
			boolean flies = fire.state() == GhostFire.State.SENT || fire.state() == GhostFire.State.TURNED;
			if (sound != null && (flies || hums++ < HUMS)) {
				wanted.put(fire, sound);
			}
			if (fire.state() == GhostFire.State.SENT && fire.distanceTo(mc.player) < PASSES && PASSED.add(fire.getId())) {
				mc.level.playLocalSound(fire.getX(), fire.getY(), fire.getZ(), DragonSounds.FIRE_NEAR, SoundSource.HOSTILE, 1.0F, 1.0F, false);
			} else if (!flies) {
				PASSED.remove(fire.getId());
			}
		}
		for (Entity each : mc.level.entitiesForRendering()) {
			if (each instanceof WhiteDragon dragon && sound(dragon) != null) {
				wanted.put(dragon, sound(dragon));
			}
		}
		for (Iterator<Map.Entry<Entity, Loop>> at = LOOPS.entrySet().iterator(); at.hasNext();) {
			Map.Entry<Entity, Loop> each = at.next();
			if (wanted.get(each.getKey()) != each.getValue().event || each.getValue().isStopped()) {
				each.getValue().over = true;
				if (each.getKey() instanceof WhiteDragon dragon && each.getValue().event == DragonSounds.BREATH_LOOP) {
					Vec3 mouth = dragon.where("jaw");
					mc.level.playLocalSound(mouth.x, mouth.y, mouth.z, DragonSounds.BREATH_END, SoundSource.HOSTILE, 1.0F, 1.0F, false);
				}
				at.remove();
			}
		}
		wanted.forEach((entity, sound) -> {
			if (!LOOPS.containsKey(entity)) {
				Loop loop = new Loop(entity, sound);
				LOOPS.put(entity, loop);
				mc.getSoundManager().play(loop);
			}
		});
	}

	private static @Nullable SoundEvent sound(final GhostFire fire) {
		return switch (fire.state()) {
			case KEPT, READY, HELD -> fire.lamp().ordinal() % 2 == 0 ? DragonSounds.FIRE_HUM : DragonSounds.FIRE_HUM_LOW;
			case SENT, TURNED -> DragonSounds.FIRE_FLY;
			case LOST -> DragonSounds.FIRE_LIES;
			case LAID -> DragonSounds.FIRE_TENSE;
			case OUT -> null;
		};
	}

	private static @Nullable SoundEvent sound(final WhiteDragon dragon) {
		DragonMove move = dragon.doing();
		float at = dragon.moment();
		return switch (move) {
			case BREATH_LINE -> at >= 1.7F && at < 3.2F ? DragonSounds.BREATH_LOOP : null;
			case WING_DRAG_LEFT, WING_DRAG_RIGHT -> at >= 1.2F && at < 2.0F ? DragonSounds.SLIDE : null;
			case BOW -> at >= 5.5F && at < 6.9F ? DragonSounds.HORN_STUCK : null;
			default -> null;
		};
	}

	/** One of them: it goes with what it comes from, and dies away over a few ticks. */
	private static final class Loop extends AbstractTickableSoundInstance {
		private final Entity from;
		private final SoundEvent event;
		private boolean over;

		Loop(final Entity from, final SoundEvent event) {
			super(event, SoundSource.HOSTILE, SoundInstance.createUnseededRandom());
			this.from = from;
			this.event = event;
			this.looping = true;
			this.delay = 0;
			this.volume = 0.05F;
			this.follow();
		}

		private void follow() {
			Vec3 at = this.from instanceof WhiteDragon dragon ? dragon.where(this.event == DragonSounds.SLIDE ? "chest" : "head") : this.from.position();
			this.x = at.x;
			this.y = at.y;
			this.z = at.z;
		}

		@Override
		public void tick() {
			this.volume = this.over || this.from.isRemoved() ? this.volume - 0.2F : Math.min(1.0F, this.volume + 0.34F);
			if (this.volume <= 0.0F) {
				this.stop();
				return;
			}
			if (!this.from.isRemoved()) {
				this.follow();
			}
		}
	}
}

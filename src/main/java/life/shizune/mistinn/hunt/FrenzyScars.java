package life.shizune.mistinn.hunt;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.body.Blows;
import life.shizune.mistinn.registry.HuntEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 殘痕: what a frenzied great beast leaves of its element in the ground. A scar opens where its quarry stood when a blow of
 * its began, never where they have gone since; the ground cracks there for {@link #WARNS} ticks first, and it burns for
 * {@link #LASTS}. No more than {@link #MOST} are open at once, and they close when the beast that made them is gone.
 */
public final class FrenzyScars {
	public static final int MOST = 2;
	public static final int WARNS = 16;
	public static final int LASTS = 80;
	public static final double REACH = 2.2;
	/** How often whoever stands in one is caught by it, in ticks, and how hard, against a blow of the beast's own. */
	public static final int BITES = 10;
	public static final float HARM = 0.12F;
	public static final float MARK = 0.25F;

	/** One of them, and the tick of the beast's life it began to crack at. */
	public record Scar(Vec3 at, int since) {
		boolean open(final int now) {
			return now - this.since >= WARNS;
		}

		boolean closed(final int now) {
			return now - this.since >= WARNS + LASTS;
		}
	}

	private final GreatBeast beast;
	private final List<Scar> scars = new ArrayList<>();

	FrenzyScars(final GreatBeast beast) {
		this.beast = beast;
	}

	public List<Scar> all() {
		return List.copyOf(this.scars);
	}

	/** The ground begins to crack under this spot, if there is ground close under it and room for another scar; whether it does. */
	boolean open(final ServerLevel level, final Vec3 under) {
		if (this.scars.size() >= MOST) {
			return false;
		}
		BlockPos pos = BlockPos.containing(under);
		for (int down = 0; down < 4; down++) {
			BlockPos floor = pos.below(down + 1);
			if (level.getBlockState(floor).isFaceSturdy(level, floor, net.minecraft.core.Direction.UP)) {
				this.scars.add(new Scar(new Vec3(under.x, floor.getY() + 1.0, under.z), this.beast.tickCount));
				level.playSound(null, floor, SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
				return true;
			}
		}
		return false;
	}

	void tick(final ServerLevel level) {
		int now = this.beast.tickCount;
		this.scars.removeIf(scar -> scar.closed(now));
		for (Scar scar : this.scars) {
			int age = now - scar.since();
			if (!scar.open(now)) {
				this.crack(level, scar);
			} else {
				this.burn(level, scar, age - WARNS);
			}
		}
	}

	/** The rim of it breaks up first, so that how far it will reach is seen before it does. */
	private void crack(final ServerLevel level, final Scar scar) {
		BlockState ground = level.getBlockState(BlockPos.containing(scar.at()).below());
		for (int i = 0; i < 6; i++) {
			double round = this.beast.getRandom().nextDouble() * Mth.TWO_PI;
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), scar.at().x + Math.cos(round) * REACH, scar.at().y + 0.1,
				scar.at().z + Math.sin(round) * REACH, 2, 0.1, 0.05, 0.1, 0.05);
		}
	}

	private void burn(final ServerLevel level, final Scar scar, final int age) {
		BeastElement element = element(this.beast.getType());
		if (age == 0) {
			element.sound(level, scar.at(), 1.5F);
		}
		if (age % 2 == 0) {
			element.trail(level, scar.at().add(0.0, 0.2, 0.0), 5, REACH * 0.45);
		}
		if (age % BITES != 0) {
			return;
		}
		float harm = (float) this.beast.getAttributeValue(Attributes.ATTACK_DAMAGE) * HARM;
		for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(scar.at(), scar.at()).inflate(REACH, 1.0, REACH),
			one -> one.isAlive() && !(one instanceof GreatBeast) && one.position().subtract(scar.at()).horizontalDistance() <= REACH)) {
			if (Blows.again(level, victim, level.damageSources().magic(), harm)) {
				element.afflict(level, victim, this.beast, MARK);
			}
		}
	}

	/** What a beast leaves in the ground: its kind's element, or that of the two with bodies of their own. */
	static BeastElement element(final EntityType<?> type) {
		BeastKind kind = HuntKinds.of(type);
		return kind != null ? kind.element() : type == HuntEntities.CINDERBACK ? BeastElement.FIRE : BeastElement.EARTH;
	}
}

package life.shizune.mistinn.duel;

import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.station.StaffRole;
import life.shizune.mistinn.station.StationHand;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What 神火村 does when a hunter goes out and comes back: the drum is struck for the going, slow and then quick, and
 * everyone in the square turns to see them off; for a hunter who comes back having won the drum rolls and the
 * village is glad of it, and for one who lost it is struck once, low, and nobody says anything.
 */
final class VillageRites {
	private static final double SQUARE_REACH = 26.0;

	private VillageRites() {
	}

	/** One stroke of the drum; the last ones of a sending-off are the hard ones. */
	static void stroke(final ServerLevel ground, final boolean hard) {
		Vec3 drum = Vec3.atCenterOf(DuelVillage.DRUM);
		ground.playSound(null, drum.x, drum.y, drum.z, MistinnSounds.VILLAGE_DRUM, SoundSource.RECORDS, hard ? 4.0F : 2.6F, hard ? 1.0F : 0.94F);
		if (!hard) {
			// the stick comes off the skin onto the rim: the count between the strokes
			ground.playSound(null, drum.x, drum.y, drum.z, MistinnSounds.VILLAGE_DRUM_RIM, SoundSource.RECORDS, 1.6F, 1.0F);
		}
		ground.sendParticles(ParticleTypes.POOF, drum.x, drum.y, drum.z + 1.0, hard ? 6 : 3, 0.3, 0.3, 0.1, 0.01);
		for (StationHand hand : people(ground)) {
			if (hand.role() == StaffRole.GODFIRE_HEAD) {
				hand.lookAt(EntityAnchorArgument.Anchor.EYES, drum);
				hand.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
			}
		}
	}

	/** The hunter is back in the square: how the village takes it. */
	static void welcome(final ServerLevel ground, final ServerPlayer hunter, final int outcome) {
		Vec3 drum = Vec3.atCenterOf(DuelVillage.DRUM);
		if (outcome == DuelService.WON) {
			for (int i = 0; i < 3; i++) {
				ground.playSound(null, drum.x, drum.y, drum.z, MistinnSounds.VILLAGE_DRUM, SoundSource.RECORDS, 3.0F + i * 0.5F, 1.0F + i * 0.04F);
			}
			ground.playSound(null, drum.x, drum.y, drum.z, MistinnSounds.VILLAGE_GONG, SoundSource.RECORDS, 3.0F, 1.0F);
			Vec3 at = hunter.position();
			ground.sendParticles(ParticleTypes.LAVA, at.x, at.y + 0.2, at.z, 10, 1.6, 0.1, 1.6, 0.0);
			ground.sendParticles(ParticleTypes.FLAME, drum.x, drum.y + 1.0, drum.z + 1.0, 14, 0.5, 0.5, 0.3, 0.02);
		} else if (outcome == DuelService.LOST) {
			ground.playSound(null, drum.x, drum.y, drum.z, MistinnSounds.VILLAGE_DRUM, SoundSource.RECORDS, 2.2F, 0.84F);
		}
		for (StationHand hand : people(ground)) {
			hand.lookAt(EntityAnchorArgument.Anchor.EYES, hunter.getEyePosition());
			if (outcome == DuelService.WON) {
				hand.swing(InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
				if (hand.onGround() && hand.getRandom().nextInt(3) != 0) {
					hand.getJumpControl().jump();
				}
			}
		}
	}

	/** Everyone of the village near enough to the square to see it. */
	private static java.util.List<StationHand> people(final ServerLevel ground) {
		Vec3 square = DuelVillage.SQUARE;
		return ground.getEntitiesOfClass(StationHand.class, new AABB(square, square).inflate(SQUARE_REACH, 12.0, SQUARE_REACH),
			(Entity each) -> each.entityTags().contains(VillagePeople.TAG));
	}
}

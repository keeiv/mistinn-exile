package life.shizune.mistinn.home;

import life.shizune.mistinn.registry.HomeEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Sets a {@link PracticePost} up on the ground, facing whoever sets it, as an armour stand is. */
public class PracticePostItem extends Item {
	public PracticePostItem(final Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(final UseOnContext context) {
		if (context.getClickedFace() == Direction.DOWN) {
			return InteractionResult.FAIL;
		}
		Level level = context.getLevel();
		BlockPos at = new BlockPlaceContext(context).getClickedPos();
		Vec3 foot = Vec3.atBottomCenterOf(at);
		AABB room = HomeEntities.PRACTICE_POST.getDimensions().makeBoundingBox(foot.x(), foot.y(), foot.z());
		if (!level.noCollision(null, room) || !level.getEntities(null, room).isEmpty()) {
			return InteractionResult.FAIL;
		}
		if (level instanceof ServerLevel server) {
			PracticePost post = HomeEntities.PRACTICE_POST.create(server, EntityType.createDefaultStackConfig(server, context.getItemInHand(), context.getPlayer()), at,
				EntitySpawnReason.SPAWN_ITEM_USE, true, true);
			if (post == null) {
				return InteractionResult.FAIL;
			}
			float turn = Mth.floor((Mth.wrapDegrees(context.getRotation() - 180.0F) + 22.5F) / 45.0F) * 45.0F;
			post.snapTo(post.getX(), post.getY(), post.getZ(), turn, 0.0F);
			post.setYBodyRot(turn);
			post.setYHeadRot(turn);
			server.addFreshEntityWithPassengers(post);
			level.playSound(null, post.getX(), post.getY(), post.getZ(), SoundEvents.ARMOR_STAND_PLACE, SoundSource.BLOCKS, 0.75F, 0.8F);
			post.gameEvent(GameEvent.ENTITY_PLACE, context.getPlayer());
		}
		context.getItemInHand().shrink(1);
		return InteractionResult.SUCCESS;
	}
}

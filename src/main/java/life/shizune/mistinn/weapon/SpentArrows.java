package life.shizune.mistinn.weapon;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import life.shizune.mistinn.home.PracticePost;
import life.shizune.mistinn.enemy.ArmourRing;
import life.shizune.mistinn.enemy.StruckMatter;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * 拔箭: an arrow a hunter puts into a creature is not gone. It stays in it, and when the creature falls the ones that did
 * not break lie by it to be picked up: most of those that went into flesh, few of those that met bone, shell or armour.
 * An arrow with a head of its own is spent as it strikes. A practice post gives every one back.
 */
public final class SpentArrows {
	/** The chance that an arrow is whole after flesh, and after something hard. */
	public static final float SOFT = 0.65F;
	public static final float HARD = 0.3F;
	/** One creature holds no more than this many. */
	public static final int MOST = 24;

	/** The whole arrows in each creature. */
	private static final Map<LivingEntity, List<ItemStack>> STUCK = new WeakHashMap<>();
	/** For tests: every arrow comes out whole. */
	public static boolean certain;

	private SpentArrows() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
			if (!blocked) {
				stick(entity, source);
			}
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			// the one that brought it down is in it too
			stick(entity, source);
			shed(entity);
		});
	}

	/** Lays the whole arrows that are in a creature about it. */
	public static void shed(final LivingEntity body) {
		List<ItemStack> arrows = STUCK.remove(body);
		if (arrows != null && body.level() instanceof ServerLevel level) {
			arrows.forEach(arrow -> lay(level, body, arrow));
		}
	}

	/** How many whole arrows are in a creature. */
	public static int in(final LivingEntity body) {
		return STUCK.getOrDefault(body, List.of()).stream().mapToInt(ItemStack::getCount).sum();
	}

	private static void stick(final LivingEntity body, final DamageSource source) {
		ItemStack arrow = own(source);
		if (arrow == null || !(body.level() instanceof ServerLevel level)) {
			return;
		}
		if (body instanceof PracticePost) {
			lay(level, body, arrow);
			return;
		}
		boolean hard = ArmourRing.hard(body) || StruckMatter.of(body) != null;
		if (!(body instanceof Mob) || in(body) >= MOST || !certain && body.getRandom().nextFloat() >= (hard ? HARD : SOFT)) {
			return;
		}
		List<ItemStack> arrows = STUCK.computeIfAbsent(body, ignored -> new ArrayList<>());
		for (ItemStack other : arrows) {
			if (ItemStack.isSameItemSameComponents(other, arrow)) {
				other.grow(1);
				return;
			}
		}
		arrows.add(arrow);
	}

	/** The arrow behind a blow, if a hunter shot it and could have it back; none that passes through, and none with a head of its own. */
	private static @Nullable ItemStack own(final DamageSource source) {
		if (!(source.getDirectEntity() instanceof AbstractArrow arrow) || !(source.getEntity() instanceof Player) || arrow instanceof ElementArrow
			|| arrow.pickup != AbstractArrow.Pickup.ALLOWED || arrow.getPierceLevel() > 0 || arrow.getPickupItemStackOrigin().isEmpty()
			|| arrow.getPickupItemStackOrigin().isDamageableItem()) {
			return null;
		}
		return arrow.getPickupItemStackOrigin().copyWithCount(1);
	}

	private static void lay(final ServerLevel level, final LivingEntity body, final ItemStack arrow) {
		ItemEntity lying = new ItemEntity(level, body.getX(), body.getY() + 0.3, body.getZ(), arrow);
		lying.setDefaultPickUpDelay();
		level.addFreshEntity(lying);
	}
}

package life.shizune.mistinn.reactor;

import java.util.List;
import life.shizune.mistinn.hunt.BeastKind;
import life.shizune.mistinn.hunt.BeastMark;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.hunt.HuntKinds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.cubemob.MagmaCube;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * What a burning reactor brings into its hall: the old reactor's rain of glowstone and quartz with now and then a stray
 * oddment, the creatures of the nether in rising waves, and at the last a great beast of the hunts, drawn to the heat.
 * Everything it brings carries {@link #TAG}, keeps from wandering off, and goes for the nearest hunter in the hall.
 */
public final class ReactorWaves {
	/** Marks what the reactor brought, so that its end takes them away again. */
	public static final String TAG = "mistinn.reactor";
	/** Creatures come in this ring around the core. */
	public static final int RING_NEAR = 6;
	public static final int RING_FAR = 11;
	/** Of the falling things, one in this many is an oddment rather than glowstone, quartz or a plant. */
	public static final int ODD = 24;
	/** The beast that comes at the last, and the rarer one that comes in its place one time in {@link #RARE_ROLL}. */
	public static final String BEAST = "rockjaw_magma";
	public static final String RARE_BEAST = "rockjaw_obsidian";
	public static final int RARE_ROLL = 4;

	private record Drop(Item item, int weight) {
	}

	/** The old reactor's yield: glowstone and quartz above all, then plants and seeds. */
	private static final List<Drop> COMMON = List.of(
		new Drop(Items.GLOWSTONE_DUST, 30), new Drop(Items.QUARTZ, 30), new Drop(Items.CACTUS, 6), new Drop(Items.SUGAR_CANE, 6),
		new Drop(Items.BROWN_MUSHROOM, 6), new Drop(Items.RED_MUSHROOM, 6), new Drop(Items.PUMPKIN_SEEDS, 6), new Drop(Items.MELON_SEEDS, 6));
	/** And the odd things it used to give besides, one or two of each in a whole reaction. */
	private static final List<Item> ODDMENTS = List.of(Items.ARROW, Items.BONE, Items.BOOK, Items.BOW, Items.BOWL, Items.FEATHER,
		Items.PAINTING, Items.OAK_DOOR);

	private ReactorWaves() {
	}

	/** One thing falls from the roof of the hall somewhere about the reactor. */
	public static void scatter(final ServerLevel level, final BlockPos core) {
		RandomSource random = level.getRandom();
		Item item = random.nextInt(ODD) == 0 ? ODDMENTS.get(random.nextInt(ODDMENTS.size())) : common(random);
		float angle = random.nextFloat() * Mth.TWO_PI;
		double far = 2.0 + random.nextDouble() * (RING_FAR - 2);
		Vec3 at = Vec3.atBottomCenterOf(core).add(Mth.cos(angle) * far, ReactorSpire.ROOF - 2, Mth.sin(angle) * far);
		level.addFreshEntity(new ItemEntity(level, at.x, at.y, at.z, new ItemStack(item), 0.0, -0.05, 0.0));
	}

	private static Item common(final RandomSource random) {
		int total = 0;
		for (Drop drop : COMMON) {
			total += drop.weight();
		}
		int roll = random.nextInt(total);
		for (Drop drop : COMMON) {
			roll -= drop.weight();
			if (roll < 0) {
				return drop.item();
			}
		}
		return Items.GLOWSTONE_DUST;
	}

	/** The hall, as a box. */
	public static AABB hall(final BlockPos core) {
		Vec3 c = Vec3.atBottomCenterOf(core);
		return new AABB(c.x - ReactorSpire.HALL, c.y + ReactorSpire.FLOOR, c.z - ReactorSpire.HALL,
			c.x + ReactorSpire.HALL, c.y + ReactorSpire.ROOF + 1, c.z + ReactorSpire.HALL);
	}

	/** How far out of the hall one of the reactor's creatures is still the reactor's: the beast may break through a wall. */
	private static final double ROAMS = 40.0;

	/** The reactor's creatures still alive, in the hall or strayed from it, of this class. */
	public static <T extends Mob> List<T> alive(final ServerLevel level, final BlockPos core, final Class<T> kind) {
		return level.getEntitiesOfClass(kind, hall(core).inflate(ROAMS), mob -> mob.isAlive() && mob.entityTags().contains(TAG));
	}

	/** How many of the reactor's creatures of this type are still alive. */
	public static int count(final ServerLevel level, final BlockPos core, final EntityType<?> type) {
		return (int) alive(level, core, Mob.class).stream().filter(mob -> mob.getType() == type).count();
	}

	/** Brings one creature of this type into the ring, if there is room for it anywhere. */
	public static @Nullable Mob bring(final ServerLevel level, final BlockPos core, final EntityType<? extends Mob> type, final boolean flies) {
		RandomSource random = level.getRandom();
		for (int tries = 0; tries < 12; tries++) {
			float angle = random.nextFloat() * Mth.TWO_PI;
			double far = RING_NEAR + random.nextDouble() * (RING_FAR - RING_NEAR);
			Vec3 at = Vec3.atBottomCenterOf(core).add(Mth.cos(angle) * far, flies ? 4.0 : -1.0, Mth.sin(angle) * far);
			if (!level.noCollision(type.getSpawnAABB(at.x, at.y, at.z))) {
				continue;
			}
			Mob mob = type.create(level, EntitySpawnReason.EVENT);
			if (mob == null) {
				return null;
			}
			mob.snapTo(at.x, at.y, at.z, random.nextFloat() * 360.0F, 0.0F);
			mob.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), EntitySpawnReason.EVENT, null);
			if (mob instanceof MagmaCube cube) {
				cube.setSize(2 + random.nextInt(2), true);
			}
			mob.addTag(TAG);
			mob.setPersistenceRequired();
			level.addFreshEntity(mob);
			level.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME, at.x, at.y + 0.6, at.z, 18, 0.4, 0.6, 0.4, 0.02);
			return mob;
		}
		return null;
	}

	/** Brings the great beast that ends a reaction: a magma rockjaw, or now and then an obsidian one. */
	public static @Nullable GreatBeast beast(final ServerLevel level, final BlockPos core) {
		RandomSource random = level.getRandom();
		BeastKind kind = HuntKinds.byId(random.nextInt(RARE_ROLL) == 0 ? RARE_BEAST : BEAST);
		if (kind == null) {
			return null;
		}
		for (int tries = 0; tries < 16; tries++) {
			float angle = random.nextFloat() * Mth.TWO_PI;
			double far = RING_FAR - 3 - tries % 4;
			Vec3 at = Vec3.atBottomCenterOf(core).add(Mth.cos(angle) * far, -1.0, Mth.sin(angle) * far);
			if (!level.noCollision(kind.type().getSpawnAABB(at.x, at.y, at.z))) {
				continue;
			}
			Entity made = kind.type().create(level, EntitySpawnReason.EVENT);
			if (!(made instanceof GreatBeast beast)) {
				return null;
			}
			beast.snapTo(at.x, at.y, at.z, angle * Mth.RAD_TO_DEG + 90.0F, 0.0F);
			beast.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), EntitySpawnReason.EVENT, null);
			beast.setMark(BeastMark.roll(random, level.getCurrentDifficultyAt(BlockPos.containing(at))));
			beast.addTag(TAG);
			beast.setPersistenceRequired();
			level.addFreshEntity(beast);
			level.sendParticles(net.minecraft.core.particles.ParticleTypes.LAVA, at.x, at.y + 1.0, at.z, 40, 1.5, 1.0, 1.5, 0.1);
			return beast;
		}
		return null;
	}

	/** Every creature of the reactor's with nobody to fight goes for the nearest hunter in the hall. */
	public static void rouse(final ServerLevel level, final BlockPos core, final List<ServerPlayer> hunters) {
		if (hunters.isEmpty()) {
			return;
		}
		for (Mob mob : alive(level, core, Mob.class)) {
			if (mob.getTarget() != null && mob.getTarget().isAlive()) {
				continue;
			}
			ServerPlayer nearest = null;
			double best = Double.MAX_VALUE;
			for (ServerPlayer hunter : hunters) {
				double d = hunter.distanceToSqr(mob);
				if (d < best) {
					best = d;
					nearest = hunter;
				}
			}
			mob.setTarget(nearest);
		}
	}

	/** How much the creatures crowding the core shake it this second: a little for each, a great deal for a beast. */
	public static float strain(final ServerLevel level, final BlockPos core) {
		Vec3 c = Vec3.atCenterOf(core);
		float strain = 0.0F;
		for (Mob mob : alive(level, core, Mob.class)) {
			double flat = Math.hypot(mob.getX() - c.x, mob.getZ() - c.z);
			if (mob instanceof GreatBeast) {
				strain += flat < 7.0 ? 2.5F : 0.0F;
			} else if (flat < 4.5 && Math.abs(mob.getY() - c.y) < 4.0) {
				strain += 0.6F;
			}
		}
		return strain;
	}

	/** Takes away everything the reactor brought that still stands. */
	public static void sweep(final ServerLevel level, final BlockPos core) {
		for (Mob mob : alive(level, core, Mob.class)) {
			level.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, mob.getX(), mob.getY() + mob.getBbHeight() / 2.0, mob.getZ(),
				10, 0.3, 0.4, 0.3, 0.01);
			mob.discard();
		}
	}

	/** What a reaction carried through pays: a great heap of the old yield, and the nether's rarer things for every hunter. */
	public static void reward(final ServerLevel level, final BlockPos core, final int hunters) {
		RandomSource random = level.getRandom();
		int each = Math.max(1, hunters);
		give(level, core, Items.GLOWSTONE_DUST, 32 + random.nextInt(17));
		give(level, core, Items.QUARTZ, 32 + random.nextInt(17));
		for (Drop drop : COMMON.subList(2, COMMON.size())) {
			give(level, core, drop.item(), 4 + random.nextInt(5));
		}
		give(level, core, ODDMENTS.get(random.nextInt(ODDMENTS.size())), 1);
		give(level, core, Items.BLAZE_ROD, (4 + random.nextInt(5)) * each);
		give(level, core, Items.NETHER_WART, (8 + random.nextInt(9)) * each);
		give(level, core, Items.GHAST_TEAR, (1 + random.nextInt(3)) * each);
		give(level, core, Items.ANCIENT_DEBRIS, Math.min(4, each));
	}

	private static void give(final ServerLevel level, final BlockPos core, final Item item, final int count) {
		RandomSource random = level.getRandom();
		int left = count;
		while (left > 0) {
			int stack = Math.min(left, item.getDefaultMaxStackSize());
			left -= stack;
			ItemEntity drop = new ItemEntity(level, core.getX() + 0.5, core.getY() + 1.6, core.getZ() + 0.5, new ItemStack(item, stack),
				(random.nextDouble() - 0.5) * 0.4, 0.35 + random.nextDouble() * 0.2, (random.nextDouble() - 0.5) * 0.4);
			drop.setPickUpDelay(20);
			level.addFreshEntity(drop);
		}
	}
}

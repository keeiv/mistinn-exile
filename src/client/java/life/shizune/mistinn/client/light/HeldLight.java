package life.shizune.mistinn.client.light;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ByteMap;
import it.unimi.dsi.fastutil.longs.Long2ByteOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import java.lang.reflect.Method;
import life.shizune.mistinn.client.ClientSettings;
import life.shizune.mistinn.registry.MistinnItems;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseTorchBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import org.jspecify.annotations.Nullable;

/**
 * Light carried by hand. A lantern, a torch or a flare in a hunter's hand lights the ground round them as it would set
 * down, and moves with them; so does one in a creature's hand (a lamp thrall's lantern flaring up before its rush lights
 * the shore it comes across), one lying on the ground, one in flight, and anything on fire. A torch held under water
 * goes out; a lantern does not.
 *
 * <p>The light spreads as the game's own does, block by block through the open, a step dimmer each block and dimmer
 * still through what lets only some of it by, and not at all through a solid wall: a lantern does not shine through
 * into the next room. What it reaches is kept, merged over every light carried, and the ground and every creature near
 * read the brighter of it and their own; the stretch of ground a light leaves or comes to is drawn again. Worked out on
 * the game's thread when a light moves a block or changes, and every two seconds where it stands (a door shut beside a
 * lantern darkens the room past it); read from wherever the ground is drawn.
 *
 * <p>A shader pack in use carries its own hand-held light, so this one stands aside then. Switched in the mod's settings
 * ({@link ClientSettings#HELD_LIGHT}).
 */
public final class HeldLight {
	/** How far from the camera lights are looked for, and how many at most. */
	private static final double REACH = 48.0;
	private static final int MOST = 32;
	/** A flare burns as bright as anything; the lantern on a staff a little less. */
	private static final int FLARE = 15;
	private static final int LANTERN_STAFF = 13;
	private static final int FIRE = 15;
	/** How often a light that has not moved is spread again, in case the blocks round it changed. */
	private static final int AGAIN = 40;
	private static final Long2ByteMap NONE = new Long2ByteOpenHashMap();

	/** Where the carried light reaches now, block by block: read from any thread, never changed once published. */
	private static volatile Long2ByteMap lit = NONE;
	/** Each light carried, by its carrier, as last spread. */
	private static Int2ObjectMap<Light> lights = new Int2ObjectOpenHashMap<>();
	private static @Nullable ClientLevel litIn;
	private static int ticks;

	/** One carried light: where its glow starts, how bright, the blocks it reaches, and the corners of the box round them. */
	private record Light(long at, int bright, Long2ByteMap reach, long low, long high) {
		static Light of(final long at, final int bright, final Long2ByteMap reach) {
			int x0 = Integer.MAX_VALUE;
			int y0 = Integer.MAX_VALUE;
			int z0 = Integer.MAX_VALUE;
			int x1 = Integer.MIN_VALUE;
			int y1 = Integer.MIN_VALUE;
			int z1 = Integer.MIN_VALUE;
			for (long pos : reach.keySet()) {
				x0 = Math.min(x0, BlockPos.getX(pos));
				y0 = Math.min(y0, BlockPos.getY(pos));
				z0 = Math.min(z0, BlockPos.getZ(pos));
				x1 = Math.max(x1, BlockPos.getX(pos));
				y1 = Math.max(y1, BlockPos.getY(pos));
				z1 = Math.max(z1, BlockPos.getZ(pos));
			}
			// a block's face is drawn with the light of the block before it, so the box reaches one further
			return new Light(at, bright, reach, BlockPos.asLong(x0 - 1, y0 - 1, z0 - 1), BlockPos.asLong(x1 + 1, y1 + 1, z1 + 1));
		}
	}

	private HeldLight() {
	}

	/** Whether carried light is switched on and nothing else carries it. */
	public static boolean enabled() {
		return ClientSettings.on(ClientSettings.HELD_LIGHT) && !Shaders.inUse();
	}

	/** How bright the carried light is at a block (nought to fifteen); nought where none reaches. */
	public static int at(final long pos) {
		Long2ByteMap now = lit;
		return now.isEmpty() ? 0 : now.get(pos);
	}

	/** As {@link #at(long)}, at a block. */
	public static int at(final BlockPos pos) {
		return at(pos.asLong());
	}

	/** How many lights are carried near the camera now (for tests). */
	public static int count() {
		return lights.size();
	}

	/** How bright a thing is when carried; nought if it gives no light. */
	public static int bright(final ItemStack stack, final boolean underWater) {
		if (stack.isEmpty()) {
			return 0;
		}
		if (stack.is(MistinnItems.FLARE)) {
			return FLARE;
		}
		if (stack.is(MistinnItems.LANTERN_STAFF)) {
			return LANTERN_STAFF;
		}
		if (stack.is(Items.LAVA_BUCKET)) {
			return underWater ? 0 : FIRE;
		}
		if (stack.getItem() instanceof BlockItem item) {
			// a flame in the open goes out under water; a lantern's is behind glass
			if (underWater && (item.getBlock() instanceof BaseTorchBlock || item.getBlock() instanceof CampfireBlock)) {
				return 0;
			}
			return item.getBlock().defaultBlockState().getLightEmission();
		}
		return 0;
	}

	/** How bright the light a thing carries is: in either hand, lying on the ground, in flight, or burning. */
	public static int bright(final Entity entity) {
		if (entity.isOnFire() && !entity.isInWater()) {
			return FIRE;
		}
		boolean underWater = entity.isUnderWater();
		if (entity instanceof LivingEntity living) {
			return Math.max(bright(living.getMainHandItem(), underWater), bright(living.getOffhandItem(), underWater));
		}
		if (entity instanceof ItemEntity item) {
			return bright(item.getItem(), underWater);
		}
		if (entity instanceof ItemSupplier thrown) {
			return bright(thrown.getItem(), underWater);
		}
		return 0;
	}

	/** Each tick: every light carried near the camera looked at, and the ones that moved or changed spread again. */
	public static void tick(final Minecraft mc) {
		ClientLevel level = mc.level;
		if (level != litIn) {
			// a new world, or none: nothing carried over
			lights = new Int2ObjectOpenHashMap<>();
			lit = NONE;
			litIn = level;
		}
		if (level == null) {
			return;
		}
		ticks++;
		Int2ObjectMap<Light> now = new Int2ObjectOpenHashMap<>();
		if (enabled()) {
			net.minecraft.world.phys.Vec3 camera = mc.gameRenderer.mainCamera().position();
			for (Entity entity : level.entitiesForRendering()) {
				if (now.size() >= MOST) {
					break;
				}
				if (entity.isRemoved() || entity.position().distanceToSqr(camera) > REACH * REACH) {
					continue;
				}
				int bright = bright(entity);
				if (bright <= 0) {
					continue;
				}
				// a hand-held light glows from about where the hand is; one on the ground, from where it lies
				long at = BlockPos.containing(entity.getX(), entity.getY() + entity.getBbHeight() * 0.6, entity.getZ()).asLong();
				Light was = lights.get(entity.getId());
				now.put(entity.getId(), light(level, was, at, bright, (ticks + entity.getId()) % AGAIN == 0));
			}
		}
		boolean changed = now.size() != lights.size();
		for (Int2ObjectMap.Entry<Light> entry : now.int2ObjectEntrySet()) {
			Light was = lights.get(entry.getIntKey());
			if (was != entry.getValue()) {
				changed = true;
				redraw(level, entry.getValue());
				if (was != null) {
					redraw(level, was);
				}
			}
		}
		for (Int2ObjectMap.Entry<Light> entry : lights.int2ObjectEntrySet()) {
			if (!now.containsKey(entry.getIntKey())) {
				changed = true;
				redraw(level, entry.getValue());
			}
		}
		lights = now;
		if (changed) {
			Long2ByteMap merged = new Long2ByteOpenHashMap();
			for (Light light : now.values()) {
				for (Long2ByteMap.Entry block : light.reach().long2ByteEntrySet()) {
					byte b = block.getByteValue();
					if (b > merged.get(block.getLongKey())) {
						merged.put(block.getLongKey(), b);
					}
				}
			}
			lit = merged.isEmpty() ? NONE : merged;
		}
	}

	/**
	 * The light a carrier holds now: the one from before if it has not moved or changed, spread again if it has; and,
	 * now and then, spread again where it stands, kept as it was if the blocks round it have not changed.
	 */
	private static Light light(final ClientLevel level, final @Nullable Light was, final long at, final int bright, final boolean again) {
		if (was == null || was.at() != at || was.bright() != bright) {
			return Light.of(at, bright, spread(level, at, bright));
		}
		if (!again) {
			return was;
		}
		Long2ByteMap reach = spread(level, at, bright);
		return reach.equals(was.reach()) ? was : Light.of(at, bright, reach);
	}

	/** Spreads one light from where it starts, as the game spreads the light of a block that gives it. */
	public static Long2ByteMap spread(final BlockGetter level, final long start, final int bright) {
		Long2ByteMap reach = new Long2ByteOpenHashMap();
		LongArrayFIFOQueue open = new LongArrayFIFOQueue();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		reach.put(start, (byte) bright);
		open.enqueue(start);
		while (!open.isEmpty()) {
			long from = open.dequeueLong();
			int here = reach.get(from);
			if (here <= 1) {
				continue;
			}
			for (Direction direction : Direction.values()) {
				long to = BlockPos.offset(from, direction);
				pos.set(to);
				BlockState state = level.getBlockState(pos);
				// a solid wall takes it all, and so does the solid face of a slab or a stair; glass, leaves and water some
				// of it; the open a step a block
				if (state.canOcclude() && state.isSolidRender() || state.useShapeForLightOcclusion()
					&& Shapes.faceShapeOccludes(Shapes.empty(), state.getFaceOcclusionShape(direction.getOpposite()))) {
					continue;
				}
				int there = here - Math.max(1, state.getLightDampening());
				if (there > reach.get(to)) {
					reach.put(to, (byte) there);
					open.enqueue(to);
				}
			}
		}
		return reach;
	}

	/** Has the ground a light reaches drawn again, so it shows lit or unlit: only as far as it reached, not its full round. */
	private static void redraw(final ClientLevel level, final Light light) {
		level.setSectionRangeDirty(SectionPos.blockToSectionCoord(BlockPos.getX(light.low())), SectionPos.blockToSectionCoord(BlockPos.getY(light.low())),
			SectionPos.blockToSectionCoord(BlockPos.getZ(light.low())), SectionPos.blockToSectionCoord(BlockPos.getX(light.high())),
			SectionPos.blockToSectionCoord(BlockPos.getY(light.high())), SectionPos.blockToSectionCoord(BlockPos.getZ(light.high())));
	}

	/** Whether a shader pack is in use, asked of the shader loader if it is there; it carries hand-held light itself. */
	private static final class Shaders {
		private static final @Nullable Method INSTANCE;
		private static final @Nullable Method IN_USE;

		static {
			Method instance = null;
			Method inUse = null;
			if (FabricLoader.getInstance().isModLoaded("iris")) {
				try {
					Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
					instance = api.getMethod("getInstance");
					inUse = api.getMethod("isShaderPackInUse");
				} catch (ReflectiveOperationException | LinkageError e) {
					instance = null;
					inUse = null;
				}
			}
			INSTANCE = instance;
			IN_USE = inUse;
		}

		private Shaders() {
		}

		static boolean inUse() {
			if (INSTANCE == null || IN_USE == null) {
				return false;
			}
			try {
				return (boolean) IN_USE.invoke(INSTANCE.invoke(null));
			} catch (ReflectiveOperationException | RuntimeException e) {
				return false;
			}
		}
	}
}

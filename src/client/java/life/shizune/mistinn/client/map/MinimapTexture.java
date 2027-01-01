package life.shizune.mistinn.client.map;

import com.mojang.blaze3d.platform.NativeImage;
import java.lang.ref.WeakReference;
import life.shizune.mistinn.Mistinn;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

/**
 * The terrain under the minimap: one pixel per {@code scale} blocks around the player, coloured
 * like a vanilla map (block colour, lighter when the ground rises to the north, darker when it
 * falls). Redrawn a few times a second on the client from the chunks it already has.
 */
public final class MinimapTexture {
	public static final int SIZE = 64;
	public static final Identifier ID = Mistinn.id("minimap");
	private static final int UNKNOWN = 0xFF15181C;
	/** How many asks in a row a still map is left as it is before it is drawn again. */
	private static final int REDRAW_STILL = 8;
	/** Solid rock round the hunter's height, underground. */
	private static final int ROCK = 0xFF2A2724;
	/** Skylight at the eye at which the map goes underground, and at which it comes back up. */
	private static final int UNDERGROUND_IN = 1;
	private static final int UNDERGROUND_OUT = 6;
	private static boolean underground;

	private static DynamicTexture texture;
	private static int centreX;
	private static int centreZ;
	private static int drawnScale;
	private static int unchanged;
	/** The world it was last drawn in, known again but not kept: nothing is drawn once the hunter has left it. */
	private static WeakReference<ClientLevel> drawnIn = new WeakReference<>(null);

	private MinimapTexture() {
	}

	public static int centreX() {
		return centreX;
	}

	public static int centreZ() {
		return centreZ;
	}

	public static int scale() {
		return drawnScale;
	}

	public static boolean ready() {
		return texture != null;
	}

	public static void refresh(final Minecraft minecraft, final int scale) {
		ClientLevel level = minecraft.level;
		Player player = minecraft.player;
		if (level == null || player == null) {
			return;
		}
		if (texture == null) {
			texture = new DynamicTexture(() -> "mistinn minimap", SIZE, SIZE, true);
			minecraft.getTextureManager().register(ID, texture);
		}
		NativeImage pixels = texture.getPixels();
		if (pixels == null) {
			return;
		}
		// standing still, at the same scale in the same world: drawn again only now and then (for what changed round
		// the hunter), not each time it is asked
		boolean same = player.getBlockX() == centreX && player.getBlockZ() == centreZ && scale == drawnScale && level == drawnIn.get();
		if (same && ++unchanged < REDRAW_STILL) {
			return;
		}
		unchanged = 0;
		if (level != drawnIn.get()) {
			drawnIn = new WeakReference<>(level);
		}
		centreX = player.getBlockX();
		centreZ = player.getBlockZ();
		drawnScale = scale;
		underground = underground(level, player);
		boolean cave = level.dimensionType().hasCeiling() || underground;
		boolean remembered = !cave && level.dimension() == net.minecraft.world.level.Level.OVERWORLD;
		int playerY = player.getBlockY();
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

		for (int px = 0; px < SIZE; px++) {
			int wx = centreX + (px - SIZE / 2) * scale;
			int northY = Integer.MIN_VALUE;
			for (int pz = -1; pz < SIZE; pz++) {
				int wz = centreZ + (pz - SIZE / 2) * scale;
				if (!level.getChunkSource().hasChunk(wx >> 4, wz >> 4)) {
					if (pz >= 0) {
						// beyond what is loaded, the land as it was last seen, a shade dimmer
						int last = remembered ? life.shizune.mistinn.client.worldmap.ExploredMap.colourAt(wx, wz) : 0;
						pixels.setPixel(px, pz, last != 0 ? dim(last) : UNKNOWN);
					}
					northY = Integer.MIN_VALUE;
					continue;
				}
				int y = cave ? caveSurface(level, pos, wx, wz, playerY) : surface(level, pos, wx, wz);
				if (pz >= 0) {
					int colour = y == Integer.MIN_VALUE ? ROCK : colour(level, pos.set(wx, y, wz), y, northY);
					pixels.setPixel(px, pz, life.shizune.mistinn.client.dragon.DragonClient.beyond(wx, wz) ? night(colour) : colour);
				}
				northY = y;
			}
		}
		texture.upload();
	}

	/**
	 * Whether the hunter is down where the sky does not reach (a cave, a mine, a sealed room): the map then shows the
	 * floor they walk on, not the land overhead. It goes in at almost no skylight and out only at a good deal of it, so
	 * the mouth of a cave does not flicker between the two.
	 */
	private static boolean underground(final ClientLevel level, final Player player) {
		if (level.dimensionType().hasCeiling() || !level.dimensionType().hasSkyLight()) {
			return false;
		}
		BlockPos eye = BlockPos.containing(player.getEyePosition());
		if (level.canSeeSky(eye)) {
			return false;
		}
		int sky = level.getBrightness(net.minecraft.world.level.LightLayer.SKY, eye);
		return underground ? sky < UNDERGROUND_OUT : sky <= UNDERGROUND_IN;
	}

	/** The colour drawn at one pixel of the map (0 before it is first drawn). */
	public static int pixel(final int px, final int pz) {
		NativeImage pixels = texture == null ? null : texture.getPixels();
		return pixels == null ? 0 : pixels.getPixel(px, pz);
	}

	/** The colour solid rock is drawn in, underground. */
	public static int rock() {
		return ROCK;
	}

	/** Whether the map shows the floor underground now. */
	public static boolean cave() {
		return underground;
	}

	/** The top of the land here: what is seen of it, and not the roof nobody can see that some grounds are fought under. */
	private static int surface(final ClientLevel level, final BlockPos.MutableBlockPos pos, final int x, final int z) {
		int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
		if (!level.getBlockState(pos.set(x, top, z)).is(Blocks.BARRIER)) {
			return top;
		}
		int y = top;
		while (y > level.getMinY() && (level.getBlockState(pos.set(x, y, z)).is(Blocks.BARRIER) || level.getBlockState(pos).isAir())) {
			y--;
		}
		return y;
	}

	/**
	 * Under a ceiling (the Nether, or a cave) the map shows the floor the hunter can stand on near their own height:
	 * from head height down, the first ground with room above it. Where the rock is solid round their height, it is a
	 * wall ({@link Integer#MIN_VALUE}), drawn dark so the ways through stand out.
	 */
	private static int caveSurface(final ClientLevel level, final BlockPos.MutableBlockPos pos, final int x, final int z, final int playerY) {
		boolean room = false;
		for (int y = playerY + 2; y > playerY - 24; y--) {
			boolean air = !level.getBlockState(pos.set(x, y, z)).isSolid();
			if (air) {
				room = true;
			} else if (room) {
				return y;
			} else if (y < playerY - 1) {
				// no room anywhere from head height to the feet: solid rock
				return Integer.MIN_VALUE;
			}
		}
		return room ? playerY - 24 : Integer.MIN_VALUE;
	}

	/** What lies past the edge of a ground that is fought on: there, and no more than that. */
	private static int night(final int argb) {
		int r = 0x15 + (argb >> 16 & 0xFF) / 7;
		int g = 0x18 + (argb >> 8 & 0xFF) / 7;
		int b = 0x1C + (argb & 0xFF) / 7;
		return 0xFF000000 | r << 16 | g << 8 | b;
	}

	/** A remembered colour, a shade dimmer than the land in sight. */
	private static int dim(final int argb) {
		int r = (argb >> 16 & 0xFF) * 3 / 4;
		int g = (argb >> 8 & 0xFF) * 3 / 4;
		int b = (argb & 0xFF) * 3 / 4;
		return 0xFF000000 | r << 16 | g << 8 | b;
	}

	public static int colour(final ClientLevel level, final BlockPos pos, final int y, final int northY) {
		BlockState state = level.getBlockState(pos);
		MapColor mapColor = state.getMapColor(level, pos);
		if (mapColor == MapColor.NONE) {
			BlockPos below = pos.below();
			mapColor = level.getBlockState(below).getMapColor(level, below);
		}
		if (mapColor == MapColor.NONE) {
			return UNKNOWN;
		}
		MapColor.Brightness brightness = MapColor.Brightness.NORMAL;
		if (northY != Integer.MIN_VALUE) {
			if (y > northY) {
				brightness = MapColor.Brightness.HIGH;
			} else if (y < northY) {
				brightness = MapColor.Brightness.LOW;
			}
		}
		return 0xFF000000 | mapColor.calculateARGBColor(brightness);
	}
}

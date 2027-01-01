package life.shizune.mistinn.test;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import life.shizune.mistinn.hardship.Ferocity;
import life.shizune.mistinn.path.ApostleMove;
import life.shizune.mistinn.path.RustApostle;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.skytow.SkytowService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Whole bouts with 3412, a minute each, against hunters who fight in one way and no other: one who never lets them near,
 * one who stands and trades, one who goes round and round. The lines have to be a part of the fighting and not the whole
 * of it, spent no faster than they come home, and used on the one they are for: whoever keeps out of reach.
 */
public final class MistinnApostleBoutTest {
	private static final int HALF = 17;
	private static final int LASTS = 1200;
	/** How long the ground may take to be at work before the bout begins. */
	private static final int READY = 800;

	private enum Way {
		KEEPS_OFF, TRADES, CIRCLES
	}

	@GameTest(maxTicks = READY + LASTS + 40)
	public void oneWhoKeepsOff(final GameTestHelper helper) {
		// three at once: how often the silk comes out in a single minute is anything from three times to eleven
		List<Bout> bouts = Stream.of(175, 250, 275).map(high -> new Bout(helper, high, Way.KEEPS_OFF)).toList();
		int[] over = {0};
		bouts.forEach(bout -> bout.over(() -> {
			bout.told();
			bout.fair();
			if (++over[0] == bouts.size()) {
				helper.assertTrue(bouts.stream().mapToInt(Bout::lines).sum() >= 4 * bouts.size(),
					"whoever keeps out of reach is gone after on the silk: " + bouts.stream().map(each -> each.made).toList());
				helper.succeed();
			}
		}));
	}

	@GameTest(maxTicks = READY + LASTS + 40)
	public void oneWhoTrades(final GameTestHelper helper) {
		Bout bout = new Bout(helper, 200, Way.TRADES);
		bout.over(() -> {
			bout.told();
			helper.assertTrue(bout.lines() * 3 < bout.all(), "beside them already, a line is the exception: " + bout.made);
			bout.fair();
			helper.succeed();
		});
	}

	@GameTest(maxTicks = READY + LASTS + 40)
	public void oneWhoCircles(final GameTestHelper helper) {
		Bout bout = new Bout(helper, 225, Way.CIRCLES);
		bout.over(() -> {
			bout.told();
			bout.fair();
			helper.succeed();
		});
	}

	/** One bout, and what 3412 did in it. */
	private static final class Bout {
		private final GameTestHelper helper;
		private final Way way;
		private final Vec3 middle;
		private final RustApostle apostle;
		private final ServerPlayer hunter;
		final Map<ApostleMove, Integer> made = new EnumMap<>(ApostleMove.class);
		private int struck;
		private int ticks;
		/** The last few things done, and what was being done when the floor ran out under them; null while it has not. */
		private final java.util.ArrayDeque<String> lately = new java.util.ArrayDeque<>();
		private String fell;
		private long began = -1L;
		private Runnable over = () -> { };

		Bout(final GameTestHelper helper, final int high, final Way way) {
			this.helper = helper;
			this.way = way;
			ServerLevel level = helper.getLevel();
			BlockPos floor = helper.absolutePos(new BlockPos(1, high, 1));
			for (BlockPos stone : BlockPos.betweenClosed(floor.offset(-HALF, -1, -HALF), floor.offset(HALF, -1, HALF))) {
				level.setBlockAndUpdate(stone, Blocks.SMOOTH_STONE.defaultBlockState());
			}
			MockHunter.hold(level, floor, HALF);
			// railed, as every place this is fought in is
			for (BlockPos rail : BlockPos.betweenClosed(floor.offset(-HALF, 0, -HALF), floor.offset(HALF, 7, HALF))) {
				if (Math.abs(rail.getX() - floor.getX()) == HALF || Math.abs(rail.getZ() - floor.getZ()) == HALF) {
					level.setBlockAndUpdate(rail, Blocks.BARRIER.defaultBlockState());
				}
			}
			this.middle = Vec3.atBottomCenterOf(floor);
			this.hunter = MockHunter.in(helper, GameType.SURVIVAL);
			this.hunter.teleportTo(level, this.middle.x, this.middle.y, this.middle.z - 5.0, Set.of(), 0.0F, 0.0F, true);
			this.hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
			this.apostle = MistinnEntities.RUST_APOSTLE.create(level, EntitySpawnReason.COMMAND);
			helper.assertTrue(this.apostle != null, "one of them can be made");
			this.apostle.snapTo(this.middle.x, this.middle.y, this.middle.z + 5.0, 180.0F, 0.0F);
			level.addFreshEntity(this.apostle);
			this.apostle.spar(this.hunter, 1.0F, 1.0F, Ferocity.MADE, null, false);
		}

		/** Has it fought, and then looks at what came of it. */
		void over(final Runnable then) {
			this.over = then;
			this.helper.onEachTick(this::tick);
		}

		/** Whether all the ground is at work: until it is neither of them moves, and the minute would be running out before the first blow. */
		private boolean ready() {
			for (int x = -HALF; x <= HALF; x += HALF) {
				for (int z = -HALF; z <= HALF; z += HALF) {
					if (!this.helper.getLevel().isPositionEntityTicking(BlockPos.containing(this.middle).offset(x, 0, z))) {
						return false;
					}
				}
			}
			return true;
		}

		private void tick() {
			if (this.ticks >= LASTS || this.ticks == 0 && !this.ready()) {
				return;
			}
			if (++this.ticks == LASTS) {
				this.over.run();
				return;
			}
			if (this.hunter.getHealth() < this.hunter.getMaxHealth()) {
				this.struck++;
			}
			// neither may fall: what is looked at is how it is fought, not how it ends
			this.hunter.setHealth(this.hunter.getMaxHealth());
			this.apostle.setHealth(this.apostle.getMaxHealth());
			if (this.apostle.move() != null && this.apostle.moveStart() != this.began) {
				this.began = this.apostle.moveStart();
				this.made.merge(this.apostle.move(), 1, Integer::sum);
				this.lately.add(this.apostle.move().id + " at " + this.where());
				if (this.lately.size() > 4) {
					this.lately.removeFirst();
				}
			}
			if (this.fell == null && this.apostle.getY() < this.middle.y - 0.2) {
				this.fell = this.lately + ", then " + this.where();
			}
			Vec3 to = this.apostle.position().subtract(this.hunter.position()).multiply(1.0, 0.0, 1.0);
			double off = to.length();
			Vec3 toward = off < 0.01 ? new Vec3(0.0, 0.0, 1.0) : to.scale(1.0 / off);
			Vec3 side = new Vec3(-toward.z, 0.0, toward.x);
			Vec3 home = this.middle.subtract(this.hunter.position()).multiply(1.0, 0.0, 1.0);
			boolean edge = home.length() > HALF - 4.0;
			Vec3 go = switch (this.way) {
				case KEEPS_OFF -> off < 9.0 ? edge ? side.add(home.normalize()).scale(0.6) : toward.scale(-1.0) : Vec3.ZERO;
				case TRADES -> off > 2.6 ? toward : Vec3.ZERO;
				case CIRCLES -> side.add(toward.scale(off > 4.5 ? 0.6 : -0.4)).normalize();
			};
			Vec3 at = this.hunter.position().add(go.scale(this.way == Way.KEEPS_OFF ? 0.26 : 0.2)).add(this.hunter.getDeltaMovement().multiply(1.0, 0.0, 1.0));
			at = new Vec3(Math.clamp(at.x, this.middle.x - HALF + 1.0, this.middle.x + HALF - 1.0), this.middle.y, Math.clamp(at.z, this.middle.z - HALF + 1.0, this.middle.z + HALF - 1.0));
			this.hunter.setDeltaMovement(this.hunter.getDeltaMovement().scale(0.55));
			this.hunter.snapTo(at.x, at.y, at.z, (float) Math.toDegrees(Math.atan2(-toward.x, toward.z)), 0.0F);
			this.hunter.setOnGround(true);
			if (this.way != Way.KEEPS_OFF && off < 3.2 && this.ticks % 18 == 0) {
				this.hunter.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
				this.hunter.attack(this.apostle);
			}
		}

		private String where() {
			Vec3 at = this.apostle.position().subtract(this.middle);
			return String.format(java.util.Locale.ROOT, "%.1f %.1f %.1f", at.x, at.y, at.z);
		}

		int lines() {
			return this.count(true);
		}

		/** Everything done, lines and all. */
		int all() {
			return this.made.values().stream().mapToInt(Integer::intValue).sum();
		}

		int blows() {
			return this.count(false);
		}

		private int count(final boolean tows) {
			return this.made.entrySet().stream().filter(made -> tows ? made.getKey().tows() && made.getKey() != ApostleMove.TOW_SNAPPED : made.getKey().blow() && !made.getKey().tows())
				.mapToInt(Map.Entry::getValue).sum();
		}

		/** No more lines than the bugs allow, and never so many that they are all there is. */
		void fair() {
			int most = SkytowService.BUGS + LASTS * SkytowService.BUGS / SkytowService.BACK_TICKS + 1;
			this.helper.assertTrue(this.apostle.tow.let <= most, "no more lines than bugs come home: " + this.apostle.tow.let + " of " + most);
			this.helper.assertTrue(this.lines() * 2 < this.all(), "the blade and the feet are still what it is about: " + this.made);
			this.helper.assertTrue(this.fell == null, "and nothing has taken them off the floor: " + this.fell);
		}

		void told() {
			System.out.println("[mistinn bout] " + this.way + " lines " + this.lines() + " (let " + this.apostle.tow.let + ", folded " + this.apostle.tow.folded + ", cut "
				+ this.apostle.tow.cut + ", followed " + this.apostle.tow.followed + "), blows " + this.blows() + ", ticks struck " + this.struck + " " + this.made);
		}
	}
}

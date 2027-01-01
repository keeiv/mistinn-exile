package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.hunt.GreatBeast;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * How often the mod's enemies land a blow on a hunter who does nothing but stand there. One that hardly ever does is one a
 * player would say stood about. Always: that the great beasts whose blows once came down past a hunter right in front of
 * them do not go long without one. Asked for with {@code -Dmistinn.still=true}: every enemy for a minute, met from behind,
 * from either side and from before, as a measure and not a check. {@code -Dmistinn.still.kinds=a,b} for only those, and
 * {@code -Dmistinn.still.trace=true} for every move a great beast makes, how far off it is and how far from facing them.
 */
public final class MistinnStillHunterTest {
	private static final boolean ASKED = Boolean.getBoolean("mistinn.still");
	private static final int SIDES = ASKED ? 4 : 2;
	private static final int KINDS = ASKED ? 3 : 4;
	private static final int ROUND = ASKED ? 1200 : 700;
	/** The longest a hunter may stand untouched, in ticks, before the beast counts as one that only stands about. */
	private static final int SPARED = 350;
	private static final String ALWAYS = "stormhide_mist,greatpincer,dunecoil_tide,scorchwing_rime";
	private static final int HALF = 32;
	private static final Map<UUID, Integer> HITS = new HashMap<>();
	private static final boolean TRACE = Boolean.getBoolean("mistinn.still.trace");
	private static boolean heard;

	/** One enemy and its hunter. */
	private static final class Bout {
		private final ServerLevel level;
		private final BlockPos middle;
		private final Mob foe;
		private final ServerPlayer hunter;
		private int had;
		private int since;
		private int longest;
		private int move = -1;

		Bout(final ServerLevel level, final BlockPos middle, final EntityType<?> type, final int side) {
			this.level = level;
			this.middle = middle;
			level.getEntitiesOfClass(Mob.class, new AABB(middle).inflate(HALF + 20.0)).forEach(Mob::discard);
			this.hunter = MockHunter.in(level, GameType.SURVIVAL);
			this.hunter.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
			this.stands();
			this.foe = (Mob) type.create(level, EntitySpawnReason.COMMAND);
			this.foe.snapTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 14.5, 180.0F + side * 90.0F, 0.0F);
			this.foe.setYBodyRot(180.0F + side * 90.0F);
			this.foe.setPersistenceRequired();
			level.addFreshEntity(this.foe);
			HITS.put(this.hunter.getUUID(), 0);
		}

		private void stands() {
			this.hunter.teleportTo(this.level, this.middle.getX() + 0.5, this.middle.getY(), this.middle.getZ() + 0.5, Set.of(), 0.0F, 0.0F, true);
		}

		void step(final int tick) {
			BodyService.restoreAll(this.hunter);
			this.hunter.getFoodData().setFoodLevel(20);
			if (tick % 20 == 0) {
				if (!this.hunter.position().closerThan(Vec3.atBottomCenterOf(this.middle), 3.0)) {
					this.stands();
				}
				if (this.foe.getTarget() == null) {
					this.foe.setTarget(this.hunter);
				}
			}
			int now = HITS.get(this.hunter.getUUID());
			this.since = now > this.had ? 0 : this.since + 1;
			this.longest = Math.max(this.longest, this.since);
			this.had = now;
			if (TRACE && this.foe instanceof GreatBeast beast && beast.move() != this.move) {
				this.move = beast.move();
				Vec3 to = this.hunter.position().subtract(beast.position());
				float turned = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(to.z, to.x)) - 90.0F - beast.getYRot());
				Mistinn.LOGGER.info("[mistinn still] {} {} at {}: move {}, {} off, turned {}, {} landed", name(beast), this.middle.getX(), tick, this.move,
					Math.round(to.length() * 10.0) / 10.0, Math.round(turned), now);
			}
		}

		static String name(final Mob foe) {
			return BuiltInRegistries.ENTITY_TYPE.getKey(foe.getType()).getPath();
		}

		void over() {
			this.foe.discard();
			this.level.getEntitiesOfClass(Mob.class, new AABB(this.middle).inflate(HALF + 20.0)).forEach(Mob::discard);
			this.level.getServer().getPlayerList().remove(this.hunter);
		}
	}

	@GameTest(maxTicks = 90000)
	public void howOftenItLands(final GameTestHelper helper) {
		if (!heard) {
			heard = true;
			ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
				if (amount > 0.0F && source.getEntity() instanceof Mob) {
					HITS.computeIfPresent(entity.getUUID(), (who, many) -> many + 1);
				}
				return true;
			});
		}
		List<String> wanted = Arrays.stream(System.getProperty("mistinn.still.kinds", ASKED ? "" : ALWAYS).split(",")).filter(each -> !each.isBlank()).toList();
		ServerLevel level = helper.getLevel();
		List<EntityType<?>> kinds = new ArrayList<>();
		for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
			Identifier id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
			if (id.getNamespace().equals(Mistinn.MOD_ID)
				&& (wanted.isEmpty() ? type.create(level, EntitySpawnReason.COMMAND) instanceof Enemy : wanted.contains(id.getPath()))) {
				kinds.add(type);
			}
		}
		List<BlockPos> grounds = new ArrayList<>();
		for (int i = 0; i < KINDS * SIDES; i++) {
			BlockPos middle = new BlockPos(-800 + 160 * i, 200, -41000);
			MockHunter.force(level, middle, HALF + 8, true);
			BlockPos.betweenClosed(middle.offset(-HALF, -1, -HALF), middle.offset(HALF, -1, HALF)).forEach(at -> level.setBlock(at, Blocks.BEDROCK.defaultBlockState(), 2));
			grounds.add(middle);
		}
		List<Bout> bouts = new ArrayList<>();
		int[] at = {0, 0};
		helper.onEachTick(() -> {
			if (bouts.isEmpty()) {
				if (at[0] >= kinds.size()) {
					helper.succeed();
					return;
				}
				for (int i = 0; i < KINDS * SIDES && at[0] + i / SIDES < kinds.size(); i++) {
					bouts.add(new Bout(level, grounds.get(i), kinds.get(at[0] + i / SIDES), i % SIDES));
				}
				at[1] = 0;
			}
			at[1]++;
			bouts.forEach(bout -> bout.step(at[1]));
			if (at[1] >= ROUND) {
				for (int i = 0; i < bouts.size(); i += SIDES) {
					List<Bout> four = bouts.subList(i, i + SIDES);
					Mistinn.LOGGER.info(String.format(Locale.ROOT, "[mistinn still] %-22s lands %s in %d ticks, longest without %s", Bout.name(four.getFirst().foe),
						four.stream().map(bout -> bout.had).toList(), ROUND, four.stream().map(bout -> bout.longest).toList()));
				}
				List<String> spared = bouts.stream().filter(bout -> bout.longest > SPARED)
					.map(bout -> Bout.name(bout.foe) + " " + bout.longest).toList();
				bouts.forEach(Bout::over);
				bouts.clear();
				if (!ASKED) {
					helper.assertTrue(spared.isEmpty(), "a hunter who never moved was left untouched for too long by: " + spared);
				}
				at[0] += KINDS;
			}
		});
	}
}

package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;

/**
 * A measure, not a check (run only when named): what each of the mod's creatures costs, a few kinds at a time standing
 * before a hunter they can go for. One line for each kind in the log, in microseconds. {@code -Dmistinn.cost=a,b} for
 * only those kinds, and {@code -Dmistinn.perch=14} for a hunter standing that high up on a pillar, where nothing that
 * walks can get to them: the dearest thing a creature can do is to look for a way that is not there.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnCreatureCostTest implements FabricClientGameTest {
	/** How many kinds stand there at a time, and how many of each. */
	private static final int KINDS = 6;
	private static final int EACH = 2;
	private static final int SETTLE = 20;
	private static final int MEASURE = 60;
	private static final int PERCH = Integer.getInteger("mistinn.perch", 0);

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (!Arrays.asList(System.getProperty("mistinn.only", "").split(",")).contains(getClass().getSimpleName())) {
			return;
		}
		List<String> wanted = Arrays.stream(System.getProperty("mistinn.cost", "").split(",")).filter(each -> !each.isBlank()).toList();
		List<String> lines = new ArrayList<>();
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("gamerule advance_time false");
			// they are to go for the hunter, and the hunter to live through it
			world.getServer().runCommand("effect give @a minecraft:resistance infinite 4 true");
			List<EntityType<?>> kinds = new ArrayList<>();
			double[] ground = new double[1];
			world.getServer().runOnServer(server -> {
				ServerPlayer first = server.getPlayerList().getPlayers().getFirst();
				ground[0] = first.getY();
				for (int y = 0; y < PERCH; y++) {
					first.level().setBlockAndUpdate(BlockPos.containing(0.5, ground[0] + y, 0.5), Blocks.OBSIDIAN.defaultBlockState());
				}
				for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
					String name = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
					if (BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace().equals(Mistinn.MOD_ID) && (wanted.isEmpty() || wanted.contains(name))
						&& type.create(server.overworld(), EntitySpawnReason.COMMAND) instanceof Mob) {
						kinds.add(type);
					}
				}
			});
			for (int from = 0; from < kinds.size(); from += KINDS) {
				List<EntityType<?>> now = kinds.subList(from, Math.min(kinds.size(), from + KINDS));
				List<Entity> there = new ArrayList<>();
				world.getServer().runOnServer(server -> {
					ServerPlayer hunter = server.getPlayerList().getPlayers().getFirst();
					ServerLevel level = hunter.level();
					hunter.setHealth(hunter.getMaxHealth());
					hunter.teleportTo(level, 0.5, ground[0] + PERCH, 0.5, java.util.Set.of(), 0.0F, 8.0F, true);
					for (int i = 0; i < now.size() * EACH; i++) {
						Entity each = now.get(i % now.size()).create(level, EntitySpawnReason.COMMAND);
						each.snapTo(0.5 + (i % 4 - 1.5) * 9.0, ground[0], 14.5 + i / 4 * 10.0, 180.0F, 0.0F);
						((Mob) each).setPersistenceRequired();
						level.addFreshEntity(each);
						there.add(each);
					}
				});
				context.waitTicks(SETTLE);
				Costs.start();
				context.waitTicks(MEASURE);
				Costs.stop();
				lines.addAll(Costs.lines());
				world.getServer().runOnServer(server -> {
					for (Entity each : server.overworld().getAllEntities()) {
						if (!(each instanceof net.minecraft.world.entity.player.Player)) {
							there.add(each);
						}
					}
					there.forEach(Entity::discard);
				});
				context.waitTicks(3);
			}
		}
		lines.stream().filter(line -> line.startsWith(Mistinn.MOD_ID)).sorted().forEach(line -> Mistinn.LOGGER.info("[mistinn cost] {}", line));
	}
}

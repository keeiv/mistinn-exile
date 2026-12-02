package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.enemy.NoiseService;
import life.shizune.mistinn.registry.MistinnEntities;
import life.shizune.mistinn.shore.GiltMoth;
import life.shizune.mistinn.shore.RimeHermit;
import life.shizune.mistinn.shore.SaltCorpse;
import life.shizune.mistinn.shore.ShoreDustItem;
import life.shizune.mistinn.shore.ShoreSpawner;
import life.shizune.mistinn.world.Builder;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import life.shizune.mistinn.world.Lighthouse;

/**
 * The two editions' own shore creatures and what they leave. A gilt moth finds a hunter by the light they carry and
 * leaves them dusted gold and shining, and loses them when the light is put away. A rime hermit lies dug in until a
 * hunter comes close, turns most of a blow on its bell from the front and none from behind, and its grip slows and
 * chills. Gilt dust scattered sets the fog's creatures near shining; a rime shard struck slows and chills them.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnShoreKinTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("time set noon");
			world.getServer().runCommand("weather clear");
			world.getServer().runCommand("difficulty normal");

			// the moth: drawn to a carried light
			int moth = world.getServer().computeOnServer(server -> {
				ServerPlayer player = ground(server);
				player.setGameMode(GameType.SURVIVAL);
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH));
				GiltMoth found = MistinnEntities.GILT_MOTH.create(server.overworld(), EntitySpawnReason.COMMAND);
				found.snapTo(player.getX() + 6.0, player.getY() + 1.5, player.getZ(), 0.0F, 0.0F);
				server.overworld().addFreshEntity(found);
				check(found.drawnTo() == player, "a gilt moth finds the hunter carrying a torch");
				check(!found.canAttack(player), "and means them no harm by itself");
				return found.getId();
			});
			boolean dusted = false;
			for (int i = 0; i < 20 && !dusted; i++) {
				context.waitTicks(10);
				dusted = world.getServer().computeOnServer(server -> player(server).hasEffect(MobEffects.GLOWING));
			}
			check(dusted, "it comes round the light and leaves the hunter dusted gold, shining");
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				GiltMoth found = (GiltMoth) server.overworld().getEntity(moth);
				check(found != null && found.distanceTo(player) < 4.0, "it keeps circling them");
				check(life.shizune.mistinn.achievement.AchievementService.has(player, life.shizune.mistinn.achievement.Achievement.GILT_DUSTED), "and being dusted gold is remembered");
				check(NoiseService.shining(player) && !NoiseService.hidden(player) && NoiseService.seen(player) > 0.0,
					"dusted gold, the hunter is seen by what hunts in the fog, light or no light, and cannot hide in the dark");
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				check(found.drawnTo() == null, "with the light put away, it loses them");
				found.discard();
				player.removeEffect(MobEffects.GLOWING);
			});

			// the hermit: dug in until a hunter comes close
			int hermit = world.getServer().computeOnServer(server -> {
				ServerPlayer player = player(server);
				player.setGameMode(GameType.CREATIVE);
				RimeHermit found = MistinnEntities.RIME_HERMIT.create(server.overworld(), EntitySpawnReason.COMMAND);
				found.snapTo(player.getX() + 8.0, player.getY(), player.getZ(), 0.0F, 0.0F);
				server.overworld().addFreshEntity(found);
				return found.getId();
			});
			context.waitTicks(10);
			world.getServer().runOnServer(server -> {
				RimeHermit found = (RimeHermit) server.overworld().getEntity(hermit);
				check(found != null && found.buried(), "a rime hermit lies dug in with no one near");
				ServerPlayer player = player(server);
				player.setGameMode(GameType.SURVIVAL);
				player.teleportTo(server.overworld(), found.getX() - 2.0, found.getY(), found.getZ(), Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(5);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				RimeHermit found = (RimeHermit) level.getEntity(hermit);
				ServerPlayer player = player(server);
				check(!found.buried(), "a hunter close by, it comes up");
				player.setGameMode(GameType.CREATIVE);

				SaltCorpse listener = MistinnEntities.SALT_CORPSE.create(level, EntitySpawnReason.COMMAND);
				listener.snapTo(found.getX(), found.getY(), found.getZ() + 12.0, 0.0F, 0.0F);
				level.addFreshEntity(listener);
				NoiseService.forget(listener);
				float front = blow(level, found, player, 1.5);
				check(NoiseService.heard(listener) != null, "and its bell, struck, rings out to what hunts by ear twelve blocks off");
				listener.discard();
				float back = blow(level, found, player, -1.5);
				check(front > 0.0F && front < back * 0.6F, "its bell turns most of a blow from the front (" + front + " taken against " + back + " from behind)");
				check(life.shizune.mistinn.achievement.AchievementService.has(player, life.shizune.mistinn.achievement.Achievement.BELL_BEHIND), "and striking it round the back is remembered");

				player.setGameMode(GameType.SURVIVAL);
				player.removeEffect(MobEffects.SLOWNESS);
				player.setTicksFrozen(0);
				found.doHurtTarget(level, player);
				check(player.hasEffect(MobEffects.SLOWNESS) && player.getTicksFrozen() > 0, "its grip slows the hunter and starts them freezing");
				player.removeEffect(MobEffects.SLOWNESS);
				player.setTicksFrozen(0);
				player.setHealth(player.getMaxHealth());
				player.setGameMode(GameType.CREATIVE);
				found.discard();
			});

			// in a lighthouse's mist, the spawner brings each up where it belongs: the moth on the wing, the hermit dug into solid ground
			BlockPos lighthouse = world.getServer().computeOnServer(server -> {
				ServerPlayer player = player(server);
				ServerLevel level = server.overworld();
				int x = player.getBlockX() + 260;
				int z = player.getBlockZ();
				level.getChunk(x >> 4, z >> 4);
				BlockPos floor = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
				return Lighthouse.lighthouse(new Builder(level, floor, RandomSource.create(5L)));
			});
			context.waitTicks(4);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				ServerLevel level = server.overworld();
				int x = lighthouse.getX() - 50;
				int z = lighthouse.getZ();
				level.getChunk(x >> 4, z >> 4);
				player.teleportTo(level, x + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5, Set.of(), 0.0F, 0.0F, true);
			});
			context.waitTicks(20);
			world.getServer().runOnServer(server -> {
				ServerPlayer player = player(server);
				ServerLevel level = server.overworld();
				// the mist's own creatures already round the hunter would fill its round before these could come
				level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, player.getBoundingBox().inflate(ShoreSpawner.NEAR))
					.forEach(net.minecraft.world.entity.Mob::discard);
				GiltMoth up = null;
				RimeHermit dug = null;
				for (int i = 0; i < 40 && (up == null || dug == null); i++) {
					if (up == null && ShoreSpawner.tryOnce(player, MistinnEntities.GILT_MOTH) instanceof GiltMoth found) {
						up = found;
					}
					if (dug == null && ShoreSpawner.tryOnce(player, MistinnEntities.RIME_HERMIT) instanceof RimeHermit found) {
						dug = found;
					}
				}
				check(up != null && dug != null, "the mist brings up a gilt moth and a rime hermit when asked for them");
				BlockPos under = dug.blockPosition().below();
				check(dug.buried() && level.getFluidState(dug.blockPosition()).isEmpty()
					&& level.getBlockState(under).isFaceSturdy(level, under, net.minecraft.core.Direction.UP), "the hermit lies dug into solid ground, not in the shallows");
				int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, up.getBlockX(), up.getBlockZ());
				check(up.isAlive() && up.isNoGravity() && up.getY() >= ground + 1.0, "the moth comes up on the wing, above the ground");
				int moths = level.getEntitiesOfClass(GiltMoth.class, player.getBoundingBox().inflate(ShoreSpawner.NEAR)).size();
				check(moths >= 1 && ShoreSpawner.round(level, player) <= ShoreSpawner.CAP, "a moth may bring a second, never past the round's cap (" + moths + " moths)");
				level.getEntitiesOfClass(GiltMoth.class, player.getBoundingBox().inflate(ShoreSpawner.NEAR)).forEach(GiltMoth::discard);
				up.discard();
				dug.discard();
			});

			// what they leave
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				SaltCorpse near = MistinnEntities.SALT_CORPSE.create(level, EntitySpawnReason.COMMAND);
				near.snapTo(player.getX() + 3.0, player.getY(), player.getZ(), 0.0F, 0.0F);
				near.setNoAi(true);
				level.addFreshEntity(near);
				SaltCorpse far = MistinnEntities.SALT_CORPSE.create(level, EntitySpawnReason.COMMAND);
				far.snapTo(player.getX() + 8.0, player.getY(), player.getZ(), 0.0F, 0.0F);
				far.setNoAi(true);
				level.addFreshEntity(far);

				check(ShoreDustItem.spread(level, player, ShoreDustItem.Kind.GILT_DUST) >= 2 && near.hasEffect(MobEffects.GLOWING)
					&& far.hasEffect(MobEffects.GLOWING), "gilt dust scattered sets the fog's creatures near shining, out to ten blocks");
				check(!player.hasEffect(MobEffects.GLOWING), "but not the hunter who threw it");

				check(ShoreDustItem.spread(level, player, ShoreDustItem.Kind.RIME_SHARD) >= 1 && near.hasEffect(MobEffects.SLOWNESS)
					&& near.getTicksFrozen() > 0, "a rime shard struck slows and chills what is close");
				check(!far.hasEffect(MobEffects.SLOWNESS), "and not what stands further off");
				// a material that goes straight into the pockets still unlocks what it makes, as it would on the hotbar
				net.minecraft.resources.ResourceKey<net.minecraft.world.item.crafting.Recipe<?>> giltArrow = net.minecraft.resources.ResourceKey.create(
					net.minecraft.core.registries.Registries.RECIPE, life.shizune.mistinn.Mistinn.id("gilt_arrow"));
				player.resetRecipes(java.util.List.of(level.getServer().getRecipeManager().byKey(giltArrow).orElseThrow()));
				net.minecraft.advancements.AdvancementHolder unlock = level.getServer().getAdvancements().get(life.shizune.mistinn.Mistinn.id("recipes/gilt_arrow"));
				for (String criterion : java.util.List.of("has_the_recipe", "has_material")) {
					player.getAdvancements().revoke(unlock, criterion);
				}
				// the pockets start without it, so its coming in is new
				life.shizune.mistinn.grid.GridService.set(player, life.shizune.mistinn.grid.GridService.get(player).with(life.shizune.mistinn.grid.Area.POCKETS, java.util.List.of()));
				check(!player.getRecipeBook().contains(giltArrow), "the gilt arrow's recipe is not known yet");
				life.shizune.mistinn.grid.GridService.set(player, life.shizune.mistinn.grid.GridService.get(player).with(life.shizune.mistinn.grid.Area.POCKETS,
					java.util.List.of(new life.shizune.mistinn.grid.Placed(0, 3, 0, false, new ItemStack(life.shizune.mistinn.registry.MistinnItems.GILT_DUST)))));
				check(player.getRecipeBook().contains(giltArrow), "gilt dust in the pockets unlocks the gilt arrow's recipe");
				// a gilded hunter's own is the gilt dust; the shard is had only in trade
				player.setGameMode(GameType.SURVIVAL);
				check(!life.shizune.mistinn.achievement.AchievementService.has(player, life.shizune.mistinn.achievement.Achievement.TRADED), "nothing traded yet");
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(life.shizune.mistinn.registry.MistinnItems.GILT_DUST));
				player.getItemInHand(InteractionHand.MAIN_HAND).use(level, player, InteractionHand.MAIN_HAND);
				check(!life.shizune.mistinn.achievement.AchievementService.has(player, life.shizune.mistinn.achievement.Achievement.TRADED), "a gilded hunter's own gilt dust is not a trade");
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(life.shizune.mistinn.registry.MistinnItems.RIME_SHARD));
				player.getItemInHand(InteractionHand.MAIN_HAND).use(level, player, InteractionHand.MAIN_HAND);
				check(life.shizune.mistinn.achievement.AchievementService.has(player, life.shizune.mistinn.achievement.Achievement.TRADED), "but a rime shard, had from the other edition, is");
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				player.removeAllEffects();
				player.setGameMode(GameType.CREATIVE);
				near.discard();
				far.discard();

				// and how a hunter alone comes by the other edition's: now and then the station packs some in with an order
				check(life.shizune.mistinn.supply.SupplyService.traded(life.shizune.mistinn.edition.Edition.GOLD, 0.0F).is(life.shizune.mistinn.registry.MistinnItems.RIME_SHARD)
					&& life.shizune.mistinn.supply.SupplyService.traded(life.shizune.mistinn.edition.Edition.SILVER, 0.0F).is(life.shizune.mistinn.registry.MistinnItems.GILT_DUST),
					"a supply barrel now and then holds the other edition's: a rime shard for a gilded hunter, gilt dust for a frostsilver one");
				check(life.shizune.mistinn.supply.SupplyService.traded(life.shizune.mistinn.edition.Edition.GOLD, 0.99F).isEmpty(), "and most often nothing more");
			});

			// a look at each, up close
			int seen = world.getServer().computeOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = ground(server);
				player.setGameMode(GameType.CREATIVE);
				player.connection.teleport(player.getX(), player.getY(), player.getZ(), 0.0F, 25.0F);
				GiltMoth look = MistinnEntities.GILT_MOTH.create(level, EntitySpawnReason.COMMAND);
				look.snapTo(player.getX(), player.getEyeY() - 0.9, player.getZ() + 1.4, 150.0F, 0.0F);
				look.setNoAi(true);
				level.addFreshEntity(look);
				return look.getId();
			});
			context.waitTicks(20);
			context.takeScreenshot("shore-kin-01-moth");
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				level.getEntity(seen).discard();
				player.connection.teleport(player.getX(), player.getY(), player.getZ(), 0.0F, 35.0F);
				RimeHermit crab = MistinnEntities.RIME_HERMIT.create(level, EntitySpawnReason.COMMAND);
				crab.snapTo(player.getX(), player.getY(), player.getZ() + 2.2, 200.0F, 0.0F);
				crab.setYBodyRot(200.0F);
				crab.setYHeadRot(200.0F);
				crab.setNoAi(true);
				level.addFreshEntity(crab);
				crab.emerge();
			});
			context.waitTicks(30);
			context.takeScreenshot("shore-kin-02-hermit");
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				level.getEntitiesOfClass(RimeHermit.class, player(server).getBoundingBox().inflate(6.0)).forEach(RimeHermit::digIn);
			});
			context.waitTicks(10);
			context.takeScreenshot("shore-kin-03-dug-in");
		}
	}

	/** Strikes the hermit from in front (ahead > 0) or behind, as it faces south; how much it took. */
	private static float blow(final ServerLevel level, final RimeHermit hermit, final ServerPlayer player, final double ahead) {
		hermit.setHealth(hermit.getMaxHealth());
		hermit.setInvulnerableTime(0);
		player.teleportTo(level, hermit.getX(), hermit.getY(), hermit.getZ() + ahead, Set.of(), 0.0F, 0.0F, true);
		hermit.setYRot(0.0F);
		hermit.yBodyRot = 0.0F;
		hermit.yHeadRot = 0.0F;
		float before = hermit.getHealth();
		hermit.hurtServer(level, player.damageSources().playerAttack(player), 8.0F);
		return before - hermit.getHealth();
	}

	/** The hunter, set down on open ground. */
	private static ServerPlayer ground(final MinecraftServer server) {
		ServerPlayer player = player(server);
		ServerLevel level = server.overworld();
		int x = player.getBlockX();
		int z = player.getBlockZ();
		player.teleportTo(level, x + 0.5, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z + 0.5, Set.of(), 0.0F, 0.0F, true);
		return player;
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn shore kin] ok: " + what);
	}
}

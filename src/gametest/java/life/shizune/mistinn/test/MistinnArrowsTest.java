package life.shizune.mistinn.test;

import java.util.Set;
import life.shizune.mistinn.weapon.ElementArrow;
import life.shizune.mistinn.weapon.Shock;
import life.shizune.mistinn.weapon.SkeletonAmmo;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/**
 * The blast, frost and shock arrows: arrows a bow can loose; the shock jolts the weapon out of a hand (a hunter's and a
 * creature's); the frost leaves one slowed and shivering; the blast goes off and breaks no block. And a skeleton
 * carrying such arrows looses them. A bow finds arrows carried in the backpack when none are in hand or on the hotbar.
 */
@SuppressWarnings("UnstableApiUsage")
public final class MistinnArrowsTest implements FabricClientGameTest {
	private static final int Y = 200;

	@Override
	public void runTest(final ClientGameTestContext context) {
		if (TestFilter.skip(getClass())) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getConnection().waitForChunksRender();
			world.getServer().runCommand("gamemode survival @a");
			world.getServer().runCommand("gamerule spawn_mobs false");
			world.getServer().runCommand("gamerule advance_time false");
			world.getServer().runCommand("time set 6000");
			context.waitTicks(20);
			BlockPos[] at = new BlockPos[1];
			Zombie[] zombies = new Zombie[3];
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				ServerPlayer player = player(server);
				player.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100000, 4, false, false));
				at[0] = player.blockPosition().atY(Y);
				BlockPos p = at[0];
				for (int x = -12; x <= 12; x++) {
					for (int z = -12; z <= 12; z++) {
						level.setBlock(p.offset(x, -1, z), Blocks.STONE.defaultBlockState(), 2);
						for (int y = 0; y <= 5; y++) {
							level.setBlock(p.offset(x, y, z), Blocks.AIR.defaultBlockState(), 2);
						}
					}
				}
				for (ElementArrow.Kind kind : ElementArrow.Kind.values()) {
					check(new ItemStack(kind.item()).is(ItemTags.ARROWS), kind.id + " is an arrow a bow can loose");
				}
				// arrows carried in the backpack: a bow finds them with none in hand or on the hotbar, and spends them from there
				player.getInventory().clearContent();
				ItemStack bow = new ItemStack(Items.BOW);
				check(player.getProjectile(bow).isEmpty(), "with no arrow anywhere, a bow finds none");
				life.shizune.mistinn.grid.GridInventory packed = life.shizune.mistinn.grid.GridService.get(player)
					.withBackpack(new ItemStack(life.shizune.mistinn.registry.MistinnItems.BACKPACKS.getFirst()));
				packed = packed.with(life.shizune.mistinn.grid.Area.BACKPACK,
					java.util.List.of(new life.shizune.mistinn.grid.Placed(0, 0, 0, false, new ItemStack(Items.ARROW, 5))));
				life.shizune.mistinn.grid.GridService.set(player, packed);
				ItemStack found = player.getProjectile(bow);
				check(found.is(Items.ARROW) && found.getCount() == 5, "with arrows only in the backpack, a bow finds them there");
				found.shrink(1);
				life.shizune.mistinn.grid.GridAmmo.settle();
				check(life.shizune.mistinn.grid.GridService.get(player).items(life.shizune.mistinn.grid.Area.BACKPACK).getFirst().stack().getCount() == 4,
					"and the one it looses is gone from the backpack");
				// moved before the shot was settled: what was spent is still taken, from wherever the arrows went
				ItemStack lent = player.getProjectile(bow);
				life.shizune.mistinn.grid.GridInventory moved = life.shizune.mistinn.grid.GridService.get(player);
				moved = moved.with(life.shizune.mistinn.grid.Area.BACKPACK, java.util.List.of())
					.with(life.shizune.mistinn.grid.Area.POCKETS, java.util.List.of(new life.shizune.mistinn.grid.Placed(0, 2, 0, false, new ItemStack(Items.ARROW, 4))));
				life.shizune.mistinn.grid.GridService.set(player, moved);
				lent.shrink(1);
				life.shizune.mistinn.grid.GridAmmo.settle();
				check(life.shizune.mistinn.grid.GridService.get(player).items(life.shizune.mistinn.grid.Area.POCKETS).getFirst().stack().getCount() == 3,
					"and arrows moved before the shot was settled still give up the one loosed, no arrow gained");
				player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SPECTRAL_ARROW, 1));
				check(player.getProjectile(bow).is(Items.SPECTRAL_ARROW), "an arrow in hand still comes first");
				player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
				life.shizune.mistinn.grid.GridAmmo.settle();
				// a real shot: the bow drawn and let go, arrows only in the backpack
				net.minecraft.world.level.GameType mode = player.gameMode();
				player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
				life.shizune.mistinn.grid.GridService.set(player, life.shizune.mistinn.grid.GridService.get(player)
					.with(life.shizune.mistinn.grid.Area.POCKETS, java.util.List.of())
					.with(life.shizune.mistinn.grid.Area.BACKPACK, java.util.List.of(new life.shizune.mistinn.grid.Placed(0, 0, 0, false, new ItemStack(Items.ARROW, 5)))));
				player.setItemInHand(InteractionHand.MAIN_HAND, bow);
				((net.minecraft.world.item.BowItem) Items.BOW).releaseUsing(bow, level, player, bow.getUseDuration(player) - 20);
				check(!level.getEntitiesOfClass(net.minecraft.world.entity.projectile.arrow.AbstractArrow.class, player.getBoundingBox().inflate(4.0),
					a -> a.getOwner() == player).isEmpty(), "drawn and let go, the bow looses an arrow from the backpack");
				check(life.shizune.mistinn.grid.GridService.get(player).items(life.shizune.mistinn.grid.Area.BACKPACK).getFirst().stack().getCount() == 4,
					"and the backpack holds exactly one fewer, settled with the shot");
				level.getEntitiesOfClass(net.minecraft.world.entity.projectile.arrow.AbstractArrow.class, player.getBoundingBox().inflate(8.0))
					.forEach(net.minecraft.world.entity.Entity::discard);
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				// the recipe book reckons with the grid: logs only in the pockets show planks as craftable, and placing takes them
				player.getInventory().clearContent();
				life.shizune.mistinn.grid.GridService.set(player, life.shizune.mistinn.grid.GridService.get(player)
					.with(life.shizune.mistinn.grid.Area.BACKPACK, java.util.List.of())
					.with(life.shizune.mistinn.grid.Area.POCKETS, java.util.List.of(new life.shizune.mistinn.grid.Placed(0, 0, 0, false, new ItemStack(Items.OAK_LOG, 3)))));
				net.minecraft.world.item.crafting.RecipeHolder<?> planks = level.getServer().getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(
					net.minecraft.core.registries.Registries.RECIPE, net.minecraft.resources.Identifier.withDefaultNamespace("oak_planks"))).orElseThrow();
				net.minecraft.world.entity.player.StackedItemContents had = new net.minecraft.world.entity.player.StackedItemContents();
				player.getInventory().fillStackedContents(had);
				check(had.canCraft(planks.value(), null), "with logs only in the pockets, the recipe book counts them: planks are craftable");
				player.inventoryMenu.handlePlacement(false, false, planks, level, player.getInventory());
				check(logsIn(player.inventoryMenu) == 1 && logsIn(life.shizune.mistinn.grid.GridService.get(player)) == 2,
					"placing the recipe takes one log from the pockets into the crafting grid");
				player.inventoryMenu.handlePlacement(true, false, planks, level, player.getInventory());
				check(logsIn(player.inventoryMenu) == 3 && logsIn(life.shizune.mistinn.grid.GridService.get(player)) == 0,
					"and placing as many as can be made takes them all, none gained or lost");
				player.inventoryMenu.getCraftSlots().clearContent();
				// one on the hotbar, two in the pockets: the hotbar's goes first, the grid makes up the rest
				player.getInventory().setItem(0, new ItemStack(Items.OAK_LOG, 1));
				life.shizune.mistinn.grid.GridService.set(player, life.shizune.mistinn.grid.GridService.get(player)
					.with(life.shizune.mistinn.grid.Area.POCKETS, java.util.List.of(new life.shizune.mistinn.grid.Placed(0, 0, 0, false, new ItemStack(Items.OAK_LOG, 2)))));
				player.inventoryMenu.handlePlacement(true, false, planks, level, player.getInventory());
				check(logsIn(player.inventoryMenu) == 3 && player.getInventory().getItem(0).isEmpty() && logsIn(life.shizune.mistinn.grid.GridService.get(player)) == 0,
					"with one on the hotbar and two in the pockets, all three reach the crafting grid");
				player.inventoryMenu.getCraftSlots().clearContent();
				life.shizune.mistinn.grid.GridService.set(player, life.shizune.mistinn.grid.GridService.get(player)
					.with(life.shizune.mistinn.grid.Area.POCKETS, java.util.List.of()));
				player.setGameMode(mode);
				// a hunter jolted lets go of their weapon
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
				Shock.jolt(level, player);
				check(player.getMainHandItem().isEmpty(), "jolted, the hunter's hand lets go");
				check(!level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(3.0), e -> e.getItem().is(Items.IRON_SWORD)).isEmpty(),
					"and the sword lands nearby");
				// three zombies holding swords, still, in a row
				for (int i = 0; i < 3; i++) {
					zombies[i] = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.EVENT);
					zombies[i].snapTo(p.getX() + 0.5 + (i - 1) * 6, Y, p.getZ() + 6.5, 180.0F, 0.0F);
					zombies[i].setNoAi(true);
					zombies[i].setPersistenceRequired();
					zombies[i].setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
					level.addFreshEntity(zombies[i]);
				}
				// a pillar behind the blast's mark
				level.setBlock(p.offset(-6, 0, 9), Blocks.STONE.defaultBlockState(), 3);
				// loosed at them from a few blocks off (the hunter stands by, or the creatures would be gone, so far from anyone)
				player.teleportTo(level, p.getX() + 0.5, Y, p.getZ() - 2.5, Set.of(), 0.0F, 0.0F, true);
				ElementArrow.Kind[] kinds = {ElementArrow.Kind.BLAST, ElementArrow.Kind.FROST, ElementArrow.Kind.SHOCK};
				for (int i = 0; i < 3; i++) {
					ElementArrow arrow = new ElementArrow(kinds[i], player, level, new ItemStack(kinds[i].item()), new ItemStack(Items.BOW));
					arrow.setPos(zombies[i].getX(), zombies[i].getY() + 1.2, zombies[i].getZ() - 3.0);
					arrow.shoot(0.0, 0.0, 1.0, 2.5F, 0.0F);
					level.addFreshEntity(arrow);
				}
			});
			context.waitTicks(8);
			world.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				check(zombies[0].getHealth() < zombies[0].getMaxHealth() || !zombies[0].isAlive(), "the blast arrow goes off on what it strikes");
				check(level.getBlockState(at[0].offset(-6, 0, 9)).is(Blocks.STONE), "and breaks no block");
				check(zombies[1].hasEffect(MobEffects.SLOWNESS) && zombies[1].getTicksFrozen() > 0, "the frost arrow leaves it slowed and shivering");
				check(zombies[2].getMainHandItem().isEmpty(), "the shock arrow jolts the sword out of its hand");
				// the shore's two: the gilt arrow's dust, the chime arrow's ring
				ServerPlayer archer = player(server);
				new ElementArrow(ElementArrow.Kind.GILT, archer, level, new ItemStack(ElementArrow.Kind.GILT.item()), new ItemStack(Items.BOW)).struck(level, zombies[1]);
				check(zombies[1].hasEffect(MobEffects.GLOWING) && zombies[1].getEffect(MobEffects.GLOWING).getDuration() > ElementArrow.GILT_GLOW - 20,
					"the gilt arrow leaves what it strikes shining through the mist");
				net.minecraft.world.entity.monster.zombie.Zombie listener = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.EVENT);
				listener.snapTo(at[0].getX() + 0.5, Y, at[0].getZ() + 20.5, 0.0F, 0.0F);
				level.addFreshEntity(listener);
				listener.setTarget(null);
				life.shizune.mistinn.enemy.NoiseService.forget(listener);
				ElementArrow chime = new ElementArrow(ElementArrow.Kind.CHIME, archer, level, new ItemStack(ElementArrow.Kind.CHIME.item()), new ItemStack(Items.BOW));
				chime.setPos(at[0].getX() + 0.5, Y + 1.0, at[0].getZ() + 6.5);
				chime.struck(level, zombies[0]);
				check(life.shizune.mistinn.enemy.NoiseService.heard(listener) != null, "the chime arrow rings where it lands, and what hunts by ear comes to look");
				listener.discard();
				check(!life.shizune.mistinn.achievement.AchievementService.has(archer, life.shizune.mistinn.achievement.Achievement.CHIME_LURE),
					"one drawn off is not yet a feint");
				// three more within its ring: the hunter who loosed it has drawn them off
				java.util.List<net.minecraft.world.entity.monster.zombie.Zombie> three = new java.util.ArrayList<>();
				for (int i = 0; i < 3; i++) {
					net.minecraft.world.entity.monster.zombie.Zombie one = EntityTypes.ZOMBIE.create(level, EntitySpawnReason.EVENT);
					one.snapTo(at[0].getX() + 0.5 + (i - 1) * 3, Y, at[0].getZ() + 18.5, 0.0F, 0.0F);
					level.addFreshEntity(one);
					one.setTarget(null);
					three.add(one);
				}
				ElementArrow second = new ElementArrow(ElementArrow.Kind.CHIME, archer, level, new ItemStack(ElementArrow.Kind.CHIME.item()), new ItemStack(Items.BOW));
				second.setPos(at[0].getX() + 0.5, Y + 1.0, at[0].getZ() + 6.5);
				second.struck(level, zombies[0]);
				check(life.shizune.mistinn.achievement.AchievementService.has(archer, life.shizune.mistinn.achievement.Achievement.CHIME_LURE),
					"three drawn off by one ring: a feint by ear");
				three.forEach(net.minecraft.world.entity.Entity::discard);
				// the gilded one brought down while it shines
				zombies[1].setNoAi(false);
				zombies[1].hurtServer(level, level.damageSources().playerAttack(archer), 1000.0F);
				check(life.shizune.mistinn.achievement.AchievementService.has(archer, life.shizune.mistinn.achievement.Achievement.GILT_MARKED),
					"brought down while it shines with the gilt dust: a lit quarry");
				check(java.util.Arrays.stream(ElementArrow.Kind.values()).noneMatch(k -> (k == ElementArrow.Kind.GILT || k == ElementArrow.Kind.CHIME) && k.skeletons()),
					"and no skeleton carries the shore's heads");
				// a skeleton carrying frost arrows looses them
				Skeleton skeleton = EntityTypes.SKELETON.create(level, EntitySpawnReason.EVENT);
				skeleton.snapTo(at[0].getX() + 0.5, Y, at[0].getZ() - 8.5, 0.0F, 0.0F);
				skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
				level.addFreshEntity(skeleton);
				SkeletonAmmo.give(skeleton, ElementArrow.Kind.FROST);
				ServerPlayer player = player(server);
				player.teleportTo(level, at[0].getX() + 0.5, Y, at[0].getZ() - 1.5, Set.of(), 0.0F, 0.0F, true);
				skeleton.setTarget(player);
			});
			boolean loosed = false;
			for (int i = 0; i < 200 && !loosed; i++) {
				context.waitTick();
				loosed = world.getServer().computeOnServer(server -> !server.overworld().getEntitiesOfClass(ElementArrow.class,
					new AABB(at[0]).inflate(20.0), a -> a.kind() == ElementArrow.Kind.FROST && a.getOwner() instanceof Skeleton).isEmpty());
			}
			check(loosed, "a skeleton carrying frost arrows looses them");
			boolean frozen = false;
			for (int i = 0; i < 300 && !frozen; i++) {
				context.waitTick();
				frozen = world.getServer().computeOnServer(server -> player(server).getTicksFrozen() > 0 && player(server).hasEffect(MobEffects.SLOWNESS));
			}
			check(frozen, "and one finds the hunter: slowed and shivering");
		}
	}

	private static int logsIn(final net.minecraft.world.inventory.InventoryMenu menu) {
		return menu.getInputGridSlots().stream().filter(s -> s.getItem().is(Items.OAK_LOG)).mapToInt(s -> s.getItem().getCount()).sum();
	}

	private static int logsIn(final life.shizune.mistinn.grid.GridInventory grid) {
		int logs = 0;
		for (life.shizune.mistinn.grid.Area area : life.shizune.mistinn.grid.GridAmmo.ORDER) {
			logs += grid.items(area).stream().filter(p -> p.stack().is(Items.OAK_LOG)).mapToInt(p -> p.stack().getCount()).sum();
		}
		return logs;
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void check(final boolean condition, final String what) {
		if (!condition) {
			throw new AssertionError("failed: " + what);
		}
		System.out.println("[mistinn arrows] ok: " + what);
	}
}

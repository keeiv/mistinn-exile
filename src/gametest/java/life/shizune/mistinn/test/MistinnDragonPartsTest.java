package life.shizune.mistinn.test;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import life.shizune.mistinn.dragon.DragonPhase;
import life.shizune.mistinn.dragon.DragonQuarter;
import life.shizune.mistinn.dragon.DragonWatch;
import life.shizune.mistinn.dragon.WhiteDragon;
import life.shizune.mistinn.hunt.BeastReach;
import life.shizune.mistinn.living.Hands;
import life.shizune.mistinn.living.Touch;
import life.shizune.mistinn.registry.DragonEntities;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.HeavyReach;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Every quarter of the white dragon that can be broken can be struck: looked straight at, looked a little past, shot at, and swept across. */
public final class MistinnDragonPartsTest {
	private static final BlockPos MIDDLE = new BlockPos(-800, 100, -7700);
	/** How far from a box a hunter stands who strikes at it, and how far past it they look when they are careless. */
	private static final double STANDS = 2.2;
	private static final float PAST = 18.0F;
	private static final HeavyService.Shape SWEEP = new HeavyService.Shape(HeavyService.Kind.ARC, 90.0F, 0.0, 0.0, 1, 1.0, 0.0, 0.0, 0.0, 10, 0.5F);

	/** Somewhere a box can be struck from with nothing else of it in the way: whose eyes are here. */
	private static Vec3 before(final WhiteDragon dragon, final int box, final Vec3 middle) {
		for (int up = 1; up >= -1; up--) {
			for (int round = 0; round < 16; round++) {
				Vec3 out = Vec3.directionFromRotation(up * -40.0F, round * 22.5F);
				for (double away = 1.0; away < 7.0; away += 0.4) {
					Vec3 eye = middle.add(out.scale(away));
					Touch first = dragon.hands().along(eye, middle, 0.12);
					if (first != null && first.part() == box && first.far() > 0.8 && first.far() < STANDS) {
						return eye;
					}
				}
			}
		}
		return null;
	}

	private static Vec3 middle(final Hands.Box box) {
		return box.corners()[0].add(box.corners()[7]).scale(0.5);
	}

	@GameTest(maxTicks = 200)
	public void everyQuarterThatBreaksIsStruck(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		MockHunter.force(level, MIDDLE, 64, true);
		for (BlockPos each : BlockPos.betweenClosed(MIDDLE.offset(-34, -1, -34), MIDDLE.offset(34, -1, 34))) {
			level.setBlock(each, Blocks.STONE.defaultBlockState(), 2);
		}
		WhiteDragon dragon = DragonEntities.WHITE_DRAGON.create(level, EntitySpawnReason.COMMAND);
		dragon.snapTo(MIDDLE.getX() + 0.5, MIDDLE.getY(), MIDDLE.getZ() + 0.5, 0.0F, 0.0F);
		level.addFreshEntity(dragon);
		DragonWatch.fights(dragon, DragonPhase.WHITE);
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.teleportTo(MIDDLE.getX() + 0.5, MIDDLE.getY(), MIDDLE.getZ() + 28.5);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.IRON)));
		helper.runAfterDelay(80, () -> {
			Map<String, Integer> struck = new TreeMap<>();
			Map<String, Integer> past = new TreeMap<>();
			Map<String, Integer> swept = new TreeMap<>();
			Map<String, Integer> tried = new TreeMap<>();
			List<Hands.Box> boxes = dragon.hands().boxes();
			for (int i = 0; i < boxes.size(); i++) {
				String part = boxes.get(i).part();
				Vec3 eye = before(dragon, i, middle(boxes.get(i)));
				if (eye == null) {
					continue;
				}
				tried.merge(part, 1, Integer::sum);
				hunter.setPos(eye.subtract(0.0, hunter.getEyeHeight(), 0.0));
				hunter.lookAt(EntityAnchorArgument.Anchor.EYES, middle(boxes.get(i)));
				if (lands(dragon, hunter, part)) {
					struck.merge(part, 1, Integer::sum);
				}
				if (HeavyReach.targets(hunter, SWEEP).contains(dragon)) {
					swept.merge(part, 1, Integer::sum);
				}
				hunter.setYRot(hunter.getYRot() + PAST);
				BeastReach.Aim aim = BeastReach.aim(hunter, 0.0);
				if (aim != null && lands(dragon, hunter, boxes.get(aim.box()).part())) {
					past.merge(part, 1, Integer::sum);
				}
			}
			for (DragonQuarter quarter : DragonQuarter.values()) {
				if (quarter.breaksAt <= 0.0F) {
					continue;
				}
				int asked = tried.getOrDefault(quarter.id, 0);
				String told = quarter.id + " of " + asked + ": struck " + struck.get(quarter.id) + ", past it " + past.get(quarter.id) + ", swept " + swept.get(quarter.id);
				System.out.println("[mistinn parts] " + told);
				helper.assertTrue(asked > 0, "there is nowhere to strike it from: " + told);
				helper.assertTrue(struck.getOrDefault(quarter.id, 0) == asked, "looked straight at, it is struck: " + told);
				helper.assertTrue(swept.getOrDefault(quarter.id, 0) == asked, "and a heavy blow finds it: " + told);
				helper.assertTrue(past.getOrDefault(quarter.id, 0) == asked, "and a swing that goes a little past lands on something: " + told);
			}
			MockHunter.force(level, MIDDLE, 64, false);
			dragon.discard();
			level.getServer().getPlayerList().remove(hunter);
			helper.succeed();
		});
	}

	/** Whether a swing made now, seen to land where it does, does the quarter of this name some harm. */
	private static boolean lands(final WhiteDragon dragon, final ServerPlayer hunter, final String part) {
		// a full breath and a full swing: a hunter who is nobody's player goes through no time of their own
		Vec3 stood = hunter.position();
		for (int i = 0; i < 30; i++) {
			hunter.tick();
		}
		hunter.setPos(stood);
		dragon.setHealth(dragon.getMaxHealth());
		dragon.damageCooldownTime = 0;
		StaminaService.restore(hunter, 200.0F);
		BeastReach.Aim aim = BeastReach.aim(hunter, 0.0);
		if (aim == null) {
			return false;
		}
		int at = List.of(DragonQuarter.values()).stream().filter(each -> each.id.equals(part)).findFirst().orElseThrow().ordinal();
		double was = DragonWatch.worn(dragon)[at];
		float health = dragon.getHealth();
		BeastReach.reach(hunter, dragon.getId(), aim.box());
		return DragonWatch.worn(dragon)[at] > was || DragonQuarter.values()[at].breaksAt <= 0.0F && dragon.getHealth() < health;
	}
}

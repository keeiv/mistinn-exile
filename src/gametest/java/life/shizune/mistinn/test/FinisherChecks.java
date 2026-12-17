package life.shizune.mistinn.test;

import life.shizune.mistinn.body.BodyPart;
import life.shizune.mistinn.body.WoundService;
import life.shizune.mistinn.body.Wounds;
import life.shizune.mistinn.enemy.ExecutionMove;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;

/** Checks of MistinnEnemyTest on finishers: every finisher mob has a move, and only the wound asked for is marked. */
final class FinisherChecks {
	private FinisherChecks() {
	}

	static void everyFinisherMobHasAMove(final ServerLevel level) {
		java.util.Map<String, ExecutionMove> expected = new java.util.LinkedHashMap<>();
		for (String id : new String[] {"zombie", "zombie_villager", "giant", "husk", "drowned", "zombified_piglin"}) {
			expected.put(id, ExecutionMove.GRAPPLE_BITE);
		}
		for (String id : new String[] {"spider", "cave_spider", "wolf", "silverfish", "endermite", "phantom"}) {
			expected.put(id, ExecutionMove.NECK_POUNCE);
		}
		for (String id : new String[] {"slime", "magma_cube", "sulfur_cube"}) {
			expected.put(id, ExecutionMove.LEAP_SLAM);
		}
		expected.put("warden", ExecutionMove.FIST_SLAM);
		expected.put("creaking", ExecutionMove.FIST_SLAM);
		for (String id : new String[] {"ravager", "hoglin", "zoglin", "polar_bear"}) {
			expected.put(id, ExecutionMove.CHARGE_MAUL);
		}
		for (String id : new String[] {"vindicator", "piglin", "piglin_brute", "vex"}) {
			expected.put(id, ExecutionMove.STOMP_STAB);
		}
		expected.put("wither_skeleton", ExecutionMove.SLASH);
		expected.put("enderman", ExecutionMove.NECK_TWIST);
		expected.put("creeper", null);
		for (java.util.Map.Entry<String, ExecutionMove> entry : expected.entrySet()) {
			Mob mob = (Mob) BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(entry.getKey()))
				.create(level, EntitySpawnReason.COMMAND);
			MistinnEnemyTest.check(ExecutionMove.of(mob) == entry.getValue(), entry.getKey() + " finishes with " + entry.getValue() + ", got " + ExecutionMove.of(mob));
		}
		for (String id : new String[] {"zombie", "husk", "drowned", "zombie_villager", "zombified_piglin", "hoglin", "zoglin"}) {
			Mob young = (Mob) BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(id))
				.create(level, EntitySpawnReason.COMMAND);
			young.setBaby(true);
			MistinnEnemyTest.check(ExecutionMove.of(young) == ExecutionMove.NECK_POUNCE, "a young " + id + " goes for the throat, got " + ExecutionMove.of(young));
		}
		for (String id : new String[] {"skeleton", "stray", "bogged", "parched"}) {
			Mob archer = (Mob) BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(id))
				.create(level, EntitySpawnReason.COMMAND);
			archer.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BOW));
			MistinnEnemyTest.check(ExecutionMove.of(archer) == ExecutionMove.HEADSHOT, id + " with a bow takes a headshot");
			archer.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.item.ItemStack.EMPTY);
			MistinnEnemyTest.check(ExecutionMove.of(archer) == ExecutionMove.SLASH, id + " without a bow slashes");
		}
		MistinnEnemyTest.check(ExecutionMove.GRAPPLE_BITE.kill() == 58 && ExecutionMove.GRAPPLE_BITE.length() == 70, "the grapple bite kills at tick 58 of 70");
	}

	static void inflictMarksOnlyRequestedWound(final ServerPlayer player) {
		WoundService.clearAll(player);
		WoundService.inflict(player, BodyPart.RIGHT_ARM, true, false);
		Wounds wounds = WoundService.get(player);
		MistinnEnemyTest.check(wounds.get(BodyPart.RIGHT_ARM).fractured() && !wounds.get(BodyPart.RIGHT_ARM).bleeding(), "inflict breaks the arm without opening it");
		for (BodyPart part : BodyPart.values()) {
			MistinnEnemyTest.check(part == BodyPart.RIGHT_ARM || !wounds.get(part).any(), "no other part is wounded: " + part);
		}
		WoundService.inflict(player, BodyPart.RIGHT_ARM, false, true);
		MistinnEnemyTest.check(WoundService.get(player).get(BodyPart.RIGHT_ARM).fractured() && WoundService.get(player).get(BodyPart.RIGHT_ARM).bleeding(),
			"a second wound adds to the first");
		WoundService.clearAll(player);
	}
}

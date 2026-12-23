package life.shizune.mistinn.test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import life.shizune.mistinn.bounty.BountyService;
import life.shizune.mistinn.elite.Affix;
import life.shizune.mistinn.elite.EliteService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ConversionParams;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** An elite that turns into another kind of creature (a zombie drowned, a husk soaked) is the elite it was. */
public final class MistinnElitesTurnTest {
	private static final List<Affix> TITLES = List.of(Affix.HULKING, Affix.VOLATILE);

	@GameTest
	public void aDrownedEliteIsAnEliteStill(final GameTestHelper helper) {
		Mob zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, new BlockPos(1, 2, 1));
		EliteService.make(zombie, TITLES);
		zombie.setHealth(zombie.getMaxHealth() * 0.5F);
		Mob drowned = turn(zombie, EntityTypes.DROWNED);
		helper.assertTrue(EliteService.affixes(drowned).equals(TITLES), "its titles go with it: " + EliteService.affixes(drowned));
		helper.assertTrue(EliteService.name(EntityTypes.DROWNED, TITLES).equals(drowned.getCustomName()), "and its name says what it is now");
		helper.assertTrue(drowned.getMaxHealth() == zombie.getMaxHealth() && drowned.getMaxHealth() > drowned.getAttributeBaseValue(Attributes.MAX_HEALTH) * 2.2,
			"with an elite's life: " + drowned.getMaxHealth() + " and " + zombie.getMaxHealth() + ", " + drowned.getAttribute(Attributes.MAX_HEALTH).getModifiers());
		helper.assertTrue(Math.abs(drowned.getHealth() - drowned.getMaxHealth() * 0.5F) < 0.1F, "and the wounds it had: " + drowned.getHealth());
		drowned.discard();
		helper.succeed();
	}

	@GameTest
	public void aCuredEliteIsAnOrdinaryVillager(final GameTestHelper helper) {
		Mob sick = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE_VILLAGER, new BlockPos(1, 2, 1));
		EliteService.make(sick, TITLES);
		Mob cured = turn(sick, EntityTypes.VILLAGER);
		helper.assertTrue(!EliteService.isElite(cured) && cured.getCustomName() == null, "nothing of the elite is left on a villager: " + cured.getCustomName());

		Mob named = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE_VILLAGER, new BlockPos(2, 2, 1));
		EliteService.make(named, TITLES);
		named.setCustomName(Component.literal("Anna"));
		Mob known = turn(named, EntityTypes.VILLAGER);
		helper.assertTrue(known.getCustomName() != null && "Anna".equals(known.getCustomName().getString()), "but a name someone gave it stays");
		helper.succeed();
	}

	@GameTest
	public void aBountyIsStillTheBounty(final GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerLevel overworld = level.getServer().overworld();
		BountyService.Board before = BountyService.board(level.getServer());
		Mob husk = helper.spawnWithNoFreeWill(EntityTypes.HUSK, new BlockPos(1, 2, 1));
		EliteService.make(husk, TITLES);
		husk.setAttached(BountyService.WANTED, true);
		overworld.setAttached(BountyService.BOARD, new BountyService.Board(before.day(), Optional.of(new BountyService.Bounty(overworld.getGameTime(),
			husk.blockPosition(), "minecraft:husk", TITLES.stream().map(affix -> affix.id).toList(), Optional.of(husk.getUUID())))));
		try {
			Mob zombie = turn(husk, EntityTypes.ZOMBIE);
			BountyService.Bounty bounty = BountyService.board(level.getServer()).bounty().orElseThrow();
			Optional<UUID> creature = bounty.creature();
			helper.assertTrue(creature.isPresent() && creature.get().equals(zombie.getUUID()), "the board follows it");
			helper.assertTrue(!zombie.isRemoved() && zombie.getAttachedOrElse(BountyService.WANTED, false), "it is wanted still, and still here");
			helper.assertTrue(BountyService.name(bounty).equals(zombie.getCustomName()) && bounty.kind().equals("minecraft:zombie"), "under its own heading: " + zombie.getCustomName());
			zombie.discard();
		} finally {
			overworld.setAttached(BountyService.BOARD, before);
		}
		helper.succeed();
	}

	private static Mob turn(final Mob from, final EntityType<? extends Mob> into) {
		return from.convertTo(into, ConversionParams.single(from, true, true), done -> {
		});
	}
}

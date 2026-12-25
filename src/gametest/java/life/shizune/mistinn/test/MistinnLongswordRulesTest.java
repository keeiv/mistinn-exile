package life.shizune.mistinn.test;

import java.util.List;
import life.shizune.mistinn.achievement.Achievement;
import life.shizune.mistinn.achievement.AchievementService;
import life.shizune.mistinn.awakening.Awakening;
import life.shizune.mistinn.awakening.Trait;
import life.shizune.mistinn.grid.ItemSizes;
import life.shizune.mistinn.hunt.GreatBeast;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.skytow.SilkArt;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.weapon.HeavyNumbers;
import life.shizune.mistinn.weapon.ParryService;
import life.shizune.mistinn.weapon.ShieldHand;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import life.shizune.mistinn.weapon.Weapons;
import life.shizune.mistinn.weapon.flow.Flow;
import life.shizune.mistinn.weapon.flow.FlowMove;
import life.shizune.mistinn.weapon.flow.FlowRules;
import life.shizune.mistinn.weapon.flow.FlowService;
import life.shizune.mistinn.weapon.flow.Scabbards;
import life.shizune.mistinn.weapon.flow.Spirit;
import life.shizune.mistinn.weapon.flow.SpiritService;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;

/** 太刀: which move follows which, what each is worth, and how the branch sits with everything the others already had. */
public final class MistinnLongswordRulesTest {
	/** The four cuts in turn, and what each of the ways out of them leads to. */
	@GameTest(maxTicks = 20)
	public void whatFollowsWhat(final GameTestHelper helper) {
		FlowMove[] cuts = {FlowMove.SPIRIT_1, FlowMove.SPIRIT_2, FlowMove.SPIRIT_3, FlowMove.WHIRL};
		helper.assertTrue(FlowRules.slash(null) == cuts[0], "from standing, the first");
		for (int i = 0; i + 1 < cuts.length; i++) {
			Flow flow = new Flow(cuts[i], 100L, 0);
			int next = cuts[i].beat.next();
			helper.assertTrue(FlowRules.slash(flow) == cuts[i + 1], cuts[i] + " leads to " + cuts[i + 1]);
			helper.assertFalse(FlowRules.may(flow, cuts[i + 1], 100L + next - 1, 0), "not before its time");
			// a clock three ticks ahead of the hunter's own still lets the next in, and one behind it does as well
			for (int late = -3; late <= 3; late++) {
				helper.assertTrue(FlowRules.may(flow, cuts[i + 1], 100L + Math.max(next, cuts[i].lasts() - 1) + late, 3), cuts[i] + " " + late + " ticks out");
			}
		}
		Flow read = new Flow(FlowMove.FORESIGHT, 100L, 0);
		helper.assertTrue(FlowRules.slash(read) == FlowMove.SPIRIT_1, "a blow read for nothing leads nowhere new");
		read.met = 104L;
		read.hit = true;
		helper.assertTrue(FlowRules.slash(read) == FlowMove.WHIRL, "a blow answered leads to the great sweep");
		Flow home = new Flow(FlowMove.SHEATHE, 100L, 0);
		helper.assertTrue(FlowRules.slash(home) == FlowMove.IAI_SPIRIT && FlowRules.opens(home, FlowMove.IAI) > 0 && FlowRules.opens(home, FlowMove.LIGHT) < 0, "over the sheathed blade only draws");
		helper.assertFalse(FlowRules.may(null, FlowMove.WHIRL, 100L, 3) || FlowRules.may(null, FlowMove.FALL, 100L, 3) || FlowRules.may(null, FlowMove.IAI, 100L, 3), "none of it from standing");
		for (FlowMove move : FlowMove.values()) {
			helper.assertTrue(move == FlowMove.LIGHT || move.beat.next() <= move.beat.length() && move.beat.land() < move.beat.next(), move + " lands before another follows");
		}
		helper.succeed();
	}

	/** Spirit: each step of the edge makes every blow keener, is kept a while, and is not another weapon's. */
	@GameTest(maxTicks = 40)
	public void theEdge(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, WeaponMaterial.IRON);
		helper.runAfterDelay(2, () -> {
			double plain = hunter.getAttributeValue(Attributes.ATTACK_DAMAGE);
			SpiritService.gain(hunter, 30.0F);
			SpiritService.set(hunter, new Spirit(30.0F, 3, helper.getLevel().getGameTime() + 4));
			double keen = hunter.getAttributeValue(Attributes.ATTACK_DAMAGE);
			helper.assertTrue(Math.abs(keen / plain - 1.12) < 0.001, "red is twelve in a hundred more: " + keen / plain);
			helper.runAfterDelay(6, () -> {
				helper.assertTrue(Spirit.of(hunter).level() == 2, "a step goes at a time: " + Spirit.of(hunter));
				hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.IRON)));
				helper.runAfterDelay(2, () -> {
					double other = hunter.getAttributeValue(Attributes.ATTACK_DAMAGE);
					hunter.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
					helper.assertTrue(other <= plain * 1.5, "no other weapon is made keener by it");
					helper.assertTrue(Spirit.of(hunter).level() == 2, "a sword put away keeps its own");
					hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.DRAW).get(WeaponMaterial.DIAMOND)));
					helper.runAfterDelay(2, () -> {
						helper.assertTrue(Spirit.of(hunter).equals(Spirit.NONE), "another long sword begins from nothing");
						helper.succeed();
					});
				});
			});
		});
	}

	/** What it has not: a heavy blow, a guard, a shield, an art of the silk of its own. */
	@GameTest(maxTicks = 20)
	public void whatItHasNot(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, WeaponMaterial.IRON);
		ItemStack sword = hunter.getMainHandItem();
		hunter.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
		helper.assertFalse(ParryService.raise(hunter), "no guard");
		helper.assertFalse(ShieldHand.takesUse(hunter), "no shield beside it");
		helper.assertTrue(HeavyNumbers.refusal(hunter, sword) != null, "no charge");
		helper.assertTrue(SilkArt.of(sword) == null, "no art on the charge");
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(WeaponMaterial.IRON)));
		helper.assertTrue(ShieldHand.takesUse(hunter), "a sword still has its shield");
		helper.succeed();
	}

	/** Every metal has one: it wears, takes enchantments, can be mended, goes in the pack upright and is its material's. */
	@GameTest(maxTicks = 20)
	public void inEveryMetal(final GameTestHelper helper) {
		for (WeaponMaterial material : WeaponMaterial.values()) {
			ItemStack sword = new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.DRAW).get(material));
			ItemStack blade = new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SLASH).get(material));
			Weapons.Profile profile = Weapons.profile(sword);
			helper.assertTrue(profile != null && profile.style() == WeaponStyle.DRAW && profile.material() == material, material + " is known as its own");
			helper.assertTrue(sword.getMaxDamage() == blade.getMaxDamage() && sword.has(DataComponents.ENCHANTABLE) == blade.has(DataComponents.ENCHANTABLE)
				&& sword.has(DataComponents.REPAIRABLE) == blade.has(DataComponents.REPAIRABLE), material + " wears, takes enchantments and is mended as a sword is");
			helper.assertTrue(sword.is(net.minecraft.tags.ItemTags.SWORDS) == blade.is(net.minecraft.tags.ItemTags.SWORDS), material + " is a sword where swords are asked for");
			helper.assertTrue(Awakening.takes(sword) == Awakening.takes(blade), material + " awakens where the others do");
			int[] size = ItemSizes.of(sword);
			helper.assertTrue(size[0] == 1 && size[1] == 4, "one by four in a pack: " + size[0] + " by " + size[1]);
		}
		helper.succeed();
	}

	/** 武器覺醒: each trait may be chosen for it, and a blow read counts as one parried and as one slipped. */
	@GameTest(maxTicks = 60)
	public void awakened(final GameTestHelper helper) {
		GreatBeast beast = MistinnTraitTest.beast(helper);
		for (Trait trait : Trait.values()) {
			ItemStack sword = new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.DRAW).get(WeaponMaterial.LIBERATED));
			for (int step = 1; step < trait.step; step++) {
				Awakening.choose(sword, Trait.at(step).getFirst());
			}
			helper.assertTrue(Awakening.choose(sword, trait), trait + " is chosen for a long sword");
		}
		ServerPlayer hunter = MistinnTraitTest.facing(helper, beast);
		ItemStack sword = new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.DRAW).get(WeaponMaterial.LIBERATED));
		Awakening.choose(sword, Trait.EDGE_TURNER);
		hunter.setItemInHand(InteractionHand.MAIN_HAND, sword);
		Scabbards.unpack(hunter, sword);
		helper.runAfterDelay(4, () -> {
			SpiritService.gain(hunter, 1.0F);
			SpiritService.set(hunter, new Spirit(50.0F, 0, 0L));
			helper.assertTrue(FlowService.begin(hunter, FlowMove.SPIRIT_1, 0), "the first cut goes out");
			helper.runAfterDelay(7, () -> {
				hunter.setOnGround(true);
				helper.assertTrue(FlowService.begin(hunter, FlowMove.FORESIGHT, 0), "and a blow is read out of it");
				helper.runAfterDelay(4, () -> {
					float health = hunter.getHealth();
					hunter.setInvulnerableTime(0);
					hunter.hurtServer(helper.getLevel(), beast.damageSources().mobAttack(beast), 6.0F);
					helper.assertTrue(hunter.getHealth() == health, "it goes past");
					Flow flow = FlowService.of(hunter);
					helper.assertTrue(flow != null && flow.met >= 0L && Spirit.of(hunter).gauge() == 40.0F, "and is counted: " + Spirit.of(hunter));
					helper.succeed();
				});
			});
		});
	}

	/** Any six of the seven branches are the armory: a hunter who has never held one of the others is not held back. */
	@GameTest(maxTicks = 20)
	public void anySixAreTheArmory(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, WeaponMaterial.IRON);
		List<WeaponStyle> five = List.of(WeaponStyle.CLEAVE, WeaponStyle.SLASH, WeaponStyle.FLURRY, WeaponStyle.THRUST, WeaponStyle.DRAW);
		for (WeaponStyle style : five) {
			kill(helper, hunter, style);
		}
		helper.assertFalse(AchievementService.has(hunter, Achievement.SIX_BRANCHES), "five are not six");
		kill(helper, hunter, WeaponStyle.REAP);
		helper.assertTrue(AchievementService.has(hunter, Achievement.SIX_BRANCHES), "six are, the long sword among them");
		helper.succeed();
	}

	private static void kill(final GameTestHelper helper, final ServerPlayer hunter, final WeaponStyle style) {
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(style).get(WeaponMaterial.IRON)));
		Husk husk = helper.spawn(EntityTypes.HUSK, new BlockPos(2, 2, 2));
		husk.hurtServer(helper.getLevel(), hunter.damageSources().playerAttack(hunter), 1000.0F);
		helper.assertTrue(husk.isDeadOrDying(), "the husk is down");
	}

	private static ServerPlayer hunter(final GameTestHelper helper, final WeaponMaterial material) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		hunter.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.DRAW).get(material)));
		Scabbards.unpack(hunter, hunter.getMainHandItem());
		StaminaService.restore(hunter, 200.0F);
		return hunter;
	}
}

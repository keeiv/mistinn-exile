package life.shizune.mistinn.test;

import java.util.ArrayList;
import java.util.List;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.body.Hands;
import life.shizune.mistinn.edge.Edge;
import life.shizune.mistinn.edge.Sharpening;
import life.shizune.mistinn.edge.WhetstoneItem;
import life.shizune.mistinn.elite.Affix;
import life.shizune.mistinn.elite.EliteService;
import life.shizune.mistinn.elite.SaltCrust;
import life.shizune.mistinn.grid.Area;
import life.shizune.mistinn.grid.GridInventory;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.grid.Placed;
import life.shizune.mistinn.grid.QuickUse;
import life.shizune.mistinn.medical.TreatmentService;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.stamina.StaminaService;
import life.shizune.mistinn.terra.TillerTools;
import life.shizune.mistinn.weapon.HeavyService;
import life.shizune.mistinn.weapon.WeaponMaterial;
import life.shizune.mistinn.weapon.WeaponStyle;
import life.shizune.mistinn.weapon.flow.FlowMove;
import life.shizune.mistinn.weapon.flow.FlowService;
import life.shizune.mistinn.weapon.flow.Scabbards;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.network.protocol.game.ServerboundPlayerLoadedPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** 銳利 with every way a blow can land: each takes what it should, once, and a blunt weapon's does as little as it says. */
public final class MistinnEdgeBlowsTest {
	private static final float HEALTH = 1000.0F;

	@GameTest(maxTicks = 120)
	public void slash(final GameTestHelper helper) {
		blows(helper, WeaponStyle.SLASH);
	}

	@GameTest(maxTicks = 120)
	public void greatsword(final GameTestHelper helper) {
		blows(helper, WeaponStyle.CLEAVE);
	}

	@GameTest(maxTicks = 120)
	public void spear(final GameTestHelper helper) {
		blows(helper, WeaponStyle.THRUST);
	}

	@GameTest(maxTicks = 120)
	public void dagger(final GameTestHelper helper) {
		blows(helper, WeaponStyle.FLURRY);
	}

	@GameTest(maxTicks = 120)
	public void hammer(final GameTestHelper helper) {
		blows(helper, WeaponStyle.SMASH);
	}

	@GameTest(maxTicks = 120)
	public void scythe(final GameTestHelper helper) {
		blows(helper, WeaponStyle.REAP);
	}

	/** A light hit takes one, a heavy blow two of whatever it reaches, and with nothing left it does four tenths. */
	private static void blows(final GameTestHelper helper, final WeaponStyle style) {
		ServerPlayer hunter = hunter(helper, new ItemStack(MistinnItems.WEAPONS.get(style).get(WeaponMaterial.IRON)));
		Husk near = husk(helper, 0.0);
		Husk beside = husk(helper, 0.5);
		helper.runAfterDelay(20, () -> {
			hunter.attack(near);
			int light = Edge.lost(hunter.getMainHandItem());
			helper.assertTrue(light == 1, style + ": a light hit takes one: " + light);
			helper.runAfterDelay(20, () -> {
				float before = near.getHealth();
				float other = beside.getHealth();
				helper.assertTrue(HeavyService.release(hunter, hunter.getMainHandItem(), 200), style + ": let go");
				helper.runAfterDelay(25, () -> {
					int heavy = Edge.lost(hunter.getMainHandItem()) - light;
					float sharp = before - near.getHealth();
					helper.assertTrue(sharp > 0.0F, style + " lands");
					helper.assertTrue(heavy == 2, style + ": a heavy blow takes two (it reached the other: " + (beside.getHealth() < other) + "): " + heavy);
					blunt(hunter);
					StaminaService.restore(hunter, 200.0F);
					helper.runAfterDelay(5, () -> {
						float then = near.getHealth();
						helper.assertTrue(HeavyService.release(hunter, hunter.getMainHandItem(), 200), style + ": let go again");
						helper.runAfterDelay(25, () -> {
							float share = (then - near.getHealth()) / sharp;
							helper.assertTrue(share > 0.3F && share < 0.5F, style + ": a blunt heavy blow does about four tenths: " + share + " of " + sharp);
							done(helper, hunter, near, beside);
						});
					});
				});
			});
		});
	}

	@GameTest(maxTicks = 120)
	public void longswordMoves(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.DRAW).get(WeaponMaterial.IRON)));
		Scabbards.unpack(hunter, hunter.getMainHandItem());
		Husk husk = husk(helper, 0.0);
		helper.runAfterDelay(20, () -> {
			float before = husk.getHealth();
			helper.assertTrue(FlowService.begin(hunter, FlowMove.SPIRIT_1, 0), "the first cut goes out");
			helper.runAfterDelay(40, () -> {
				float sharp = before - husk.getHealth();
				int lost = Edge.lost(hunter.getMainHandItem());
				int worn = hunter.getMainHandItem().getDamageValue();
				helper.assertTrue(sharp > 0.0F && lost == 1 && worn == 1, "it takes as much edge as durability: " + lost + ", " + worn + ", for " + sharp);
				blunt(hunter);
				StaminaService.restore(hunter, 200.0F);
				helper.runAfterDelay(5, () -> {
					float then = husk.getHealth();
					helper.assertTrue(FlowService.begin(hunter, FlowMove.SPIRIT_1, 0), "and again");
					helper.runAfterDelay(20, () -> {
						float share = (then - husk.getHealth()) / sharp;
						helper.assertTrue(share > 0.3F && share < 0.5F, "blunt, about four tenths: " + share + " of " + sharp);
						done(helper, hunter, husk);
					});
				});
			});
		});
	}

	@GameTest(maxTicks = 60)
	public void thrownTrident(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, ItemStack.EMPTY);
		Husk husk = husk(helper, 0.0);
		ItemStack keen = new ItemStack(Items.TRIDENT);
		ThrownTrident first = thrown(helper, hunter, keen, husk);
		helper.runAfterDelay(15, () -> {
			float sharp = HEALTH - husk.getHealth();
			int lost = Edge.lost(first.getWeaponItem());
			first.discard();
			ItemStack dull = new ItemStack(Items.TRIDENT);
			dull.set(MistinnComponents.EDGE_LOST, Edge.most(dull));
			float then = husk.getHealth();
			ThrownTrident second = thrown(helper, hunter, dull, husk);
			helper.runAfterDelay(15, () -> {
				float share = (then - husk.getHealth()) / sharp;
				second.discard();
				helper.assertTrue(lost == 1, "a throw that lands takes one: " + lost);
				helper.assertTrue(share > 0.3F && share < 0.5F, "a blunt one does about four tenths: " + share + " of " + sharp);
				done(helper, hunter, husk);
			});
		});
	}

	/** What is hard takes twice as much off a blade, and no more than anything else once it is dressed with crystal grit. */
	@GameTest(maxTicks = 80)
	public void hardThings(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, new ItemStack(Items.IRON_SWORD));
		IronGolem golem = helper.spawn(EntityTypes.IRON_GOLEM, 3, 2, 4);
		golem.setNoAi(true);
		helper.runAfterDelay(20, () -> {
			hunter.attack(golem);
			int bare = Edge.lost(hunter.getMainHandItem());
			hunter.setAttached(TillerTools.EDGED, helper.getLevel().getGameTime() + 200L);
			helper.runAfterDelay(20, () -> {
				hunter.attack(golem);
				int dressed = Edge.lost(hunter.getMainHandItem()) - bare;
				helper.assertTrue(bare == 2 && dressed == 1, "iron takes two, and one from a dressed blade: " + bare + ", " + dressed);
				golem.discard();
				done(helper, hunter);
			});
		});
	}

	/** An elite clad in iron is as hard as iron; one in a crust of salt only until something heavy has it off. */
	@GameTest(maxTicks = 160)
	public void hardHides(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.SMASH).get(WeaponMaterial.IRON)));
		Husk husk = husk(helper, 0.0);
		EliteService.make(husk, List.of(Affix.IRONCLAD));
		helper.runAfterDelay(20, () -> {
			int iron = light(hunter, husk);
			EliteService.make(husk, List.of(Affix.SALTCRUSTED));
			helper.runAfterDelay(20, () -> {
				int salt = light(hunter, husk);
				int before = Edge.lost(hunter.getMainHandItem());
				helper.assertTrue(HeavyService.release(hunter, hunter.getMainHandItem(), 200), "let go");
				helper.runAfterDelay(25, () -> {
					int heavy = Edge.lost(hunter.getMainHandItem()) - before;
					boolean cracked = !SaltCrust.whole(husk);
					int bare = light(hunter, husk);
					helper.assertTrue(iron == 2 && salt == 2, "a light hit on iron or on salt takes two: " + iron + ", " + salt);
					helper.assertTrue(cracked && heavy == 4, "the heavy blow that has the crust off is dulled by it: " + heavy + ", cracked " + cracked);
					helper.assertTrue(bare == 1, "without the crust it is flesh like any other: " + bare);
					done(helper, hunter, husk);
				});
			});
		});
	}

	/** What one light hit takes off the edge. */
	private static int light(final ServerPlayer hunter, final Husk husk) {
		int before = Edge.lost(hunter.getMainHandItem());
		husk.setInvulnerableTime(0);
		hunter.attack(husk);
		return Edge.lost(hunter.getMainHandItem()) - before;
	}

	@GameTest(maxTicks = 40)
	public void wheelAndAnvil(final GameTestHelper helper) {
		ItemStack sword = new ItemStack(Items.IRON_SWORD);
		sword.set(MistinnComponents.EDGE_LOST, 60);
		sword.setDamageValue(100);
		ServerPlayer hunter = hunter(helper, sword.copy());
		AnvilMenu anvil = new AnvilMenu(0, hunter.getInventory());
		anvil.getSlot(AnvilMenu.INPUT_SLOT).set(sword.copy());
		anvil.getSlot(AnvilMenu.ADDITIONAL_SLOT).set(new ItemStack(Items.IRON_INGOT));
		anvil.createResult();
		ItemStack mended = anvil.getSlot(AnvilMenu.RESULT_SLOT).getItem();
		helper.assertTrue(mended.getDamageValue() < 100 && Edge.lost(mended) == 0, "mended at an anvil it is sharp as well: " + mended.getDamageValue() + ", " + Edge.lost(mended));
		anvil.getSlot(AnvilMenu.ADDITIONAL_SLOT).set(ItemStack.EMPTY);
		anvil.setItemName("Old Faithful");
		anvil.createResult();
		ItemStack named = anvil.getSlot(AnvilMenu.RESULT_SLOT).getItem();
		helper.assertTrue(!named.isEmpty() && Edge.lost(named) == 60, "only named, it is as dull as it was: " + Edge.lost(named));
		BlockPos wheel = new BlockPos(3, 2, 3);
		helper.setBlock(wheel, Blocks.GRINDSTONE);
		BlockPos at = helper.absolutePos(wheel);
		UseBlockCallback.EVENT.invoker().interact(hunter, helper.getLevel(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
		helper.assertTrue(Edge.lost(hunter.getMainHandItem()) == 0 && hunter.getMainHandItem().getDamageValue() == 100, "the wheel sharpens and mends nothing");
		done(helper, hunter);
	}

	/** A weapon that lies in the pack is sharpened where it lies; a second one is not finished by a hunter who rolls away from it. */
	@GameTest(maxTicks = 120)
	public void whereItLies(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, new ItemStack(MistinnItems.WHETSTONE));
		ItemStack dagger = new ItemStack(MistinnItems.WEAPONS.get(WeaponStyle.FLURRY).get(WeaponMaterial.IRON));
		dagger.set(MistinnComponents.EDGE_LOST, 60);
		Placed lying = new Placed(0, 0, 0, false, dagger);
		GridService.set(hunter, GridInventory.EMPTY.with(Area.SAFE, List.of(lying)));
		QuickUse.Spot spot = QuickUse.Spot.of(Area.SAFE, lying);
		helper.runAfterDelay(5, () -> {
			Sharpening.request(hunter, Sharpening.Where.slot(0), Sharpening.Where.spot(spot));
			helper.assertTrue(TreatmentService.active(hunter), "a dagger in the safe box can be chosen");
			helper.runAfterDelay(WhetstoneItem.TICKS + 5, () -> {
				ItemStack there = QuickUse.at(hunter, spot);
				helper.assertTrue(!there.isEmpty() && Edge.lost(there) == 0, "and is sharp where it lies: " + there);
				GridService.set(hunter, GridInventory.EMPTY.with(Area.SAFE, List.of(lying.withStack(dagger.copy()))));
				Sharpening.request(hunter, Sharpening.Where.slot(0), Sharpening.Where.spot(spot));
				boolean again = TreatmentService.active(hunter);
				helper.runAfterDelay(10, () -> {
					Hands.moved(hunter);
					helper.assertTrue(again && !TreatmentService.active(hunter), "a roll breaks it off");
					helper.assertTrue(Edge.lost(QuickUse.at(hunter, spot)) == 60 && hunter.getMainHandItem().getDamageValue() == 1, "and it is as dull as before, at no cost");
					done(helper, hunter);
				});
			});
		});
	}

	/** Everything with an edge, told to the log to be read over; nothing that shoots is among it. */
	@GameTest
	public void whatHasOne(final GameTestHelper helper) {
		List<String> edged = new ArrayList<>();
		for (Item item : BuiltInRegistries.ITEM) {
			if (Edge.has(new ItemStack(item))) {
				edged.add(BuiltInRegistries.ITEM.getKey(item).toString());
			}
		}
		Mistinn.LOGGER.info("[mistinn edge] {} with an edge: {}", edged.size(), edged);
		for (String each : edged) {
			helper.assertFalse(each.contains("flintlock") || each.contains("pistol") || each.contains("bow"), each + " shoots");
		}
		helper.succeed();
	}

	/** The hunter hears their edge begin to go and then hears it gone, each of them once and neither of them before. */
	@GameTest(maxTicks = 40)
	public void heard(final GameTestHelper helper) {
		ServerPlayer hunter = hunter(helper, new ItemStack(Items.IRON_SWORD));
		ItemStack sword = hunter.getMainHandItem();
		Husk struck = helper.spawn(EntityTypes.HUSK, 3, 2, 4);
		List<Identifier> heard = new ArrayList<>();
		// what is sent to a stand-in goes nowhere: its connection is one that listens
		hunter.connection = new ServerGamePacketListenerImpl(helper.getLevel().getServer(), new Connection(PacketFlow.SERVERBOUND), hunter,
			CommonListenerCookie.createInitial(hunter.getGameProfile(), false)) {
			@Override
			public void send(final Packet<?> packet) {
				if (packet instanceof ClientboundSoundPacket sound) {
					heard.add(sound.getSound().value().location());
				}
			}
		};
		int most = Edge.most(sword);
		for (int blow = 0; blow < most + 3; blow++) {
			Edge.landed(hunter, sword, struck, Edge.LIGHT);
			int due = Edge.left(sword) == 0 ? 2 : Edge.share(sword) < Edge.KEEN ? 1 : 0;
			helper.assertTrue(heard.size() == due, "with " + Edge.left(sword) + " of " + most + " left: " + heard);
		}
		helper.assertTrue(heard.equals(List.of(MistinnSounds.EDGE_DULLING.location(), MistinnSounds.EDGE_BLUNT.location())), "first the one, then the other: " + heard);
		done(helper, hunter, struck);
	}

	private static void blunt(final ServerPlayer hunter) {
		hunter.getMainHandItem().set(MistinnComponents.EDGE_LOST, Edge.most(hunter.getMainHandItem()));
	}

	private static ThrownTrident thrown(final GameTestHelper helper, final ServerPlayer hunter, final ItemStack trident, final Husk at) {
		ThrownTrident thrown = new ThrownTrident(helper.getLevel(), hunter, trident);
		Vec3 way = at.getEyePosition().subtract(hunter.getEyePosition());
		thrown.shoot(way.x, way.y, way.z, 2.0F, 0.0F);
		helper.getLevel().addFreshEntity(thrown);
		return thrown;
	}

	private static ServerPlayer hunter(final GameTestHelper helper, final ItemStack held) {
		ServerPlayer hunter = MockHunter.in(helper, GameType.SURVIVAL);
		hunter.connection.handleAcceptPlayerLoad(new ServerboundPlayerLoadedPacket());
		BlockPos at = helper.absolutePos(new BlockPos(3, 2, 2));
		hunter.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
		hunter.setOnGround(true);
		hunter.getInventory().setSelectedSlot(0);
		hunter.getInventory().setItem(0, held);
		StaminaService.restore(hunter, 200.0F);
		return hunter;
	}

	private static Husk husk(final GameTestHelper helper, final double aside) {
		Husk husk = helper.spawn(EntityTypes.HUSK, 3, 2, 4);
		husk.setPos(husk.getX() + aside, husk.getY(), husk.getZ());
		husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
		husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
		husk.setHealth(HEALTH);
		husk.setNoAi(true);
		return husk;
	}

	private static void done(final GameTestHelper helper, final ServerPlayer hunter, final Husk... husks) {
		for (Husk husk : husks) {
			husk.discard();
		}
		helper.getLevel().getServer().getPlayerList().remove(hunter);
		helper.succeed();
	}
}

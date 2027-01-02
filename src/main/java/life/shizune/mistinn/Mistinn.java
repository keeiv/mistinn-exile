package life.shizune.mistinn;

import life.shizune.mistinn.bell.BellService;
import life.shizune.mistinn.grid.GridActionPayload;
import life.shizune.mistinn.grid.GridService;
import life.shizune.mistinn.body.BodyService;
import life.shizune.mistinn.enemy.ExecutionService;
import life.shizune.mistinn.registry.MistinnAttachments;
import life.shizune.mistinn.registry.MistinnBlockEntities;
import life.shizune.mistinn.registry.MistinnBlocks;
import life.shizune.mistinn.registry.MistinnComponents;
import life.shizune.mistinn.registry.MistinnItems;
import life.shizune.mistinn.registry.MistinnSounds;
import life.shizune.mistinn.registry.VanillaCreatureSounds;
import life.shizune.mistinn.registry.MistinnTab;
import life.shizune.mistinn.residue.ResidueService;
import life.shizune.mistinn.training.TrainingService;
import life.shizune.mistinn.weapon.Weapons;
import life.shizune.mistinn.world.MistinnWorld;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import life.shizune.mistinn.grid.GridWear;

/** 霧宿：追放 (Mistinn: Exile). */
public class Mistinn implements ModInitializer {
	public static final String MOD_ID = "mistinn";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** After a respawn, once everything kept on the hunter has been handed to their new body. */
	public static final Identifier RISEN = id("risen");

	@Override
	public void onInitialize() {
		MistinnSounds.init();
		life.shizune.mistinn.registry.MistinnParticles.init();
		VanillaCreatureSounds.init();
		MistinnComponents.init();
		MistinnBlocks.init();
		MistinnItems.init();
		life.shizune.mistinn.forge.MountedGoggles.init();
		life.shizune.mistinn.registry.HuntBlocks.init();
		life.shizune.mistinn.registry.HuntItems.init();
		life.shizune.mistinn.registry.BowItems.init();
		life.shizune.mistinn.registry.ComradeItems.init();
		life.shizune.mistinn.registry.ComradeSounds.init();
		life.shizune.mistinn.hunt.HideLining.init();
		life.shizune.mistinn.registry.ReactorBlocks.init();
		life.shizune.mistinn.registry.BuildingBlocks.init();
		life.shizune.mistinn.registry.HomeBlocks.init();
		life.shizune.mistinn.registry.FieldBlocks.init();
		life.shizune.mistinn.registry.GearBlocks.init();
		life.shizune.mistinn.registry.PotterySherds.init();
		life.shizune.mistinn.registry.HomeEntities.init();
		life.shizune.mistinn.registry.HuntSounds.init();
		MistinnBlockEntities.init();
		MistinnAttachments.init();
		MistinnTab.init();
		life.shizune.mistinn.net.Mnp.init();
		life.shizune.mistinn.registry.PlainUses.register();
		life.shizune.mistinn.fix.Fleeting.register();
		life.shizune.mistinn.edition.Vanished.register();
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			life.shizune.mistinn.edition.Edition.remember(server);
			life.shizune.mistinn.net.Atlas.dump();
		});
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			life.shizune.mistinn.edition.Edition.forget();
			BellService.clear();
			life.shizune.mistinn.fix.DeathSnapshot.closed(server);
		});
		GridActionPayload.register();
		life.shizune.mistinn.bell.RestService.register();
		life.shizune.mistinn.grid.GridAmmo.register();
		life.shizune.mistinn.stamina.RollService.register();
		life.shizune.mistinn.medical.TreatmentService.register();
		life.shizune.mistinn.skill.SkillService.register();
		life.shizune.mistinn.skill.Masteries.register();
		life.shizune.mistinn.skill.StrengthPerks.register();
		life.shizune.mistinn.skill.SpeedPerks.register();
		life.shizune.mistinn.skill.BodyPerks.register();
		life.shizune.mistinn.terra.TerraFauna.register();
		life.shizune.mistinn.gear.Detector.register();
		life.shizune.mistinn.gear.NightVision.register();
		life.shizune.mistinn.forge.Liberation.register();
		life.shizune.mistinn.hunt.HuntSpawns.register();
		life.shizune.mistinn.hunt.BeastReach.register();
		life.shizune.mistinn.hunt.WakingBlow.register();
		life.shizune.mistinn.hunt.Capture.register();
		life.shizune.mistinn.hunt.HuntRewards.register();
		life.shizune.mistinn.hunt.HuntLog.register();
		life.shizune.mistinn.hunt.HuntTitle.register();
		life.shizune.mistinn.hunt.Frenzy.register();
		life.shizune.mistinn.hunt.BeastWind.register();
		life.shizune.mistinn.hunt.BeastTracks.register();
		life.shizune.mistinn.hunt.Departure.register();
		life.shizune.mistinn.hunt.BeastBlasts.register();
		life.shizune.mistinn.hunt.BeastLocks.register();
		life.shizune.mistinn.hunt.Hirari.register();
		life.shizune.mistinn.hunt.WishPendant.register();
		life.shizune.mistinn.gear.WishArmor.register();
		life.shizune.mistinn.achievement.ApostleService.register();
		life.shizune.mistinn.path.ApostleMemory.register();
		life.shizune.mistinn.hunt.BeastMind.register();
		life.shizune.mistinn.enemy.Hunted.register();
		life.shizune.mistinn.gear.FlashBlind.register();
		life.shizune.mistinn.gear.Flashbang.register();
		life.shizune.mistinn.gear.SmokeRing.register();
		life.shizune.mistinn.weapon.SkeletonAmmo.register();
		life.shizune.mistinn.weapon.ElementArrow.register();
		// the mist pine's signs keep their words as any sign does
		life.shizune.mistinn.registry.MistinnBlocks.signs();
		life.shizune.mistinn.skill.SlideService.register();
		life.shizune.mistinn.skytow.Skytow.register();
		life.shizune.mistinn.skytow.SkytowService.register();
		life.shizune.mistinn.skytow.WildBugs.register();
		life.shizune.mistinn.skytow.SkytowSnares.register();
		life.shizune.mistinn.skytow.SkytowRescue.register();
		life.shizune.mistinn.skytow.SilkArts.register();
		life.shizune.mistinn.voice.Voice.register();
		life.shizune.mistinn.weapon.HeavyService.register();
		life.shizune.mistinn.weapon.BlowPace.register();
		life.shizune.mistinn.weapon.bow.BowShot.register();
		life.shizune.mistinn.weapon.bow.BowStep.register();
		life.shizune.mistinn.weapon.bow.BowVolley.register();
		life.shizune.mistinn.weapon.bow.BowLeap.register();
		life.shizune.mistinn.weapon.bow.BowString.register();
		life.shizune.mistinn.stamina.Stride.register();
		life.shizune.mistinn.salt.Spoils.register();
		life.shizune.mistinn.weapon.ParryService.register();
		life.shizune.mistinn.weapon.flow.FlowService.register();
		life.shizune.mistinn.gear.HungService.register();
		life.shizune.mistinn.enemy.NoiseService.register();
		life.shizune.mistinn.enemy.PackService.register();
		life.shizune.mistinn.enemy.StalkGoal.register();
		life.shizune.mistinn.enemy.RetreatGoal.register();
		life.shizune.mistinn.enemy.FireShy.register();
		ExecutionService.init();
		life.shizune.mistinn.enemy.WindupService.init();
		life.shizune.mistinn.enemy.StaggerService.init();
		life.shizune.mistinn.enemy.Overreach.init();
		life.shizune.mistinn.enemy.Slam.init();
		life.shizune.mistinn.enemy.Disarm.init();
		life.shizune.mistinn.enemy.Openings.init();
		life.shizune.mistinn.enemy.FallService.init();
		life.shizune.mistinn.registry.MistinnEntities.init();
		life.shizune.mistinn.registry.HuntEntities.init();
		life.shizune.mistinn.registry.DragonEntities.init();
		life.shizune.mistinn.registry.DragonSounds.init();
		life.shizune.mistinn.registry.ThornSounds.init();
		life.shizune.mistinn.registry.DawnSounds.init();
		life.shizune.mistinn.registry.RougeSounds.init();
		life.shizune.mistinn.registry.StarSounds.init();
		life.shizune.mistinn.registry.SpawnEggs.init();
		MistinnWorld.init();
		life.shizune.mistinn.world.Land.init();
		life.shizune.mistinn.udasru.Udasru.register();
		life.shizune.mistinn.story.WorldMode.init();
		life.shizune.mistinn.dev.DevWorld.register();
		life.shizune.mistinn.hardship.Hardship.init();
		life.shizune.mistinn.food.HungerCap.init();
		life.shizune.mistinn.food.RustAnchorFood.init();
		life.shizune.mistinn.food.LocalCatch.init();
		life.shizune.mistinn.hardship.RustAnchorWeapons.init();
		life.shizune.mistinn.edge.Edge.init();
		life.shizune.mistinn.edge.Sharpening.register();
		life.shizune.mistinn.body.LostLimbs.init();
		life.shizune.mistinn.story.StoryService.init();
		life.shizune.mistinn.story.StoryDeep.init();
		life.shizune.mistinn.epic.EpicService.register();
		TrainingService.init();
		life.shizune.mistinn.duel.DuelService.init();
		life.shizune.mistinn.dragon.DragonHunt.init();
		life.shizune.mistinn.station.StationTalk.init();
		life.shizune.mistinn.station.StationBroadcast.init();

		life.shizune.mistinn.team.UpdateNotice.register();
		life.shizune.mistinn.team.TeamService.register();
		life.shizune.mistinn.team.PartyScale.register();
		life.shizune.mistinn.team.DownService.register();
		life.shizune.mistinn.team.MarkerService.register();
		life.shizune.mistinn.team.PingService.register();
		life.shizune.mistinn.grid.QuickUse.register();
		life.shizune.mistinn.medical.StarterKit.register();
		life.shizune.mistinn.naval.NavalService.register();
		life.shizune.mistinn.naval.RaidService.register();
		life.shizune.mistinn.elite.EliteService.register();
		life.shizune.mistinn.elite.Turning.register();
		life.shizune.mistinn.cunning.Cunning.register();
		life.shizune.mistinn.enemy.CrystalShards.register();
		life.shizune.mistinn.enemy.ArmourRing.register();
		life.shizune.mistinn.enemy.StruckMatter.register();
		life.shizune.mistinn.weapon.SpentArrows.register();
		life.shizune.mistinn.tide.TideService.register();
		life.shizune.mistinn.tide.CorpseRoad.register();
		life.shizune.mistinn.tool.ThrowService.register();
		life.shizune.mistinn.bounty.BountyService.register();
		life.shizune.mistinn.nemesis.NemesisService.register();
		life.shizune.mistinn.nemesis.NemesisMark.register();
		life.shizune.mistinn.nemesis.Recognition.register();
		life.shizune.mistinn.supply.SupplyService.register();
		life.shizune.mistinn.domain.DomainService.register();
		life.shizune.mistinn.rift.RiftService.register();
		life.shizune.mistinn.terra.TerraService.register();
		life.shizune.mistinn.terra.LizardTrust.init();
		life.shizune.mistinn.wild.WildService.register();
		life.shizune.mistinn.deep.DeepService.register();
		life.shizune.mistinn.deep.DeepSpawner.init();
		life.shizune.mistinn.terra.Settlements.register();
		life.shizune.mistinn.terra.HomesteadTravel.register();
		life.shizune.mistinn.terra.Elders.register();
		life.shizune.mistinn.terra.Squall.register();
		life.shizune.mistinn.wild.WildWeather.register();
		life.shizune.mistinn.wendrake.Keeping.register();
		life.shizune.mistinn.wild.FenGas.register();
		life.shizune.mistinn.wild.ChalkFall.register();
		life.shizune.mistinn.wild.DustGusts.register();
		life.shizune.mistinn.wild.Carrion.register();
		life.shizune.mistinn.rift.ScarCrystals.register();
		life.shizune.mistinn.rift.BloodPools.register();
		life.shizune.mistinn.terra.Siege.register();
		life.shizune.mistinn.world.WaveBar.register();
		life.shizune.mistinn.terra.HomesteadUpgrades.register();
		life.shizune.mistinn.terra.HomesteadWorks.register();
		life.shizune.mistinn.terra.HomesteadDefence.register();
		life.shizune.mistinn.domain.FindCommands.register();
		life.shizune.mistinn.path.PathService.register();
		life.shizune.mistinn.path.Thirteenth.register();
		life.shizune.mistinn.path.Floored.register();
		// after every refusal of a held item (a lost hand, a downed or floored hunter), so those still stop it
		GridWear.register();
		life.shizune.mistinn.gear.StandGear.register();
		life.shizune.mistinn.path.BladeBind.register();
		life.shizune.mistinn.path.ApostleThoughts.register();
		life.shizune.mistinn.path.ApostleTow.register();
		life.shizune.mistinn.dragon.SaltFirePayload.register();
		life.shizune.mistinn.faction.Rivals.register();
		life.shizune.mistinn.faction.Villages.register();
		life.shizune.mistinn.faction.Camps.register();
		life.shizune.mistinn.faction.Territory.register();
		life.shizune.mistinn.faction.Bands.register();
		life.shizune.mistinn.faction.TerraTruce.register();
		life.shizune.mistinn.ledger.LedgerService.register();
		life.shizune.mistinn.bestiary.BestiaryService.register();
		life.shizune.mistinn.terra.TerraShaper.watchRuins();
		life.shizune.mistinn.achievement.AchievementService.register();
		life.shizune.mistinn.terra.Commissions.register();
		life.shizune.mistinn.expedition.Expedition.register();
		life.shizune.mistinn.board.BoardService.register();
		life.shizune.mistinn.still.StillService.register();
		life.shizune.mistinn.letter.LetterService.register();
		life.shizune.mistinn.trial.Trials.register();

		// a fallen hunter leaves their salt as residue; a defeated creature gives salt
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player) {
				GridService.onDeath(player);
				ResidueService.onDeath(player);
				life.shizune.mistinn.trial.Trials.fell(player);
			} else if ((source.getEntity() instanceof ServerPlayer ? source.getEntity() : entity.getLastHurtByPlayer()) instanceof ServerPlayer killer) {
				// a creature that dies of what a hunter's blow left it (the lantern's fire, a fall) is still their kill
				life.shizune.mistinn.salt.Spoils.pay(killer, entity);
				life.shizune.mistinn.bestiary.BestiaryService.killed(killer, entity);
				life.shizune.mistinn.terra.CommissionProgress.killed(killer, entity);
				if (entity instanceof life.shizune.mistinn.naval.Pirate && source.is(life.shizune.mistinn.naval.GunShot.GUNSHOT)) {
					// a shot is its shooter's alone
					life.shizune.mistinn.achievement.AchievementService.grant(killer, life.shizune.mistinn.achievement.AchievementService.SHARPSHOOTER);
				}
				life.shizune.mistinn.achievement.AchievementService.killed(killer, entity instanceof net.minecraft.world.entity.monster.Enemy);
				life.shizune.mistinn.trial.Trials.killed(killer, entity);
			}
		});

		ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
			if (!alive) {
				BellService.queueRespawn(newPlayer);
				// a Rust Anchor world sends the fallen back weak and hungry; the station's course does not
				if (life.shizune.mistinn.hardship.Hardship.rustAnchorAfield(oldPlayer) && BodyService.applies(newPlayer)
					&& !life.shizune.mistinn.hunt.Hirari.is(oldPlayer)) {
					life.shizune.mistinn.hardship.RustAnchorDeath.respawned(newPlayer);
				}
			}
		});
		// read off what the new body has been given of the old one: only once that is there
		ServerPlayerEvents.AFTER_RESPAWN.addPhaseOrdering(net.fabricmc.fabric.api.event.Event.DEFAULT_PHASE, RISEN);
		ServerPlayerEvents.AFTER_RESPAWN.register(RISEN, (oldPlayer, newPlayer, alive) -> {
			GridService.applyWeight(newPlayer);
			GridService.showWorn(newPlayer, GridService.get(newPlayer));
			life.shizune.mistinn.medical.TreatmentService.reset(newPlayer);
			BodyService.applyPenalties(newPlayer, BodyService.get(newPlayer));
		});
		ServerPlayerEvents.JOIN.register(player -> {
			life.shizune.mistinn.achievement.AchievementService.joined(player);
			GridService.applyWeight(player);
			// the worn mask, backpack and rig tiers are not saved on their own: show them again from the grid
			GridService.showWorn(player, GridService.get(player));
			// no bag in a bag: an old save's are taken out
			GridService.unnest(player);
			// a jaw piece from before the face had two halves goes to the mouth's place
			GridWear.settleFace(player);
			// what grew in size since the save was made finds a place it fits
			GridService.refit(player);
			// part penalties are transient attribute modifiers: put them back on every join
			BodyService.applyPenalties(player, BodyService.get(player));
			if (life.shizune.mistinn.hardship.Hardship.rustAnchor(player)) {
				life.shizune.mistinn.hardship.RustAnchorDeath.joined(player);
			}
			// every hunter arrives with the guide, once
			if (!player.getAttachedOrElse(MistinnAttachments.GUIDE_GIVEN, false)) {
				player.setAttached(MistinnAttachments.GUIDE_GIVEN, true);
				ItemStack guide = new ItemStack(MistinnItems.HUNTER_GUIDE);
				// on the hotbar where it is seen at once, else wherever it fits
				int slot = -1;
				for (int i = 0; i < net.minecraft.world.entity.player.Inventory.getSelectionSize() && slot < 0; i++) {
					if (player.getInventory().getItem(i).isEmpty()) {
						slot = i;
					}
				}
				if (slot >= 0) {
					player.getInventory().setItem(slot, guide);
				} else if (!player.getInventory().add(guide)) {
					player.drop(guide, false, net.minecraft.util.Prediction.SERVER_ONLY);
				}
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(BellService::tick);
		ServerTickEvents.END_SERVER_TICK.register(BodyService::tick);
		life.shizune.mistinn.body.WoundService.register();
		life.shizune.mistinn.body.FeltWounds.register();
		ServerTickEvents.END_SERVER_TICK.register(life.shizune.mistinn.residue.ResidueService::tick);
		life.shizune.mistinn.residue.ResidueService.register();
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPING.register(server -> life.shizune.mistinn.residue.ResidueService.placeNow());
		ServerTickEvents.END_SERVER_TICK.register(life.shizune.mistinn.stamina.StaminaService::tick);
		ServerTickEvents.END_SERVER_TICK.register(life.shizune.mistinn.stamina.RollService::tick);
		ServerTickEvents.END_SERVER_TICK.register(life.shizune.mistinn.skill.SlideService::tick);
		ServerTickEvents.END_SERVER_TICK.register(life.shizune.mistinn.skytow.SkytowService::tick);
		ServerTickEvents.END_SERVER_TICK.register(life.shizune.mistinn.skytow.SkytowSnares::tick);
		ServerTickEvents.END_SERVER_TICK.register(life.shizune.mistinn.skytow.SkytowRescue::tick);
		ServerTickEvents.END_SERVER_TICK.register(life.shizune.mistinn.medical.TreatmentService::tick);
		// nothing may live in the hidden vanilla storage slots, however it got there
		ServerTickEvents.END_SERVER_TICK.register(server -> server.getPlayerList().getPlayers().forEach(GridWear::sweepHiddenSlots));
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 20 == 0) {
				server.getPlayerList().getPlayers().forEach(GridService::tidy);
			}
		});

		// each weapon branch has its own impact sound
		AttackEntityCallback.EVENT.register((player, level, hand, target, hitResult) -> {
			// striking wants the hands: whatever was in them is put down
			if (player instanceof ServerPlayer striker) {
				life.shizune.mistinn.body.Hands.free(striker);
			}
			Weapons.Profile weapon = Weapons.profile(player.getItemInHand(hand));
			if (weapon != null && !level.isClientSide()) {
				float pitch = weapon.pitch() * (0.92F + level.getRandom().nextFloat() * 0.16F);
				level.playSound(null, target.getX(), target.getY(0.5), target.getZ(), weapon.hit(), SoundSource.PLAYERS, 1.0F, pitch);
			}
			return InteractionResult.PASS;
		});

		life.shizune.mistinn.skin.SkinSync.register();
		life.shizune.mistinn.hardship.Ferocity.register();
		life.shizune.mistinn.body.Hands.register();
		life.shizune.mistinn.awakening.TraitSteps.register();
		life.shizune.mistinn.awakening.Unbinding.register();
		life.shizune.mistinn.work.WorkService.register();

		LOGGER.info("Mistinn: Exile loaded");
	}

	public static Identifier id(final String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}

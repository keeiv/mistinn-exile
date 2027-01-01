package life.shizune.mistinn.client;

import com.mojang.blaze3d.platform.InputConstants;
import life.shizune.mistinn.Mistinn;
import life.shizune.mistinn.client.anim.SwordQi;
import life.shizune.mistinn.client.body.BodyHud;
import life.shizune.mistinn.client.enemy.ExecutionView;
import life.shizune.mistinn.client.map.MinimapHud;
import life.shizune.mistinn.client.map.MinimapTexture;
import life.shizune.mistinn.client.multiplayer.HostRoomScreen;
import life.shizune.mistinn.client.tier.TierText;
import life.shizune.mistinn.client.training.TrainingClient;
import life.shizune.mistinn.client.training.TrainingGuide;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;

/** The client's entry point: keys, HUD layers, renderers, payload receivers and the hooks that run every tick. */
public class MistinnClient implements ClientModInitializer {
	/** Blocks per minimap pixel, cycled with the zoom key. */
	private static final int[] SCALES = {1, 2, 4};
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Mistinn.id("keys"));

	private static int scaleIndex = 1;
	private static int refreshTimer;

	@Override
	public void onInitializeClient() {
		net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback.EVENT.register(
			(type, renderer, helper, context) -> {
				if (renderer instanceof net.minecraft.client.renderer.entity.player.AvatarRenderer<?> avatar) {
					helper.register(new life.shizune.mistinn.client.enemy.HeadshotArrowLayer<>(avatar, context));
				}
			});
		HostRoomScreen.register();
		life.shizune.mistinn.client.title.MistinnSettingsScreen.register();
		life.shizune.mistinn.client.multiplayer.RoomGate.register();
		life.shizune.mistinn.client.net.MnpClient.register();
		life.shizune.mistinn.client.multiplayer.Invites.load();
		life.shizune.mistinn.client.skin.SyncedSkins.register();
		life.shizune.mistinn.client.team.TeamClient.register();
		life.shizune.mistinn.client.team.RescueClient.register(CATEGORY);
		life.shizune.mistinn.client.team.MarkerClient.register();
		// grassy redstone soil is as green as the grass round it
		net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry.register(java.util.List.of(net.minecraft.client.color.block.BlockTintSources.grassBlock()),
			life.shizune.mistinn.registry.MistinnBlocks.GRASS_REDSTONE_SOIL);
		life.shizune.mistinn.client.grid.QuickWheel.register(CATEGORY);
		life.shizune.mistinn.client.team.PingClient.register(CATEGORY);
		life.shizune.mistinn.client.guide.SkillChartScreen.register(CATEGORY);
		life.shizune.mistinn.client.skytow.SkytowClient.register(CATEGORY);
		life.shizune.mistinn.client.trial.BoonClient.register();
		KeyMapping guide = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.mistinn.guide", InputConstants.KEY_B, CATEGORY)
		);
		KeyMapping zoom = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.mistinn.minimap_zoom", InputConstants.KEY_N, CATEGORY)
		);
		// the hunter's map: the land seen, the homesteads, and the way home
		KeyMapping map = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.mistinn.map", InputConstants.KEY_M, CATEGORY)
		);
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents.CHUNK_LOAD.register((level, chunk) ->
			life.shizune.mistinn.client.worldmap.ExploredMap.arrived(level, chunk.getPos()));
		ClientTickEvents.END_CLIENT_TICK.register(life.shizune.mistinn.client.worldmap.ExploredMap::tick);
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> life.shizune.mistinn.client.worldmap.ExploredMap.finish());
		ClientTickEvents.END_CLIENT_TICK.register(life.shizune.mistinn.client.sound.Acoustics::tick);
		ClientTickEvents.END_CLIENT_TICK.register(life.shizune.mistinn.client.light.HeldLight::tick);
		ClientTickEvents.END_CLIENT_TICK.register(life.shizune.mistinn.client.anim.InHand::tick);
		KeyMapping roll = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.mistinn.roll", InputConstants.KEY_LALT, CATEGORY));
		life.shizune.mistinn.letter.HunterLetterItem.opener = letter -> net.minecraft.client.Minecraft.getInstance().gui
			.setScreen(new life.shizune.mistinn.client.letter.LetterScreen(letter));
		// the guide opens its own screen, and hears back from the server about skills it bought
		life.shizune.mistinn.edge.WhetstoneItem.chooser = hand -> life.shizune.mistinn.client.edge.SharpenScreen.open(life.shizune.mistinn.edge.Sharpening.Where.slot(
			hand == net.minecraft.world.InteractionHand.OFF_HAND ? net.minecraft.world.entity.player.Inventory.SLOT_OFFHAND
				: net.minecraft.client.Minecraft.getInstance().player.getInventory().getSelectedSlot()));
		life.shizune.mistinn.story.HunterGuideItem.opener = () -> {
			net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
			mc.gui.setScreen(life.shizune.mistinn.client.guide.GuideLeaf.open(mc));
		};
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.skill.SkillService.UnlockResultPayload.TYPE,
			(payload, context) -> {
				if (net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof life.shizune.mistinn.client.guide.SkillChartScreen) {
					life.shizune.mistinn.client.guide.SkillChartScreen.answered(payload);
				} else {
					life.shizune.mistinn.client.guide.HunterGuideScreen.answered(payload);
				}
			});
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.supply.SupplyService.OrderResultPayload.TYPE,
			(payload, context) -> life.shizune.mistinn.client.guide.HunterGuideScreen.supplied(payload));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.weapon.HeavyService.HeavyAnimPayload.TYPE,
			(payload, context) -> life.shizune.mistinn.client.anim.HeavyClient.received(payload));
		life.shizune.mistinn.weapon.WeaponItem.releasedOnClient = life.shizune.mistinn.client.anim.HeavyClient::released;
		life.shizune.mistinn.client.combat.OffHandTap.init();
		life.shizune.mistinn.client.flow.FlowInput.init();
		life.shizune.mistinn.client.bow.BowDrawProperty.register();
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
			life.shizune.mistinn.client.anim.HeavyClient.forgetAll();
			life.shizune.mistinn.client.anim.SwingChain.forgetAll();
			life.shizune.mistinn.client.flow.FlowClient.forgetAll();
			life.shizune.mistinn.client.flow.FlowInput.forget();
			life.shizune.mistinn.client.anim.Carry.forgetAll();
			life.shizune.mistinn.client.anim.DrawPose.forgetAll();
			life.shizune.mistinn.client.anim.InHand.forget();
			life.shizune.mistinn.client.anim.Grasp.forgetAll();
			life.shizune.mistinn.client.anim.AirPose.forgetAll();
			life.shizune.mistinn.client.anim.MealPose.forgetAll();
			life.shizune.mistinn.client.anim.WoundPose.forgetAll();
			life.shizune.mistinn.client.anim.DigPose.forgetAll();
			life.shizune.mistinn.client.combat.ParryClient.forgetAll();
			life.shizune.mistinn.client.path.BindClient.forget();
			life.shizune.mistinn.client.gear.SmokeRingClient.forgetAll();
			life.shizune.mistinn.client.gear.DetectorClient.forgetAll();
			life.shizune.mistinn.client.gear.FlashBlindClient.forgetAll();
			life.shizune.mistinn.client.guide.GuideBestiaryPage.forget();
		});
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.gear.SmokeRing.RingPayload.TYPE,
			(payload, context) -> life.shizune.mistinn.client.gear.SmokeRingClient.received(payload, context.client().level));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.gear.SmokeRing.DispersePayload.TYPE,
			(payload, context) -> life.shizune.mistinn.client.gear.SmokeRingClient.dispersed(payload, context.client().level));
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents.END_CLIENT_TICK.register(life.shizune.mistinn.client.gear.SmokeRingClient::tick);
		life.shizune.mistinn.achievement.AchievementService.clientHas = life.shizune.mistinn.client.achievement.ClientAchievements::has;
		life.shizune.mistinn.weapon.HeavyService.clientBusy = life.shizune.mistinn.client.move.RollClient::busy;
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.stamina.RollService.RollAnimPayload.TYPE,
			(payload, context) -> life.shizune.mistinn.client.move.RollClient.received(payload));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.weapon.bow.BowStep.ShownPayload.TYPE,
			(payload, context) -> life.shizune.mistinn.client.bow.BowStepClient.received(payload));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.weapon.bow.BowVolley.ShownPayload.TYPE,
			(payload, context) -> life.shizune.mistinn.client.bow.BowVolleyClient.received(payload));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.weapon.bow.BowLeap.ShownPayload.TYPE,
			(payload, context) -> life.shizune.mistinn.client.bow.BowLeapClient.received(payload));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.edge.Sharpening.BladePayload.TYPE,
			(payload, context) -> life.shizune.mistinn.client.edge.SharpenPose.chosen(payload.entity(), payload.blade()));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.medical.TreatmentService.TreatmentPayload.TYPE,
			(payload, context) -> {
				life.shizune.mistinn.client.medical.TreatmentClient.received(payload);
				life.shizune.mistinn.client.medical.TreatmentSounds.received(payload);
			});
		// the guard: the weapon across the body for a moment, to parry a blow just as it lands
		KeyMapping parry = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.mistinn.parry", InputConstants.KEY_Z, CATEGORY)
		);
		// a held blade takes the keys that strike, guard and roll before anything else reads them
		ClientTickEvents.START_CLIENT_TICK.register(mc -> life.shizune.mistinn.client.path.BindClient.tick(mc, parry, roll));
		life.shizune.mistinn.client.path.ThoughtClient.register(CATEGORY);
		life.shizune.mistinn.client.dev.DevClient.register(CATEGORY);
		life.shizune.mistinn.client.path.ApostleLine.register();
		HudElementRegistry.addLast(Mistinn.id("blade_bind"), new life.shizune.mistinn.client.path.BindClient());
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.weapon.ParryService.GuardPayload.TYPE,
			(payload, context) -> life.shizune.mistinn.client.combat.ParryClient.received(payload));
		KeyMapping journal = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.mistinn.journal", InputConstants.KEY_K, CATEGORY)
		);
		life.shizune.mistinn.client.story.StoryClient.register();
		life.shizune.mistinn.client.ledger.LedgerClient.register();
		KeyMapping swingCamera = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.mistinn.swing_camera", InputConstants.KEY_J, CATEGORY)
		);
		KeyMapping voice = KeyMappingHelper.registerKeyMapping(
			new KeyMapping("key.mistinn.voice", InputConstants.KEY_V, CATEGORY)
		);
		// the view jolts, and the weapon catches a moment, when one's own blow lands
		net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide()) {
				life.shizune.mistinn.client.anim.CameraSwing.strength(player.getAttackStrengthScale(0.5F));
				life.shizune.mistinn.client.anim.CameraSwing.hit();
			}
			return net.minecraft.world.InteractionResult.PASS;
		});

		// the team's beacons over the places they mark, under the minimap and the rest
		HudElementRegistry.addLast(Mistinn.id("markers"), new life.shizune.mistinn.client.team.MarkerClient());
		HudElementRegistry.addLast(Mistinn.id("pings"), new life.shizune.mistinn.client.team.PingClient());
		HudElementRegistry.addLast(Mistinn.id("detector"), new life.shizune.mistinn.client.gear.DetectorClient());
		// flash-blind: the black and the white edges, under everything else on the screen (the hotbar, health, chat on top)
		HudElementRegistry.attachElementBefore(VanillaHudElements.MISC_OVERLAYS, Mistinn.id("flash_blind"), new life.shizune.mistinn.client.gear.FlashBlindClient());
		HudElementRegistry.attachElementBefore(VanillaHudElements.MISC_OVERLAYS, Mistinn.id("pressure"), new life.shizune.mistinn.client.enemy.Pressure());
		// the goggles' dark rim, under everything else on the screen
		HudElementRegistry.attachElementBefore(VanillaHudElements.MISC_OVERLAYS, Mistinn.id("night_vision"), new life.shizune.mistinn.client.gear.NightVisionClient());
		HudElementRegistry.addLast(Mistinn.id("night_vision_readout"), life.shizune.mistinn.client.gear.NightVisionClient::readout);
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.gear.Flashbang.FlashPayload.TYPE,
			(payload, context) -> life.shizune.mistinn.client.gear.FlashbangClient.flash(context.client(), payload));
		// a boss's bar is read off the screen: not while flash-blind
		HudElementRegistry.replaceElement(VanillaHudElements.BOSS_BAR, bar -> (g, deltaTracker) -> {
			if (life.shizune.mistinn.client.gear.FlashBlindClient.sees()) {
				bar.extractRenderState(g, deltaTracker);
			}
		});
		life.shizune.mistinn.client.gear.DetectorClient.register();
		HudElementRegistry.addLast(Mistinn.id("thoughts"), new life.shizune.mistinn.client.path.Thoughts());
		ClientTickEvents.END_CLIENT_TICK.register(life.shizune.mistinn.client.path.Thoughts::tick);
		life.shizune.mistinn.client.anim.Tremors.register();
		life.shizune.mistinn.client.anim.BlowsTaken.register();
		life.shizune.mistinn.client.anim.SwingWhoosh.register();
		ClientTickEvents.END_CLIENT_TICK.register(life.shizune.mistinn.client.path.InnerVoice::tick);
		HudElementRegistry.addLast(Mistinn.id("minimap"), new MinimapHud());
		// the effects on the hunter stand beside the map, not under it
		HudElementRegistry.replaceElement(VanillaHudElements.MOB_EFFECTS, effects -> (g, deltaTracker) -> {
			g.pose().pushMatrix();
			g.pose().translate(-MinimapHud.reserved(), 0.0F);
			effects.extractRenderState(g, deltaTracker);
			g.pose().popMatrix();
		});
		HudElementRegistry.addLast(Mistinn.id("team"), new life.shizune.mistinn.client.team.TeamHud());
		HudElementRegistry.addLast(Mistinn.id("hurt_direction"), new life.shizune.mistinn.client.combat.HurtDirection());
		// the quick-use wheel round the crosshair while its key is held
		HudElementRegistry.addLast(Mistinn.id("quick_wheel"), new life.shizune.mistinn.client.grid.QuickWheel());
		HudElementRegistry.addLast(Mistinn.id("story"), new life.shizune.mistinn.client.story.StoryHud());
		HudElementRegistry.addLast(Mistinn.id("path"), new life.shizune.mistinn.client.path.PathHud());
		life.shizune.mistinn.client.epic.EpicClient.register();
		HudElementRegistry.addLast(Mistinn.id("commission"), new life.shizune.mistinn.client.terra.CommissionHud());
		HudElementRegistry.addLast(Mistinn.id("expedition"), new life.shizune.mistinn.client.expedition.ExpeditionHud());
		life.shizune.mistinn.client.expedition.ExpeditionHud.register();
		life.shizune.mistinn.client.board.BoardClient.register();
		life.shizune.mistinn.client.still.StillClient.register();
		net.minecraft.client.gui.screens.MenuScreens.register(life.shizune.mistinn.expedition.SearchMenu.TYPE, life.shizune.mistinn.client.expedition.SearchScreen::new);
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.terra.Commissions.BoardPayload.TYPE,
			(payload, context) -> life.shizune.mistinn.client.terra.CommissionScreen.received(payload));
		life.shizune.mistinn.client.path.PathClient.init();
		HudElementRegistry.addLast(Mistinn.id("training"), TrainingClient::draw);
		HudElementRegistry.addLast(Mistinn.id("duel"), life.shizune.mistinn.client.duel.DuelClient::draw);
		// over the picture gone dark
		HudElementRegistry.addLast(Mistinn.id("comrade_words"), new life.shizune.mistinn.client.comrade.ComradeWords());
		life.shizune.mistinn.client.duel.DuelClient.init();
		LevelExtractionEvents.END_EXTRACTION.register(TrainingGuide::extract);
		LevelExtractionEvents.END_EXTRACTION.register(SwordQi::extract);
		net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(life.shizune.mistinn.registry.MistinnParticles.ORANGE_BLOSSOM,
			net.minecraft.client.particle.FallingLeavesParticle.CherryProvider::new);
		net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry.getInstance().register(life.shizune.mistinn.registry.MistinnParticles.SWEEP,
			sprites -> (color, level, x, y, z, dx, dy, dz, random) -> new life.shizune.mistinn.client.anim.SweepParticle(level, x, y, z, color, sprites));
		LevelRenderEvents.COLLECT_SUBMITS.register(TrainingGuide::submit);
		LevelRenderEvents.COLLECT_SUBMITS.register(life.shizune.mistinn.client.gear.NightVisionClient::submit);
		LevelRenderEvents.COLLECT_SUBMITS.register(SwordQi::submit);
		LevelExtractionEvents.END_EXTRACTION.register(life.shizune.mistinn.client.rift.RiftSky::extract);
		LevelRenderEvents.COLLECT_SUBMITS.register(life.shizune.mistinn.client.rift.RiftSky::submit);
		LevelExtractionEvents.END_EXTRACTION.register(life.shizune.mistinn.client.terra.TerraAurora::extract);
		LevelRenderEvents.COLLECT_SUBMITS.register(life.shizune.mistinn.client.terra.TerraAurora::submit);
		// "正在使用 …" and its progress bar above the hotbar
		HudElementRegistry.addLast(Mistinn.id("treatment"), new life.shizune.mistinn.client.medical.TreatmentHud());
		// 倒地: the downed hunter's minute, and the rescuer's prompt and bar
		HudElementRegistry.addLast(Mistinn.id("rescue"), new life.shizune.mistinn.client.team.RescueHud());
		// the heavy blow's charge, under the crosshair
		HudElementRegistry.addLast(Mistinn.id("charge"), new life.shizune.mistinn.client.combat.ChargeHud());
		HudElementRegistry.addLast(Mistinn.id("bow"), new life.shizune.mistinn.client.bow.BowReticle());
		// the window wears the mod's name and bell
		life.shizune.mistinn.client.look.WindowLook.register();
		life.shizune.mistinn.client.wild.EyeShine.register();
		life.shizune.mistinn.client.wild.Dozing.register();
		life.shizune.mistinn.client.wild.Footprints.register();
		life.shizune.mistinn.client.wild.BloodTrail.register();
		// hunters see their body parts where the hearts were
		HudElementRegistry.replaceElement(VanillaHudElements.HEALTH_BAR, BodyHud::new);
		HudElementRegistry.attachElementAfter(VanillaHudElements.HEALTH_BAR, Mistinn.id("stamina"), new life.shizune.mistinn.client.body.StaminaHud());
		// the flash whitens everything on the view, so it goes over every other element
		HudElementRegistry.addLast(Mistinn.id("flashbang"), new life.shizune.mistinn.client.gear.FlashbangClient());
		// the mask over every player's face, the backpack on the back and the rig on the chest
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.home.PracticePostModel.LAYER,
			life.shizune.mistinn.client.home.PracticePostModel::definition);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.HomeEntities.FIRESIDE,
			net.minecraft.client.renderer.entity.NoopRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.HomeEntities.PRACTICE_POST,
			life.shizune.mistinn.client.home.PracticePostRenderer::new);
		net.minecraft.client.renderer.blockentity.BlockEntityRenderers.register(life.shizune.mistinn.registry.HomeBlocks.WEAPON_RACK_ENTITY,
			life.shizune.mistinn.client.gear.WeaponRackRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.gear.MaskLayer.LAYER, life.shizune.mistinn.client.gear.MaskLayer::definition);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.gear.MaskLayer.GOGGLES,
			life.shizune.mistinn.client.gear.MaskLayer::goggles);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.gear.MaskLayer.NIGHT_VISION,
			life.shizune.mistinn.client.gear.MaskLayer::nightVision);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.gear.MaskLayer.MOUTH_PLATE,
			life.shizune.mistinn.client.gear.MaskLayer::mouthPlate);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.gear.GearLayer.LAYER, life.shizune.mistinn.client.gear.GearLayer::definition);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.gear.GearLayer.RIG_LAYER,
			life.shizune.mistinn.client.gear.GearLayer::rigDefinition);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.gear.GearLayer.TAIL_LAYER,
			life.shizune.mistinn.client.gear.GearLayer::tailDefinition);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.gear.GearLayer.CASE_LAYER,
			life.shizune.mistinn.client.gear.GearLayer::caseDefinition);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.gear.NecklaceLayer.LAYER,
			life.shizune.mistinn.client.gear.NecklaceLayer::definition);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.body.IronLimbLayer.WIDE, life.shizune.mistinn.client.body.IronLimbLayer::wide);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.body.IronLimbLayer.SLIM, life.shizune.mistinn.client.body.IronLimbLayer::slim);
		net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof net.minecraft.client.renderer.entity.player.AvatarRenderer<?> avatar) {
				@SuppressWarnings("unchecked")
				net.minecraft.client.renderer.entity.RenderLayerParent<net.minecraft.client.renderer.entity.state.AvatarRenderState,
					net.minecraft.client.model.player.PlayerModel> parent = (net.minecraft.client.renderer.entity.RenderLayerParent<net.minecraft.client.renderer.entity.state.AvatarRenderState,
					net.minecraft.client.model.player.PlayerModel>) avatar;
				helper.register(new life.shizune.mistinn.client.body.MudLayer(parent));
				helper.register(new life.shizune.mistinn.client.gear.MaskLayer(parent, context));
				helper.register(new life.shizune.mistinn.client.gear.GearLayer(parent, context));
				helper.register(new life.shizune.mistinn.client.gear.NecklaceLayer(parent, context));
				helper.register(new life.shizune.mistinn.client.gear.HungLayer(parent));
				helper.register(new life.shizune.mistinn.client.edge.SharpenLayer(parent));
				helper.register(new life.shizune.mistinn.client.flow.ScabbardLayer(parent));
				helper.register(new life.shizune.mistinn.client.body.IronLimbLayer(parent, context));
			}
			if (renderer instanceof net.minecraft.client.renderer.entity.ArmorStandRenderer stand) {
				helper.register(new life.shizune.mistinn.client.gear.StandGearLayer(stand, context));
			}
		});
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.keeper.SnufferModel.LAYER,
			life.shizune.mistinn.client.keeper.SnufferModel::definition);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.SNUFFER, life.shizune.mistinn.client.keeper.SnufferRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.keeper.SunkenBellModel.LAYER,
			life.shizune.mistinn.client.keeper.SunkenBellModel::definition);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.SUNKEN_BELL,
			life.shizune.mistinn.client.keeper.SunkenBellRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.keeper.RustWheelModel.LAYER,
			life.shizune.mistinn.client.keeper.RustWheelModel::definition);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.RUST_WHEEL,
			life.shizune.mistinn.client.keeper.RustWheelRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.STATION_HAND,
			life.shizune.mistinn.client.station.StationHandRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.shore.SaltCorpseModel.LAYER,
			life.shizune.mistinn.client.shore.SaltCorpseModel::definition);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.SALT_CORPSE,
			life.shizune.mistinn.client.shore.SaltCorpseRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.shore.LampThrallModel.LAYER,
			life.shizune.mistinn.client.shore.LampThrallModel::definition);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.LAMP_THRALL,
			life.shizune.mistinn.client.shore.LampThrallRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.shore.MistShadeModel.LAYER,
			life.shizune.mistinn.client.shore.MistShadeModel::definition);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.MIST_SHADE, life.shizune.mistinn.client.shore.MistShadeRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.shore.GiltMothModel.LAYER,
			life.shizune.mistinn.client.shore.GiltMothModel::definition);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.GILT_MOTH,
			life.shizune.mistinn.client.shore.GiltMothRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.shore.MistHeronModel.LAYER,
			life.shizune.mistinn.client.shore.MistHeronModel::definition);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.MIST_HERON,
			life.shizune.mistinn.client.shore.MistHeronRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.shore.SaltCrabModel.LAYER,
			life.shizune.mistinn.client.shore.SaltCrabModel::definition);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.SALT_CRAB,
			life.shizune.mistinn.client.shore.SaltCrabRenderer::new);
		life.shizune.mistinn.client.wendrake.WendrakeClient.register();
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.shore.MistFinchModel.LAYER,
			life.shizune.mistinn.client.shore.MistFinchModel::definition);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.MIST_FINCH,
			life.shizune.mistinn.client.shore.MistFinchRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.shore.RimeHermitModel.LAYER,
			life.shizune.mistinn.client.shore.RimeHermitModel::definition);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.RIME_HERMIT,
			life.shizune.mistinn.client.shore.RimeHermitRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.board.BoardPawnModel.LAYER,
			life.shizune.mistinn.client.board.BoardPawnModel::definition);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.BOARD_PAWN,
			life.shizune.mistinn.client.board.BoardPawnRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.BOARD_PIECE,
			life.shizune.mistinn.client.board.BoardPieceRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.BOARD_POST,
			net.minecraft.client.renderer.entity.NoopRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.deep.SaltMimicModel.LAYER,
			life.shizune.mistinn.client.deep.SaltMimicModel::definition);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.SALT_MIMIC,
			life.shizune.mistinn.client.deep.SaltMimicRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.deep.RustJellyModel.LAYER,
			life.shizune.mistinn.client.deep.RustJellyModel::definition);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.RUST_JELLY,
			life.shizune.mistinn.client.deep.RustJellyRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.terra.CrystalDrakeModel.LAYER,
			life.shizune.mistinn.client.terra.CrystalDrakeModel::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.CRYSTAL_DRAKE,
			life.shizune.mistinn.client.terra.CrystalDrakeRenderer::drake);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.CRYSTAL_ELDER,
			life.shizune.mistinn.client.terra.CrystalDrakeRenderer::elder);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.TILLER,
			life.shizune.mistinn.client.terra.TillerRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.rift.RiftWalkerModel.LAYER,
			life.shizune.mistinn.client.rift.RiftWalkerModel::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.RIFT_WALKER,
			life.shizune.mistinn.client.rift.RiftWalkerRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.rift.RiftHeraldModel.LAYER,
			life.shizune.mistinn.client.rift.RiftHeraldModel::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.RIFT_HERALD,
			life.shizune.mistinn.client.rift.RiftHeraldRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.rift.RiftHoundModel.LAYER,
			life.shizune.mistinn.client.rift.RiftHoundModel::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.RIFT_HOUND,
			life.shizune.mistinn.client.rift.RiftHoundRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.terra.CrystalLizardModel.LAYER,
			life.shizune.mistinn.client.terra.CrystalLizardModel::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.CRYSTAL_LIZARD,
			life.shizune.mistinn.client.terra.CrystalLizardRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.BLAST_ARROW,
			ctx -> new life.shizune.mistinn.client.combat.ElementArrowRenderer(ctx, life.shizune.mistinn.weapon.ElementArrow.Kind.BLAST));
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.FROST_ARROW,
			ctx -> new life.shizune.mistinn.client.combat.ElementArrowRenderer(ctx, life.shizune.mistinn.weapon.ElementArrow.Kind.FROST));
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.SHOCK_ARROW,
			ctx -> new life.shizune.mistinn.client.combat.ElementArrowRenderer(ctx, life.shizune.mistinn.weapon.ElementArrow.Kind.SHOCK));
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.GILT_ARROW,
			ctx -> new life.shizune.mistinn.client.combat.ElementArrowRenderer(ctx, life.shizune.mistinn.weapon.ElementArrow.Kind.GILT));
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.CHIME_ARROW,
			ctx -> new life.shizune.mistinn.client.combat.ElementArrowRenderer(ctx, life.shizune.mistinn.weapon.ElementArrow.Kind.CHIME));
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.VENOM_ARROW,
			ctx -> new life.shizune.mistinn.client.combat.ElementArrowRenderer(ctx, life.shizune.mistinn.weapon.ElementArrow.Kind.VENOM));
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.NUMB_ARROW,
			ctx -> new life.shizune.mistinn.client.combat.ElementArrowRenderer(ctx, life.shizune.mistinn.weapon.ElementArrow.Kind.NUMB));
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.SLUMBER_ARROW,
			ctx -> new life.shizune.mistinn.client.combat.ElementArrowRenderer(ctx, life.shizune.mistinn.weapon.ElementArrow.Kind.SLUMBER));
		// the mist pine's boats (their textures follow the layers' names: entity/boat/mist_pine, entity/chest_boat/mist_pine)
		net.minecraft.client.model.geom.ModelLayerLocation boat = new net.minecraft.client.model.geom.ModelLayerLocation(life.shizune.mistinn.Mistinn.id("boat/mist_pine"), "main");
		net.minecraft.client.model.geom.ModelLayerLocation chestBoat = new net.minecraft.client.model.geom.ModelLayerLocation(life.shizune.mistinn.Mistinn.id("chest_boat/mist_pine"), "main");
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(boat, net.minecraft.client.model.object.boat.BoatModel::createBoatModel);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(chestBoat, net.minecraft.client.model.object.boat.BoatModel::createChestBoatModel);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.MIST_PINE_BOAT,
			ctx -> new net.minecraft.client.renderer.entity.BoatRenderer(ctx, boat));
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.MIST_PINE_CHEST_BOAT,
			ctx -> new net.minecraft.client.renderer.entity.BoatRenderer(ctx, chestBoat));
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.terra.CrystalSheepModel.LAYER,
			life.shizune.mistinn.client.terra.CrystalSheepModel::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.CRYSTAL_SHEEP,
			life.shizune.mistinn.client.terra.CrystalSheepRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.terra.LandSharkModel.LAYER,
			life.shizune.mistinn.client.terra.LandSharkModel::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.LAND_SHARK,
			life.shizune.mistinn.client.terra.LandSharkRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.terra.JadeAntelopeModel.LAYER,
			life.shizune.mistinn.client.terra.JadeAntelopeModel::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.JADE_ANTELOPE,
			life.shizune.mistinn.client.terra.JadeAntelopeRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.wild.LanternToadModel.LAYER,
			life.shizune.mistinn.client.wild.LanternToadModel::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.LANTERN_TOAD,
			life.shizune.mistinn.client.wild.LanternToadRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.wild.MireLeechModel.LAYER,
			life.shizune.mistinn.client.wild.MireLeechModel::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.MIRE_LEECH,
			life.shizune.mistinn.client.wild.MireLeechRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.wild.ChalkTortoiseModel.LAYER,
			life.shizune.mistinn.client.wild.ChalkTortoiseModel::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.CHALK_TORTOISE,
			life.shizune.mistinn.client.wild.ChalkTortoiseRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.wild.LanternLurkerModel.LAYER,
			life.shizune.mistinn.client.wild.LanternLurkerModel::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.LANTERN_LURKER,
			life.shizune.mistinn.client.wild.LanternLurkerRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.wild.ChalkScorpionModel.LAYER,
			life.shizune.mistinn.client.wild.ChalkScorpionModel::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.CHALK_SCORPION,
			life.shizune.mistinn.client.wild.ChalkScorpionRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.wild.OchreVultureModel.LAYER,
			life.shizune.mistinn.client.wild.OchreVultureModel::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.OCHRE_VULTURE,
			life.shizune.mistinn.client.wild.OchreVultureRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.terra.GateSentryModel.LAYER,
			life.shizune.mistinn.client.terra.GateSentryModel::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.GATE_SENTRY,
			life.shizune.mistinn.client.terra.GateSentryRenderer::new);
		net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(life.shizune.mistinn.client.rift.RiftChildModel.LAYER,
			life.shizune.mistinn.client.rift.RiftChildModel::createBodyLayer);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.RIFT_CHILD,
			life.shizune.mistinn.client.rift.RiftChildRenderer::new);
		life.shizune.mistinn.client.faction.FactionRenderer.register();
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.PIRATE,
			life.shizune.mistinn.client.naval.PirateRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.RUST_APOSTLE,
			life.shizune.mistinn.client.path.RustApostleRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.THROWN_TOOL,
			net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.ROD_HOOK,
			life.shizune.mistinn.client.cunning.RodHookRenderer::new);
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.CANNON_SHOT,
			context -> new net.minecraft.client.renderer.entity.ThrownItemRenderer<>(context, 1.4F, false));
		net.minecraft.client.renderer.entity.EntityRenderers.register(life.shizune.mistinn.registry.MistinnEntities.SAILING_SHIP,
			life.shizune.mistinn.client.naval.SailingShipRenderer::new);
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.naval.NavalIntroPayload.TYPE,
			(payload, context) -> life.shizune.mistinn.client.naval.NavalIntro.begin(payload));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.naval.NavalFx.TYPE,
			(payload, context) -> life.shizune.mistinn.client.naval.NavalFxClient.received(payload));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.training.StationCeremony.DropPayload.TYPE,
			(payload, context) -> life.shizune.mistinn.client.training.TrainingClient.drop(payload.ticks()));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.world.ShoreMist.MistPayload.TYPE,
			(payload, context) -> life.shizune.mistinn.client.mist.ShoreMistClient.receive(payload.lighthouses()));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.training.StationArrival.ArrivalPayload.TYPE,
			(payload, context) -> life.shizune.mistinn.client.training.DropCinematic.arrive(payload.stand(), payload.top()));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.station.StationBroadcast.Payload.TYPE,
			(payload, context) -> life.shizune.mistinn.client.training.TrainingClient.broadcast(payload.line()));
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.registerGlobalReceiver(life.shizune.mistinn.station.StationTalk.OpenPayload.TYPE,
			(payload, context) -> context.client().gui.setScreen(new life.shizune.mistinn.client.station.StationTalkScreen(
				payload.entity(), payload.role(), payload.opening(), payload.topics(), payload.heard())));
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> TierText.decorate(stack, lines));
		life.shizune.mistinn.client.hunt.HuntClient.init();
		life.shizune.mistinn.client.dragon.DragonClient.register();
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> life.shizune.mistinn.client.combat.WeaponText.decorate(stack, lines));
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> life.shizune.mistinn.client.flow.ScabbardText.decorate(stack, lines));
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> life.shizune.mistinn.client.combat.RustAnchorWeaponText.decorate(stack, lines));
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> life.shizune.mistinn.client.path.PsycheText.decorate(stack, lines));
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			if (life.shizune.mistinn.expedition.Relics.is(stack)) {
				lines.add(net.minecraft.network.chat.Component.translatable("item.mistinn." + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath() + ".desc")
					.withStyle(net.minecraft.ChatFormatting.GRAY));
				lines.add(net.minecraft.network.chat.Component.translatable("gui.mistinn.relic.hint").withStyle(net.minecraft.ChatFormatting.AQUA));
			}
			// what it is (how it is used is already told with every item's usage line)
			if (life.shizune.mistinn.gear.Detector.is(stack) || life.shizune.mistinn.gear.NightVision.is(stack)) {
				lines.add(net.minecraft.network.chat.Component.translatable("item.mistinn." + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()
					+ ".desc").withStyle(net.minecraft.ChatFormatting.GRAY));
			}
			if (life.shizune.mistinn.expedition.Salvage.is(stack)) {
				lines.add(net.minecraft.network.chat.Component.translatable("item.mistinn." + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath() + ".desc")
					.withStyle(net.minecraft.ChatFormatting.GRAY));
				lines.add(net.minecraft.network.chat.Component.translatable("gui.mistinn.salvage.value", life.shizune.mistinn.expedition.Salvage.value(stack.copyWithCount(1)))
					.withStyle(net.minecraft.ChatFormatting.GOLD));
			}
		});

		ClientTickEvents.END_CLIENT_TICK.register(life.shizune.mistinn.client.terra.ZoneTitle::tick);
		ClientTickEvents.END_CLIENT_TICK.register(life.shizune.mistinn.client.path.ThirteenthClient::tick);
		ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
			life.shizune.mistinn.client.move.RollClient.tick(minecraft, roll);
			life.shizune.mistinn.client.gear.DetectorClient.tick(minecraft);
			life.shizune.mistinn.client.gear.NightVisionClient.tick(minecraft);
			life.shizune.mistinn.client.gear.FlashBlindClient.tick(minecraft);
			life.shizune.mistinn.client.combat.ParryClient.tick(minecraft, parry);
			life.shizune.mistinn.client.medical.TreatmentClient.tick(minecraft);
			life.shizune.mistinn.client.edge.SharpenPose.tick(minecraft);
			life.shizune.mistinn.client.medical.TreatmentSounds.tick(minecraft);
			life.shizune.mistinn.client.music.KeeperMusic.tick(minecraft);
			life.shizune.mistinn.client.naval.NavalClient.tick(minecraft);
			life.shizune.mistinn.client.tide.TideClient.tick(minecraft);
			life.shizune.mistinn.client.terra.SquallClient.tick(minecraft);
			life.shizune.mistinn.client.wild.DustStormClient.tick(minecraft);
			life.shizune.mistinn.client.wild.WispNightClient.tick(minecraft);
			life.shizune.mistinn.client.wild.AftershockClient.tick(minecraft);
			ExecutionView.tick(minecraft);
			life.shizune.mistinn.client.death.DeathScene.tick(minecraft);
			life.shizune.mistinn.client.mist.ShoreMistClient.tick(minecraft);
			life.shizune.mistinn.client.mist.ShoreAmbience.tick(minecraft);
			life.shizune.mistinn.client.sound.Wind.tick(minecraft);
			life.shizune.mistinn.client.sound.Insects.tick(minecraft);
			life.shizune.mistinn.client.enemy.Pressure.tick(minecraft);
			life.shizune.mistinn.client.view.Breath.tick(minecraft);
			life.shizune.mistinn.client.view.OwnBody.tick(minecraft);
			life.shizune.mistinn.client.view.OwnHand.tick();
			life.shizune.mistinn.client.view.ViewMotion.tick(minecraft);
			life.shizune.mistinn.client.voice.VoiceClient.tick(minecraft);
			while (voice.consumeClick()) {
				life.shizune.mistinn.client.voice.VoiceClient.open(minecraft);
			}
			life.shizune.mistinn.client.story.StoryClient.tick(minecraft);
			TrainingClient.tick(minecraft);
			life.shizune.mistinn.client.duel.DuelClient.tick(minecraft);
			life.shizune.mistinn.client.grid.QuickWheel.tick(minecraft);
			life.shizune.mistinn.client.guide.GuideLeaf.tick(minecraft);
			life.shizune.mistinn.client.team.PingClient.tick(minecraft);
			while (guide.consumeClick()) {
				// the guide opens from a key as well as from the book in hand
				if (minecraft.gui.screen() == null && minecraft.player != null) {
					minecraft.gui.setScreen(life.shizune.mistinn.client.guide.GuideLeaf.open(minecraft));
				}
			}
			while (journal.consumeClick()) {
				if (minecraft.gui.screen() == null) {
					minecraft.gui.setScreen(life.shizune.mistinn.client.path.PathClient.journal(minecraft));
				}
			}
			while (swingCamera.consumeClick()) {
				life.shizune.mistinn.client.anim.CameraSwing.toggle();
				if (minecraft.player != null) {
					minecraft.player.sendOverlayMessage(Component.translatable(life.shizune.mistinn.client.anim.CameraSwing.enabled() ? "message.mistinn.swing_camera.on"
						: "message.mistinn.swing_camera.off"));
				}
			}
			while (map.consumeClick()) {
				if (minecraft.level != null && minecraft.gui.screen() == null) {
					minecraft.gui.setScreen(new life.shizune.mistinn.client.worldmap.ExploredMapScreen(map));
				}
			}
			while (zoom.consumeClick()) {
				if (ClientSettings.on(ClientSettings.MINIMAP)) {
					scaleIndex = (scaleIndex + 1) % SCALES.length;
				} else {
					// put away in the settings: the key brings it back as it was
					ClientSettings.set(ClientSettings.MINIMAP, true);
				}
				refreshTimer = 0;
				if (minecraft.player != null) {
					minecraft.player.sendOverlayMessage(Component.translatable("message.mistinn.minimap_zoom", SCALES[scaleIndex]));
				}
			}
			if (minecraft.level == null || minecraft.player == null) {
				return;
			}
			if (--refreshTimer <= 0) {
				refreshTimer = 5;
				MinimapTexture.refresh(minecraft, SCALES[scaleIndex]);
			}
		});
	}
}

package life.shizune.mistinn.client.hunt;

import java.util.List;
import life.shizune.mistinn.client.forge.GoggleBenchScreen;
import life.shizune.mistinn.client.forge.CarbonFurnaceScreen;
import life.shizune.mistinn.forge.Liberation;
import life.shizune.mistinn.forge.MountedGoggles;
import life.shizune.mistinn.registry.HuntBlocks;
import life.shizune.mistinn.registry.HuntEntities;
import life.shizune.mistinn.registry.HuntItems;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** The great beasts' looks, the carbon furnace's and goggle bench's screens, and what the new gear tells of itself. */
public final class HuntClient {
	private HuntClient() {
	}

	public static void init() {
		ModelLayerRegistry.registerModelLayer(CinderbackModel.LAYER, CinderbackModel::createBodyLayer);
		ModelLayerRegistry.registerModelLayer(GrindmawModel.LAYER, GrindmawModel::createBodyLayer);
		EntityRendererRegistry.register(HuntEntities.CINDERBACK, GreatBeastRenderer::cinderback);
		EntityRendererRegistry.register(HuntEntities.GRINDMAW, GreatBeastRenderer::grindmaw);
		// written out in full, as MistinnClient does, so the frostsilver build points it at its own registry
		net.minecraft.client.gui.screens.MenuScreens.register(HuntBlocks.CARBON_FURNACE_MENU, CarbonFurnaceScreen::new);
		net.minecraft.client.gui.screens.MenuScreens.register(HuntBlocks.GOGGLE_BENCH_MENU, GoggleBenchScreen::new);
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> decorate(stack, lines));
	}

	/** Liberated gear names its potentials; a helmet with goggles lashed on says so. */
	private static void decorate(final ItemStack stack, final List<Component> lines) {
		if (Liberation.frost(stack)) {
			lines.add(Component.translatable("tooltip.mistinn.liberated_silver.burst", Liberation.BURST_EVERY).withStyle(ChatFormatting.AQUA));
		} else if (Liberation.weapon(stack)) {
			lines.add(Component.translatable("tooltip.mistinn.liberated.burst", Liberation.BURST_EVERY).withStyle(ChatFormatting.GOLD));
		} else if (HuntItems.LIBERATED_ARMOR.contains(stack.getItem())) {
			lines.add(Component.translatable("tooltip.mistinn.liberated.temper", Liberation.TEMPER_PIECES).withStyle(ChatFormatting.GOLD));
			lines.add(Component.translatable("tooltip.mistinn.liberated.unbowed").withStyle(ChatFormatting.GOLD));
		} else if (HuntItems.LIBERATED_SILVER_ARMOR.contains(stack.getItem())) {
			lines.add(Component.translatable("tooltip.mistinn.liberated_silver.temper", Liberation.TEMPER_PIECES).withStyle(ChatFormatting.AQUA));
			lines.add(Component.translatable("tooltip.mistinn.liberated.unbowed").withStyle(ChatFormatting.AQUA));
		}
		if (!MountedGoggles.of(stack).isEmpty()) {
			lines.add(Component.translatable("tooltip.mistinn.mounted_goggles").withStyle(ChatFormatting.DARK_AQUA));
		}
	}
}

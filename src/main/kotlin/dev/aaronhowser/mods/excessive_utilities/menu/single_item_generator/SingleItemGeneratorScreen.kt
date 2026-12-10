package dev.aaronhowser.mods.excessive_utilities.menu.single_item_generator

import dev.aaronhowser.mods.aaron.menu.textures.ScreenBackground
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.menu.ExcessiveUtilitiesScreen
import dev.aaronhowser.mods.excessive_utilities.menu.base.components.EnergyBar
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Inventory

class SingleItemGeneratorScreen(
	menu: SingleItemGeneratorMenu,
	playerInventory: Inventory,
	title: Component
) : ExcessiveUtilitiesScreen<SingleItemGeneratorMenu>(menu, playerInventory, title) {

	override val background: ScreenBackground = BACKGROUND

	override fun baseInit() {
		super.baseInit()

		val energyBar = EnergyBar(
			x = leftPos + 114,
			y = topPos + 18,
			maxGetter = { menu.getMaxEnergy() },
			currentGetter = { menu.getCurrentEnergy() },
			font = font
		)

		addRenderableWidget(energyBar)
	}

	override fun renderLabels(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int) {
		super.renderLabels(guiGraphics, mouseX, mouseY)

		renderFuelRemaining(guiGraphics, menu.getBurnTimeRemaining())
	}

	companion object {
		val BACKGROUND = ScreenBackground(ExcessiveUtilities.modResource("textures/gui/single_item_generator.png"), 176, 178)
	}

}
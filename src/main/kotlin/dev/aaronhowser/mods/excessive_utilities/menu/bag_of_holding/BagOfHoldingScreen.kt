package dev.aaronhowser.mods.excessive_utilities.menu.bag_of_holding

import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.entity.player.Inventory

class BagOfHoldingScreen(
	menu: BagOfHoldingMenu,
	playerInventory: Inventory,
	title: Component
) : AbstractContainerScreen<BagOfHoldingMenu>(menu, playerInventory, title) {

	init {
		imageHeight = 114 + BAG_ROWS * 18
		inventoryLabelY = imageHeight - 94
	}

	override fun render(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
		super.render(guiGraphics, mouseX, mouseY, partialTick)
		renderTooltip(guiGraphics, mouseX, mouseY)
	}

	override fun renderBg(guiGraphics: GuiGraphics, partialTick: Float, mouseX: Int, mouseY: Int) {
		val x = (width - imageWidth) / 2
		val y = (height - imageHeight) / 2
		guiGraphics.blit(CONTAINER_BACKGROUND, x, y, 0, 0, imageWidth, BAG_ROWS * 18 + 17)
		guiGraphics.blit(CONTAINER_BACKGROUND, x, y + BAG_ROWS * 18 + 17, 0, 126, imageWidth, 96)
	}

	companion object {
		private const val BAG_ROWS = 6
		private val CONTAINER_BACKGROUND: ResourceLocation =
			ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png")
	}

}

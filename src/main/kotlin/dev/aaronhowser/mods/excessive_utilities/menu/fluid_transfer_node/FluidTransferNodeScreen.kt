package dev.aaronhowser.mods.excessive_utilities.menu.fluid_transfer_node

import dev.aaronhowser.mods.aaron.menu.textures.ScreenBackground
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.menu.ExcessiveUtilitiesScreen
import dev.aaronhowser.mods.excessive_utilities.menu.base.components.FluidBar
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.entity.player.Inventory

class FluidTransferNodeScreen(
	menu: FluidTransferNodeMenu,
	playerInventory: Inventory,
	title: Component
) : ExcessiveUtilitiesScreen<FluidTransferNodeMenu>(menu, playerInventory, title) {

	override val background: ScreenBackground = BACKGROUND
	override val titleLabelSprite: ResourceLocation = BLUE_LABEL

	override fun baseInit() {
		super.baseInit()

		val fluidBar = FluidBar(
			x = leftPos + 81,
			y = topPos + 26,
			capacityGetter = { menu.transferNode.bufferTank.capacity },
			fluidGetter = { menu.transferNode.bufferTank.fluid },
			font = font
		)

		addRenderableWidget(fluidBar)
	}

	override fun renderLabels(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int) {
		super.renderLabels(guiGraphics, mouseX, mouseY)

		val message = "${menu.getPingX()}, ${menu.getPingY()}, ${menu.getPingZ()}"
		val msgWidth = font.width(message)

		guiGraphics.drawString(
			font,
			message,
			imageWidth - msgWidth - 5,
			92,
			LABEL_TEXT_COLOR,
			false
		)

	}

	companion object {
		val BACKGROUND = ScreenBackground(ExcessiveUtilities.modResource("textures/gui/fluid_transfer_node.png"), 176, 190)
	}

}
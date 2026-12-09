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
	override val maxTitleWidth: Int = 144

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

		guiGraphics.drawString(font, Component.literal("Ping:"), 8, 28, LABEL_TEXT_COLOR, false)
		val coords = "${menu.getPingX()}, ${menu.getPingY()}, ${menu.getPingZ()}"
		guiGraphics.drawString(font, Component.literal(coords), 8, 38, LABEL_TEXT_COLOR, false)
	}

	companion object {
		val BACKGROUND = ScreenBackground(ExcessiveUtilities.modResource("textures/gui/fluid_transfer_node.png"), 176, 190)
	}

}
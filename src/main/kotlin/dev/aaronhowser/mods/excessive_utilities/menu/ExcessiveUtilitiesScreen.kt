package dev.aaronhowser.mods.excessive_utilities.menu

import dev.aaronhowser.mods.aaron.menu.BaseScreen
import dev.aaronhowser.mods.aaron.menu.components.TexturedLabel
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.toComponent
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.datagen.language.ModMenuLang
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.network.chat.Component
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.entity.player.Inventory
import net.minecraft.world.inventory.AbstractContainerMenu

abstract class ExcessiveUtilitiesScreen<M : AbstractContainerMenu>(
	menu: M,
	playerInventory: Inventory,
	title: Component
) : BaseScreen<M>(menu, playerInventory, title) {

	override val titleLabelOffsetX: Int = 4
	override val titleLabelOffsetY: Int = 4

	override val inventoryLabelOffsetY: Int = -5
	override val inventoryLabelOffsetX: Int = -4

	protected open val titleLabelSprite: ResourceLocation = PLAIN_LABEL

	override fun baseInit() {
		super.baseInit()

		if (showTitleLabel) {
			val fittedTitle = fitTitle()
			val titleLabel = TexturedLabel(
				x = leftPos + titleLabelOffsetX,
				y = topPos + titleLabelOffsetY,
				font = font,
				messageGetter = { fittedTitle },
				backgroundSprite = titleLabelSprite,
				textColor = LABEL_TEXT_COLOR,
				verticalPadding = 2,
				horizontalPadding = 3
			)

			addRenderableWidget(titleLabel)
		}

		if (showInventoryLabel) {
			val inventoryLabel = TexturedLabel(
				x = leftPos + inventoryLabelX + inventoryLabelOffsetX,
				y = topPos + inventoryLabelY + inventoryLabelOffsetY,
				font = font,
				messageGetter = { playerInventoryTitle },
				backgroundSprite = INVENTORY_LABEL,
				textColor = LABEL_TEXT_COLOR,
				verticalPadding = 2,
				horizontalPadding = 3
			)

			addRenderableWidget(inventoryLabel)
		}
	}

	override fun renderLabels(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int) {}

	private fun fitTitle(): Component {
		val labelPadding = 6
		val labelHeight = font.lineHeight + 4
		var rightEdge = imageWidth - titleLabelOffsetX

		for (slot in menu.slots) {
			if (slot.y + 16 <= titleLabelOffsetY || slot.y >= titleLabelOffsetY + labelHeight) continue
			if (slot.x <= titleLabelOffsetX) continue

			rightEdge = minOf(rightEdge, slot.x - 3)
		}

		val availableWidth = rightEdge - titleLabelOffsetX - labelPadding
		if (font.width(title) <= availableWidth) return title

		val ellipsis = "…"
		val textWidth = (availableWidth - font.width(ellipsis)).coerceAtLeast(0)
		return Component.literal(font.plainSubstrByWidth(title.string, textWidth) + ellipsis)
			.withStyle(title.style)
	}

	protected fun renderFuelRemaining(guiGraphics: GuiGraphics, burnTicks: Int) {
		if (burnTicks <= 0) return

		val duration = String.format("%.1f", burnTicks / 20.0)
		guiGraphics.drawString(font, ModMenuLang.FUEL_REMAINING.toComponent(duration), 8, 22, LABEL_TEXT_COLOR, false)
	}


	companion object {
		const val LABEL_TEXT_COLOR: Int = 4210752

		val BLUE_LABEL: ResourceLocation =
			ExcessiveUtilities.modResource("label/blue")
		val BRIGHT_TEAL_LABEL: ResourceLocation =
			ExcessiveUtilities.modResource("label/bright_teal")
		val DARK_RED_LABEL: ResourceLocation =
			ExcessiveUtilities.modResource("label/dark_red")
		val PLAIN_LABEL: ResourceLocation =
			ExcessiveUtilities.modResource("label/plain")
		val RED_LABEL: ResourceLocation =
			ExcessiveUtilities.modResource("label/red")
		val TEAL_LABEL: ResourceLocation =
			ExcessiveUtilities.modResource("label/teal")
		val YELLOW_LABEL: ResourceLocation =
			ExcessiveUtilities.modResource("label/yellow")
		val INVENTORY_LABEL: ResourceLocation =
			ExcessiveUtilities.modResource("label/inventory")
	}

}
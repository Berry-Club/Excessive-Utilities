package dev.aaronhowser.mods.excessive_utilities.client.render

import dev.aaronhowser.mods.aaron.client.AaronClientUtil
import dev.aaronhowser.mods.aaron.misc.AaronExtensions.isItem
import dev.aaronhowser.mods.excessive_utilities.ExcessiveUtilities
import dev.aaronhowser.mods.excessive_utilities.config.ServerConfig
import dev.aaronhowser.mods.excessive_utilities.registry.ModDataComponents
import dev.aaronhowser.mods.excessive_utilities.registry.ModItems
import net.minecraft.client.DeltaTracker
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.resources.ResourceLocation
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import top.theillusivec4.curios.api.CuriosApi
import kotlin.jvm.optionals.getOrNull

object RingRechargeGuiRenderer {

	val LAYER_NAME: ResourceLocation = ExcessiveUtilities.modResource("ring_recharge_gui_layer")
	private val JUMP_BAR_BACKGROUND: ResourceLocation = ExcessiveUtilities.modResource("hud/jump_bar_background")
	private val JUMP_BAR_PROGRESS: ResourceLocation = ExcessiveUtilities.modResource("hud/jump_bar_progress")

	fun render(guiGraphics: GuiGraphics, deltaTracker: DeltaTracker) {
		val player = AaronClientUtil.localPlayer ?: return

		if (!ServerConfig.CONFIG_SPEC.isLoaded) return

		val fraction = findIncompleteRingCharge(player) ?: return
		val left = guiGraphics.guiWidth() / 2 - 91
		val top = guiGraphics.guiHeight() - 49
		val progressWidth = (fraction * 182).toInt()

		guiGraphics.blitSprite(JUMP_BAR_BACKGROUND, left, top, 182, 5)

		if (progressWidth <= 0) return

		guiGraphics.blitSprite(
			JUMP_BAR_PROGRESS,
			182,
			5,
			0,
			0,
			left,
			top,
			progressWidth,
			5
		)
	}

	private fun findIncompleteRingCharge(player: Player): Double? {
		for (compartment in player.inventory.compartments) {
			for (stack in compartment) {
				val charge = getIncompleteRingCharge(stack)
				if (charge != null) return charge
			}
		}

		val wornCurios = CuriosApi.getCuriosInventory(player).getOrNull()?.equippedCurios ?: return null
		for (slot in 0 until wornCurios.slots) {
			val charge = getIncompleteRingCharge(wornCurios.getStackInSlot(slot))
			if (charge != null) return charge
		}

		return null
	}

	private fun getIncompleteRingCharge(stack: ItemStack): Double? {
		val maxCharge = when {
			stack.isItem(ModItems.RING_OF_THE_FLYING_SQUID) -> ServerConfig.CONFIG.flyingSquidRingDurationTicks.get()
			stack.isItem(ModItems.CHICKEN_WING_RING) -> ServerConfig.CONFIG.chickenWingRingDurationTicks.get()
			else -> return null
		}
		val charge = stack.getOrDefault(ModDataComponents.CHARGE, 0).coerceAtLeast(0)
		if (maxCharge <= 0 || charge >= maxCharge) return null

		return charge.toDouble() / maxCharge
	}


}
package dev.aaronhowser.mods.excessive_utilities.handler.grid_power

import net.minecraft.network.chat.Component
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.*

interface GridPowerContribution {
	fun getAmount(): Double
	fun isStillValid(): Boolean

	fun getDisplayStack(): ItemStack
	fun getDisplayName(): Component
	fun getDisplayText(): Component

	abstract class HeldItem(
		val gpStack: ItemStack,
		val player: Player
	) : GridPowerContribution

	companion object {
		private val AMOUNT_FORMAT: ThreadLocal<DecimalFormat> =
			ThreadLocal.withInitial { DecimalFormat("#,##0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)) }

		fun formatAmount(amount: Double): String {
			val normalized = if (amount == 0.0) 0.0 else amount
			return AMOUNT_FORMAT.get().format(normalized)
		}
	}
}